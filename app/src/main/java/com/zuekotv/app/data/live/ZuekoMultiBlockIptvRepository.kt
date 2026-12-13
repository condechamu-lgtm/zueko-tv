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
 * v1.4.0 PRO — Disk-backed `Dispatchers.IO` repository for the 3-Block Auto-Updating IPTV Engine
 * (🇨🇴 TV Colombia + 🌎 TV Latina + ⭐ TV Premium / Personalizada).
 *
 * Strictly isolated inside "Listas M3U" (never mixed with Stremio catalogs).
 * Syncs automatically every 12h + manual refresh button, with 6h dead-URL cache and instant JSON disk boot.
 */
class ZuekoMultiBlockIptvRepository(
    private val context: Context,
    baseHttpClient: OkHttpClient
) {
    private val client: OkHttpClient = baseHttpClient.newBuilder()
        .connectTimeout(8, TimeUnit.SECONDS)
        .readTimeout(12, TimeUnit.SECONDS)
        .callTimeout(15, TimeUnit.SECONDS)
        .followRedirects(true)
        .followSslRedirects(true)
        .build()

    private val ioMutex = Mutex()
    private val cacheFile: File get() = File(context.filesDir, CACHE_FILE_NAME)

    suspend fun readCached(nowMs: Long = System.currentTimeMillis()): MultiBlockIptvSnapshot? =
        withContext(Dispatchers.IO) {
            runCatching {
                val f = cacheFile
                if (!f.exists() || f.length() == 0L) null
                else ZuekoMultiBlockIptvEngine.decodeSnapshot(f.readText(), nowMs)
            }.getOrNull()?.takeIf {
                it.colombiaChannels.isNotEmpty() || it.latamChannels.isNotEmpty() || it.premiumChannels.isNotEmpty()
            }
        }

    suspend fun readBundledSeeds(): MultiBlockIptvSnapshot = withContext(Dispatchers.IO) {
        fun loadBlockSeed(block: IptvLiveBlock): List<MultiBlockChannel> {
            val text = runCatching {
                context.assets.open(block.bundledAssetName).bufferedReader().use { it.readText() }
            }.getOrDefault("")
            val raw = ZuekoMultiBlockIptvEngine.parseM3uForBlock(
                text = text,
                block = block,
                sourceLabel = "Semilla Zueko",
                sourcePriority = 3
            )
            return ZuekoMultiBlockIptvEngine.groupBlockChannels(block, listOf(raw))
        }
        MultiBlockIptvSnapshot(
            colombiaChannels = loadBlockSeed(IptvLiveBlock.COLOMBIA),
            latamChannels = loadBlockSeed(IptvLiveBlock.LATAM),
            premiumChannels = loadBlockSeed(IptvLiveBlock.PREMIUM_CUSTOM),
            savedAtMs = 0L
        )
    }

    suspend fun loadInstant(nowMs: Long = System.currentTimeMillis()): MultiBlockIptvSnapshot {
        return readCached(nowMs) ?: readBundledSeeds()
    }

    private suspend fun downloadM3u(url: String): String? = withContext(Dispatchers.IO) {
        if (url.isBlank()) return@withContext null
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
     * Auto-updates all 3 blocks in parallel on [Dispatchers.IO], merging:
     *  - GitHub repo overrides (`playlists/colombia-default.m3u`, `latam-default.m3u`, `premium-custom.m3u`)
     *  - `iptv-org` + `m3u.cl` backups
     *  - External custom remote M3U URLs linked to ⭐ TV Premium / Personalizada
     *  - Bundled APK seeds so no row is ever empty offline.
     */
    suspend fun refreshAllBlocks(
        externalPremiumUrls: List<String> = emptyList(),
        nowMs: Long = System.currentTimeMillis()
    ): MultiBlockIptvSnapshot = ioMutex.withLock {
        withContext(Dispatchers.IO) {
            val previous = readCached(nowMs)
            val activeDeadMap = ZuekoMultiBlockIptvEngine.pruneExpiredDeadUrls(
                previous?.deadUrlTimestamps.orEmpty(),
                nowMs
            )
            val activeDeadSet = activeDeadMap.keys
            val favKeys = previous?.favoriteKeys.orEmpty()

            suspend fun syncSingleBlock(
                block: IptvLiveBlock,
                extraRemoteUrls: List<String> = emptyList(),
                fallbackPrevious: List<MultiBlockChannel>
            ): List<MultiBlockChannel> = coroutineScope {
                val urlsToFetch = buildList {
                    add("Zueko GitHub" to (0 to block.githubOverrideUrl))
                    extraRemoteUrls.filter { it.startsWith("http", ignoreCase = true) }
                        .distinct()
                        .forEachIndexed { idx, u ->
                            add("Premium Remota ${idx + 1}" to (0 to u))
                        }
                    block.remoteSourceUrls.forEachIndexed { idx, u ->
                        val label = when {
                            u.contains("iptv-org") -> "iptv-org"
                            u.contains("m3u.cl") -> "m3u.cl"
                            else -> "Fuente ${idx + 1}"
                        }
                        add(label to ((idx + 1) to u))
                    }
                }

                val fetched = urlsToFetch.map { (label, prioAndUrl) ->
                    async {
                        val text = downloadM3u(prioAndUrl.second)
                        if (text != null) {
                            ZuekoMultiBlockIptvEngine.parseM3uForBlock(
                                text = text,
                                block = block,
                                sourceLabel = label,
                                sourcePriority = prioAndUrl.first
                            )
                        } else emptyList()
                    }
                }.awaitAll().filter { it.isNotEmpty() }

                val seedText = runCatching {
                    context.assets.open(block.bundledAssetName).bufferedReader().use { it.readText() }
                }.getOrDefault("")
                val seedRaw = ZuekoMultiBlockIptvEngine.parseM3uForBlock(
                    text = seedText,
                    block = block,
                    sourceLabel = "Integrada",
                    sourcePriority = 3
                )

                if (fetched.isEmpty() && fallbackPrevious.isNotEmpty()) {
                    ZuekoMultiBlockIptvEngine.applyHealthAndFavorites(fallbackPrevious, activeDeadSet, favKeys)
                } else {
                    ZuekoMultiBlockIptvEngine.groupBlockChannels(
                        block = block,
                        sources = fetched + listOf(seedRaw),
                        activeDeadUrls = activeDeadSet,
                        favoriteKeys = favKeys
                    )
                }
            }

            val (co, lat, prem) = coroutineScope {
                val dCo = async {
                    syncSingleBlock(
                        block = IptvLiveBlock.COLOMBIA,
                        fallbackPrevious = previous?.colombiaChannels.orEmpty()
                    )
                }
                val dLat = async {
                    syncSingleBlock(
                        block = IptvLiveBlock.LATAM,
                        fallbackPrevious = previous?.latamChannels.orEmpty()
                    )
                }
                val dPrem = async {
                    syncSingleBlock(
                        block = IptvLiveBlock.PREMIUM_CUSTOM,
                        extraRemoteUrls = externalPremiumUrls,
                        fallbackPrevious = previous?.premiumChannels.orEmpty()
                    )
                }
                Triple(dCo.await(), dLat.await(), dPrem.await())
            }

            val updated = MultiBlockIptvSnapshot(
                colombiaChannels = co,
                latamChannels = lat,
                premiumChannels = prem,
                deadUrlTimestamps = activeDeadMap,
                favoriteKeys = favKeys,
                savedAtMs = nowMs
            )
            saveInternal(updated)
            updated
        }
    }

    /**
     * Marks a failed or >5s stalled signal URL in the 6-hour dead-URL cache and promotes backup signals.
     */
    suspend fun recordDeadSignalUrl(
        current: MultiBlockIptvSnapshot,
        deadUrl: String,
        nowMs: Long = System.currentTimeMillis()
    ): MultiBlockIptvSnapshot = ioMutex.withLock {
        withContext(Dispatchers.IO) {
            val updatedDeadMap = ZuekoMultiBlockIptvEngine.recordDeadUrl(current.deadUrlTimestamps, deadUrl, nowMs)
            val deadSet = updatedDeadMap.keys
            val favs = current.favoriteKeys
            val next = current.copy(
                colombiaChannels = ZuekoMultiBlockIptvEngine.applyHealthAndFavorites(current.colombiaChannels, deadSet, favs),
                latamChannels = ZuekoMultiBlockIptvEngine.applyHealthAndFavorites(current.latamChannels, deadSet, favs),
                premiumChannels = ZuekoMultiBlockIptvEngine.applyHealthAndFavorites(current.premiumChannels, deadSet, favs),
                deadUrlTimestamps = updatedDeadMap
            )
            saveInternal(next)
            next
        }
    }

    suspend fun toggleChannelFavorite(
        current: MultiBlockIptvSnapshot,
        channelKey: String,
        nowMs: Long = System.currentTimeMillis()
    ): MultiBlockIptvSnapshot = ioMutex.withLock {
        withContext(Dispatchers.IO) {
            val nextFavs = LinkedHashSet(current.favoriteKeys)
            if (!nextFavs.add(channelKey)) {
                nextFavs.remove(channelKey)
            }
            val deadSet = ZuekoMultiBlockIptvEngine.pruneExpiredDeadUrls(current.deadUrlTimestamps, nowMs).keys
            val next = current.copy(
                colombiaChannels = ZuekoMultiBlockIptvEngine.applyHealthAndFavorites(current.colombiaChannels, deadSet, nextFavs),
                latamChannels = ZuekoMultiBlockIptvEngine.applyHealthAndFavorites(current.latamChannels, deadSet, nextFavs),
                premiumChannels = ZuekoMultiBlockIptvEngine.applyHealthAndFavorites(current.premiumChannels, deadSet, nextFavs),
                favoriteKeys = nextFavs
            )
            saveInternal(next)
            next
        }
    }

    suspend fun mergeFavoriteKeys(
        current: MultiBlockIptvSnapshot,
        restoredKeys: Set<String>,
        nowMs: Long = System.currentTimeMillis()
    ): MultiBlockIptvSnapshot = ioMutex.withLock {
        withContext(Dispatchers.IO) {
            if (restoredKeys.isEmpty()) return@withContext current
            val nextFavs = LinkedHashSet(current.favoriteKeys)
            restoredKeys.filter { it.isNotBlank() }.forEach { nextFavs.add(it) }
            val deadSet = ZuekoMultiBlockIptvEngine.pruneExpiredDeadUrls(current.deadUrlTimestamps, nowMs).keys
            val next = current.copy(
                colombiaChannels = ZuekoMultiBlockIptvEngine.applyHealthAndFavorites(current.colombiaChannels, deadSet, nextFavs),
                latamChannels = ZuekoMultiBlockIptvEngine.applyHealthAndFavorites(current.latamChannels, deadSet, nextFavs),
                premiumChannels = ZuekoMultiBlockIptvEngine.applyHealthAndFavorites(current.premiumChannels, deadSet, nextFavs),
                favoriteKeys = nextFavs
            )
            saveInternal(next)
            next
        }
    }

    /**
     * Bounded-concurrency Smart Signal Doctor probe for active rows (populates 6h dead-URL cache).
     */
    suspend fun probeTopSignalsHealth(
        current: MultiBlockIptvSnapshot,
        nowMs: Long = System.currentTimeMillis()
    ): MultiBlockIptvSnapshot = withContext(Dispatchers.IO) {
        val semaphore = Semaphore(PROBE_CONCURRENCY)
        val candidateSignals = (
            current.colombiaChannels.take(36) +
                current.latamChannels.take(36) +
                current.premiumChannels.take(36)
            ).flatMap { it.signals.take(2) }
            .distinctBy { ZuekoMultiBlockIptvEngine.cleanUrlKey(it.url) }

        val newlyDead = coroutineScope {
            candidateSignals.map { sig ->
                async {
                    semaphore.withPermit {
                        val specUrl = buildString {
                            append(sig.url)
                            if (sig.referrer.isNotBlank() && !sig.url.contains('|')) {
                                append("|Referer=").append(sig.referrer)
                            }
                        }
                        val alive = M3uDeadChannelCleaner.probeSingleStreamAlive(
                            baseHttpClient = client,
                            streamUrl = specUrl,
                            userAgent = sig.userAgent.ifBlank { ColombiaTvEngine.DEFAULT_BROWSER_USER_AGENT },
                            timeoutMs = PROBE_TIMEOUT_MS
                        )
                        if (alive) null else ZuekoMultiBlockIptvEngine.cleanUrlKey(sig.url)
                    }
                }
            }.awaitAll().filterNotNull()
        }

        ioMutex.withLock {
            var deadMap = ZuekoMultiBlockIptvEngine.pruneExpiredDeadUrls(current.deadUrlTimestamps, nowMs)
            val mutableDead = LinkedHashMap(deadMap)
            newlyDead.forEach { mutableDead[it] = nowMs }
            deadMap = mutableDead
            val deadSet = deadMap.keys
            val favs = current.favoriteKeys
            val next = current.copy(
                colombiaChannels = ZuekoMultiBlockIptvEngine.applyHealthAndFavorites(current.colombiaChannels, deadSet, favs),
                latamChannels = ZuekoMultiBlockIptvEngine.applyHealthAndFavorites(current.latamChannels, deadSet, favs),
                premiumChannels = ZuekoMultiBlockIptvEngine.applyHealthAndFavorites(current.premiumChannels, deadSet, favs),
                deadUrlTimestamps = deadMap
            )
            saveInternal(next)
            next
        }
    }

    private fun saveInternal(snapshot: MultiBlockIptvSnapshot) {
        runCatching {
            val tmp = File(context.filesDir, "$CACHE_FILE_NAME.tmp")
            tmp.writeText(ZuekoMultiBlockIptvEngine.encodeSnapshot(snapshot))
            if (!tmp.renameTo(cacheFile)) {
                cacheFile.writeText(tmp.readText())
                tmp.delete()
            }
        }
    }

    companion object {
        const val CACHE_FILE_NAME = "tv_multiblock_v140_cache.json"
        private const val DOWNLOAD_TIMEOUT_MS = 12_000L
        private const val PROBE_CONCURRENCY = 6
        private const val PROBE_TIMEOUT_MS = 4_000L
    }
}
