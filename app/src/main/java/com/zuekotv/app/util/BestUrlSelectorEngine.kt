package com.zuekotv.app.util

import android.app.ActivityManager
import android.content.Context
import android.os.StatFs
import com.zuekotv.app.ZuekoApplication
import com.zuekotv.app.data.local.MediaItemEntity
import com.zuekotv.app.data.model.BestUrlSelectionResult
import com.zuekotv.app.data.model.DeviceHealthTelemetry
import com.zuekotv.app.data.model.VodAddonStream
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File
import java.util.concurrent.TimeUnit

/**
 * Anti-RAM & Anti-Cache AI Selector Engine for "⚡ Mejor URL para TV (IA)":
 * - Reads real-time available RAM (`ActivityManager.MemoryInfo`) and free disk space (`StatFs`).
 * - Probes direct HTTP / HLS / Debrid / M3U links in parallel with a strict 4-second timeout,
 *   discarding dead or broken links immediately.
 * - Prioritizes fast direct HTTP/HLS/Debrid flows (NoTorrent, LAT-ADD, Muvibox) for near-zero disk cache
 *   and instant startup.
 * - For Torrents, rejects oversized Remux files (e.g. 25–60 GB) or files unsafe for free RAM/disk,
 *   and picks the optimal 1.2–3.8 GB 1080p/light-4K sweet spot with high seeders, hardware H.264/HEVC,
 *   and Español Latino audio.
 * - Also computes `runnerUpIndex` (#2 best URL) for instant >8s anti-cut failover in ProPlayerScreen.
 */
object BestUrlSelectorEngine {

    const val PROBE_TIMEOUT_MS = 4_000L

    data class HttpProbeTelemetry(
        val httpCode: Int,
        val latencyMs: Long,
        val isHealthy: Boolean
    )

    fun readDeviceHealthTelemetry(context: Context): DeviceHealthTelemetry {
        val am = context.getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager
        val mem = ActivityManager.MemoryInfo()
        am?.getMemoryInfo(mem)
        val availRamMb = if (mem.availMem > 0L) mem.availMem / (1024L * 1024L) else 1024L
        val totalRamMb = if (mem.totalMem > 0L) mem.totalMem / (1024L * 1024L) else 2048L

        val freeDiskMb = runCatching {
            val stat = StatFs(context.cacheDir.absolutePath)
            stat.availableBytes / (1024L * 1024L)
        }.getOrDefault(2048L)

        val torrentBytes = computeDirBytes(File(context.cacheDir, "torrent_stream"))
        val imgBytes = computeDirBytes(File(context.cacheDir, "zueko_image_cache"))

        return DeviceHealthTelemetry(
            availRamMb = availRamMb,
            totalRamMb = totalRamMb,
            freeDiskMb = freeDiskMb,
            torrentCacheMb = torrentBytes / (1024L * 1024L),
            imageCacheMb = imgBytes / (1024L * 1024L),
            isTvOrLowRam = ZuekoApplication.isTvOrLowRamDevice(context) || mem.lowMemory
        )
    }

    private fun computeDirBytes(dir: File): Long {
        if (!dir.exists()) return 0L
        var sum = 0L
        runCatching {
            dir.walkTopDown().forEach { f ->
                if (f.isFile) sum += f.length()
            }
        }
        return sum
    }

    fun isTorrentOversizedForTv(
        stream: VodAddonStream,
        health: DeviceHealthTelemetry
    ): Boolean {
        if (!stream.isTorrent) return false
        val hay = stream.title.lowercase()
        if (hay.contains("remux") || hay.contains("bdremux") || hay.contains("uhd remux")) {
            return true
        }
        val gb = stream.sizeGb ?: return false
        // Always discard disproportionate 20–60+ GB files on TV / normal boxes
        if (gb >= 18.0) return true
        // On low-RAM TVs (<1.2 GB free RAM or isTvOrLowRam), cap torrent size around 7.5 GB
        if (health.isTvOrLowRam && gb > 8.2) return true
        if (health.availRamMb < 550L && gb > 4.5) return true
        // Never pick a torrent whose total file exceeds safe free disk margin when direct/smaller exists
        if (health.freeDiskMb in 1L..950L && gb > 3.8) return true
        return false
    }

