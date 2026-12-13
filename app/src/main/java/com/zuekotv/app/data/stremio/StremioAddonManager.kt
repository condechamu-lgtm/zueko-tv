package com.zuekotv.app.data.stremio

import android.content.Context
import com.zuekotv.app.data.local.VodAddonEntity
import com.zuekotv.app.data.model.AddonCatalogSpec
import com.zuekotv.app.data.model.AddonDiagnosticResult
import com.zuekotv.app.data.model.AddonQuickPingState
import com.zuekotv.app.data.model.ExternalSubtitleTrack
import com.zuekotv.app.data.model.HomeCatalogSlot
import com.zuekotv.app.data.model.MediaType
import com.zuekotv.app.data.model.VodAddonStream
import com.zuekotv.app.data.model.VodCatalogCardItem
import com.zuekotv.app.data.model.VodCatalogRow
import com.zuekotv.app.data.model.VodDetailedMeta
import com.zuekotv.app.data.model.VodEpisodeInfo
import com.zuekotv.app.data.torrent.TorrentStreamEngine
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.channelFlow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.launch
import kotlinx.coroutines.runInterruptible
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import okhttp3.Call
import okhttp3.Callback
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.Response
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.io.IOException
import java.net.URLEncoder
import java.security.MessageDigest
import java.util.Calendar
import java.util.Locale
import java.util.concurrent.TimeUnit
import kotlin.coroutines.resume

/**
 * Thread-safe in-memory LRU cache with strict TTL expiration (default 10 minutes = 600_000 ms)
 * for instant 0ms re-entry on previously opened VOD metadata and stream lists.
 */
class VodTimedLruCache<K, V>(
    private val maxEntries: Int = VodCatalogAddonEngine.VOD_MEMORY_LRU_MAX_ENTRIES,
    private val ttlMs: Long = VodCatalogAddonEngine.VOD_MEMORY_LRU_TTL_MS
) {
    private data class TimedEntry<V>(
        val value: V,
        val savedAtMs: Long
    )

    private val map = object : LinkedHashMap<K, TimedEntry<V>>(16, 0.75f, true) {
        override fun removeEldestEntry(eldest: MutableMap.MutableEntry<K, TimedEntry<V>>?): Boolean {
            return size > maxEntries.coerceAtLeast(1)
        }
    }

    @Synchronized
    fun get(key: K, nowMs: Long = System.currentTimeMillis()): V? {
        val entry = map[key] ?: return null
        if (nowMs - entry.savedAtMs > ttlMs) {
            map.remove(key)
            return null
        }
        return entry.value
    }

    @Synchronized
    fun put(key: K, value: V, nowMs: Long = System.currentTimeMillis()) {
        map[key] = TimedEntry(value = value, savedAtMs = nowMs)
    }

    @Synchronized
    fun clear() {
        map.clear()
    }

    @Synchronized
    fun size(nowMs: Long = System.currentTimeMillis()): Int {
        val it = map.entries.iterator()
        while (it.hasNext()) {
            val e = it.next()
            if (nowMs - e.value.savedAtMs > ttlMs) {
                it.remove()
            }
        }
        return map.size
    }
}

