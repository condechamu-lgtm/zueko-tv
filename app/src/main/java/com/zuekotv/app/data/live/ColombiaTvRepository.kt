package com.zuekotv.app.data.live

import android.content.Context
import com.zuekotv.app.util.M3uDeadChannelCleaner
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File
import java.util.concurrent.TimeUnit

/**
 * v1.3.0 — Disk-backed repository for the built-in "🇨🇴 TV Colombia (En Vivo)" list.
 *
 * - [readCached] opens instantly from `filesDir/tv_colombia_cache.json` (parsed result, no re-parse on launch).
 * - [readBundledSeed] falls back to the APK-bundled copy of `playlists/colombia-default.m3u` (never empty offline).
 * - [refresh] downloads the 3 remote sources in parallel on [Dispatchers.IO] (GitHub override, iptv-org, m3u.cl),
 *   merges them with the seed and keeps the previous cache when every download fails (anti-caídas).
 * - [probeHealth] is the silent "Solo señales activas" filter (bounded concurrency, tiny timeouts).
 */
class ColombiaTvRepository(
    private val context: Context,
    baseHttpClient: OkHttpClient
) {
    private val client: OkHttpClient = baseHttpClient.newBuilder()
        .connectTimeout(8, TimeUnit.SECONDS)
        .readTimeout(12, TimeUnit.SECONDS)
        .callTimeout(14, TimeUnit.SECONDS)
        .followRedirects(true)
        .followSslRedirects(true)
        .build()

    private val ioMutex = Mutex()
    private val cacheFile: File get() = File(context.filesDir, CACHE_FILE_NAME)

    suspend fun readCached(): ColombiaSnapshot? = withContext(Dispatchers.IO) {
        runCatching {
            val f = cacheFile
            if (!f.exists() || f.length() == 0L) null else ColombiaTvEngine.decodeSnapshot(f.readText())
        }.getOrNull()?.takeIf { it.channels.isNotEmpty() }
    }

    suspend fun readBundledSeed(): ColombiaSnapshot = withContext(Dispatchers.IO) {
        val text = runCatching {
            context.assets.open(ColombiaTvEngine.BUNDLED_ASSET_NAME).bufferedReader().use { it.readText() }
        }.getOrDefault("")
        val raw = ColombiaTvEngine.parseM3u(text, ColombiaSourceTag.BUNDLED)
        ColombiaSnapshot(
            channels = ColombiaTvEngine.groupChannels(listOf(raw)),
            savedAtMs = 0L,
            sourceCounts = mapOf(ColombiaSourceTag.BUNDLED.name to raw.size)
        )
    }

    /** Instant open: parsed cache first, bundled seed otherwise. */
    suspend fun loadInstant(): ColombiaSnapshot = readCached() ?: readBundledSeed()

    private suspend fun download(url: String): String? = withContext(Dispatchers.IO) {
        withTimeoutOrNull(DOWNLOAD_TIMEOUT_MS) {
            runCatching {
                val req = Request.Builder()
                    .url(url)
                    .header("User-Agent", ColombiaTvEngine.DEFAULT_BROWSER_USER_AGENT)
                    .header("Cache-Control", "no-cache")
                    .get()
                    .build()
                client.newCall(req).execute().use { resp ->
                    if (!resp.isSuccessful) null
                    else resp.body?.string()?.takeIf { it.contains("#EXTINF", ignoreCase = true) }
                }
            }.getOrNull()
        }
    }

    /**
     * Triple remote sync. Returns the fresh snapshot, or the previous cache/seed when everything failed.
     */
    suspend fun refresh(nowMs: Long = System.currentTimeMillis()): ColombiaSnapshot = ioMutex.withLock {
        withContext(Dispatchers.IO) {
            val previous = readCached()
            val sources = listOf(
                ColombiaSourceTag.GITHUB_OVERRIDE to ColombiaTvEngine.GITHUB_OVERRIDE_URL,
                ColombiaSourceTag.IPTV_ORG to ColombiaTvEngine.PRIMARY_SOURCE_URL,
                ColombiaSourceTag.M3U_CL to ColombiaTvEngine.SECONDARY_SOURCE_URL
            )
            val downloaded = coroutineScope {
                sources.map { (tag, url) -> async { tag to download(url) } }.awaitAll()
            }
            val parsed = downloaded.mapNotNull { (tag, text) ->
                text?.let { tag to ColombiaTvEngine.parseM3u(it, tag) }?.takeIf { it.second.isNotEmpty() }
            }
            if (parsed.isEmpty()) {
                return@withContext previous ?: readBundledSeed()
            }
            val seedRaw = runCatching {
                context.assets.open(ColombiaTvEngine.BUNDLED_ASSET_NAME).bufferedReader().use { it.readText() }
            }.getOrDefault("").let { ColombiaTvEngine.parseM3u(it, ColombiaSourceTag.BUNDLED) }

            // Keep the dead marks of the previous health probe so the "Solo señales activas" filter survives.
            val previousDead = previous?.channels.orEmpty()
                .flatMap { ch -> ch.signals.filter { it.isDead }.map { ColombiaTvEngine.signalUrlKey(it) } }
                .toSet()
            val all = parsed.map { it.second } + listOf(seedRaw)
            val snapshot = ColombiaSnapshot(
                channels = ColombiaTvEngine.groupChannels(all, previousDead),
                savedAtMs = nowMs,
                sourceCounts = parsed.associate { it.first.name to it.second.size } +
                    (ColombiaSourceTag.BUNDLED.name to seedRaw.size),
                healthCheckedAtMs = previous?.healthCheckedAtMs ?: 0L
            )
            save(snapshot)
            snapshot
        }
    }

    /**
     * Silent health filter: probes the first 2 signals of every channel (bounded concurrency) and marks
     * unresponsive URLs as dead. Dead signals move to the end; fully dead channels drop to the bottom/hidden.
     */
    suspend fun probeHealth(snapshot: ColombiaSnapshot, nowMs: Long = System.currentTimeMillis()): ColombiaSnapshot =
        withContext(Dispatchers.IO) {
            val semaphore = Semaphore(PROBE_CONCURRENCY)
            val targets = snapshot.channels.flatMap { it.signals.take(2) }.distinctBy { ColombiaTvEngine.signalUrlKey(it) }
            val dead = coroutineScope {
                targets.map { sig ->
                    async {
                        semaphore.withPermit {
                            val headerSpec = buildString {
                                append(sig.url)
                                if (sig.referrer.isNotBlank() && !sig.url.contains('|')) append("|Referer=").append(sig.referrer)
                            }
                            val alive = M3uDeadChannelCleaner.probeSingleStreamAlive(
                                baseHttpClient = client,
                                streamUrl = headerSpec,
                                userAgent = sig.userAgent.ifBlank { ColombiaTvEngine.DEFAULT_BROWSER_USER_AGENT },
                                timeoutMs = PROBE_TIMEOUT_MS
                            )
                            if (alive) null else ColombiaTvEngine.signalUrlKey(sig)
                        }
                    }
                }.awaitAll().filterNotNull().toSet()
            }
            val updated = snapshot.copy(
                channels = ColombiaTvEngine.applyHealth(snapshot.channels, dead),
                healthCheckedAtMs = nowMs
            )
            ioMutex.withLock { save(updated) }
            updated
        }

    private fun save(snapshot: ColombiaSnapshot) {
        runCatching {
            val tmp = File(context.filesDir, "$CACHE_FILE_NAME.tmp")
            tmp.writeText(ColombiaTvEngine.encodeSnapshot(snapshot))
            if (!tmp.renameTo(cacheFile)) {
                cacheFile.writeText(tmp.readText())
                tmp.delete()
            }
        }
    }

    companion object {
        const val CACHE_FILE_NAME = "tv_colombia_cache.json"
        private const val DOWNLOAD_TIMEOUT_MS = 12_000L
        private const val PROBE_CONCURRENCY = 6
        private const val PROBE_TIMEOUT_MS = 4_000L
    }
}