    fun scoreSingleVodStreamForTv(
        stream: VodAddonStream,
        isTvDevice: Boolean = true,
        probe: HttpProbeTelemetry? = null,
        health: DeviceHealthTelemetry = DeviceHealthTelemetry(isTvOrLowRam = isTvDevice)
    ): Int {
        var score = 0
        val hay = "${stream.addonName} ${stream.title} ${stream.languageBadge} ${stream.qualityBadge}".lowercase()

        // 1. Language Priority (Español Latino & Dual prioritized)
        when {
            stream.languageBadge.contains("Latino", ignoreCase = true) || hay.contains("latino") -> score += 430
            stream.languageBadge.contains("Dual", ignoreCase = true) || hay.contains("dual") -> score += 365
            stream.languageBadge.contains("Español", ignoreCase = true) ||
                stream.languageBadge.contains("Castellano", ignoreCase = true) -> score += 335
            stream.languageBadge.contains("Sub", ignoreCase = true) -> score += 190
            else -> score += 90
        }

        // 2. Anti-RAM / Anti-Cache Rule #1: Direct HTTP/HLS/Debrid prioritized over P2P disk cache
        if (!stream.isTorrent && stream.directUrl.startsWith("http", ignoreCase = true)) {
            score += if (stream.isDebrid) 390 else 360
            // Extra bonus for known fast direct HTTP addons (NoTorrent, LAT-ADD, Muvibox)
            if (hay.contains("notorrent") || hay.contains("lat-add") || hay.contains("muvibox") || hay.contains(".m3u8")) {
                score += 65
            }
            if (probe != null) {
                if (probe.isHealthy) {
                    score += 210
                    score += when {
                        probe.latencyMs in 1..380 -> 125
                        probe.latencyMs in 381..950 -> 75
                        probe.latencyMs in 951..2200 -> 35
                        else -> 10
                    }
                } else {
                    // Dead / broken HTTP link (timeout or HTTP 4xx/5xx): discard immediately
                    score -= 1600
                }
            }
        } else if (stream.isTorrent) {
            val seeds = stream.seeders ?: 0
            score += when {
                seeds >= 120 -> 265
                seeds >= 50 -> 225
                seeds >= 20 -> 170
                seeds >= 8 -> 105
                seeds >= 2 -> 35
                else -> -280
            }

            // Anti-RAM / Anti-Cache Rule #2: Reject 25-60 GB Remuxes and reward 1.2 - 3.8 GB sweet spot
            if (isTorrentOversizedForTv(stream, health)) {
                score -= 1250
            }
        }

        // 3. Resolution & Optimal TV Size (1.2 GB - 3.8 GB ideal sweet spot for Android TV RAM & 200 MB sliding cache)
        when (stream.qualityBadge.uppercase()) {
            "1080P" -> score += 205
            "4K" -> {
                val light4k = (stream.sizeGb ?: 4.0) <= 5.2 || !stream.isTorrent
                score += if (light4k && !health.isRamTight) 185 else if (light4k) 155 else 75
            }
            "720P" -> score += if (health.availRamMb < 480L) 195 else 135
            else -> score += 70
        }

        stream.sizeGb?.let { gb ->
            score += when {
                gb in 1.2..3.8 -> 220
                gb in 0.65..1.19 -> 145
                gb in 3.81..6.2 -> if (health.isRamTight) 70 else 120
                gb in 6.21..11.5 -> if (health.isTvOrLowRam) -140 else 25
                gb > 11.5 -> -550
                else -> 40
            }
        }

        // 4. Hardware Codec Compatibility on Android TV (`MediaCodec` H.264 / HEVC)
        if (hay.contains("x264") || hay.contains("h264") || hay.contains("avc")) score += 65
        if (hay.contains("hevc") || hay.contains("x265") || hay.contains("h265")) score += 55
        if (hay.contains("av1") && health.isTvOrLowRam) score -= 90
        if (hay.contains("cam") || hay.contains("hdcam") || hay.contains("telesync")) score -= 450
        if (stream.requiresExternalApp) score -= 900

        return score
    }