class VodCatalogAddonEngine(
    private val context: Context,
    baseHttpClient: OkHttpClient
) {

    // Strict 4-second timeout per add-on for catalog browsing
    private val client: OkHttpClient = baseHttpClient.newBuilder()
        .connectTimeout(4, TimeUnit.SECONDS)
        .readTimeout(4, TimeUnit.SECONDS)
        .callTimeout(4, TimeUnit.SECONDS)
        .followRedirects(true)
        .followSslRedirects(true)
        .build()

    // Dedicated 4_500ms non-blocking async OkHttp client for VOD metadata & stream queries
    private val fastAddonHttpClient: OkHttpClient = baseHttpClient.newBuilder()
        .connectTimeout(3_000, TimeUnit.MILLISECONDS)
        .readTimeout(4_000, TimeUnit.MILLISECONDS)
        .callTimeout(ADDON_QUERY_TIMEOUT_MS, TimeUnit.MILLISECONDS)
        .followRedirects(true)
        .followSslRedirects(true)
        .build()

    private val metaLruCache = VodTimedLruCache<String, VodDetailedMeta>(
        maxEntries = VOD_MEMORY_LRU_MAX_ENTRIES,
        ttlMs = VOD_MEMORY_LRU_TTL_MS
    )

    private val streamsLruCache = VodTimedLruCache<String, List<VodAddonStream>>(
        maxEntries = VOD_MEMORY_LRU_MAX_ENTRIES,
        ttlMs = VOD_MEMORY_LRU_TTL_MS
    )

    private val cacheDir: File by lazy {
        File(context.cacheDir, "vod_catalog_v3").apply { mkdirs() }
    }

    fun clearCatalogCache() {
        metaLruCache.clear()
        streamsLruCache.clear()
        runCatching {
            cacheDir.listFiles()?.forEach { it.delete() }
        }
    }

    fun buildInstantSeedMeta(card: VodCatalogCardItem): VodDetailedMeta =
        buildInstantSeedMetaFromCard(card)

    private fun buildMetaCacheKey(card: VodCatalogCardItem, tmdbApiKey: String): String {
        val idKey = card.primaryMetaId.ifBlank { card.effectiveId }.ifBlank { card.title.trim().lowercase(Locale.ROOT) }
        val hasTmdb = if (tmdbApiKey.isNotBlank()) "1" else "0"
        return "${card.mediaType.name}|${card.rawCatalogType}|$idKey|$hasTmdb"
    }

    private fun buildStreamsCacheKey(
        mediaType: MediaType,
        targetId: String,
        directHttpOnly: Boolean,
        enabledAddons: List<VodAddonEntity>
    ): String {
        val addonSig = enabledAddons
            .filter { it.isEnabled && it.supportsStream }
            .sortedBy { it.id }
            .joinToString(",") { "${it.id}:${it.baseUrl.hashCode()}" }
        return "${mediaType.name}|${targetId.trim()}|d=$directHttpOnly|$addonSig"
    }

    fun getCachedDetailedMeta(card: VodCatalogCardItem, tmdbApiKey: String = ""): VodDetailedMeta? {
        metaLruCache.get(buildMetaCacheKey(card, tmdbApiKey))?.let { return it }
        val altId = card.imdbId.takeIf { it.startsWith("tt") }
            ?: card.primaryMetaId.takeIf { it.isNotBlank() }
        if (!altId.isNullOrBlank()) {
            val hasTmdb = if (tmdbApiKey.isNotBlank()) "1" else "0"
            metaLruCache.get("RESOLVED|${card.mediaType.name}|$altId|$hasTmdb")?.let { return it }
        }
        return null
    }

    fun getCachedStreams(
        mediaType: MediaType,
        targetId: String,
        directHttpOnly: Boolean,
        enabledAddons: List<VodAddonEntity>
    ): List<VodAddonStream>? {
        if (targetId.isBlank()) return null
        return streamsLruCache.get(buildStreamsCacheKey(mediaType, targetId, directHttpOnly, enabledAddons))
    }

    // --- 1A. Instant Local Cache Readers (0 Network Calls — Turbo TV Lazy Tab Startup) ---

    suspend fun readCachedHomeAddonRowsInstant(
        enabledAddons: List<VodAddonEntity>
    ): List<VodCatalogRow> = withContext(Dispatchers.IO) {
        val activeAddons = enabledAddons
            .filter { it.isEnabled && it.supportsCatalog }
            .sortedWith(compareBy<VodAddonEntity> { it.sortOrder }.thenBy { it.installedAt })
        if (activeAddons.isEmpty()) return@withContext emptyList()
        val sig = buildHomeAddonsCacheSignature(activeAddons)
        val candidates = listOf(
            File(cacheDir, "home_addons_${sig}_cap99.json"),
            File(cacheDir, "home_addons_${sig}_cap1.json"),
            File(cacheDir, "home_addons_$sig.json")
        )
        val cacheFile = candidates.firstOrNull { it.exists() } ?: return@withContext emptyList()
        readCachedRows(cacheFile, System.currentTimeMillis(), ignoreExpiry = true).orEmpty()
    }

    suspend fun readCachedCatalogRowsInstant(
        mediaType: MediaType,
        tmdbApiKey: String,
        enabledAddons: List<VodAddonEntity>,
        hideBaseCatalog: Boolean = false
    ): List<VodCatalogRow> = withContext(Dispatchers.IO) {
        val year = currentDeviceYear()
        val activeAddons = enabledAddons
            .filter { it.isEnabled && it.supportsCatalog }
            .sortedWith(compareBy<VodAddonEntity> { it.sortOrder }.thenBy { it.installedAt })
        val sig = buildCacheSignature(mediaType, year, tmdbApiKey, activeAddons, hideBaseCatalog)
        val cacheFile = File(cacheDir, "rows_${mediaType.name.lowercase()}_$sig.json")
        if (cacheFile.exists()) {
            readCachedRows(cacheFile, System.currentTimeMillis(), ignoreExpiry = true)?.takeIf { it.isNotEmpty() }
                ?.let { return@withContext it }
        }
        // Fallback to any existing local cache file for this mediaType for instant 0-network startup
        val prefix = "rows_${mediaType.name.lowercase()}_"
        val anyLocal = cacheDir.listFiles()
            ?.filter { it.isFile && it.name.startsWith(prefix) && it.name.endsWith(".json") }
            ?.maxByOrNull { it.lastModified() }
        if (anyLocal != null) {
            readCachedRows(anyLocal, System.currentTimeMillis(), ignoreExpiry = true).orEmpty()
        } else {
            emptyList()
        }
    }

    suspend fun loadHomeStartupBaseRow(
        tmdbApiKey: String,
        hideBaseCatalog: Boolean = false
    ): List<VodCatalogRow> = withContext(Dispatchers.IO) {
        if (hideBaseCatalog) return@withContext emptyList()
        val cacheFile = File(cacheDir, "home_startup_trending_v123.json")
        val nowMs = System.currentTimeMillis()
        if (cacheFile.exists()) {
            readCachedRows(cacheFile, nowMs)?.takeIf { it.isNotEmpty() }?.let { return@withContext it }
        }
        val cleanTmdb = tmdbApiKey.trim()
        val items = withTimeoutOrNull(5_000L) {
            if (cleanTmdb.isNotBlank()) {
                fetchTmdbList("$TMDB_BASE/trending/movie/week?language=es-MX", MediaType.MOVIE, cleanTmdb)
                    .ifEmpty { fetchStremioMetasList("$CINEMETA_BASE/catalog/movie/top.json", MediaType.MOVIE, rawCatalogType = "movie") }
            } else {
                fetchStremioMetasList("$CINEMETA_BASE/catalog/movie/top.json", MediaType.MOVIE, rawCatalogType = "movie")
            }
        }.orEmpty()
        if (items.isNotEmpty()) {
            val row = listOf(VodCatalogRow("trending_movie", "Tendencias de esta semana", items))
            runCatching { writeCachedRows(cacheFile, row, nowMs) }
            row
        } else if (cacheFile.exists()) {
            readCachedRows(cacheFile, nowMs, ignoreExpiry = true).orEmpty()
        } else {
            emptyList()
        }
    }

    // --- 1A-2. Automatic Home Add-on Rows (Ordered by User sortOrder, Live Reactive) ---

    suspend fun loadHomeAddonRows(
        enabledAddons: List<VodAddonEntity>,
        forceRefresh: Boolean = false
    ): List<VodCatalogRow> = withContext(Dispatchers.IO) {
        val activeAddons = enabledAddons
            .filter { it.isEnabled && it.supportsCatalog }
            .sortedWith(compareBy<VodAddonEntity> { it.sortOrder }.thenBy { it.installedAt })

        if (activeAddons.isEmpty()) return@withContext emptyList()

        // v1.2.4: NO artificial cap — every browseable catalog of every active add-on (semaphore-limited)
        val sig = buildHomeAddonsCacheSignature(activeAddons) + "_all"
        val cacheFile = File(cacheDir, "home_addons_$sig.json")
        val nowMs = System.currentTimeMillis()

        if (forceRefresh) {
            runCatching { cacheFile.delete() }
        } else if (cacheFile.exists()) {
            val cached = readCachedRows(cacheFile, nowMs)
            if (!cached.isNullOrEmpty()) return@withContext cached
        }

        val addonsById = activeAddons.associateBy { it.id }
        val rows = coroutineScope {
            buildHomeCatalogSlots(activeAddons).map { slot ->
                async {
                    val addon = addonsById[slot.addonId] ?: return@async null
                    fetchHomeCatalogRow(addon, slot, forceRefresh).row
                }
            }.awaitAll().filterNotNull().filter { it.items.isNotEmpty() }
        }

        if (rows.isNotEmpty()) {
            runCatching { writeCachedRows(cacheFile, rows, nowMs) }
        } else if (!forceRefresh && cacheFile.exists()) {
            readCachedRows(cacheFile, nowMs, ignoreExpiry = true)?.let { return@withContext it }
        }

        rows
    }

    // --- 1A-3. v1.2.4 Lazy Per-Viewport Inicio Catalog Rows (Semaphore 3 + 4s Timeout + 20-min Memory/Disk Cache) ---

    data class HomeCatalogRowFetch(
        val row: VodCatalogRow?,
        val fetchedAtMs: Long,
        val fromNetwork: Boolean
    )

    private val homeRowSemaphore = Semaphore(HOME_ROW_MAX_CONCURRENCY)

    // Small access-ordered LRU so RAM stays flat on Android TV even with 30+ catalogs installed
    private val homeRowMemCache = object : LinkedHashMap<String, Pair<Long, VodCatalogRow>>(64, 0.75f, true) {
        override fun removeEldestEntry(eldest: MutableMap.MutableEntry<String, Pair<Long, VodCatalogRow>>?): Boolean =
            size > HOME_ROW_MEM_CACHE_MAX_ENTRIES
    }

    private fun memCacheGet(key: String): Pair<Long, VodCatalogRow>? = synchronized(homeRowMemCache) { homeRowMemCache[key] }

    private fun memCachePut(key: String, value: Pair<Long, VodCatalogRow>) {
        synchronized(homeRowMemCache) { homeRowMemCache[key] = value }
    }

    fun clearHomeCatalogRowMemoryCache() {
        synchronized(homeRowMemCache) { homeRowMemCache.clear() }
    }

    private fun homeRowDiskFile(addon: VodAddonEntity, slot: HomeCatalogSlot): File {
        val raw = "${slot.key}|${addon.manifestUrl}|${slot.spec.defaultExtraKey}=${slot.spec.defaultExtraVal}"
        val bytes = MessageDigest.getInstance("SHA-256").digest(raw.toByteArray(Charsets.UTF_8))
        return File(cacheDir, "home_row_" + bytes.take(10).joinToString("") { "%02x".format(it) } + ".json")
    }

    /**
     * Instant (0 network) hydrate of every Inicio slot from memory / per-row disk cache / legacy combined cache.
     * Returned timestamps let the ViewModel decide whether a visible row must be refreshed (20-min TTL).
     */
    suspend fun readHomeCatalogRowsInstant(
        slots: List<HomeCatalogSlot>,
        addonsById: Map<Long, VodAddonEntity>
    ): Map<String, Pair<Long, VodCatalogRow>> = withContext(Dispatchers.IO) {
        if (slots.isEmpty()) return@withContext emptyMap()
        val out = HashMap<String, Pair<Long, VodCatalogRow>>(slots.size)
        for (slot in slots) {
            val mem = memCacheGet(slot.key)
            if (mem != null) {
                out[slot.key] = mem
                continue
            }
            val addon = addonsById[slot.addonId] ?: continue
            val file = homeRowDiskFile(addon, slot)
            if (file.exists()) {
                readCachedRowsWithTimestamp(file)?.let { (savedAt, rows) ->
                    rows.firstOrNull()?.let { r -> out[slot.key] = savedAt to r.copy(title = slot.title) }
                }
            }
        }
        // Legacy v1.2.3 combined Home cache (same rowId scheme) -> shown instantly but marked stale (savedAt = 0)
        if (out.size < slots.size) {
            val legacy = runCatching { readCachedHomeAddonRowsInstant(addonsById.values.toList()) }.getOrDefault(emptyList())
            if (legacy.isNotEmpty()) {
                val byId = legacy.associateBy { it.rowId }
                for (slot in slots) {
                    if (out.containsKey(slot.key)) continue
                    byId[slot.key]?.let { out[slot.key] = 0L to it.copy(title = slot.title) }
                }
            }
        }
        out
    }

    suspend fun fetchHomeCatalogRow(
        addon: VodAddonEntity,
        slot: HomeCatalogSlot,
        forceRefresh: Boolean = false
    ): HomeCatalogRowFetch = withContext(Dispatchers.IO) {
        val nowMs = System.currentTimeMillis()
        if (!forceRefresh) {
            memCacheGet(slot.key)?.let { (savedAt, row) ->
                if (nowMs - savedAt in 0L..HOME_ROW_CACHE_TTL_MS) return@withContext HomeCatalogRowFetch(row, savedAt, false)
            }
        }
        val diskFile = homeRowDiskFile(addon, slot)
        if (!forceRefresh && diskFile.exists()) {
            readCachedRowsWithTimestamp(diskFile)?.let { (savedAt, rows) ->
                val row = rows.firstOrNull()?.copy(title = slot.title)
                if (row != null && nowMs - savedAt in 0L..HOME_ROW_CACHE_TTL_MS) {
                    memCachePut(slot.key, savedAt to row)
                    return@withContext HomeCatalogRowFetch(row, savedAt, false)
                }
            }
        }

        val fetched = homeRowSemaphore.withPermit {
            withTimeoutOrNull(HOME_ROW_TIMEOUT_MS) {
                runInterruptible(Dispatchers.IO) { fetchHomeSlotRow(addon, slot) }
            }
        }
        val fetchedAt = System.currentTimeMillis()
        if (fetched != null && fetched.items.isNotEmpty()) {
            memCachePut(slot.key, fetchedAt to fetched)
            runCatching { writeCachedRows(diskFile, listOf(fetched), fetchedAt) }
            HomeCatalogRowFetch(fetched, fetchedAt, true)
        } else {
            // Network failed / timed out: fall back to stale disk copy so the row never goes blank
            val stale = if (diskFile.exists()) {
                readCachedRowsWithTimestamp(diskFile)?.let { (savedAt, rows) ->
                    rows.firstOrNull()?.copy(title = slot.title)?.let { savedAt to it }
                }
            } else null
            if (stale != null) {
                HomeCatalogRowFetch(stale.second, stale.first, false)
            } else {
                HomeCatalogRowFetch(fetched, fetchedAt, true)
            }
        }
    }

    private fun fetchHomeSlotRow(addon: VodAddonEntity, slot: HomeCatalogSlot): VodCatalogRow {
        val url = buildAddonCatalogPageUrl(addon.baseUrl, slot.spec, selectedOption = "", skip = 0)
        val items = fetchStremioMetasList(
            url = url,
            defaultMediaType = resolveDefaultMediaTypeForSpec(slot.spec),
            rawCatalogType = slot.spec.rawType,
            sourceAddonId = addon.id,
            sourceAddonName = addon.name
        )
        return VodCatalogRow(
            rowId = slot.key,
            title = slot.title,
            items = com.zuekotv.app.util.StremioM3uSeparationGuard.enforcePureStremioCards(items),
            isAddonRow = true,
            addonId = addon.id,
            addonName = addon.name
        )
    }

    // --- 1B. Dedicated Add-on Hub Paginated Catalog Fetch (Genre/Category Filter + Stremio `skip`) ---

    suspend fun fetchAddonCatalogPage(
        addon: VodAddonEntity,
        spec: AddonCatalogSpec,
        selectedOption: String = "",
        skip: Int = 0
    ): List<VodCatalogCardItem> = withContext(Dispatchers.IO) {
        val url = buildAddonCatalogPageUrl(addon.baseUrl, spec, selectedOption, skip)
        val fallbackMediaType = resolveDefaultMediaTypeForSpec(spec)
        fetchStremioMetasList(
            url = url,
            defaultMediaType = fallbackMediaType,
            rawCatalogType = spec.rawType,
            sourceAddonId = addon.id,
            sourceAddonName = addon.name
        )
    }

    // --- 1C. Dynamic Catalog Rows for Películas & Series (Add-on Rows FIRST + 6h Cache) ---

    suspend fun loadCatalogRows(
        mediaType: MediaType,
        tmdbApiKey: String,
        enabledAddons: List<VodAddonEntity>,
        hideBaseCatalog: Boolean = false,
        forceRefresh: Boolean = false
    ): List<VodCatalogRow> = withContext(Dispatchers.IO) {
        val year = currentDeviceYear()
        val activeAddons = enabledAddons
            .filter { it.isEnabled && it.supportsCatalog }
            .sortedWith(compareBy<VodAddonEntity> { it.sortOrder }.thenBy { it.installedAt })
        val sig = buildCacheSignature(mediaType, year, tmdbApiKey, activeAddons, hideBaseCatalog)
        val cacheFile = File(cacheDir, "rows_${mediaType.name.lowercase()}_$sig.json")
        val nowMs = System.currentTimeMillis()

        if (forceRefresh) {
            runCatching { cacheFile.delete() }
        } else if (cacheFile.exists()) {
            val cachedRows = readCachedRows(cacheFile, nowMs)
            if (!cachedRows.isNullOrEmpty()) {
                return@withContext cachedRows
            }
        }

        val fetchedRows = coroutineScope {
            val addonRowDeferreds = activeAddons.flatMap { addon ->
                parseCatalogSpecs(addon.catalogSpecsJson)
                    .filter { spec -> spec.isBrowseable && specMatchesMediaType(spec, mediaType) }
                    .map { spec ->
                        async {
                            withTimeoutOrNull(10_000L) {
                                fetchAddonCatalogRow(addon, mediaType, spec)
                            }
                        }
                    }
            }

            val baseDeferred = async {
                if (hideBaseCatalog) {
                    emptyList()
                } else {
                    val cleanTmdb = tmdbApiKey.trim()
                    if (cleanTmdb.isNotBlank()) {
                        val tmdbRows = fetchPrimaryTmdbRows(mediaType, year, cleanTmdb)
                        if (tmdbRows.isNotEmpty()) tmdbRows else fetchPrimaryCinemetaRows(mediaType, year)
                    } else {
                        fetchPrimaryCinemetaRows(mediaType, year)
                    }
                }
            }

            val addonRows = addonRowDeferreds.awaitAll().filterNotNull().filter { it.items.isNotEmpty() }
            val baseRows = baseDeferred.await()
            com.zuekotv.app.util.StremioM3uSeparationGuard.enforcePureStremioRows(addonRows + baseRows)
        }

        if (fetchedRows.isNotEmpty()) {
            runCatching { writeCachedRows(cacheFile, fetchedRows, nowMs) }
        } else if (!forceRefresh && cacheFile.exists()) {
            readCachedRows(cacheFile, nowMs, ignoreExpiry = true)
                ?.let { com.zuekotv.app.util.StremioM3uSeparationGuard.enforcePureStremioRows(it) }
                ?.takeIf { it.isNotEmpty() }
                ?.let { return@withContext it }
        }

        fetchedRows
    }

    private suspend fun fetchPrimaryCinemetaRows(mediaType: MediaType, currentYear: Int): List<VodCatalogRow> =
        coroutineScope {
            val tStr = stremioTypeString(mediaType)
            val trendingDef = async {
                fetchStremioMetasList("$CINEMETA_BASE/catalog/$tStr/top.json", mediaType, rawCatalogType = tStr)
            }
            val currentYearDef = async {
                val cur = fetchStremioMetasList("$CINEMETA_BASE/catalog/$tStr/year/genre=$currentYear.json", mediaType, rawCatalogType = tStr)
                if (cur.size >= 12) {
                    cur
                } else {
                    val prev = fetchStremioMetasList("$CINEMETA_BASE/catalog/$tStr/year/genre=${currentYear - 1}.json", mediaType, rawCatalogType = tStr)
                    (cur + prev).distinctBy { it.effectiveId }
                }
            }
            val topRatedDef = async {
                fetchStremioMetasList("$CINEMETA_BASE/catalog/$tStr/imdbRating.json", mediaType, rawCatalogType = tStr)
            }

            listOfNotNull(
                trendingDef.await().takeIf { it.isNotEmpty() }?.let {
                    VodCatalogRow("trending_$tStr", "Tendencias de esta semana", it)
                },
                currentYearDef.await().takeIf { it.isNotEmpty() }?.let {
                    VodCatalogRow("releases_${tStr}_$currentYear", "Estrenos $currentYear", it)
                },
                topRatedDef.await().takeIf { it.isNotEmpty() }?.let {
                    VodCatalogRow("top_rated_$tStr", "Mejor valoradas", it)
                }
            )
        }

    private suspend fun fetchPrimaryTmdbRows(
        mediaType: MediaType,
        currentYear: Int,
        tmdbKey: String
    ): List<VodCatalogRow> = coroutineScope {
        val isMovie = mediaType == MediaType.MOVIE
        val tmdbPathType = if (isMovie) "movie" else "tv"

        val trendingDef = async {
            fetchTmdbList("$TMDB_BASE/trending/$tmdbPathType/week?language=es-MX", mediaType, tmdbKey)
        }
        val releasesDef = async {
            if (isMovie) {
                val nowPlaying = fetchTmdbList("$TMDB_BASE/movie/now_playing?language=es-MX&page=1", mediaType, tmdbKey)
                val discoverYear = fetchTmdbList(
                    "$TMDB_BASE/discover/movie?language=es-MX&primary_release_year=$currentYear&sort_by=popularity.desc&page=1",
                    mediaType,
                    tmdbKey
                )
                (nowPlaying + discoverYear).distinctBy { it.id }
            } else {
                fetchTmdbList(
                    "$TMDB_BASE/discover/tv?language=es-MX&first_air_date_year=$currentYear&sort_by=popularity.desc&page=1",
                    mediaType,
                    tmdbKey
                )
            }
        }
        val topRatedDef = async {
            fetchTmdbList("$TMDB_BASE/$tmdbPathType/top_rated?language=es-MX&page=1", mediaType, tmdbKey)
        }

        listOfNotNull(
            trendingDef.await().takeIf { it.isNotEmpty() }?.let {
                VodCatalogRow("tmdb_trending_$tmdbPathType", "Tendencias de esta semana", it)
            },
            releasesDef.await().takeIf { it.isNotEmpty() }?.let {
                VodCatalogRow("tmdb_releases_${tmdbPathType}_$currentYear", "Estrenos $currentYear", it)
            },
            topRatedDef.await().takeIf { it.isNotEmpty() }?.let {
                VodCatalogRow("tmdb_top_rated_$tmdbPathType", "Mejor valoradas", it)
            }
        )
    }

    private fun fetchAddonCatalogRow(
        addon: VodAddonEntity,
        mediaType: MediaType,
        spec: AddonCatalogSpec
    ): VodCatalogRow? {
        val defaultExtra = if (spec.defaultExtraKey.isNotBlank() && spec.defaultExtraVal.isNotBlank()) {
            "${encodePathPart(spec.defaultExtraKey)}=${encodePathPart(spec.defaultExtraVal)}"
        } else {
            ""
        }
        val url = buildAddonCatalogUrl(addon.baseUrl, spec.rawType, spec.id, defaultExtra)
        val items = fetchStremioMetasList(
            url = url,
            defaultMediaType = mediaType,
            rawCatalogType = spec.rawType,
            sourceAddonId = addon.id,
            sourceAddonName = addon.name
        )
        if (items.isEmpty()) return null
        val specLabel = spec.name.trim().ifBlank { spec.id }
        val rowTitle = if (!specLabel.equals(addon.name, ignoreCase = true)) {
            "${addon.name} · $specLabel"
        } else {
            addon.name
        }
        return VodCatalogRow(
            rowId = "addon_${addon.id}_${spec.rawType}_${spec.id}",
            title = rowTitle,
            items = items,
            isAddonRow = true,
            addonId = addon.id,
            addonName = addon.name
        )
    }

    // --- 2. Unified Parallel Search (Base Catalog + Searchable Add-ons) ---

    suspend fun searchCatalog(
        mediaType: MediaType,
        query: String,
        tmdbApiKey: String,
        enabledAddons: List<VodAddonEntity> = emptyList(),
        hideBaseCatalog: Boolean = false
    ): List<VodCatalogCardItem> = withContext(Dispatchers.IO) {
        val q = query.trim()
        if (q.length < 2) return@withContext emptyList()
        val encoded = encodePathPart(q)
        val cleanTmdb = tmdbApiKey.trim()

        val allHits = coroutineScope {
            val addonDefs = enabledAddons
                .filter { it.isEnabled && it.supportsCatalog }
                .flatMap { addon ->
                    parseCatalogSpecs(addon.catalogSpecsJson)
                        .filter { spec -> spec.supportsSearch && specMatchesMediaType(spec, mediaType) }
                        .take(4)
                        .map { spec ->
                            async {
                                withTimeoutOrNull(8_000L) {
                                    val url = buildAddonCatalogUrl(addon.baseUrl, spec.rawType, spec.id, "search=$encoded")
                                    fetchStremioMetasList(
                                        url = url,
                                        defaultMediaType = mediaType,
                                        rawCatalogType = spec.rawType,
                                        sourceAddonId = addon.id,
                                        sourceAddonName = addon.name
                                    )
                                } ?: emptyList()
                            }
                        }
                }

            val baseDef = async {
                if (hideBaseCatalog && addonDefs.isNotEmpty()) {
                    emptyList()
                } else {
                    val tStr = stremioTypeString(mediaType)
                    if (cleanTmdb.isNotBlank()) {
                        val pathType = if (mediaType == MediaType.MOVIE) "movie" else "tv"
                        val tmdbRes = fetchTmdbList("$TMDB_BASE/search/$pathType?language=es-MX&query=$encoded", mediaType, cleanTmdb)
                        if (tmdbRes.isNotEmpty()) tmdbRes
                        else fetchStremioMetasList("$CINEMETA_BASE/catalog/$tStr/top/search=$encoded.json", mediaType, rawCatalogType = tStr)
                    } else {
                        fetchStremioMetasList("$CINEMETA_BASE/catalog/$tStr/top/search=$encoded.json", mediaType, rawCatalogType = tStr)
                    }
                }
            }

            val addonItems = addonDefs.awaitAll().flatten()
            val baseItems = baseDef.await()
            addonItems + baseItems
        }

        com.zuekotv.app.util.StremioM3uSeparationGuard.enforcePureStremioCards(deduplicateCatalogCards(allHits))
    }

    // --- 3. Universal Metadata Resolution (Parallel 4_500ms Timeout + 10-Min Memory LRU Cache) ---

    suspend fun fetchDetailedMeta(
        card: VodCatalogCardItem,
        tmdbApiKey: String,
        enabledAddons: List<VodAddonEntity> = emptyList()
    ): Result<VodDetailedMeta> = withContext(Dispatchers.IO) {
        runCatching {
            val cleanTmdb = tmdbApiKey.trim()
            val cacheKey = buildMetaCacheKey(card, cleanTmdb)
            getCachedDetailedMeta(card, cleanTmdb)?.let { return@runCatching it }

            val primaryId = card.primaryMetaId
            val initialImdbId = card.imdbId.takeIf { it.startsWith("tt") }.orEmpty()
                .ifBlank { card.id.takeIf { it.startsWith("tt") }.orEmpty() }
            val initialTmdbId: Int? = if (card.id.startsWith("tmdb:")) {
                card.id.substringAfterLast(':').toIntOrNull()
            } else null

            val fallbackTypeStr = stremioTypeString(card.mediaType)
            val candidateTypes = listOfNotNull(
                card.rawCatalogType.trim().takeIf { it.isNotBlank() },
                fallbackTypeStr
            ).distinct()

            val metaCandidates = buildOrderedCompatibleAddons(
                enabledAddons = enabledAddons,
                resourceName = "meta",
                candidateTypes = candidateTypes,
                targetId = primaryId,
                sourceAddonId = card.sourceAddonId
            )

            // Launch custom /meta/ addons, Cinemeta /meta/, and TMDB es-MX lookup in parallel (4_500ms cap each)
            val (customMetaObj, initialCmMetaObj, initialTmdbPair) = coroutineScope {
                val customDef = async {
                    if (primaryId.isNotBlank() && (!primaryId.startsWith("tt") || metaCandidates.any { it.id == card.sourceAddonId })) {
                        val addonResults = metaCandidates.map { addon ->
                            async {
                                withTimeoutOrNull(ADDON_QUERY_TIMEOUT_MS) {
                                    var matched: JSONObject? = null
                                    for (tCandidate in candidateTypes) {
                                        val metaUrl = buildSafeAddonEndpointUrl(
                                            addon.baseUrl,
                                            "meta/${encodePathPart(tCandidate)}/${encodePathPart(primaryId)}.json"
                                        )
                                        val raw = httpGetFastAsync(metaUrl) ?: continue
                                        val obj = runCatching { JSONObject(raw).optJSONObject("meta") }.getOrNull()
                                        if (obj != null) {
                                            matched = obj
                                            break
                                        }
                                    }
                                    matched
                                }
                            }
                        }.awaitAll()
                        addonResults.firstOrNull { it != null }
                    } else null
                }

                val cmDef = async {
                    if (initialImdbId.startsWith("tt")) {
                        withTimeoutOrNull(ADDON_QUERY_TIMEOUT_MS) {
                            val cmTypeStr = stremioTypeString(card.mediaType)
                            val cmRaw = httpGetFastAsync("$CINEMETA_BASE/meta/$cmTypeStr/${encodePathPart(initialImdbId)}.json")
                            cmRaw?.let { runCatching { JSONObject(it).optJSONObject("meta") }.getOrNull() }
                        }
                    } else null
                }

                val tmdbDef = async {
                    if (cleanTmdb.isNotBlank() && (initialTmdbId != null || initialImdbId.startsWith("tt"))) {
                        withTimeoutOrNull(ADDON_QUERY_TIMEOUT_MS) {
                            val tmdbPathType = if (card.mediaType == MediaType.MOVIE) "movie" else "tv"
                            var resolvedTmdb = initialTmdbId
                            if (resolvedTmdb == null && initialImdbId.startsWith("tt")) {
                                val findRaw = httpGetFastAsync(
                                    "$TMDB_BASE/find/$initialImdbId?external_source=imdb_id&language=es-MX",
                                    cleanTmdb
                                )
                                val findObj = findRaw?.let { runCatching { JSONObject(it) }.getOrNull() }
                                val arrKey = if (card.mediaType == MediaType.MOVIE) "movie_results" else "tv_results"
                                resolvedTmdb = findObj?.optJSONArray(arrKey)?.optJSONObject(0)
                                    ?.optInt("id")?.takeIf { it > 0 }
                            }
                            if (resolvedTmdb != null) {
                                val detailUrl = "$TMDB_BASE/$tmdbPathType/$resolvedTmdb?language=es-MX&append_to_response=external_ids,videos,credits"
                                val detRaw = httpGetFastAsync(detailUrl, cleanTmdb)
                                val detObj = detRaw?.let { runCatching { JSONObject(it) }.getOrNull() }
                                resolvedTmdb to detObj
                            } else {
                                null
                            }
                        }
                    } else null
                }

                Triple(customDef.await(), cmDef.await(), tmdbDef.await())
            }

            var resolvedImdbId = initialImdbId
            var addonTitle = ""
            var addonPoster = ""
            var addonBackdrop = ""
            var addonYear = ""
            var addonRating = ""
            var addonGenres = ""
            var addonSynopsis = ""
            var addonYoutubeTrailer = ""
            var addonRuntime = ""
            var addonCertification = ""
            var addonDirector = ""
            var addonCast = ""
            val episodes = ArrayList<VodEpisodeInfo>()
            var resolvedMediaType = card.mediaType

            if (customMetaObj != null) {
                val foundImdb = customMetaObj.optCleanString("imdb_id").takeIf { it.startsWith("tt") }.orEmpty()
                if (resolvedImdbId.isBlank() && foundImdb.isNotBlank()) {
                    resolvedImdbId = foundImdb
                }
                addonTitle = customMetaObj.optCleanString("name").ifBlank { customMetaObj.optCleanString("title") }
                addonPoster = customMetaObj.optCleanString("poster")
                addonBackdrop = customMetaObj.optCleanString("background")
                addonYear = extractYearString(customMetaObj)
                addonRating = extractRatingString(customMetaObj)
                addonSynopsis = customMetaObj.optCleanString("description").ifBlank { customMetaObj.optCleanString("overview") }
                addonGenres = parseGenresString(customMetaObj)
                addonYoutubeTrailer = extractCinemetaYoutubeId(customMetaObj)
                addonRuntime = customMetaObj.optCleanString("runtime")
                addonCertification = customMetaObj.optCleanString("certification").ifBlank { customMetaObj.optCleanString("ageRating") }
                addonDirector = extractStringOrArrayCsv(customMetaObj, "director", maxItems = 2)
                addonCast = extractStringOrArrayCsv(customMetaObj, "cast", maxItems = 5)
                val parsedEps = parseMetaVideos(customMetaObj, primaryId, card.mediaType)
                if (parsedEps.isNotEmpty()) {
                    episodes.clear()
                    episodes.addAll(parsedEps)
                    resolvedMediaType = MediaType.SERIES
                }
            }

            var esTitle = ""
            var esSynopsis = ""
            var esPoster = ""
            var esBackdrop = ""
            var esYear = ""
            var esRating = ""
            var esGenres = ""
            var esYoutubeTrailer = ""
            var esRuntime = ""
            var esDirector = ""
            var esCast = ""

            val det = initialTmdbPair?.second
            if (det != null) {
                esTitle = det.optCleanString("title").ifBlank { det.optCleanString("name") }
                esSynopsis = det.optCleanString("overview")
                val pPath = det.optCleanString("poster_path")
                if (pPath.startsWith("/")) esPoster = "$TMDB_IMG_W500$pPath"
                val bPath = det.optCleanString("backdrop_path")
                if (bPath.startsWith("/")) esBackdrop = "$TMDB_IMG_W780$bPath"
                val rel = det.optCleanString("release_date").ifBlank { det.optCleanString("first_air_date") }
                if (rel.length >= 4) esYear = rel.take(4)
                val vote = det.optDouble("vote_average", 0.0)
                if (vote > 0.1) esRating = String.format(Locale.US, "%.1f", vote)
                val rt = det.optInt("runtime", 0)
                if (rt > 0) esRuntime = "$rt min"

                val creditsObj = det.optJSONObject("credits")
                creditsObj?.optJSONArray("crew")?.let { crewArr ->
                    val dirs = ArrayList<String>()
                    for (i in 0 until crewArr.length()) {
                        val c = crewArr.optJSONObject(i) ?: continue
                        if (c.optCleanString("job").equals("Director", ignoreCase = true)) {
                            val nm = c.optCleanString("name")
                            if (nm.isNotBlank()) dirs.add(nm)
                        }
                    }
                    if (dirs.isNotEmpty()) esDirector = dirs.take(2).joinToString(", ")
                }
                creditsObj?.optJSONArray("cast")?.let { castArr ->
                    val actors = ArrayList<String>()
                    for (i in 0 until minOf(castArr.length(), 5)) {
                        val nm = castArr.optJSONObject(i)?.optCleanString("name").orEmpty()
                        if (nm.isNotBlank()) actors.add(nm)
                    }
                    if (actors.isNotEmpty()) esCast = actors.joinToString(", ")
                }

                val gArr = det.optJSONArray("genres")
                if (gArr != null && gArr.length() > 0) {
                    val names = ArrayList<String>()
                    for (i in 0 until gArr.length()) {
                        val gName = gArr.optJSONObject(i)?.optCleanString("name").orEmpty()
                        if (gName.isNotBlank()) names.add(gName)
                    }
                    esGenres = names.joinToString(" • ")
                }

                if (resolvedImdbId.isBlank()) {
                    val extImdb = det.optCleanString("imdb_id")
                        .ifBlank { det.optJSONObject("external_ids")?.optCleanString("imdb_id").orEmpty() }
                    if (extImdb.startsWith("tt")) {
                        resolvedImdbId = extImdb
                    }
                }

                esYoutubeTrailer = extractTmdbYoutubeId(det.optJSONObject("videos"))
            }

            // Merge initial Cinemeta response or fetch once if IMDb ID was newly discovered from TMDB / Custom Addon
            val cmMetaObj = initialCmMetaObj ?: if (
                resolvedImdbId.startsWith("tt") &&
                (customMetaObj == null || (resolvedMediaType == MediaType.SERIES && episodes.isEmpty()))
            ) {
                val cmTypeStr = stremioTypeString(resolvedMediaType)
                withTimeoutOrNull(ADDON_QUERY_TIMEOUT_MS) {
                    httpGetFastAsync("$CINEMETA_BASE/meta/$cmTypeStr/${encodePathPart(resolvedImdbId)}.json")
                        ?.let { runCatching { JSONObject(it).optJSONObject("meta") }.getOrNull() }
                }
            } else null

            if (cmMetaObj != null) {
                if (addonTitle.isBlank()) addonTitle = cmMetaObj.optCleanString("name")
                if (addonPoster.isBlank()) addonPoster = cmMetaObj.optCleanString("poster")
                if (addonBackdrop.isBlank()) addonBackdrop = cmMetaObj.optCleanString("background")
                if (addonYear.isBlank()) addonYear = extractYearString(cmMetaObj)
                if (addonRating.isBlank()) addonRating = extractRatingString(cmMetaObj)
                if (addonSynopsis.isBlank()) addonSynopsis = cmMetaObj.optCleanString("description")
                if (addonGenres.isBlank()) addonGenres = parseGenresString(cmMetaObj)
                if (addonYoutubeTrailer.isBlank()) addonYoutubeTrailer = extractCinemetaYoutubeId(cmMetaObj)
                if (addonRuntime.isBlank()) addonRuntime = cmMetaObj.optCleanString("runtime")
                if (addonCertification.isBlank()) addonCertification = cmMetaObj.optCleanString("certification")
                if (addonDirector.isBlank()) addonDirector = extractStringOrArrayCsv(cmMetaObj, "director", maxItems = 2)
                if (addonCast.isBlank()) addonCast = extractStringOrArrayCsv(cmMetaObj, "cast", maxItems = 5)
                if (episodes.isEmpty()) {
                    val parsedEps = parseMetaVideos(cmMetaObj, resolvedImdbId, resolvedMediaType)
                    if (parsedEps.isNotEmpty()) {
                        episodes.addAll(parsedEps)
                    }
                }
            }

            val sortedEpisodes = episodes.sortedWith(compareBy<VodEpisodeInfo> { it.season }.thenBy { it.episode })
            val finalUniversalId = when {
                primaryId.isNotBlank() && !primaryId.startsWith("tt") && !primaryId.startsWith("tmdb:") -> primaryId
                resolvedImdbId.isNotBlank() -> resolvedImdbId
                else -> primaryId.ifBlank { card.effectiveId }
            }

            val resultMeta = VodDetailedMeta(
                imdbId = finalUniversalId,
                rawCatalogType = card.rawCatalogType,
                sourceAddonId = card.sourceAddonId,
                mediaType = resolvedMediaType,
                title = esTitle.ifBlank { addonTitle }.ifBlank { card.title },
                posterUrl = esPoster.ifBlank { addonPoster }.ifBlank { card.posterUrl },
                backdropUrl = esBackdrop.ifBlank { addonBackdrop }.ifBlank { card.backdropUrl }.ifBlank { card.posterUrl },
                year = esYear.ifBlank { addonYear }.ifBlank { card.year },
                rating = addonRating.ifBlank { esRating }.ifBlank { card.rating },
                genres = esGenres.ifBlank { addonGenres }.ifBlank { card.genre },
                synopsis = esSynopsis.ifBlank { addonSynopsis }.ifBlank { card.synopsis },
                youtubeTrailerId = esYoutubeTrailer.ifBlank { addonYoutubeTrailer },
                episodes = sortedEpisodes,
                runtime = esRuntime.ifBlank { addonRuntime }.ifBlank { card.runtime },
                ageCertification = addonCertification,
                director = esDirector.ifBlank { addonDirector },
                cast = esCast.ifBlank { addonCast }
            )

            metaLruCache.put(cacheKey, resultMeta)
            if (finalUniversalId.isNotBlank()) {
                val hasTmdb = if (cleanTmdb.isNotBlank()) "1" else "0"
                metaLruCache.put("RESOLVED|${resolvedMediaType.name}|$finalUniversalId|$hasTmdb", resultMeta)
            }
            resultMeta
        }
    }

    // --- 4. Universal Add-on Manifest Validation, Instant Ping & Detailed Diagnostics ---

    suspend fun quickValidateManifestPing(rawManifestUrl: String): AddonQuickPingState = withContext(Dispatchers.IO) {
        val normalizedUrl = normalizeManifestUrl(rawManifestUrl)
        if (normalizedUrl.isBlank()) {
            return@withContext AddonQuickPingState(
                url = rawManifestUrl,
                isChecking = false,
                isReachable = false,
                message = "URL inválida (debe apuntar a .../manifest.json)"
            )
        }
        val t0 = System.nanoTime()
        val fetchRes = httpGetWithStatus(normalizedUrl)
        val elapsedMs = ((System.nanoTime() - t0) / 1_000_000L).coerceAtLeast(1L)
        val body = fetchRes.body
        if (body == null) {
            return@withContext AddonQuickPingState(
                url = normalizedUrl,
                isChecking = false,
                isReachable = false,
                latencyMs = elapsedMs,
                message = "✕ Sin conexión (${fetchRes.errorDetail} · ${elapsedMs} ms)"
            )
        }
        return@withContext runCatching {
            val parsed = parseManifestJsonToEntity(normalizedUrl, body)
            AddonQuickPingState(
                url = normalizedUrl,
                isChecking = false,
                isReachable = true,
                latencyMs = elapsedMs,
                addonName = parsed.name,
                message = "✓ ${parsed.name} conectado (${elapsedMs} ms)"
            )
        }.getOrElse { err ->
            AddonQuickPingState(
                url = normalizedUrl,
                isChecking = false,
                isReachable = false,
                latencyMs = elapsedMs,
                message = "✕ Manifiesto inválido: ${err.message}"
            )
        }
    }

    suspend fun validateAndBuildAddon(rawManifestUrl: String): Result<VodAddonEntity> = withContext(Dispatchers.IO) {
        runCatching {
            val normalizedUrl = normalizeManifestUrl(rawManifestUrl)
            if (normalizedUrl.isBlank()) {
                throw IllegalArgumentException("URL de manifest.json inválida")
            }
            val fetchRes = httpGetWithStatus(normalizedUrl)
            val body = fetchRes.body
                ?: throw IllegalStateException("Error conectando al manifiesto (${fetchRes.errorDetail})")

            parseManifestJsonToEntity(normalizedUrl, body)
        }
    }

    suspend fun testAndReloadAddon(existing: VodAddonEntity): Pair<VodAddonEntity?, AddonDiagnosticResult> =
        withContext(Dispatchers.IO) {
            val startNs = System.nanoTime()
            val manifestFetch = httpGetWithStatus(existing.manifestUrl)
            val pingMs = ((System.nanoTime() - startNs) / 1_000_000L).coerceAtLeast(1L)
            val manifestBody = manifestFetch.body
            if (manifestBody == null) {
                return@withContext null to AddonDiagnosticResult(
                    addonId = existing.id,
                    isOk = false,
                    summary = "✕ Manifiesto inaccesible (${manifestFetch.errorDetail} · ${pingMs} ms)",
                    latencyMs = pingMs,
                    testedUrl = existing.manifestUrl,
                    httpCode = manifestFetch.code,
                    rawError = manifestFetch.errorDetail
                )
            }

            val refreshed = runCatching {
                parseManifestJsonToEntity(existing.manifestUrl, manifestBody).copy(
                    id = existing.id,
                    sortOrder = existing.sortOrder,
                    isEnabled = existing.isEnabled,
                    installedAt = existing.installedAt
                )
            }.getOrElse { err ->
                return@withContext null to AddonDiagnosticResult(
                    addonId = existing.id,
                    isOk = false,
                    summary = "✕ JSON inválido: ${err.message}",
                    latencyMs = pingMs,
                    testedUrl = existing.manifestUrl,
                    httpCode = manifestFetch.code,
                    rawError = err.message ?: "JSON inválido"
                )
            }

            val typesDetected = parseJsonStringList(refreshed.typesJson)
            val idPrefixesDetected = parseJsonStringList(refreshed.idPrefixesJson)
            val allSpecs = parseCatalogSpecs(refreshed.catalogSpecsJson)
            val browseableSpecs = allSpecs.filter { it.isBrowseable }

            if (browseableSpecs.isNotEmpty()) {
                val sampleSpecs = browseableSpecs.take(3)
                var totalTitles = 0
                var lastErr = ""
                var firstTestedUrl = ""
                var lastHttpCode = manifestFetch.code

                for (spec in sampleSpecs) {
                    val defaultExtra = if (spec.defaultExtraKey.isNotBlank() && spec.defaultExtraVal.isNotBlank()) {
                        "${encodePathPart(spec.defaultExtraKey)}=${encodePathPart(spec.defaultExtraVal)}"
                    } else ""
                    val testUrl = buildAddonCatalogUrl(refreshed.baseUrl, spec.rawType, spec.id, defaultExtra)
                    if (firstTestedUrl.isBlank()) firstTestedUrl = testUrl
                    val res = httpGetWithStatus(testUrl)
                    lastHttpCode = res.code
                    if (res.body != null) {
                        val targetType = resolveDefaultMediaTypeForSpec(spec)
                        val parsed = parseStremioMetasJson(
                            raw = res.body,
                            defaultMediaType = targetType,
                            rawCatalogType = spec.rawType,
                            sourceAddonId = refreshed.id,
                            sourceAddonName = refreshed.name
                        )
                        if (parsed.isNotEmpty()) {
                            totalTitles += parsed.size
                        } else {
                            lastErr = "0 títulos en ${spec.name.ifBlank { spec.id }}"
                        }
                    } else {
                        lastErr = "${res.errorDetail} en $testUrl"
                    }
                }

                val totalElapsedMs = ((System.nanoTime() - startNs) / 1_000_000L).coerceAtLeast(1L)
                val summary = if (totalTitles > 0) {
                    "✓ Conectado (${totalElapsedMs} ms) · ${browseableSpecs.size} catálogo(s) · $totalTitles títulos"
                } else {
                    "⚠ Sin títulos (${totalElapsedMs} ms): ${lastErr.ifBlank { "0 elementos devueltos" }}"
                }
                return@withContext refreshed to AddonDiagnosticResult(
                    addonId = existing.id,
                    isOk = totalTitles > 0,
                    summary = summary,
                    latencyMs = totalElapsedMs,
                    typesDetected = typesDetected,
                    idPrefixesDetected = idPrefixesDetected,
                    catalogCount = allSpecs.size,
                    testedUrl = firstTestedUrl,
                    httpCode = lastHttpCode,
                    itemsReturned = totalTitles,
                    rawError = if (totalTitles > 0) "" else lastErr
                )
            }

            if (refreshed.supportsStream) {
                val sampleId = when {
                    idPrefixesDetected.any { it.startsWith("kitsu", true) } -> "kitsu:1:1"
                    else -> "tt0133093"
                }
                val sampleType = typesDetected.firstOrNull()?.ifBlank { "movie" } ?: "movie"
                val streamTestUrl = buildSafeAddonEndpointUrl(
                    refreshed.baseUrl,
                    "stream/${encodePathPart(sampleType)}/${encodePathPart(sampleId)}.json"
                )
                val res = httpGetWithStatus(streamTestUrl)
                val totalElapsedMs = ((System.nanoTime() - startNs) / 1_000_000L).coerceAtLeast(1L)
                if (res.body != null) {
                    val allStreams = parseAddonStreamsResponse(refreshed.name, res.body)
                    val directCount = allStreams.count { !it.isTorrent }
                    val torrentCount = allStreams.count { it.isTorrent }
                    val totalCount = allStreams.size
                    return@withContext refreshed to AddonDiagnosticResult(
                        addonId = existing.id,
                        isOk = true,
                        summary = "✓ Stream híbrido activo (${totalElapsedMs} ms) · $totalCount fuente(s) ($directCount HTTP/Debrid, $torrentCount Torrent ⚡)",
                        latencyMs = totalElapsedMs,
                        typesDetected = typesDetected,
                        idPrefixesDetected = idPrefixesDetected,
                        catalogCount = allSpecs.size,
                        testedUrl = streamTestUrl,
                        httpCode = res.code,
                        itemsReturned = totalCount
                    )
                } else {
                    return@withContext refreshed to AddonDiagnosticResult(
                        addonId = existing.id,
                        isOk = false,
                        summary = "✕ Error en /stream (${totalElapsedMs} ms): ${res.errorDetail}",
                        latencyMs = totalElapsedMs,
                        typesDetected = typesDetected,
                        idPrefixesDetected = idPrefixesDetected,
                        catalogCount = allSpecs.size,
                        testedUrl = streamTestUrl,
                        httpCode = res.code,
                        rawError = res.errorDetail
                    )
                }
            }

            refreshed to AddonDiagnosticResult(
                addonId = existing.id,
                isOk = true,
                summary = "✓ Manifiesto conectado (${pingMs} ms)",
                latencyMs = pingMs,
                typesDetected = typesDetected,
                idPrefixesDetected = idPrefixesDetected,
                catalogCount = allSpecs.size,
                testedUrl = existing.manifestUrl,
                httpCode = manifestFetch.code
            )
        }

    // --- 5. Parallel Hybrid Add-on Stream Flow (Torrents P2P + Direct HTTP + Debrid, 4.5s Strict Cancellable Timeout + 10-Min LRU) ---

    fun observeStreamsForTargetFlow(
        enabledAddons: List<VodAddonEntity>,
        mediaType: MediaType,
        targetId: String,
        rawCatalogType: String = "",
        sourceAddonId: Long = 0L,
        directHttpOnly: Boolean = false,
        forceRefresh: Boolean = false
    ): Flow<List<VodAddonStream>> = channelFlow {
        if (targetId.isBlank()) {
            send(emptyList())
            return@channelFlow
        }
        val streamCacheKey = buildStreamsCacheKey(mediaType, targetId, directHttpOnly, enabledAddons)
        if (!forceRefresh) {
            val cached = streamsLruCache.get(streamCacheKey)
            if (!cached.isNullOrEmpty()) {
                send(cached)
                return@channelFlow
            }
        }

        val stdType = stremioTypeString(mediaType)
        val candidateTypes = listOfNotNull(
            rawCatalogType.trim().takeIf { it.isNotBlank() },
            stdType
        ).distinct()

        val compatibleAddons = buildOrderedCompatibleAddons(
            enabledAddons = enabledAddons,
            resourceName = "stream",
            candidateTypes = candidateTypes,
            targetId = targetId,
            sourceAddonId = sourceAddonId
        )
        if (compatibleAddons.isEmpty()) {
            send(emptyList())
            return@channelFlow
        }

        val encodedTarget = encodePathPart(targetId)
        val mutex = Mutex()
        val accumulated = ArrayList<VodAddonStream>()

        coroutineScope {
            compatibleAddons.forEach { addon ->
                launch {
                    val found = withTimeoutOrNull(ADDON_QUERY_TIMEOUT_MS) {
                        var addonStreams: List<VodAddonStream> = emptyList()
                        for (tStr in candidateTypes) {
                            val url = buildSafeAddonEndpointUrl(
                                addon.baseUrl,
                                "stream/${encodePathPart(tStr)}/$encodedTarget.json"
                            )
                            val raw = httpGetFastAsync(url, timeoutMs = ADDON_QUERY_TIMEOUT_MS) ?: continue
                            val parsed = parseAddonStreamsResponse(addon.name, raw)
                            val filtered = if (directHttpOnly) filterDirectHttpStreams(parsed) else parsed
                            if (filtered.isNotEmpty()) {
                                addonStreams = filtered
                                break
                            }
                        }
                        addonStreams
                    }.orEmpty()

                    if (found.isNotEmpty()) {
                        val snapshot = mutex.withLock {
                            accumulated.addAll(found)
                            smartSortAndTagStreams(accumulated.toList()).also { sorted ->
                                if (sorted.isNotEmpty()) {
                                    streamsLruCache.put(streamCacheKey, sorted)
                                }
                            }
                        }
                        send(snapshot)
                    }
                }
            }
        }

        if (accumulated.isEmpty()) {
            send(emptyList())
        }
    }.flowOn(Dispatchers.IO)

    suspend fun fetchStreamsForTarget(
        enabledAddons: List<VodAddonEntity>,
        mediaType: MediaType,
        targetId: String,
        rawCatalogType: String = "",
        sourceAddonId: Long = 0L,
        directHttpOnly: Boolean = false
    ): List<VodAddonStream> = withContext(Dispatchers.IO) {
        if (targetId.isBlank()) return@withContext emptyList()
        val streamCacheKey = buildStreamsCacheKey(mediaType, targetId, directHttpOnly, enabledAddons)
        streamsLruCache.get(streamCacheKey)?.takeIf { it.isNotEmpty() }?.let { return@withContext it }

        val stdType = stremioTypeString(mediaType)
        val candidateTypes = listOfNotNull(
            rawCatalogType.trim().takeIf { it.isNotBlank() },
            stdType
        ).distinct()

        val compatibleAddons = buildOrderedCompatibleAddons(
            enabledAddons = enabledAddons,
            resourceName = "stream",
            candidateTypes = candidateTypes,
            targetId = targetId,
            sourceAddonId = sourceAddonId
        )
        if (compatibleAddons.isEmpty()) return@withContext emptyList()

        val encodedTarget = encodePathPart(targetId)

        val rawStreams = coroutineScope {
            compatibleAddons.map { addon ->
                async {
                    withTimeoutOrNull(ADDON_QUERY_TIMEOUT_MS) {
                        var found: List<VodAddonStream> = emptyList()
                        for (tStr in candidateTypes) {
                            val url = buildSafeAddonEndpointUrl(
                                addon.baseUrl,
                                "stream/${encodePathPart(tStr)}/$encodedTarget.json"
                            )
                            val raw = httpGetFastAsync(url, timeoutMs = ADDON_QUERY_TIMEOUT_MS) ?: continue
                            val parsed = parseAddonStreamsResponse(addon.name, raw)
                            val filtered = if (directHttpOnly) filterDirectHttpStreams(parsed) else parsed
                            if (filtered.isNotEmpty()) {
                                found = filtered
                                break
                            }
                        }
                        found
                    } ?: emptyList()
                }
            }.awaitAll().flatten()
        }

        val sorted = smartSortAndTagStreams(rawStreams)
        if (sorted.isNotEmpty()) {
            streamsLruCache.put(streamCacheKey, sorted)
        }
        sorted
    }

    suspend fun fetchSubtitlesForTarget(
        enabledAddons: List<VodAddonEntity>,
        mediaType: MediaType,
        targetId: String,
        videoHash: String = "",
        rawCatalogType: String = "",
        sourceAddonId: Long = 0L
    ): List<ExternalSubtitleTrack> = withContext(Dispatchers.IO) {
        if (targetId.isBlank()) return@withContext emptyList()
        val stdType = stremioTypeString(mediaType)
        val candidateTypes = listOfNotNull(
            rawCatalogType.trim().takeIf { it.isNotBlank() },
            stdType
        ).distinct()

        val subAddons = buildOrderedCompatibleAddons(
            enabledAddons = enabledAddons,
            resourceName = "subtitles",
            candidateTypes = candidateTypes,
            targetId = targetId,
            sourceAddonId = sourceAddonId
        )
        if (subAddons.isEmpty()) return@withContext emptyList()

        val extraSuffix = if (videoHash.isNotBlank()) "/videoHash=${encodePathPart(videoHash)}" else ""
        val encodedTarget = encodePathPart(targetId)

        val tracks = coroutineScope {
            subAddons.map { addon ->
                async {
                    withTimeoutOrNull(8_000L) {
                        var out: List<ExternalSubtitleTrack> = emptyList()
                        for (tStr in candidateTypes) {
                            val encType = encodePathPart(tStr)
                            val primaryUrl = buildSafeAddonEndpointUrl(addon.baseUrl, "subtitles/$encType/$encodedTarget$extraSuffix.json")
                            val fallbackUrl = buildSafeAddonEndpointUrl(addon.baseUrl, "subtitles/$encType/$encodedTarget.json")
                            val raw = httpGet(primaryUrl) ?: (if (extraSuffix.isNotBlank()) httpGet(fallbackUrl) else null)
                            if (raw != null) {
                                val parsed = parseAddonSubtitlesResponse(addon.name, raw)
                                if (parsed.isNotEmpty()) {
                                    out = parsed
                                    break
                                }
                            }
                        }
                        out
                    } ?: emptyList()
                }
            }.awaitAll().flatten()
        }

        tracks.distinctBy { it.url }.sortedByDescending {
            val l = it.language.lowercase(Locale.ROOT)
            when {
                l.contains("lat") || l == "es-mx" || l == "es-419" -> 3
                l.startsWith("es") || l.contains("spa") -> 2
                l.startsWith("en") || l.contains("eng") -> 1
                else -> 0
            }
        }
    }

    // --- Internal Parsers & Helpers ---

    private fun fetchStremioMetasList(
        url: String,
        defaultMediaType: MediaType,
        rawCatalogType: String = "",
        sourceAddonId: Long = 0L,
        sourceAddonName: String = ""
    ): List<VodCatalogCardItem> {
        val raw = httpGet(url) ?: return emptyList()
        return parseStremioMetasJson(raw, defaultMediaType, rawCatalogType, sourceAddonId, sourceAddonName)
    }

    private fun fetchTmdbList(url: String, mediaType: MediaType, tmdbKey: String): List<VodCatalogCardItem> {
        val raw = httpGet(url, tmdbKey) ?: return emptyList()
        return runCatching {
            val arr = JSONObject(raw).optJSONArray("results") ?: return emptyList()
            val out = ArrayList<VodCatalogCardItem>(arr.length())
            val kind = if (mediaType == MediaType.MOVIE) "movie" else "tv"
            for (i in 0 until arr.length()) {
                val m = arr.optJSONObject(i) ?: continue
                val tmdbId = m.optInt("id", 0)
                val title = m.optCleanString("title").ifBlank { m.optCleanString("name") }
                val posterPath = m.optCleanString("poster_path")
                if (tmdbId <= 0 || title.isBlank() || !posterPath.startsWith("/")) continue
                val backdropPath = m.optCleanString("backdrop_path")
                val rel = m.optCleanString("release_date").ifBlank { m.optCleanString("first_air_date") }
                val vote = m.optDouble("vote_average", 0.0)
                out.add(
                    VodCatalogCardItem(
                        id = "tmdb:$kind:$tmdbId",
                        imdbId = "",
                        rawCatalogType = stremioTypeString(mediaType),
                        mediaType = mediaType,
                        title = title,
                        posterUrl = "$TMDB_IMG_W500$posterPath",
                        backdropUrl = if (backdropPath.startsWith("/")) "$TMDB_IMG_W780$backdropPath" else "",
                        year = if (rel.length >= 4) rel.take(4) else "",
                        rating = if (vote > 0.1) String.format(Locale.US, "%.1f", vote) else "",
                        genre = "",
                        synopsis = m.optCleanString("overview")
                    )
                )
            }
            out
        }.getOrDefault(emptyList())
    }

    private fun parseAddonSubtitlesResponse(addonName: String, rawJson: String): List<ExternalSubtitleTrack> {
        return runCatching {
            val arr = JSONObject(rawJson).optJSONArray("subtitles") ?: return emptyList()
            val out = ArrayList<ExternalSubtitleTrack>(arr.length())
            for (i in 0 until arr.length()) {
                val sub = arr.optJSONObject(i) ?: continue
                val url = sub.optCleanString("url")
                if (!url.startsWith("http://", ignoreCase = true) && !url.startsWith("https://", ignoreCase = true)) {
                    continue
                }
                val langRaw = sub.optCleanString("lang").ifBlank { "und" }
                val langReadable = formatLanguageLabel(langRaw)
                val id = sub.optCleanString("id").ifBlank { "${addonName}_$i" }
                out.add(
                    ExternalSubtitleTrack(
                        id = id,
                        url = url,
                        language = langRaw,
                        label = "$langReadable ($addonName)"
                    )
                )
            }
            out
        }.getOrDefault(emptyList())
    }

    private data class HttpFetchStatus(
        val code: Int,
        val body: String?,
        val errorDetail: String
    )

    private fun httpGet(url: String, tmdbKeyOrToken: String = ""): String? =
        httpGetWithStatus(url, tmdbKeyOrToken).body

    private fun httpGetWithStatus(url: String, tmdbKeyOrToken: String = ""): HttpFetchStatus {
        return try {
            val safeUrl = sanitizeHttpUrl(
                if (tmdbKeyOrToken.isNotBlank() && !tmdbKeyOrToken.startsWith("eyJ")) {
                    val sep = if (url.contains('?')) "&" else "?"
                    "${url}${sep}api_key=${encodePathPart(tmdbKeyOrToken)}"
                } else {
                    url
                }
            )

            val builder = Request.Builder()
                .url(safeUrl)
                .header("User-Agent", "ZuekoTV/1.0.6")
                .header("Accept", "application/json")

            if (tmdbKeyOrToken.startsWith("eyJ")) {
                builder.header("Authorization", "Bearer $tmdbKeyOrToken")
            }

            client.newCall(builder.build()).execute().use { resp ->
                if (!resp.isSuccessful) {
                    HttpFetchStatus(resp.code, null, "HTTP ${resp.code}")
                } else {
                    val text = resp.body?.string()
                    if (text.isNullOrBlank()) {
                        HttpFetchStatus(resp.code, null, "Respuesta vacía")
                    } else {
                        HttpFetchStatus(resp.code, text, "")
                    }
                }
            }
        } catch (e: Exception) {
            HttpFetchStatus(-1, null, e.javaClass.simpleName + ": " + (e.message ?: "error de red"))
        }
    }

    /**
     * Cancellable async HTTP GET that cancels the underlying OkHttp socket immediately when the
     * coroutine hits [timeoutMs] (default 4_500ms), ensuring slow or dead addons never stall VOD open.
     */
    private suspend fun httpGetFastAsync(
        url: String,
        tmdbKeyOrToken: String = "",
        timeoutMs: Long = ADDON_QUERY_TIMEOUT_MS
    ): String? = withTimeoutOrNull(timeoutMs) {
        try {
            val safeUrl = sanitizeHttpUrl(
                if (tmdbKeyOrToken.isNotBlank() && !tmdbKeyOrToken.startsWith("eyJ")) {
                    val sep = if (url.contains('?')) "&" else "?"
                    "${url}${sep}api_key=${encodePathPart(tmdbKeyOrToken)}"
                } else {
                    url
                }
            )
            val builder = Request.Builder()
                .url(safeUrl)
                .header("User-Agent", "ZuekoTV/1.4.3")
                .header("Accept", "application/json")

            if (tmdbKeyOrToken.startsWith("eyJ")) {
                builder.header("Authorization", "Bearer $tmdbKeyOrToken")
            }

            val call = fastAddonHttpClient.newCall(builder.build())
            suspendCancellableCoroutine<String?> { cont ->
                cont.invokeOnCancellation {
                    runCatching { call.cancel() }
                }
                call.enqueue(object : Callback {
                    override fun onFailure(call: Call, e: IOException) {
                        if (cont.isActive) cont.resume(null)
                    }

                    override fun onResponse(call: Call, response: Response) {
                        val bodyText = runCatching {
                            response.use { resp ->
                                if (!resp.isSuccessful) null
                                else resp.body?.string()?.takeIf { it.isNotBlank() }
                            }
                        }.getOrNull()
                        if (cont.isActive) cont.resume(bodyText)
                    }
                })
            }
        } catch (_: Exception) {
            null
        }
    }

    private fun buildHomeAddonsCacheSignature(catalogAddons: List<VodAddonEntity>): String {
        val raw = buildString {
            catalogAddons.forEach {
                append(it.id).append(':')
                    .append(it.sortOrder).append(':')
                    .append(it.manifestUrl).append(':')
                    .append(it.catalogSpecsJson.hashCode()).append(',')
            }
        }
        val bytes = MessageDigest.getInstance("SHA-256").digest(raw.toByteArray(Charsets.UTF_8))
        return bytes.take(8).joinToString("") { "%02x".format(it) }
    }

    private fun buildCacheSignature(
        mediaType: MediaType,
        year: Int,
        tmdbKey: String,
        catalogAddons: List<VodAddonEntity>,
        hideBaseCatalog: Boolean
    ): String {
        val raw = buildString {
            append(mediaType.name).append('|').append(year).append('|').append(hideBaseCatalog).append('|')
            append(if (tmdbKey.isNotBlank()) tmdbKey.trim().take(8) else "cinemeta").append('|')
            catalogAddons.forEach {
                append(it.id).append(':').append(it.sortOrder).append(':').append(it.manifestUrl)
                    .append(':').append(it.catalogSpecsJson.hashCode()).append(',')
            }
        }
        val bytes = MessageDigest.getInstance("SHA-256").digest(raw.toByteArray(Charsets.UTF_8))
        return bytes.take(8).joinToString("") { "%02x".format(it) }
    }

    private fun writeCachedRows(file: File, rows: List<VodCatalogRow>, nowMs: Long) {
        val root = JSONObject()
        root.put("savedAtMs", nowMs)
        val rowsArr = JSONArray()
        for (r in rows) {
            val itemsArr = JSONArray()
            for (item in r.items) {
                itemsArr.put(
                    JSONObject()
                        .put("id", item.id)
                        .put("imdbId", item.imdbId)
                        .put("rawCatalogType", item.rawCatalogType)
                        .put("mediaType", item.mediaType.name)
                        .put("title", item.title)
                        .put("posterUrl", item.posterUrl)
                        .put("backdropUrl", item.backdropUrl)
                        .put("year", item.year)
                        .put("rating", item.rating)
                        .put("genre", item.genre)
                        .put("synopsis", item.synopsis)
                        .put("runtime", item.runtime)
                        .put("sourceAddonId", item.sourceAddonId)
                        .put("sourceAddonName", item.sourceAddonName)
                )
            }
            rowsArr.put(
                JSONObject()
                    .put("rowId", r.rowId)
                    .put("title", r.title)
                    .put("isAddonRow", r.isAddonRow)
                    .put("addonId", r.addonId)
                    .put("addonName", r.addonName)
                    .put("items", itemsArr)
            )
        }
        root.put("rows", rowsArr)
        file.writeText(root.toString(), Charsets.UTF_8)
    }

    private fun readCachedRows(file: File, nowMs: Long, ignoreExpiry: Boolean = false): List<VodCatalogRow>? =
        runCatching {
            val root = JSONObject(file.readText(Charsets.UTF_8))
            val savedAt = root.optLong("savedAtMs", 0L)
            if (!ignoreExpiry && (nowMs - savedAt !in 0L..CATALOG_CACHE_TTL_MS)) {
                return null
            }
            val rowsArr = root.optJSONArray("rows") ?: return null
            val out = ArrayList<VodCatalogRow>(rowsArr.length())
            for (i in 0 until rowsArr.length()) {
                val rObj = rowsArr.optJSONObject(i) ?: continue
                val iArr = rObj.optJSONArray("items") ?: continue
                val items = ArrayList<VodCatalogCardItem>(iArr.length())
                for (j in 0 until iArr.length()) {
                    val m = iArr.optJSONObject(j) ?: continue
                    items.add(
                        VodCatalogCardItem(
                            id = m.optCleanString("id"),
                            imdbId = m.optCleanString("imdbId"),
                            rawCatalogType = m.optCleanString("rawCatalogType"),
                            mediaType = runCatching { MediaType.valueOf(m.optCleanString("mediaType")) }
                                .getOrDefault(MediaType.MOVIE),
                            title = m.optCleanString("title"),
                            posterUrl = m.optCleanString("posterUrl"),
                            backdropUrl = m.optCleanString("backdropUrl"),
                            year = m.optCleanString("year"),
                            rating = m.optCleanString("rating"),
                            genre = m.optCleanString("genre"),
                            synopsis = m.optCleanString("synopsis"),
                            runtime = m.optCleanString("runtime"),
                            sourceAddonId = m.optLong("sourceAddonId", 0L),
                            sourceAddonName = m.optCleanString("sourceAddonName")
                        )
                    )
                }
                if (items.isNotEmpty()) {
                    out.add(
                        VodCatalogRow(
                            rowId = rObj.optCleanString("rowId"),
                            title = rObj.optCleanString("title"),
                            items = items,
                            isAddonRow = rObj.optBoolean("isAddonRow", false),
                            addonId = rObj.optLong("addonId", 0L),
                            addonName = rObj.optCleanString("addonName")
                        )
                    )
                }
            }
            out
        }.getOrNull()

    private fun readCachedRowsWithTimestamp(file: File): Pair<Long, List<VodCatalogRow>>? = runCatching {
        val savedAt = JSONObject(file.readText(Charsets.UTF_8)).optLong("savedAtMs", 0L)
        val rows = readCachedRows(file, System.currentTimeMillis(), ignoreExpiry = true) ?: return null
        if (rows.isEmpty()) null else savedAt to rows
    }.getOrNull()

    companion object {
        const val CINEMETA_BASE = "https://v3-cinemeta.strem.io"
        const val TMDB_BASE = "https://api.themoviedb.org/3"
        const val TMDB_IMG_W500 = "https://image.tmdb.org/t/p/w500"
        const val TMDB_IMG_W780 = "https://image.tmdb.org/t/p/w780"
        const val CATALOG_CACHE_TTL_MS: Long = 6L * 3600_000L // 6 hours

        // v1.4.3 Fast VOD Open: 4_500ms strict timeout per addon + 10-minute in-memory LRU cache
        const val ADDON_QUERY_TIMEOUT_MS: Long = 4_500L
        const val VOD_MEMORY_LRU_TTL_MS: Long = 10L * 60_000L // 10 minutes
        const val VOD_MEMORY_LRU_MAX_ENTRIES: Int = 96

        // v1.2.4 Lazy Inicio rows: max 3 simultaneous add-on requests, 4s per request, 20-min memory/disk cache
        const val HOME_ROW_MAX_CONCURRENCY = 3
        const val HOME_ROW_TIMEOUT_MS: Long = 4_000L
        const val HOME_ROW_CACHE_TTL_MS: Long = 20L * 60_000L
        const val HOME_ROW_MEM_CACHE_MAX_ENTRIES = 48
        const val HOME_ROW_PREFETCH_AHEAD = 1
        const val HOME_ROW_FAILED_RETRY_MS: Long = 60_000L

        /**
         * Builds a complete [VodDetailedMeta] in 0 ms directly from the already-cached catalog card
         * so clicking a movie or series opens the detail screen immediately without waiting on network calls.
         */
        fun buildInstantSeedMetaFromCard(card: VodCatalogCardItem): VodDetailedMeta {
            val seedUniversalId = card.imdbId.takeIf { it.startsWith("tt") }
                ?: card.primaryMetaId.ifBlank { card.effectiveId }
            return VodDetailedMeta(
                imdbId = seedUniversalId,
                rawCatalogType = card.rawCatalogType,
                sourceAddonId = card.sourceAddonId,
                mediaType = card.mediaType,
                title = card.title,
                posterUrl = card.posterUrl,
                backdropUrl = card.backdropUrl.ifBlank { card.posterUrl },
                year = card.year,
                rating = card.rating,
                genres = card.genre,
                synopsis = card.synopsis,
                runtime = card.runtime
            )
        }

        private fun JSONObject.optCleanString(key: String): String {
            if (isNull(key)) return ""
            return optString(key, "").trim().takeUnless { it.equals("null", ignoreCase = true) }.orEmpty()
        }

        fun currentDeviceYear(): Int = Calendar.getInstance().get(Calendar.YEAR)

        fun stremioTypeString(mediaType: MediaType): String =
            if (mediaType == MediaType.SERIES) "series" else "movie"

        fun normalizeManifestUrl(raw: String): String {
            var u = raw.trim()
            if (u.isBlank()) return ""
            if (u.startsWith("stremio://", ignoreCase = true)) {
                val hostRest = u.substring("stremio://".length)
                val isLocal = hostRest.startsWith("127.") ||
                    hostRest.startsWith("localhost", ignoreCase = true) ||
                    hostRest.startsWith("192.168.") ||
                    hostRest.startsWith("10.")
                u = (if (isLocal) "http://" else "https://") + hostRest
            } else if (!u.startsWith("http://", ignoreCase = true) && !u.startsWith("https://", ignoreCase = true)) {
                u = "https://$u"
            }
            val cleanPath = u.substringBefore("?").trimEnd('/')
            val querySuffix = if (u.contains('?')) "?" + u.substringAfter('?') else ""
            val full = if (cleanPath.endsWith("/manifest.json", ignoreCase = true)) {
                val prefix = cleanPath.substring(0, cleanPath.length - "/manifest.json".length).trimEnd('/')
                "$prefix/manifest.json$querySuffix"
            } else {
                "$cleanPath/manifest.json$querySuffix"
            }
            return sanitizeHttpUrl(full)
        }

        /**
         * Strips ONLY `/manifest.json` from the end while preserving 100% of prior configuration segments.
         */
        fun extractAddonBaseUrl(normalizedManifestUrl: String): String {
            val withoutQuery = normalizedManifestUrl.substringBefore("?").trimEnd('/')
            return if (withoutQuery.endsWith("/manifest.json", ignoreCase = true)) {
                withoutQuery.substring(0, withoutQuery.length - "/manifest.json".length).trimEnd('/')
            } else {
                withoutQuery
            }
        }

        fun buildConfigureUrl(baseUrlOrManifestUrl: String): String {
            val base = extractAddonBaseUrl(baseUrlOrManifestUrl)
            return if (base.isBlank()) "" else sanitizeHttpUrl("$base/configure")
        }

        fun buildSafeAddonEndpointUrl(baseUrl: String, relativeEndpoint: String): String {
            val cleanBase = extractAddonBaseUrl(baseUrl)
            val cleanRel = relativeEndpoint.trimStart('/')
            return sanitizeHttpUrl("$cleanBase/$cleanRel")
        }

        fun buildAddonCatalogUrl(
            baseUrl: String,
            rawCatalogType: String,
            catalogId: String,
            extraSegment: String = ""
        ): String {
            val encodedType = encodePathPart(rawCatalogType)
            val encodedId = encodePathPart(catalogId)
            val rel = if (extraSegment.isNotBlank()) {
                "catalog/$encodedType/$encodedId/$extraSegment.json"
            } else {
                "catalog/$encodedType/$encodedId.json"
            }
            return buildSafeAddonEndpointUrl(baseUrl, rel)
        }

        /**
         * Builds the Stremio `extra` path segment for a catalog page:
         * `genre=Acción&skip=40` (selected filter or required default first, then the standard `skip`).
         */
        fun buildPagedCatalogExtraSegment(
            spec: AddonCatalogSpec,
            selectedOption: String = "",
            skip: Int = 0
        ): String {
            val extraParts = ArrayList<String>(2)
            val cleanSelected = selectedOption.trim()
            if (cleanSelected.isNotBlank() && spec.filterExtraKey.isNotBlank()) {
                extraParts.add("${encodePathPart(spec.filterExtraKey)}=${encodePathPart(cleanSelected)}")
            } else if (spec.defaultExtraKey.isNotBlank() && spec.defaultExtraVal.isNotBlank()) {
                extraParts.add("${encodePathPart(spec.defaultExtraKey)}=${encodePathPart(spec.defaultExtraVal)}")
            }
            if (skip > 0) {
                extraParts.add("skip=$skip")
            }
            return extraParts.joinToString("&")
        }

        /** Standard Stremio paginator: `/catalog/{type}/{id}/skip={N}.json` (or `/catalog/{type}/{id}.json` for page 0). */
        fun buildAddonCatalogPageUrl(
            baseUrl: String,
            spec: AddonCatalogSpec,
            selectedOption: String = "",
            skip: Int = 0
        ): String = buildAddonCatalogUrl(
            baseUrl = baseUrl,
            rawCatalogType = spec.rawType,
            catalogId = spec.id,
            extraSegment = buildPagedCatalogExtraSegment(spec, selectedOption, skip)
        )

        /**
         * Keep requesting `skip` pages while the add-on keeps returning NEW items. Manifests that do not declare
         * `skip` are still probed (many community add-ons paginate without declaring it) and stop on the first
         * empty / fully-duplicated page.
         */
        fun shouldContinueStremioPaging(rawPageSize: Int, newUniqueItems: Int): Boolean =
            rawPageSize > 0 && newUniqueItems > 0

        fun buildHomeCatalogSlotKey(addonRowId: Long, spec: AddonCatalogSpec): String =
            "addon_${addonRowId}_${spec.rawType}_${spec.id}"

        private fun humanCatalogTypeLabel(rawType: String): String = when (rawType.lowercase(Locale.ROOT)) {
            "movie" -> "Películas"
            "series", "tv" -> "Series"
            "anime" -> "Anime"
            "channel" -> "Canales"
            else -> rawType.replaceFirstChar { if (it.isLowerCase()) it.titlecase(Locale.ROOT) else it.toString() }
        }

        /**
         * v1.2.4 Inicio mapper: one slot for EVERY catalog declared in the manifest of EVERY active add-on
         * (ordered by the user's add-on order), with NO artificial cap. Only catalogs that require a mandatory
         * `search` (or an unresolvable required extra) are skipped. Header = `[Add-on] · [Catálogo]`.
         */
        fun buildHomeCatalogSlots(enabledAddons: List<VodAddonEntity>): List<HomeCatalogSlot> {
            val activeAddons = enabledAddons
                .filter { it.isEnabled && it.supportsCatalog }
                .sortedWith(compareBy<VodAddonEntity> { it.sortOrder }.thenBy { it.installedAt })
            val out = ArrayList<HomeCatalogSlot>()
            val seenKeys = HashSet<String>()
            for (addon in activeAddons) {
                val specs = parseCatalogSpecs(addon.catalogSpecsJson).filter { it.isBrowseable }
                if (specs.isEmpty()) continue
                val labelCounts = specs.groupingBy { it.name.trim().ifBlank { it.id }.lowercase(Locale.ROOT) }.eachCount()
                for (spec in specs) {
                    val key = buildHomeCatalogSlotKey(addon.id, spec)
                    if (!seenKeys.add(key)) continue // LazyColumn keys must be unique
                    val specLabel = spec.name.trim().ifBlank { spec.id }
                    val disambiguated = if ((labelCounts[specLabel.lowercase(Locale.ROOT)] ?: 0) > 1) {
                        "$specLabel (${humanCatalogTypeLabel(spec.rawType)})"
                    } else {
                        specLabel
                    }
                    val title = if (disambiguated.equals(addon.name, ignoreCase = true)) {
                        addon.name
                    } else {
                        "${addon.name} · $disambiguated"
                    }
                    out.add(
                        HomeCatalogSlot(
                            key = key,
                            addonId = addon.id,
                            addonName = addon.name,
                            title = title,
                            spec = spec
                        )
                    )
                }
            }
            return out
        }

        /**
         * Encodes path segments with `%20` for spaces (never `+`), preserving colons and `&`/`=` when needed.
         */
        fun encodePathPart(raw: String): String {
            return runCatching {
                URLEncoder.encode(raw, "UTF-8")
                    .replace("+", "%20")
                    .replace("%3A", ":")
            }.getOrElse { raw.replace(" ", "%20") }
        }

        fun sanitizeHttpUrl(url: String): String {
            val trimmed = url.trim()
            val schemeSep = trimmed.indexOf("://")
            val normalizedSlashes = if (schemeSep > 0) {
                val scheme = trimmed.substring(0, schemeSep + 3)
                val rest = trimmed.substring(schemeSep + 3)
                val pathPart = rest.substringBefore('?').replace(Regex("/{2,}"), "/")
                val queryPart = if (rest.contains('?')) "?" + rest.substringAfter('?') else ""
                scheme + pathPart + queryPart
            } else {
                trimmed
            }
            return normalizedSlashes
                .replace(" ", "%20")
                .replace("|", "%7C")
                .replace("\"", "%22")
        }

        // --- Universal Manifest & Catalog Parser ---

        fun parseManifestJsonToEntity(normalizedManifestUrl: String, rawManifestBody: String): VodAddonEntity {
            val json = JSONObject(rawManifestBody)
            val addonId = json.optCleanString("id")
            val name = json.optCleanString("name")
            if (addonId.isBlank() || name.isBlank()) {
                throw IllegalArgumentException("El archivo manifest.json no contiene 'id' o 'name' válidos")
            }

            val description = json.optCleanString("description")
            val logo = json.optCleanString("logo").ifBlank { json.optCleanString("icon") }

            val hints = json.optJSONObject("behaviorHints")
            val configurable = hints?.optBoolean("configurable", false) == true
            val configRequired = hints?.optBoolean("configurationRequired", false) == true

            val discoveredTypes = LinkedHashSet<String>()
            val discoveredPrefixes = LinkedHashSet<String>()

            json.optJSONArray("types")?.let { arr ->
                for (i in 0 until arr.length()) {
                    val t = arr.optString(i).trim()
                    if (t.isNotBlank()) discoveredTypes.add(t)
                }
            }
            json.optJSONArray("idPrefixes")?.let { arr ->
                for (i in 0 until arr.length()) {
                    val p = arr.optString(i).trim()
                    if (p.isNotBlank()) discoveredPrefixes.add(p)
                }
            }
            json.optCleanString("idPrefix").takeIf { it.isNotBlank() }?.let { discoveredPrefixes.add(it) }

            var hasStream = false
            var hasSubtitles = false
            var hasCatalog = false
            var hasMeta = false
            val resourcesDetailsArr = JSONArray()

            val resArr = json.optJSONArray("resources")
            if (resArr != null) {
                for (i in 0 until resArr.length()) {
                    val elem = resArr.opt(i)
                    when (elem) {
                        is String -> {
                            val rName = elem.trim().lowercase(Locale.ROOT)
                            when (rName) {
                                "stream" -> hasStream = true
                                "subtitles" -> hasSubtitles = true
                                "catalog" -> hasCatalog = true
                                "meta" -> hasMeta = true
                            }
                            if (rName.isNotBlank()) {
                                resourcesDetailsArr.put(JSONObject().put("name", rName))
                            }
                        }

                        is JSONObject -> {
                            val rName = elem.optCleanString("name").lowercase(Locale.ROOT)
                            when (rName) {
                                "stream" -> hasStream = true
                                "subtitles" -> hasSubtitles = true
                                "catalog" -> hasCatalog = true
                                "meta" -> hasMeta = true
                            }
                            val rTypes = JSONArray()
                            elem.optJSONArray("types")?.let { tArr ->
                                for (k in 0 until tArr.length()) {
                                    val t = tArr.optString(k).trim()
                                    if (t.isNotBlank()) {
                                        discoveredTypes.add(t)
                                        rTypes.put(t)
                                    }
                                }
                            }
                            elem.optCleanString("type").takeIf { it.isNotBlank() }?.let {
                                discoveredTypes.add(it)
                                rTypes.put(it)
                            }
                            val rPrefixes = JSONArray()
                            elem.optJSONArray("idPrefixes")?.let { pArr ->
                                for (k in 0 until pArr.length()) {
                                    val p = pArr.optString(k).trim()
                                    if (p.isNotBlank()) {
                                        discoveredPrefixes.add(p)
                                        rPrefixes.put(p)
                                    }
                                }
                            }
                            elem.optCleanString("idPrefix").takeIf { it.isNotBlank() }?.let {
                                discoveredPrefixes.add(it)
                                rPrefixes.put(it)
                            }
                            if (rName.isNotBlank()) {
                                resourcesDetailsArr.put(
                                    JSONObject()
                                        .put("name", rName)
                                        .put("types", rTypes)
                                        .put("idPrefixes", rPrefixes)
                                )
                            }
                        }
                    }
                }
            }

            val catalogSpecs = JSONArray()
            val catArr = json.optJSONArray("catalogs")
            if (catArr != null && catArr.length() > 0) {
                for (i in 0 until catArr.length()) {
                    val c = catArr.optJSONObject(i) ?: continue
                    val rawType = c.optCleanString("type")
                    val cId = c.optCleanString("id")
                    val cName = c.optCleanString("name").ifBlank { cId }
                    if (rawType.isBlank() || cId.isBlank()) continue
                    discoveredTypes.add(rawType)

                    val specInfo = inspectUniversalCatalogExtras(c)
                    if (specInfo.isBrowseable || specInfo.supportsSearch) {
                        val optsJson = JSONArray()
                        specInfo.filterOptions.forEach { optsJson.put(it) }
                        catalogSpecs.put(
                            JSONObject()
                                .put("type", rawType)
                                .put("id", cId)
                                .put("name", cName)
                                .put("browseable", specInfo.isBrowseable)
                                .put("defaultExtraKey", specInfo.defaultExtraKey)
                                .put("defaultExtraVal", specInfo.defaultExtraVal)
                                .put("search", specInfo.supportsSearch)
                                .put("skip", specInfo.supportsSkip)
                                .put("filterExtraKey", specInfo.filterExtraKey)
                                .put("filterOptions", optsJson)
                        )
                    }
                }
                if (catalogSpecs.length() > 0) {
                    hasCatalog = true
                }
            }

            val typesJsonArr = JSONArray().apply { discoveredTypes.forEach { put(it) } }
            val prefixesJsonArr = JSONArray().apply { discoveredPrefixes.forEach { put(it) } }
            val baseUrl = extractAddonBaseUrl(normalizedManifestUrl)

            return VodAddonEntity(
                addonId = addonId,
                name = name,
                description = description,
                logoUrl = logo,
                manifestUrl = normalizedManifestUrl,
                baseUrl = baseUrl,
                supportsStream = hasStream,
                supportsSubtitles = hasSubtitles,
                supportsCatalog = hasCatalog,
                supportsMeta = hasMeta,
                supportsConfigure = configurable || configRequired,
                configurationRequired = configRequired,
                typesJson = typesJsonArr.toString(),
                idPrefixesJson = prefixesJsonArr.toString(),
                resourcesDetailJson = resourcesDetailsArr.toString(),
                catalogSpecsJson = catalogSpecs.toString(),
                isEnabled = true
            )
        }

        private data class ParsedCatalogExtraInfo(
            val isBrowseable: Boolean,
            val defaultExtraKey: String,
            val defaultExtraVal: String,
            val supportsSearch: Boolean,
            val supportsSkip: Boolean,
            val filterExtraKey: String,
            val filterOptions: List<String>
        )

        private data class RawExtraDef(
            val name: String,
            val isRequired: Boolean,
            val options: List<String>
        )

        private fun inspectUniversalCatalogExtras(catObj: JSONObject): ParsedCatalogExtraInfo {
            val topLevelGenres = ArrayList<String>()
            catObj.optJSONArray("genres")?.let { gArr ->
                for (i in 0 until gArr.length()) {
                    val g = gArr.optString(i).trim()
                    if (g.isNotBlank()) topLevelGenres.add(g)
                }
            }

            val legacyRequiredSet = HashSet<String>()
            catObj.optJSONArray("extraRequired")?.let { rArr ->
                for (i in 0 until rArr.length()) {
                    val r = rArr.optString(i).trim().lowercase(Locale.ROOT)
                    if (r.isNotBlank()) legacyRequiredSet.add(r)
                }
            }

            val extraMap = LinkedHashMap<String, RawExtraDef>()

            catObj.optJSONArray("extra")?.let { extraArr ->
                for (i in 0 until extraArr.length()) {
                    when (val item = extraArr.opt(i)) {
                        is JSONObject -> {
                            val rawName = item.optCleanString("name")
                            if (rawName.isBlank()) continue
                            val keyLower = rawName.lowercase(Locale.ROOT)
                            val req = item.optBoolean("isRequired", false) || legacyRequiredSet.contains(keyLower)
                            val opts = ArrayList<String>()
                            item.optJSONArray("options")?.let { oArr ->
                                for (k in 0 until oArr.length()) {
                                    val optStr = oArr.optString(k).trim()
                                    if (optStr.isNotBlank() && !optStr.equals("null", true)) {
                                        opts.add(optStr)
                                    }
                                }
                            }
                            if (opts.isEmpty() && keyLower == "genre" && topLevelGenres.isNotEmpty()) {
                                opts.addAll(topLevelGenres)
                            }
                            extraMap[keyLower] = RawExtraDef(rawName, req, opts)
                        }

                        is String -> {
                            val rawName = item.trim()
                            if (rawName.isNotBlank()) {
                                val keyLower = rawName.lowercase(Locale.ROOT)
                                val opts = if (keyLower == "genre") topLevelGenres else emptyList()
                                extraMap[keyLower] = RawExtraDef(rawName, legacyRequiredSet.contains(keyLower), opts)
                            }
                        }
                    }
                }
            }

            catObj.optJSONArray("extraSupported")?.let { supArr ->
                for (i in 0 until supArr.length()) {
                    val rawName = supArr.optString(i).trim()
                    if (rawName.isBlank()) continue
                    val keyLower = rawName.lowercase(Locale.ROOT)
                    if (!extraMap.containsKey(keyLower)) {
                        val opts = if (keyLower == "genre") topLevelGenres else emptyList()
                        extraMap[keyLower] = RawExtraDef(rawName, legacyRequiredSet.contains(keyLower), opts)
                    }
                }
            }

            for (reqLower in legacyRequiredSet) {
                if (!extraMap.containsKey(reqLower)) {
                    val opts = if (reqLower == "genre") topLevelGenres else emptyList()
                    extraMap[reqLower] = RawExtraDef(reqLower, true, opts)
                }
            }

            if (!extraMap.containsKey("genre") && topLevelGenres.isNotEmpty()) {
                extraMap["genre"] = RawExtraDef("genre", false, topLevelGenres)
            }

            val supportsSearch = extraMap.containsKey("search")
            val supportsSkip = !extraMap.containsKey("skip") || extraMap["skip"] != null

            val requiredExtras = extraMap.values.filter { it.isRequired }
            val searchIsRequired = requiredExtras.any { it.name.equals("search", ignoreCase = true) }
            val unresolvableRequired = requiredExtras.any {
                !it.name.equals("search", ignoreCase = true) && it.options.isEmpty()
            }

            val isBrowseable = !searchIsRequired && !unresolvableRequired
            val firstRequiredWithOptions = requiredExtras.firstOrNull {
                !it.name.equals("search", ignoreCase = true) && it.options.isNotEmpty()
            }

            val filterCandidate = firstRequiredWithOptions ?: extraMap.values.firstOrNull {
                !it.name.equals("search", ignoreCase = true) &&
                    !it.name.equals("skip", ignoreCase = true) &&
                    it.options.isNotEmpty()
            }

            return ParsedCatalogExtraInfo(
                isBrowseable = isBrowseable,
                defaultExtraKey = firstRequiredWithOptions?.name.orEmpty(),
                defaultExtraVal = firstRequiredWithOptions?.options?.firstOrNull().orEmpty(),
                supportsSearch = supportsSearch,
                supportsSkip = supportsSkip,
                filterExtraKey = filterCandidate?.name.orEmpty(),
                filterOptions = filterCandidate?.options ?: emptyList()
            )
        }

        fun parseCatalogSpecs(rawJson: String): List<AddonCatalogSpec> = runCatching {
            val arr = JSONArray(rawJson)
            val list = ArrayList<AddonCatalogSpec>(arr.length())
            for (i in 0 until arr.length()) {
                val o = arr.optJSONObject(i) ?: continue
                val t = o.optCleanString("type")
                val id = o.optCleanString("id")
                if (t.isBlank() || id.isBlank()) continue
                val opts = ArrayList<String>()
                o.optJSONArray("filterOptions")?.let { oArr ->
                    for (k in 0 until oArr.length()) {
                        val s = oArr.optString(k).trim()
                        if (s.isNotBlank()) opts.add(s)
                    }
                }
                list.add(
                    AddonCatalogSpec(
                        rawType = t,
                        id = id,
                        name = o.optCleanString("name").ifBlank { id },
                        isBrowseable = o.optBoolean("browseable", true),
                        defaultExtraKey = o.optCleanString("defaultExtraKey"),
                        defaultExtraVal = o.optCleanString("defaultExtraVal"),
                        supportsSearch = o.optBoolean("search", false),
                        supportsSkip = o.optBoolean("skip", true),
                        filterExtraKey = o.optCleanString("filterExtraKey"),
                        filterOptions = opts
                    )
                )
            }
            list
        }.getOrDefault(emptyList())

        fun parseJsonStringList(rawJson: String): List<String> = runCatching {
            val arr = JSONArray(rawJson)
            val out = ArrayList<String>(arr.length())
            for (i in 0 until arr.length()) {
                val v = arr.optString(i).trim()
                if (v.isNotBlank()) out.add(v)
            }
            out
        }.getOrDefault(emptyList())

        fun countBrowseableCatalogs(addon: VodAddonEntity): Int {
            return parseCatalogSpecs(addon.catalogSpecsJson).count { it.isBrowseable }
        }

        fun resolveDefaultMediaTypeForSpec(spec: AddonCatalogSpec): MediaType {
            val t = spec.rawType.lowercase(Locale.ROOT)
            val hint = "${spec.id} ${spec.name}".lowercase(Locale.ROOT)
            return when (t) {
                "series", "tv" -> MediaType.SERIES
                "anime" -> {
                    val looksMovie = hint.contains("movie") || hint.contains("pelicula") ||
                        hint.contains("película") || hint.contains("film")
                    if (looksMovie) MediaType.MOVIE else MediaType.SERIES
                }
                else -> {
                    val looksSeries = hint.contains("series") || hint.contains("season") || hint.contains("temporada")
                    if (looksSeries) MediaType.SERIES else MediaType.MOVIE
                }
            }
        }

        /**
         * Universal routing:
         * - `series` / `tv` -> SERIES
         * - `anime` -> Movies if film-hinted, Series if series-hinted, or BOTH if generic anime
         * - `movie` and all custom types (`Marvel`, `classic`, `channel`, `other`, etc.) -> MOVIE (or SERIES if series-hinted)
         */
        fun specMatchesMediaType(spec: AddonCatalogSpec, mediaType: MediaType): Boolean {
            val t = spec.rawType.lowercase(Locale.ROOT)
            val hint = "${spec.id} ${spec.name}".lowercase(Locale.ROOT)
            return when (t) {
                "movie" -> mediaType == MediaType.MOVIE
                "series", "tv" -> mediaType == MediaType.SERIES
                "anime" -> {
                    val looksMovie = hint.contains("movie") || hint.contains("pelicula") ||
                        hint.contains("película") || hint.contains("film")
                    val looksSeries = hint.contains("series") || hint.contains("tv") || hint.contains("episod")
                    when {
                        looksMovie && !looksSeries -> mediaType == MediaType.MOVIE
                        looksSeries && !looksMovie -> mediaType == MediaType.SERIES
                        else -> mediaType == MediaType.SERIES || mediaType == MediaType.MOVIE
                    }
                }
                else -> {
                    val looksSeries = hint.contains("series") || hint.contains("temporada")
                    if (looksSeries) mediaType == MediaType.SERIES else mediaType == MediaType.MOVIE
                }
            }
        }

        // --- Universal Resource & idPrefixes Compatibility Matcher ---

        fun buildOrderedCompatibleAddons(
            enabledAddons: List<VodAddonEntity>,
            resourceName: String,
            candidateTypes: List<String>,
            targetId: String,
            sourceAddonId: Long = 0L
        ): List<VodAddonEntity> {
            val active = enabledAddons
                .filter { it.isEnabled }
                .sortedWith(
                    compareByDescending<VodAddonEntity> { it.id == sourceAddonId && sourceAddonId > 0L }
                        .thenBy { it.sortOrder }
                        .thenBy { it.installedAt }
                )

            return active.filter { addon ->
                addonSupportsResourceForTarget(
                    addon = addon,
                    resourceName = resourceName,
                    candidateTypes = candidateTypes,
                    targetId = targetId,
                    isSourceAddon = sourceAddonId > 0L && addon.id == sourceAddonId
                )
            }
        }

        fun addonSupportsResourceForTarget(
            addon: VodAddonEntity,
            resourceName: String,
            candidateTypes: List<String>,
            targetId: String,
            isSourceAddon: Boolean = false
        ): Boolean {
            val resLower = resourceName.lowercase(Locale.ROOT)
            val hasCap = when (resLower) {
                "stream" -> addon.supportsStream
                "subtitles" -> addon.supportsSubtitles
                "meta" -> addon.supportsMeta || isSourceAddon
                "catalog" -> addon.supportsCatalog
                else -> false
            }
            if (!hasCap) return false
            if (isSourceAddon) return true

            val resourceObj = runCatching {
                val arr = JSONArray(addon.resourcesDetailJson)
                var matched: JSONObject? = null
                for (i in 0 until arr.length()) {
                    val o = arr.optJSONObject(i) ?: continue
                    if (o.optCleanString("name").equals(resLower, ignoreCase = true)) {
                        matched = o
                        break
                    }
                }
                matched
            }.getOrNull()

            val specificPrefixes = resourceObj?.optJSONArray("idPrefixes")?.let { pArr ->
                (0 until pArr.length()).mapNotNull { pArr.optString(it).trim().takeIf { s -> s.isNotBlank() } }
            }.orEmpty()
            val effectivePrefixes = specificPrefixes.ifEmpty { parseJsonStringList(addon.idPrefixesJson) }

            if (effectivePrefixes.isNotEmpty() && targetId.isNotBlank()) {
                val prefixMatch = effectivePrefixes.any { prefix ->
                    targetId.startsWith(prefix, ignoreCase = true)
                }
                if (!prefixMatch) return false
            }

            val specificTypes = resourceObj?.optJSONArray("types")?.let { tArr ->
                (0 until tArr.length()).mapNotNull { tArr.optString(it).trim().takeIf { s -> s.isNotBlank() } }
            }.orEmpty()
            val effectiveTypes = specificTypes.ifEmpty { parseJsonStringList(addon.typesJson) }

            if (effectiveTypes.isNotEmpty() && candidateTypes.isNotEmpty()) {
                val typeMatch = candidateTypes.any { cand ->
                    effectiveTypes.any { decl -> decl.equals(cand, ignoreCase = true) }
                }
                if (!typeMatch) return false
            }

            return true
        }

        fun parseStremioMetasJson(
            raw: String,
            defaultMediaType: MediaType,
            rawCatalogType: String = "",
            sourceAddonId: Long = 0L,
            sourceAddonName: String = ""
        ): List<VodCatalogCardItem> = runCatching {
            val root = JSONObject(raw)
            val arr = root.optJSONArray("metas") ?: return emptyList()
            val out = ArrayList<VodCatalogCardItem>(arr.length())
            for (i in 0 until arr.length()) {
                val m = arr.optJSONObject(i) ?: continue
                val rawId = m.optCleanString("id")
                val imdbField = m.optCleanString("imdb_id")
                val primaryId = rawId.ifBlank { imdbField }
                val name = m.optCleanString("name").ifBlank { m.optCleanString("title") }
                if (primaryId.isBlank() || name.isBlank()) continue

                val itemRawType = m.optCleanString("type").ifBlank { rawCatalogType }
                val itemMediaType = when (itemRawType.lowercase(Locale.ROOT)) {
                    "series", "tv" -> MediaType.SERIES
                    "movie" -> MediaType.MOVIE
                    else -> defaultMediaType
                }

                val poster = m.optCleanString("poster")
                    .ifBlank { m.optCleanString("background") }
                    .ifBlank { m.optCleanString("thumbnail") }
                val backdrop = m.optCleanString("background").ifBlank { poster }
                val imdbClean = when {
                    imdbField.startsWith("tt") -> imdbField
                    rawId.startsWith("tt") -> rawId
                    else -> ""
                }

                out.add(
                    VodCatalogCardItem(
                        id = primaryId,
                        imdbId = imdbClean,
                        rawCatalogType = itemRawType,
                        mediaType = itemMediaType,
                        title = name,
                        posterUrl = poster,
                        backdropUrl = backdrop,
                        year = extractYearString(m),
                        rating = extractRatingString(m),
                        genre = parseGenresString(m),
                        synopsis = m.optCleanString("description").ifBlank { m.optCleanString("overview") },
                        runtime = m.optCleanString("runtime"),
                        sourceAddonId = sourceAddonId,
                        sourceAddonName = sourceAddonName
                    )
                )
            }
            out
        }.getOrDefault(emptyList())

        private fun parseMetaVideos(
            metaObj: JSONObject,
            baseId: String,
            fallbackMediaType: MediaType
        ): List<VodEpisodeInfo> {
            val vids = metaObj.optJSONArray("videos") ?: return emptyList()
            val out = ArrayList<VodEpisodeInfo>()
            for (i in 0 until vids.length()) {
                val v = vids.optJSONObject(i) ?: continue
                val hasExplicitEp = v.has("episode") || v.has("number") || v.has("season")
                if (fallbackMediaType != MediaType.SERIES && !hasExplicitEp) continue

                val parsedSeason = v.optInt("season", 1).let { if (it <= 0) 1 else it }
                val parsedEp = v.optInt("episode", v.optInt("number", i + 1)).let { if (it <= 0) i + 1 else it }
                val epId = v.optCleanString("id").ifBlank { "$baseId:$parsedSeason:$parsedEp" }
                val epTitle = v.optCleanString("name")
                    .ifBlank { v.optCleanString("title") }
                    .ifBlank { "Episodio $parsedEp" }
                val epSyn = v.optCleanString("overview").ifBlank { v.optCleanString("description") }
                val thumb = v.optCleanString("thumbnail")
                val rel = v.optCleanString("released").take(10)

                out.add(
                    VodEpisodeInfo(
                        episodeId = epId,
                        season = parsedSeason,
                        episode = parsedEp,
                        title = epTitle,
                        synopsis = epSyn,
                        thumbnailUrl = thumb,
                        released = rel
                    )
                )
            }
            return out
        }

        private fun extractYearString(obj: JSONObject): String {
            val relInfo = obj.optCleanString("releaseInfo")
            if (relInfo.isNotBlank()) return relInfo.take(9).trim()
            val yrStr = obj.optCleanString("year")
            if (yrStr.isNotBlank()) return yrStr.take(9).trim()
            val yrInt = obj.optInt("year", 0)
            return if (yrInt > 1880) yrInt.toString() else ""
        }

        private fun extractRatingString(obj: JSONObject): String {
            val str = obj.optCleanString("imdbRating")
            if (str.isNotBlank()) return str
            val dbl = obj.optDouble("imdbRating", -1.0)
            return if (dbl > 0.0) String.format(Locale.US, "%.1f", dbl) else ""
        }

        fun deduplicateCatalogCards(items: List<VodCatalogCardItem>): List<VodCatalogCardItem> {
            val seenImdb = HashSet<String>()
            val seenId = HashSet<String>()
            val seenFallback = HashSet<String>()
            val out = ArrayList<VodCatalogCardItem>(items.size)
            for (item in items) {
                val imdb = item.imdbId.trim()
                if (imdb.startsWith("tt")) {
                    if (!seenImdb.add(imdb)) continue
                } else if (item.id.isNotBlank()) {
                    if (!seenId.add(item.id)) continue
                    val fallbackKey = "${item.mediaType.name}|${item.title.trim().lowercase(Locale.ROOT)}|${item.year.take(4)}"
                    seenFallback.add(fallbackKey)
                } else {
                    val fallbackKey = "${item.mediaType.name}|${item.title.trim().lowercase(Locale.ROOT)}|${item.year.take(4)}"
                    if (!seenFallback.add(fallbackKey)) continue
                }
                out.add(item)
            }
            return out
        }

        // --- Smart Stream Parsing & Sorting (HTTP, Magnet/InfoHash, YouTube ytId, externalUrl) ---

        fun parseAddonStreamsResponse(addonName: String, rawJson: String): List<VodAddonStream> {
            return runCatching {
                val arr = JSONObject(rawJson).optJSONArray("streams") ?: return emptyList()
                val out = ArrayList<VodAddonStream>(arr.length())
                for (i in 0 until arr.length()) {
                    val s = arr.optJSONObject(i) ?: continue
                    val rawName = s.optCleanString("name")
                    val rawTitle = s.optCleanString("title").ifBlank { s.optCleanString("description") }
                    val rawDesc = s.optCleanString("description")
                    val combinedText = "$rawName $rawTitle $rawDesc".replace("\n", " • ").trim()

                    val directUrl = s.optCleanString("url")
                    val infoHash = s.optCleanString("infoHash")
                    val ytId = s.optCleanString("ytId")
                    val externalUrl = s.optCleanString("externalUrl")
                    val fileIdx = if (s.has("fileIdx") && !s.isNull("fileIdx")) {
                        s.optInt("fileIdx", -1).takeIf { it >= 0 }
                    } else null

                    val hints = s.optJSONObject("behaviorHints")
                    val videoHash = hints?.optCleanString("videoHash").orEmpty()
                    val hintSizeBytes = hints?.optLong("videoSize", 0L)?.takeIf { it > 0L }
                    val headers = HashMap<String, String>()
                    hints?.optJSONObject("proxyHeaders")?.optJSONObject("request")?.let { reqHeaders ->
                        val keys = reqHeaders.keys()
                        while (keys.hasNext()) {
                            val k = keys.next()
                            val v = reqHeaders.optCleanString(k)
                            if (k.isNotBlank() && v.isNotBlank()) {
                                headers[k] = v
                            }
                        }
                    }

                    val trackerSources = ArrayList<String>()
                    s.optJSONArray("sources")?.let { srcArr ->
                        for (j in 0 until srcArr.length()) {
                            val entry = srcArr.optString(j).trim()
                            if (entry.isNotBlank() && !entry.equals("null", true)) trackerSources.add(entry)
                        }
                    }

                    val quality = detectQualityBadge(combinedText)
                    val lang = detectLanguageBadge(combinedText)
                    val sizeGb = hintSizeBytes?.let { it.toDouble() / (1024.0 * 1024.0 * 1024.0) }
                        ?: extractSizeGbFromText(combinedText)
                    val sizeLabel = sizeGb?.let { formatSizeGb(it) }.orEmpty()
                    val seeders = extractSeedersFromText(combinedText)

                    val cleanDisplayTitle = rawTitle.replace("\n", " · ").trim().ifBlank {
                        rawName.replace("\n", " ").trim().ifBlank { "Fuente ${i + 1}" }
                    }

                    when {
                        directUrl.startsWith("http://", ignoreCase = true) ||
                            directUrl.startsWith("https://", ignoreCase = true) ||
                            directUrl.startsWith("rtsp://", ignoreCase = true) -> {
                            val isDebrid = detectIsDebridStream(addonName, combinedText, directUrl)
                            out.add(
                                VodAddonStream(
                                    addonName = addonName,
                                    title = cleanDisplayTitle,
                                    qualityBadge = quality,
                                    languageBadge = lang,
                                    directUrl = directUrl,
                                    isTorrent = false,
                                    isDebrid = isDebrid,
                                    sizeGb = sizeGb,
                                    sizeLabel = sizeLabel,
                                    seeders = seeders,
                                    requiresExternalApp = false,
                                    requestHeaders = headers,
                                    videoHash = videoHash
                                )
                            )
                        }

                        directUrl.startsWith("magnet:", ignoreCase = true) -> {
                            val enrichedMagnet = TorrentStreamEngine.buildEnrichedMagnetUri(directUrl, trackerSources)
                            out.add(
                                VodAddonStream(
                                    addonName = addonName,
                                    title = cleanDisplayTitle,
                                    qualityBadge = quality,
                                    languageBadge = lang,
                                    externalOrMagnetUri = enrichedMagnet.ifBlank { directUrl },
                                    isTorrent = true,
                                    fileIdx = fileIdx,
                                    trackerSources = trackerSources,
                                    sizeGb = sizeGb,
                                    sizeLabel = sizeLabel,
                                    seeders = seeders,
                                    requiresExternalApp = false,
                                    videoHash = videoHash
                                )
                            )
                        }

                        infoHash.isNotBlank() -> {
                            val magnet = TorrentStreamEngine.buildEnrichedMagnetUri(infoHash, trackerSources)
                            out.add(
                                VodAddonStream(
                                    addonName = addonName,
                                    title = cleanDisplayTitle,
                                    qualityBadge = quality,
                                    languageBadge = lang,
                                    externalOrMagnetUri = magnet,
                                    isTorrent = true,
                                    infoHash = infoHash,
                                    fileIdx = fileIdx,
                                    trackerSources = trackerSources,
                                    sizeGb = sizeGb,
                                    sizeLabel = sizeLabel,
                                    seeders = seeders,
                                    requiresExternalApp = false,
                                    videoHash = videoHash
                                )
                            )
                        }

                        ytId.isNotBlank() -> {
                            out.add(
                                VodAddonStream(
                                    addonName = addonName,
                                    title = cleanDisplayTitle,
                                    qualityBadge = "YouTube",
                                    languageBadge = lang,
                                    externalOrMagnetUri = "https://www.youtube.com/watch?v=$ytId",
                                    isTorrent = false,
                                    isYouTube = true,
                                    ytId = ytId,
                                    requiresExternalApp = false
                                )
                            )
                        }

                        externalUrl.isNotBlank() -> {
                            out.add(
                                VodAddonStream(
                                    addonName = addonName,
                                    title = cleanDisplayTitle,
                                    qualityBadge = quality,
                                    languageBadge = lang,
                                    externalOrMagnetUri = externalUrl,
                                    isTorrent = false,
                                    requiresExternalApp = true
                                )
                            )
                        }
                    }
                }
                out
            }.getOrDefault(emptyList())
        }

        /**
         * Automatically filters out pure P2P torrents (`infoHash` / `magnet:`) and prioritizes direct
         * HTTP/HTTPS/RTSP flows (`url`: MP4, MKV, HLS/M3U8, direct proxy streams) plus YouTube/external HTTP.
         */
        fun filterDirectHttpStreams(streams: List<VodAddonStream>): List<VodAddonStream> {
            val directOnly = streams.filter { s ->
                val hasDirectHttp = s.directUrl.startsWith("http://", ignoreCase = true) ||
                    s.directUrl.startsWith("https://", ignoreCase = true) ||
                    s.directUrl.startsWith("rtsp://", ignoreCase = true)
                val isPureTorrent = s.isTorrent ||
                    (s.infoHash.isNotBlank() && !hasDirectHttp) ||
                    s.externalOrMagnetUri.startsWith("magnet:", ignoreCase = true)
                !isPureTorrent && (hasDirectHttp || s.isYouTube || s.externalOrMagnetUri.startsWith("http", ignoreCase = true))
            }
            return smartSortAndTagStreams(directOnly)
        }

        fun smartSortAndTagStreams(streams: List<VodAddonStream>): List<VodAddonStream> {
            if (streams.isEmpty()) return emptyList()
            val scored = streams.map { s ->
                val score = computeSmartTvScore(s)
                s.copy(smartScore = score)
            }.sortedByDescending { it.smartScore }

            var recommendedAssigned = 0
            return scored.map { s ->
                val eligibleRecommended = !s.requiresExternalApp &&
                    (s.sizeGb == null || s.sizeGb <= 10.5) &&
                    (!s.isTorrent || (s.seeders == null || s.seeders >= 5)) &&
                    (s.qualityBadge == "1080p" || s.qualityBadge == "4K" || s.qualityBadge == "720p" || s.isYouTube)

                if (eligibleRecommended && recommendedAssigned < 2) {
                    recommendedAssigned++
                    s.copy(isRecommendedForTv = true)
                } else {
                    s
                }
            }
        }

        fun computeSmartTvScore(s: VodAddonStream): Int {
            var score = 0
            score += when (s.languageBadge) {
                "Latino" -> 520
                "Español", "Castellano" -> 460
                "Dual / Multi" -> 390
                "Subtitulado" -> 250
                else -> 100
            }

            if (s.requiresExternalApp) {
                score -= 500
            } else if (s.isYouTube) {
                score += 240
            } else if (!s.isTorrent) {
                score += 330
            } else {
                val seeds = s.seeders
                score += when {
                    seeds == null -> 75
                    seeds >= 80 -> 230
                    seeds >= 25 -> 185
                    seeds >= 8 -> 120
                    seeds >= 2 -> 25
                    else -> -200
                }
            }

            val gb = s.sizeGb
            if (gb != null) {
                score += when {
                    gb in 0.5..6.5 -> 150
                    gb in 6.51..11.5 -> 55
                    gb in 11.51..15.0 -> -35
                    gb > 15.0 -> -290
                    else -> 20
                }
            }

            score += when (s.qualityBadge) {
                "1080p" -> 115
                "4K" -> if (gb != null && gb > 15.0) 30 else 110
                "720p" -> 80
                "YouTube" -> 60
                "HD" -> 50
                else -> 15
            }

            return score
        }

        fun extractSizeGbFromText(text: String): Double? {
            val match = Regex("(\\d+(?:[.,]\\d+)?)\\s*(GB|GiB|MB|MiB)", RegexOption.IGNORE_CASE)
                .find(text) ?: return null
            val num = match.groupValues[1].replace(',', '.').toDoubleOrNull() ?: return null
            val unit = match.groupValues[2].uppercase(Locale.ROOT)
            return if (unit.startsWith("M")) num / 1024.0 else num
        }

        fun extractSeedersFromText(text: String): Int? {
            val patterns = listOf(
                Regex("👤\\s*(\\d+)"),
                Regex("🌱\\s*(\\d+)"),
                Regex("(?i)seeds?\\s*[:=]?\\s*(\\d+)"),
                Regex("(?i)\\bS\\s*:\\s*(\\d+)")
            )
            for (pat in patterns) {
                val m = pat.find(text)
                if (m != null) {
                    return m.groupValues[1].toIntOrNull()
                }
            }
            return null
        }

        private fun formatSizeGb(gb: Double): String {
            return if (gb < 1.0) {
                "${(gb * 1024.0).toInt()} MB"
            } else {
                String.format(Locale.US, "%.1f GB", gb)
            }
        }

        fun detectQualityBadge(text: String): String {
            val lower = text.lowercase(Locale.ROOT)
            return when {
                lower.contains("2160p") || lower.contains("4k") || lower.contains("uhd") -> "4K"
                lower.contains("1080p") || lower.contains("fhd") -> "1080p"
                lower.contains("720p") -> "720p"
                lower.contains("480p") || lower.contains("sd") -> "480p"
                else -> "HD"
            }
        }

        fun detectLanguageBadge(text: String): String {
            val lower = text.lowercase(Locale.ROOT)
            return when {
                lower.contains("latino") || lower.contains("es-mx") || lower.contains("es-419") || lower.contains("🇲🇽") -> "Latino"
                lower.contains("castellano") || lower.contains("es-es") || lower.contains("🇪🇸") -> "Castellano"
                lower.contains("español") || lower.contains("espanol") || Regex("\\bspa\\b").containsMatchIn(lower) -> "Español"
                lower.contains("dual") || lower.contains("multi") -> "Dual / Multi"
                lower.contains("sub") -> "Subtitulado"
                lower.contains("eng") || lower.contains("🇺🇸") || lower.contains("🇬🇧") -> "Inglés"
                else -> "Audio Original"
            }
        }

        private fun formatLanguageLabel(code: String): String {
            val c = code.lowercase(Locale.ROOT)
            return when {
                c.contains("lat") || c == "es-mx" || c == "es-419" -> "Español Latino"
                c == "es-es" || c.contains("cast") -> "Español (Castellano)"
                c == "spa" || c.startsWith("es") -> "Español"
                c == "eng" || c.startsWith("en") -> "Inglés"
                c == "por" || c.startsWith("pt") -> "Português"
                else -> code.uppercase(Locale.ROOT)
            }
        }

        private fun parseGenresString(meta: JSONObject): String {
            val list = ArrayList<String>()
            val gArr = meta.optJSONArray("genres") ?: meta.optJSONArray("genre")
            if (gArr != null) {
                for (i in 0 until gArr.length()) {
                    val g = gArr.optString(i).trim()
                    if (g.isNotBlank() && !g.equals("null", true)) list.add(g)
                }
            }
            return list.take(3).joinToString(" • ")
        }

        private fun extractCinemetaYoutubeId(meta: JSONObject): String {
            meta.optJSONArray("trailers")?.let { arr ->
                for (i in 0 until arr.length()) {
                    val yt = arr.optJSONObject(i)?.optCleanString("source").orEmpty()
                    if (yt.isNotBlank()) return yt
                }
            }
            meta.optJSONArray("trailerStreams")?.let { arr ->
                for (i in 0 until arr.length()) {
                    val yt = arr.optJSONObject(i)?.optCleanString("ytId").orEmpty()
                    if (yt.isNotBlank()) return yt
                }
            }
            return ""
        }

        private fun extractTmdbYoutubeId(videosObj: JSONObject?): String {
            val results = videosObj?.optJSONArray("results") ?: return ""
            var fallbackKey = ""
            for (i in 0 until results.length()) {
                val v = results.optJSONObject(i) ?: continue
                if (!v.optCleanString("site").equals("YouTube", ignoreCase = true)) continue
                val key = v.optCleanString("key")
                if (key.isBlank()) continue
                if (v.optCleanString("type").equals("Trailer", ignoreCase = true)) {
                    return key
                }
                if (fallbackKey.isBlank()) fallbackKey = key
            }
            return fallbackKey
        }

        fun detectIsDebridStream(addonName: String, combinedText: String, directUrl: String): Boolean {
            val hay = "$addonName $combinedText $directUrl".lowercase(Locale.ROOT)
            return hay.contains("[rd") ||
                hay.contains("[ad") ||
                hay.contains("[tb") ||
                hay.contains("[pm") ||
                hay.contains("[dl") ||
                hay.contains("[ed") ||
                hay.contains("real-debrid") ||
                hay.contains("realdebrid") ||
                hay.contains("alldebrid") ||
                hay.contains("torbox") ||
                hay.contains("premiumize") ||
                hay.contains("debrid-link") ||
                hay.contains("easydebrid")
        }

        private fun extractStringOrArrayCsv(obj: JSONObject, key: String, maxItems: Int = 4): String {
            val arr = obj.optJSONArray(key)
            if (arr != null) {
                val items = ArrayList<String>()
                for (i in 0 until minOf(arr.length(), maxItems)) {
                    val v = arr.optString(i).trim()
                    if (v.isNotBlank() && !v.equals("null", true)) items.add(v)
                }
                if (items.isNotEmpty()) return items.joinToString(", ")
            }
            return obj.optCleanString(key)
        }

        fun headersToJsonString(headers: Map<String, String>): String {
            if (headers.isEmpty()) return ""
            val obj = JSONObject()
            headers.forEach { (k, v) -> obj.put(k, v) }
            return obj.toString()
        }

        fun jsonStringToHeaders(raw: String): Map<String, String> {
            if (raw.isBlank()) return emptyMap()
            return runCatching {
                val obj = JSONObject(raw)
                val map = HashMap<String, String>()
                val keys = obj.keys()
                while (keys.hasNext()) {
                    val k = keys.next()
                    val v = obj.optCleanString(k)
                    if (k.isNotBlank() && v.isNotBlank()) map[k] = v
                }
                map
            }.getOrDefault(emptyMap())
        }
    }
}
