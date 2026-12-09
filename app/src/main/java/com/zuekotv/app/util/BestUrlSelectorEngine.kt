package com.zuekotv.app.util

import com.zuekotv.app.data.local.MediaItemEntity
import com.zuekotv.app.data.model.BestUrlSelectionResult
import com.zuekotv.app.data.model.VodAddonStream
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import okhttp3.OkHttpClient
import okhttp3.Request
import java.util.concurrent.TimeUnit

/**
 * AI & Parallel Telemetry Engine for "⚡ Elegir Mejor URL para TV":
 * - Probes direct HTTP / Debrid / M3U links in parallel for HTTP status (200/206) and real latency (ms).
 * - Evaluates Torrent P2P streams by seeders, optimal TV RAM/storage file size (1.0–7.5 GB),
 *   hardware-compatible video codecs (HEVC/H.264), and Español Latino / Dual audio priority.
 * - Returns the #1 Best URL for TV with a concise 1-line explanation in Spanish.
 */
object BestUrlSelectorEngine {

    data class HttpProbeTelemetry(
        val httpCode: Int,
        val latencyMs: Long,
        val isHealthy: Boolean
    )

    fun scoreSingleVodStreamForTv(
        stream: VodAddonStream,
        isTvDevice: Boolean = true,
        probe: HttpProbeTelemetry? = null
    ): Int {
        var score = 0
        val hay = "${stream.addonName} ${stream.title} ${stream.languageBadge} ${stream.qualityBadge}".lowercase()

        // 1. Language Priority (Español Latino & Dual prioritized)
        when {
            stream.languageBadge.contains("Latino", ignoreCase = true) || hay.contains("latino") -> score += 420
            stream.languageBadge.contains("Dual", ignoreCase = true) || hay.contains("dual") -> score += 360
            stream.languageBadge.contains("Español", ignoreCase = true) ||
                stream.languageBadge.contains("Castellano", ignoreCase = true) -> score += 330
            stream.languageBadge.contains("Sub", ignoreCase = true) -> score += 190
            else -> score += 90
        }

        // 2. Transport Reliability, Latency & Seeders
        if (!stream.isTorrent && stream.directUrl.startsWith("http", ignoreCase = true)) {
            score += if (stream.isDebrid) 320 else 285
            if (probe != null) {
                if (probe.isHealthy) {
                    score += 180
                    score += when {
                        probe.latencyMs in 1..380 -> 110
                        probe.latencyMs in 381..900 -> 65
                        else -> 20
                    }
                } else if (probe.httpCode in 400..599 || probe.httpCode == -1) {
                    score -= 420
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
                else -> -220
            }
        }

        // 3. Resolution & Optimal TV Size (1.0 GB - 7.5 GB sweet spot for Android TV hardware decoders)
        when (stream.qualityBadge.uppercase()) {
            "1080P" -> score += 190
            "4K" -> score += if (isTvDevice) 175 else 150
            "720P" -> score += 130
            else -> score += 70
        }

        stream.sizeGb?.let { gb ->
            if (isTvDevice) {
                score += when {
                    gb in 1.1..6.8 -> 150
                    gb in 0.6..1.09 -> 95
                    gb in 6.81..12.5 -> 60
                    gb > 18.0 -> -180
                    else -> 0
                }
            } else {
                score += if (gb <= 5.5) 110 else -40
            }
        }

        // 4. Hardware Codec Compatibility on Android TV
        if (hay.contains("x264") || hay.contains("h264") || hay.contains("avc")) score += 55
        if (hay.contains("hevc") || hay.contains("x265") || hay.contains("h265")) score += 45
        if (hay.contains("cam") || hay.contains("hdcam") || hay.contains("telesync")) score -= 350
        if (stream.requiresExternalApp) score -= 500

        return score
    }

    fun selectBestVodStreamForTv(
        streams: List<VodAddonStream>,
        isTvDevice: Boolean = true,
        probes: Map<Int, HttpProbeTelemetry> = emptyMap()
    ): BestUrlSelectionResult? {
        if (streams.isEmpty()) return null
        var bestIdx = 0
        var bestScore = Int.MIN_VALUE

        streams.forEachIndexed { index, stream ->
            val sc = scoreSingleVodStreamForTv(stream, isTvDevice, probes[index])
            if (sc > bestScore) {
                bestScore = sc
                bestIdx = index
            }
        }

        val winner = streams[bestIdx]
        val probe = probes[bestIdx]
        val reason = buildVodWinnerExplanationEs(winner, probe)

        return BestUrlSelectionResult(
            bestIndex = bestIdx,
            score = bestScore,
            latencyMs = probe?.latencyMs ?: 0L,
            httpStatus = probe?.httpCode ?: 0,
            reasonEs = reason,
            isAiVerified = false
        )
    }

    private fun buildVodWinnerExplanationEs(
        winner: VodAddonStream,
        probe: HttpProbeTelemetry?
    ): String {
        val parts = ArrayList<String>(5)
        parts.add(winner.sourceKindBadge)
        if (winner.languageBadge.isNotBlank()) parts.add(winner.languageBadge)
        if (winner.qualityBadge.isNotBlank()) parts.add(winner.qualityBadge)
        if (winner.isTorrent && (winner.seeders ?: 0) > 0) {
            parts.add("👤 ${winner.seeders} seeders")
        }
        if (winner.sizeLabel.isNotBlank()) {
            parts.add(winner.sizeLabel)
        }
        if (probe != null && probe.isHealthy && probe.latencyMs > 0L) {
            parts.add("${probe.latencyMs} ms HTTP ${probe.httpCode}")
        }
        return "#1 Mejor URL para TV (${winner.addonName}): ${parts.joinToString(" • ")} — máxima fluidez sin cortes."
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
            .connectTimeout(2200, TimeUnit.MILLISECONDS)
            .readTimeout(2200, TimeUnit.MILLISECONDS)
            .followRedirects(true)
            .build()

        val startMs = System.currentTimeMillis()
        val result = withTimeoutOrNull(2600L) {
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
        result ?: HttpProbeTelemetry(httpCode = -1, latencyMs = 2600L, isHealthy = false)
    }

    suspend fun analyzeVodStreamsLiveForTv(
        streams: List<VodAddonStream>,
        isTvDevice: Boolean,
        client: OkHttpClient
    ): BestUrlSelectionResult? = coroutineScope {
        if (streams.isEmpty()) return@coroutineScope null
        val directIndices = streams.indices
            .filter { idx -> !streams[idx].isTorrent && streams[idx].directUrl.startsWith("http", ignoreCase = true) }
            .take(6)

        val probePairs = directIndices.map { idx ->
            async(Dispatchers.IO) {
                val s = streams[idx]
                idx to probeHttpStream(client, s.directUrl, s.requestHeaders)
            }
        }.awaitAll().toMap()

        selectBestVodStreamForTv(
            streams = streams,
            isTvDevice = isTvDevice,
            probes = probePairs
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

        var bestIdx = 0
        var bestScore = Int.MIN_VALUE
        capped.forEachIndexed { idx, item ->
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
                sc -= 250
            }
            if (sc > bestScore) {
                bestScore = sc
                bestIdx = idx
            }
        }

        val winner = capped[bestIdx]
        val wp = probes[bestIdx]
        val reason = if (wp != null && wp.isHealthy) {
            "⚡ #1 Mejor Señal TV: ${winner.cleanTitle.ifBlank { winner.title }} (${wp.latencyMs} ms • HTTP ${wp.httpCode} activa)."
        } else {
            "⚡ #1 Señal seleccionada: ${winner.cleanTitle.ifBlank { winner.title }} (prioridad FHD/HD)."
        }
        winner to BestUrlSelectionResult(
            bestIndex = bestIdx,
            score = bestScore,
            latencyMs = wp?.latencyMs ?: 0L,
            httpStatus = wp?.httpCode ?: 0,
            reasonEs = reason
        )
    }
}