    fun selectBestVodStreamForTv(
        streams: List<VodAddonStream>,
        isTvDevice: Boolean = true,
        probes: Map<Int, HttpProbeTelemetry> = emptyMap(),
        health: DeviceHealthTelemetry = DeviceHealthTelemetry(isTvOrLowRam = isTvDevice)
    ): BestUrlSelectionResult? {
        if (streams.isEmpty()) return null

        val scored = streams.mapIndexed { index, stream ->
            index to scoreSingleVodStreamForTv(stream, isTvDevice, probes[index], health)
        }.sortedByDescending { it.second }

        val (bestIdx, bestScore) = scored.first()
        val runnerUpIdx = scored.getOrNull(1)?.takeIf { it.second > -400 }?.first ?: -1

        val winner = streams[bestIdx]
        val probe = probes[bestIdx]
        val summaryLine = buildCompactDrawerSummaryEs(winner, probe, health)
        val reason = "#1 Mejor URL para TV (${winner.addonName}): $summaryLine"
        val ramBadge = if (!winner.isTorrent) {
            "0 MB caché P2P · Seguro para RAM del TV (${health.availRamMb} MB libre)"
        } else {
            "Ventana ≤200 MB · Seguro para RAM del TV (${health.availRamMb} MB libre)"
        }

        return BestUrlSelectionResult(
            bestIndex = bestIdx,
            score = bestScore,
            latencyMs = probe?.latencyMs ?: 0L,
            httpStatus = probe?.httpCode ?: 0,
            reasonEs = reason,
            isAiVerified = false,
            runnerUpIndex = runnerUpIdx,
            summaryLineEs = summaryLine,
            ramSafeBadge = ramBadge
        )
    }

    fun buildCompactDrawerSummaryEs(
        winner: VodAddonStream,
        probe: HttpProbeTelemetry?,
        health: DeviceHealthTelemetry
    ): String {
        val parts = ArrayList<String>(5)
        val q = winner.qualityBadge.ifBlank { "HD" }
        val lang = winner.languageBadge.ifBlank { "Latino/Orig" }
        parts.add("$q $lang".trim())

        if (!winner.isTorrent) {
            if (probe != null && probe.isHealthy && probe.latencyMs > 0L) {
                parts.add("Directo rápido (${probe.latencyMs} ms)")
            } else if (winner.isDebrid) {
                parts.add("Debrid directo rápido")
            } else {
                parts.add("Directo HTTP sin caché")
            }
        } else {
            val seedText = if ((winner.seeders ?: 0) > 0) "${winner.seeders} seeders" else "P2P secuencial"
            val sizeText = winner.sizeLabel.takeIf { it.isNotBlank() }?.let { " ($it)" }.orEmpty()
            parts.add("$seedText$sizeText")
        }

        parts.add(
            if (health.isTvOrLowRam) "Seguro para RAM del TV" else "Óptimo para tu dispositivo"
        )
        return parts.joinToString(" · ")
    }

    suspend fun probeHttpStream(
        client: OkHttpClient,
        url: String,
        headers: Map<String, String> = emptyMap()
    ): HttpProbeTelemetry = withContext(Dispatchers.IO) {
        if (!url.startsWith("http", ignoreCase = true)) {
            return@withContext HttpProbeTelemetry(httpCode = 0, latencyMs = 0L, isHealthy = false)
        }
        val probeClient = client.newBuilder()
            .connectTimeout(3200, TimeUnit.MILLISECONDS)
            .readTimeout(3200, TimeUnit.MILLISECONDS)
            .callTimeout(PROBE_TIMEOUT_MS, TimeUnit.MILLISECONDS)
            .followRedirects(true)
            .build()

        val startMs = System.currentTimeMillis()
        val result = withTimeoutOrNull(PROBE_TIMEOUT_MS) {
            runCatching {
                val reqBuilder = Request.Builder()
                    .url(url)
                    .header("Range", "bytes=0-511")
                headers.forEach { (k, v) ->
                    if (k.isNotBlank() && v.isNotBlank()) reqBuilder.header(k, v)
                }
                probeClient.newCall(reqBuilder.build()).execute().use { resp ->
                    val elapsed = (System.currentTimeMillis() - startMs).coerceAtLeast(1L)
                    val code = resp.code
                    HttpProbeTelemetry(
                        httpCode = code,
                        latencyMs = elapsed,
                        isHealthy = code in 200..299 || code == 302 || code == 301
                    )
                }
            }.getOrNull()
        }
        result ?: HttpProbeTelemetry(httpCode = -1, latencyMs = PROBE_TIMEOUT_MS, isHealthy = false)
    }

    suspend fun analyzeVodStreamsLiveForTv(
        streams: List<VodAddonStream>,
        isTvDevice: Boolean,
        client: OkHttpClient,
        health: DeviceHealthTelemetry = DeviceHealthTelemetry(isTvOrLowRam = isTvDevice)
    ): BestUrlSelectionResult? = coroutineScope {
        if (streams.isEmpty()) return@coroutineScope null
        val directIndices = streams.indices
            .filter { idx -> !streams[idx].isTorrent && streams[idx].directUrl.startsWith("http", ignoreCase = true) }
            .take(8)

        val probePairs = directIndices.map { idx ->
            async(Dispatchers.IO) {
                val s = streams[idx]
                idx to probeHttpStream(client, s.directUrl, s.requestHeaders)
            }
        }.awaitAll().toMap()

        selectBestVodStreamForTv(
            streams = streams,
            isTvDevice = isTvDevice,
            probes = probePairs,
            health = health
        )
    }

    suspend fun selectBestM3uMirrorForTv(
        candidates: List<MediaItemEntity>,
        client: OkHttpClient
    ): Pair<MediaItemEntity, BestUrlSelectionResult>? = coroutineScope {
        if (candidates.isEmpty()) return@coroutineScope null
        val capped = candidates.take(8)
        val probes = capped.mapIndexed { idx, item ->
            async(Dispatchers.IO) {
                val headers = if (item.userAgent.isNotBlank()) {
                    mapOf("User-Agent" to item.userAgent)
                } else emptyMap()
                idx to probeHttpStream(client, item.streamUrl, headers)
            }
        }.awaitAll().toMap()

        val scored = capped.mapIndexed { idx, item ->
            val p = probes[idx]
            var sc = 0
            val upper = item.title.uppercase()
            if (upper.contains("FHD") || upper.contains("1080")) sc += 120
            else if (upper.contains("4K") || upper.contains("UHD")) sc += 110
            else if (upper.contains("HD")) sc += 90
            if (item.isFavorite) sc += 40
            if (p != null && p.isHealthy) {
                sc += 350 + (1000L - p.latencyMs.coerceAtMost(1000L)).toInt() / 5
            } else {
                sc -= 600
            }
            idx to sc
        }.sortedByDescending { it.second }

        val (bestIdx, bestScore) = scored.first()
        val runnerUpIdx = scored.getOrNull(1)?.first ?: -1
        val winner = capped[bestIdx]
        val wp = probes[bestIdx]
        val summary = if (wp != null && wp.isHealthy) {
            "${winner.cleanTitle.ifBlank { winner.title }} · ${wp.latencyMs} ms · Seguro para RAM del TV"
        } else {
            "${winner.cleanTitle.ifBlank { winner.title }} · Prioridad FHD/HD"
        }
        val reason = "⚡ #1 Mejor Señal TV: $summary"
        winner to BestUrlSelectionResult(
            bestIndex = bestIdx,
            score = bestScore,
            latencyMs = wp?.latencyMs ?: 0L,
            httpStatus = wp?.httpCode ?: 0,
            reasonEs = reason,
            runnerUpIndex = runnerUpIdx,
            summaryLineEs = summary
        )
    }
}
