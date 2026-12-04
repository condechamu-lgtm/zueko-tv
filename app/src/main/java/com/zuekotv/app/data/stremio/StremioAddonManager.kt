package com.zuekotv.app.data.stremio

import android.content.Context
import com.zuekotv.app.data.local.VodAddonEntity
import com.zuekotv.app.data.model.AddonDiagnosticResult
import com.zuekotv.app.data.model.ExternalSubtitleTrack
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
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.net.URLEncoder
import java.security.MessageDigest
import java.util.Calendar
import java.util.Locale
import java.util.concurrent.TimeUnit

class VodCatalogAddonEngine(
    private val context: Context,
    baseHttpClient: OkHttpClient
) {

    private val client: OkHttpClient = baseHttpClient.newBuilder()
        .connectTimeout(9, TimeUnit.SECONDS)
        .readTimeout(10, TimeUnit.SECONDS)
        .followRedirects(true)
        .followSslRedirects(true)
        .build()

    private val cacheDir: File by lazy {
        File(context.cacheDir, "vod_catalog_v2").apply { mkdirs() }
    }

    fun clearCatalogCache() {
        runCatching {
            cacheDir.listFiles()?.forEach { it.delete() }
        }
    }

    // --- 1. Dynamic Catalog Rows (Add-on Rows FIRST + 6h Cache + Optional Base Hide) ---

    suspend fun loadCatalogRows(
        mediaType: MediaType,
        tmdbApiKey: String,
        enabledAddons: List<VodAddonEntity>,
        hideBaseCatalog: Boolean = false,
        forceRefresh: Boolean = false
    ): List<VodCatalogRow> = withContext(Dispatchers.IO) {
        val year = currentDeviceYear()
        val activeAddons = enabledAddons.filter { it.isEnabled && it.supportsCatalog }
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
            // 1. Installed Add-on Catalogs (each with independent 10s timeout)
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

            // 2. Base Catalog (Cinemeta / TMDB) unless hidden by user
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

            // Show installed Add-on rows FIRST (on top), followed by base catalog rows
            addonRows + baseRows
        }

        if (fetchedRows.isNotEmpty()) {
            runCatching { writeCachedRows(cacheFile, fetchedRows, nowMs) }
        } else if (!forceRefresh && cacheFile.exists()) {
            readCachedRows(cacheFile, nowMs, ignoreExpiry = true)?.let { return@withContext it }
        }

        fetchedRows
    }

    private suspend fun fetchPrimaryCinemetaRows(mediaType: MediaType, currentYear: Int): List<VodCatalogRow> =
        coroutineScope {
            val tStr = stremioTypeString(mediaType)
            val trendingDef = async {
                fetchStremioMetasList("$CINEMETA_BASE/catalog/$tStr/top.json", mediaType)
            }
            val currentYearDef = async {
                val cur = fetchStremioMetasList("$CINEMETA_BASE/catalog/$tStr/year/genre=$currentYear.json", mediaType)
                if (cur.size >= 12) {
                    cur
                } else {
                    val prev = fetchStremioMetasList("$CINEMETA_BASE/catalog/$tStr/year/genre=${currentYear - 1}.json", mediaType)
                    (cur + prev).distinctBy { it.effectiveId }
                }
            }
            val topRatedDef = async {
                fetchStremioMetasList("$CINEMETA_BASE/catalog/$tStr/imdbRating.json", mediaType)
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
        spec: CatalogSpec
    ): VodCatalogRow? {
        val url = buildAddonCatalogUrl(addon.baseUrl, spec.rawType, spec.id)
        val items = fetchStremioMetasList(url, mediaType, sourceAddonName = addon.name)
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

    // --- 2. Unified Parallel Search (Base Catalog + Searchable Add-ons, Deduped by imdbId) ---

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
                        .take(3)
                        .map { spec ->
                            async {
                                withTimeoutOrNull(8_000L) {
                                    val url = buildAddonCatalogUrl(addon.baseUrl, spec.rawType, spec.id, "search=$encoded")
                                    fetchStremioMetasList(url, mediaType, sourceAddonName = addon.name)
                                } ?: emptyList()
                            }
                        }
                }

            val baseDef = async {
                if (hideBaseCatalog && addonDefs.isNotEmpty()) {
                    emptyList()
                } else {
                    if (cleanTmdb.isNotBlank()) {
                        val pathType = if (mediaType == MediaType.MOVIE) "movie" else "tv"
                        val tmdbRes = fetchTmdbList("$TMDB_BASE/search/$pathType?language=es-MX&query=$encoded", mediaType, cleanTmdb)
                        if (tmdbRes.isNotEmpty()) tmdbRes
                        else fetchStremioMetasList("$CINEMETA_BASE/catalog/${stremioTypeString(mediaType)}/top/search=$encoded.json", mediaType)
                    } else {
                        fetchStremioMetasList("$CINEMETA_BASE/catalog/${stremioTypeString(mediaType)}/top/search=$encoded.json", mediaType)
                    }
                }
            }

            val addonItems = addonDefs.awaitAll().flatten()
            val baseItems = baseDef.await()
            addonItems + baseItems
        }

        deduplicateCatalogCards(allHits)
    }

    // --- 3. Detailed Metadata + TMDB es-MX Cross-Reference + Add-on Meta Fallback ---

    suspend fun fetchDetailedMeta(
        card: VodCatalogCardItem,
        tmdbApiKey: String,
        enabledAddons: List<VodAddonEntity> = emptyList()
    ): Result<VodDetailedMeta> = withContext(Dispatchers.IO) {
        runCatching {
            val cleanTmdb = tmdbApiKey.trim()
            var resolvedImdbId = card.imdbId.takeIf { it.startsWith("tt") }.orEmpty()
                .ifBlank { card.id.takeIf { it.startsWith("tt") }.orEmpty() }

            var tmdbId: Int? = if (card.id.startsWith("tmdb:")) {
                card.id.substringAfterLast(':').toIntOrNull()
            } else null

            var esTitle = ""
            var esSynopsis = ""
            var esPoster = ""
            var esBackdrop = ""
            var esYear = ""
            var esRating = ""
            var esGenres = ""
            var esYoutubeTrailer = ""

            if (cleanTmdb.isNotBlank()) {
                val tmdbPathType = if (card.mediaType == MediaType.MOVIE) "movie" else "tv"
                if (tmdbId == null && resolvedImdbId.startsWith("tt")) {
                    val findRaw = httpGet("$TMDB_BASE/find/$resolvedImdbId?external_source=imdb_id&language=es-MX", cleanTmdb)
                    if (findRaw != null) {
                        val findObj = JSONObject(findRaw)
                        val arrKey = if (card.mediaType == MediaType.MOVIE) "movie_results" else "tv_results"
                        val firstMatch = findObj.optJSONArray(arrKey)?.optJSONObject(0)
                        if (firstMatch != null) {
                            tmdbId = firstMatch.optInt("id").takeIf { it > 0 }
                        }
                    }
                }

                if (tmdbId != null) {
                    val detailUrl = "$TMDB_BASE/$tmdbPathType/$tmdbId?language=es-MX&append_to_response=external_ids,videos"
                    val detRaw = httpGet(detailUrl, cleanTmdb)
                    if (detRaw != null) {
                        val det = JSONObject(detRaw)
                        esTitle = det.optString("title").ifBlank { det.optString("name") }.trim()
                        esSynopsis = det.optString("overview").trim()
                        val pPath = det.optString("poster_path")
                        if (pPath.startsWith("/")) esPoster = "$TMDB_IMG_W500$pPath"
                        val bPath = det.optString("backdrop_path")
                        if (bPath.startsWith("/")) esBackdrop = "$TMDB_IMG_W780$bPath"
                        val rel = det.optString("release_date").ifBlank { det.optString("first_air_date") }
                        if (rel.length >= 4) esYear = rel.take(4)
                        val vote = det.optDouble("vote_average", 0.0)
                        if (vote > 0.1) esRating = String.format(Locale.US, "%.1f", vote)

                        val gArr = det.optJSONArray("genres")
                        if (gArr != null && gArr.length() > 0) {
                            val names = ArrayList<String>()
                            for (i in 0 until gArr.length()) {
                                val gName = gArr.optJSONObject(i)?.optString("name").orEmpty()
                                if (gName.isNotBlank()) names.add(gName)
                            }
                            esGenres = names.joinToString(" • ")
                        }

                        if (resolvedImdbId.isBlank()) {
                            val extImdb = det.optString("imdb_id")
                                .ifBlank { det.optJSONObject("external_ids")?.optString("imdb_id").orEmpty() }
                            if (extImdb.startsWith("tt")) {
                                resolvedImdbId = extImdb
                            }
                        }

                        esYoutubeTrailer = extractTmdbYoutubeId(det.optJSONObject("videos"))
                    }
                }
            }

            var cmTitle = ""
            var cmPoster = ""
            var cmBackdrop = ""
            var cmYear = ""
            var cmRating = ""
            var cmGenres = ""
            var cmSynopsis = ""
            var cmYoutubeTrailer = ""
            val episodes = ArrayList<VodEpisodeInfo>()

            val metaTargetId = resolvedImdbId.ifBlank { card.effectiveId }
            val tStr = stremioTypeString(card.mediaType)
            val metaRaw = if (metaTargetId.startsWith("tt")) {
                httpGet("$CINEMETA_BASE/meta/$tStr/${encodePathPart(metaTargetId)}.json")
            } else {
                // Try active add-ons first for custom IDs (e.g. kitsu:..., tmdb:...)
                enabledAddons.filter { it.isEnabled }.firstNotNullOfOrNull { addon ->
                    httpGet(buildSafeAddonEndpointUrl(addon.baseUrl, "meta/$tStr/${encodePathPart(metaTargetId)}.json"))
                }
            }

            if (metaRaw != null) {
                val metaObj = JSONObject(metaRaw).optJSONObject("meta")
                if (metaObj != null) {
                    val foundImdb = metaObj.optString("imdb_id").takeIf { it.startsWith("tt") }.orEmpty()
                    if (resolvedImdbId.isBlank() && foundImdb.isNotBlank()) {
                        resolvedImdbId = foundImdb
                    }
                    cmTitle = metaObj.optString("name").trim()
                    cmPoster = metaObj.optString("poster").trim()
                    cmBackdrop = metaObj.optString("background").trim()
                    cmYear = metaObj.optString("releaseInfo").ifBlank { metaObj.optString("year") }.take(9).trim()
                    cmRating = metaObj.optString("imdbRating").trim()
                    cmSynopsis = metaObj.optString("description").trim()
                    cmGenres = parseGenresString(metaObj)
                    cmYoutubeTrailer = extractCinemetaYoutubeId(metaObj)

                    if (card.mediaType == MediaType.SERIES) {
                        val vids = metaObj.optJSONArray("videos")
                        if (vids != null) {
                            for (i in 0 until vids.length()) {
                                val v = vids.optJSONObject(i) ?: continue
                                val season = v.optInt("season", -1)
                                val epNum = v.optInt("episode", v.optInt("number", -1))
                                if (season > 0 && epNum > 0) {
                                    val baseId = resolvedImdbId.ifBlank { card.effectiveId }
                                    val epId = v.optString("id").ifBlank { "$baseId:$season:$epNum" }
                                    val epTitle = v.optString("name")
                                        .ifBlank { v.optString("title") }
                                        .ifBlank { "Episodio $epNum" }
                                    val epSyn = v.optString("overview").ifBlank { v.optString("description") }
                                    val thumb = v.optString("thumbnail")
                                    val rel = v.optString("released").take(10)
                                    episodes.add(
                                        VodEpisodeInfo(
                                            episodeId = epId,
                                            season = season,
                                            episode = epNum,
                                            title = epTitle,
                                            synopsis = epSyn,
                                            thumbnailUrl = thumb,
                                            released = rel
                                        )
                                    )
                                }
                            }
                        }
                    }
                }
            }

            val sortedEpisodes = episodes.sortedWith(compareBy<VodEpisodeInfo> { it.season }.thenBy { it.episode })

            VodDetailedMeta(
                imdbId = resolvedImdbId.ifBlank { card.effectiveId },
                mediaType = card.mediaType,
                title = esTitle.ifBlank { cmTitle }.ifBlank { card.title },
                posterUrl = esPoster.ifBlank { cmPoster }.ifBlank { card.posterUrl },
                backdropUrl = esBackdrop.ifBlank { cmBackdrop }.ifBlank { card.backdropUrl }.ifBlank { card.posterUrl },
                year = esYear.ifBlank { cmYear }.ifBlank { card.year },
                rating = cmRating.ifBlank { esRating }.ifBlank { card.rating },
                genres = esGenres.ifBlank { cmGenres }.ifBlank { card.genre },
                synopsis = esSynopsis.ifBlank { cmSynopsis }.ifBlank { card.synopsis },
                youtubeTrailerId = esYoutubeTrailer.ifBlank { cmYoutubeTrailer },
                episodes = sortedEpisodes
            )
        }
    }

    // --- 4. Open HTTP/JSON Add-on Manifest Validation, Base URL Preservation & Diagnostics ---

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
            val manifestFetch = httpGetWithStatus(existing.manifestUrl)
            val manifestBody = manifestFetch.body
            if (manifestBody == null) {
                return@withContext null to AddonDiagnosticResult(
                    addonId = existing.id,
                    isOk = false,
                    summary = "Manifiesto inaccesible (${manifestFetch.errorDetail})"
                )
            }

            val refreshed = runCatching {
                parseManifestJsonToEntity(existing.manifestUrl, manifestBody).copy(
                    id = existing.id,
                    isEnabled = existing.isEnabled,
                    installedAt = existing.installedAt
                )
            }.getOrElse { err ->
                return@withContext null to AddonDiagnosticResult(
                    addonId = existing.id,
                    isOk = false,
                    summary = "JSON inválido: ${err.message}"
                )
            }

            val browseableSpecs = parseCatalogSpecs(refreshed.catalogSpecsJson).filter { it.isBrowseable }
            if (browseableSpecs.isNotEmpty()) {
                val sampleSpecs = browseableSpecs.take(3)
                var totalTitles = 0
                var lastErr = ""
                var okCatalogs = 0

                for (spec in sampleSpecs) {
                    val testUrl = buildAddonCatalogUrl(refreshed.baseUrl, spec.rawType, spec.id)
                    val res = httpGetWithStatus(testUrl)
                    if (res.body != null) {
                        val targetType = if (spec.rawType.equals("movie", true)) MediaType.MOVIE else MediaType.SERIES
                        val parsed = parseStremioMetasJson(res.body, targetType, refreshed.name)
                        if (parsed.isNotEmpty()) {
                            okCatalogs++
                            totalTitles += parsed.size
                        } else {
                            lastErr = "0 metas en ${spec.name.ifBlank { spec.id }}"
                        }
                    } else {
                        lastErr = "${res.errorDetail} en /catalog/${spec.rawType}/${spec.id}.json"
                    }
                }

                val summary = if (totalTitles > 0) {
                    "✓ OK: ${browseableSpecs.size} catálogo(s) · $totalTitles títulos verificados"
                } else {
                    "⚠ Catálogo sin respuesta: ${lastErr.ifBlank { "0 títulos devueltos" }}"
                }
                return@withContext refreshed to AddonDiagnosticResult(
                    addonId = existing.id,
                    isOk = totalTitles > 0,
                    summary = summary
                )
            }

            if (refreshed.supportsStream) {
                val streamTestUrl = buildSafeAddonEndpointUrl(refreshed.baseUrl, "stream/movie/tt0133093.json")
                val res = httpGetWithStatus(streamTestUrl)
                if (res.body != null) {
                    val count = parseAddonStreamsResponse(refreshed.name, res.body).size
                    return@withContext refreshed to AddonDiagnosticResult(
                        addonId = existing.id,
                        isOk = true,
                        summary = "✓ Manifiesto activo · Fuentes de prueba devueltas: $count"
                    )
                } else {
                    return@withContext refreshed to AddonDiagnosticResult(
                        addonId = existing.id,
                        isOk = false,
                        summary = "⚠ Error probando /stream: ${res.errorDetail}"
                    )
                }
            }

            refreshed to AddonDiagnosticResult(
                addonId = existing.id,
                isOk = true,
                summary = "✓ Manifiesto válido y actualizado"
            )
        }

    // --- 5. Parallel Add-on Stream & Subtitle Resolution with Smart TV Sorting ---

    suspend fun fetchStreamsForTarget(
        enabledAddons: List<VodAddonEntity>,
        mediaType: MediaType,
        targetId: String // imdbId ("tt12345") for movie, or "tt12345:1:2" for series episode
    ): List<VodAddonStream> = withContext(Dispatchers.IO) {
        if (targetId.isBlank()) return@withContext emptyList()
        val streamAddons = enabledAddons.filter { it.isEnabled && it.supportsStream }
        if (streamAddons.isEmpty()) return@withContext emptyList()

        val tStr = stremioTypeString(mediaType)
        val encodedTarget = encodePathPart(targetId)

        val rawStreams = coroutineScope {
            streamAddons.map { addon ->
                async {
                    withTimeoutOrNull(11_000L) {
                        val url = buildSafeAddonEndpointUrl(addon.baseUrl, "stream/$tStr/$encodedTarget.json")
                        val raw = httpGet(url) ?: return@withTimeoutOrNull emptyList()
                        parseAddonStreamsResponse(addon.name, raw)
                    } ?: emptyList()
                }
            }.awaitAll().flatten()
        }

        smartSortAndTagStreams(rawStreams)
    }

    suspend fun fetchSubtitlesForTarget(
        enabledAddons: List<VodAddonEntity>,
        mediaType: MediaType,
        targetId: String,
        videoHash: String = ""
    ): List<ExternalSubtitleTrack> = withContext(Dispatchers.IO) {
        if (targetId.isBlank()) return@withContext emptyList()
        val subAddons = enabledAddons.filter { it.isEnabled && it.supportsSubtitles }
        if (subAddons.isEmpty()) return@withContext emptyList()

        val tStr = stremioTypeString(mediaType)
        val extraSuffix = if (videoHash.isNotBlank()) "/videoHash=${encodePathPart(videoHash)}" else ""
        val encodedTarget = encodePathPart(targetId)

        val tracks = coroutineScope {
            subAddons.map { addon ->
                async {
                    withTimeoutOrNull(8_000L) {
                        val primaryUrl = buildSafeAddonEndpointUrl(addon.baseUrl, "subtitles/$tStr/$encodedTarget$extraSuffix.json")
                        val fallbackUrl = buildSafeAddonEndpointUrl(addon.baseUrl, "subtitles/$tStr/$encodedTarget.json")
                        val raw = httpGet(primaryUrl) ?: httpGet(fallbackUrl)
                            ?: return@withTimeoutOrNull emptyList()
                        parseAddonSubtitlesResponse(addon.name, raw)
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
        mediaType: MediaType,
        sourceAddonName: String = ""
    ): List<VodCatalogCardItem> {
        val raw = httpGet(url) ?: return emptyList()
        return parseStremioMetasJson(raw, mediaType, sourceAddonName)
    }

    private fun parseStremioMetasJson(
        raw: String,
        mediaType: MediaType,
        sourceAddonName: String = ""
    ): List<VodCatalogCardItem> = runCatching {
        val root = JSONObject(raw)
        val arr = root.optJSONArray("metas") ?: return emptyList()
        val out = ArrayList<VodCatalogCardItem>(arr.length())
        for (i in 0 until arr.length()) {
            val m = arr.optJSONObject(i) ?: continue
            val rawId = m.optString("id").trim()
            val imdbField = m.optString("imdb_id").trim()
            val effectiveId = imdbField.ifBlank { rawId }
            val name = m.optString("name").ifBlank { m.optString("title") }.trim()
            if (effectiveId.isBlank() || name.isBlank()) continue

            val poster = m.optString("poster").trim()
                .ifBlank { m.optString("background").trim() }
                .ifBlank { m.optString("thumbnail").trim() }
            val backdrop = m.optString("background").trim().ifBlank { poster }
            val imdbClean = when {
                imdbField.startsWith("tt") -> imdbField
                rawId.startsWith("tt") -> rawId
                else -> ""
            }

            out.add(
                VodCatalogCardItem(
                    id = effectiveId,
                    imdbId = imdbClean,
                    mediaType = mediaType,
                    title = name,
                    posterUrl = poster,
                    backdropUrl = backdrop,
                    year = m.optString("releaseInfo").ifBlank { m.optString("year") }.take(9).trim(),
                    rating = m.optString("imdbRating").trim(),
                    genre = parseGenresString(m),
                    synopsis = m.optString("description").ifBlank { m.optString("overview") }.trim(),
                    sourceAddonName = sourceAddonName
                )
            )
        }
        out
    }.getOrDefault(emptyList())

    private fun fetchTmdbList(url: String, mediaType: MediaType, tmdbKey: String): List<VodCatalogCardItem> {
        val raw = httpGet(url, tmdbKey) ?: return emptyList()
        return runCatching {
            val arr = JSONObject(raw).optJSONArray("results") ?: return emptyList()
            val out = ArrayList<VodCatalogCardItem>(arr.length())
            val kind = if (mediaType == MediaType.MOVIE) "movie" else "tv"
            for (i in 0 until arr.length()) {
                val m = arr.optJSONObject(i) ?: continue
                val tmdbId = m.optInt("id", 0)
                val title = m.optString("title").ifBlank { m.optString("name") }.trim()
                val posterPath = m.optString("poster_path")
                if (tmdbId <= 0 || title.isBlank() || !posterPath.startsWith("/")) continue
                val backdropPath = m.optString("backdrop_path")
                val rel = m.optString("release_date").ifBlank { m.optString("first_air_date") }
                val vote = m.optDouble("vote_average", 0.0)
                out.add(
                    VodCatalogCardItem(
                        id = "tmdb:$kind:$tmdbId",
                        imdbId = "",
                        mediaType = mediaType,
                        title = title,
                        posterUrl = "$TMDB_IMG_W500$posterPath",
                        backdropUrl = if (backdropPath.startsWith("/")) "$TMDB_IMG_W780$backdropPath" else "",
                        year = if (rel.length >= 4) rel.take(4) else "",
                        rating = if (vote > 0.1) String.format(Locale.US, "%.1f", vote) else "",
                        genre = "",
                        synopsis = m.optString("overview").trim()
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
                val url = sub.optString("url").trim()
                if (!url.startsWith("http://", ignoreCase = true) && !url.startsWith("https://", ignoreCase = true)) {
                    continue
                }
                val langRaw = sub.optString("lang").trim().ifBlank { "und" }
                val langReadable = formatLanguageLabel(langRaw)
                val id = sub.optString("id").ifBlank { "${addonName}_$i" }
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
                .header("User-Agent", "ZuekoTV/1.0.5")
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
            catalogAddons.forEach { append(it.id).append(':').append(it.manifestUrl).append(':').append(it.catalogSpecsJson.hashCode()).append(',') }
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
                        .put("mediaType", item.mediaType.name)
                        .put("title", item.title)
                        .put("posterUrl", item.posterUrl)
                        .put("backdropUrl", item.backdropUrl)
                        .put("year", item.year)
                        .put("rating", item.rating)
                        .put("genre", item.genre)
                        .put("synopsis", item.synopsis)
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
                            id = m.optString("id"),
                            imdbId = m.optString("imdbId"),
                            mediaType = runCatching { MediaType.valueOf(m.optString("mediaType")) }
                                .getOrDefault(MediaType.MOVIE),
                            title = m.optString("title"),
                            posterUrl = m.optString("posterUrl"),
                            backdropUrl = m.optString("backdropUrl"),
                            year = m.optString("year"),
                            rating = m.optString("rating"),
                            genre = m.optString("genre"),
                            synopsis = m.optString("synopsis"),
                            sourceAddonName = m.optString("sourceAddonName")
                        )
                    )
                }
                if (items.isNotEmpty()) {
                    out.add(
                        VodCatalogRow(
                            rowId = rObj.optString("rowId"),
                            title = rObj.optString("title"),
                            items = items,
                            isAddonRow = rObj.optBoolean("isAddonRow", false),
                            addonId = rObj.optLong("addonId", 0L),
                            addonName = rObj.optString("addonName")
                        )
                    )
                }
            }
            out
        }.getOrNull()

    companion object {
        const val CINEMETA_BASE = "https://v3-cinemeta.strem.io"
        const val TMDB_BASE = "https://api.themoviedb.org/3"
        const val TMDB_IMG_W500 = "https://image.tmdb.org/t/p/w500"
        const val TMDB_IMG_W780 = "https://image.tmdb.org/t/p/w780"
        const val CATALOG_CACHE_TTL_MS: Long = 6L * 3600_000L // 6 hours

        data class CatalogSpec(
            val rawType: String,
            val id: String,
            val name: String,
            val isBrowseable: Boolean = true,
            val supportsSearch: Boolean = false
        )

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
            return if (cleanPath.endsWith("/manifest.json", ignoreCase = true)) {
                val prefix = cleanPath.substring(0, cleanPath.length - "/manifest.json".length)
                "$prefix/manifest.json$querySuffix"
            } else {
                "$cleanPath/manifest.json$querySuffix"
            }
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

        fun encodePathPart(raw: String): String {
            return runCatching {
                URLEncoder.encode(raw, "UTF-8")
                    .replace("+", "%20")
                    .replace("%3A", ":")
            }.getOrDefault(raw)
        }

        private fun sanitizeHttpUrl(url: String): String {
            return url.trim()
                .replace(" ", "%20")
                .replace("|", "%7C")
                .replace("\"", "%22")
        }

        fun parseManifestJsonToEntity(normalizedManifestUrl: String, rawManifestBody: String): VodAddonEntity {
            val json = JSONObject(rawManifestBody)
            val addonId = json.optString("id").trim()
            val name = json.optString("name").trim()
            if (addonId.isBlank() || name.isBlank()) {
                throw IllegalArgumentException("El archivo manifest.json no contiene 'id' o 'name' válidos")
            }

            val description = json.optString("description").trim()
            val logo = json.optString("logo").trim().ifBlank { json.optString("icon").trim() }

            var hasStream = false
            var hasSubtitles = false
            var hasCatalog = false

            val resArr = json.optJSONArray("resources")
            if (resArr != null) {
                for (i in 0 until resArr.length()) {
                    val elem = resArr.opt(i)
                    val resName = when (elem) {
                        is String -> elem
                        is JSONObject -> elem.optString("name")
                        else -> ""
                    }.trim().lowercase(Locale.ROOT)
                    when (resName) {
                        "stream" -> hasStream = true
                        "subtitles" -> hasSubtitles = true
                        "catalog" -> hasCatalog = true
                    }
                }
            }

            val catalogSpecs = JSONArray()
            val catArr = json.optJSONArray("catalogs")
            if (catArr != null && catArr.length() > 0) {
                for (i in 0 until catArr.length()) {
                    val c = catArr.optJSONObject(i) ?: continue
                    val rawType = c.optString("type").trim()
                    val cId = c.optString("id").trim()
                    val cName = c.optString("name").trim().ifBlank { cId }
                    if (rawType.isBlank() || cId.isBlank()) continue

                    val lowerType = rawType.lowercase(Locale.ROOT)
                    val supportedType = lowerType in setOf("movie", "series", "anime", "tv", "channel")
                    if (!supportedType) continue

                    val (hasRequiredExtra, supportsSearch) = inspectCatalogExtras(c)
                    val browseable = !hasRequiredExtra

                    if (browseable || supportsSearch) {
                        catalogSpecs.put(
                            JSONObject()
                                .put("type", rawType)
                                .put("id", cId)
                                .put("name", cName)
                                .put("browseable", browseable)
                                .put("search", supportsSearch)
                        )
                    }
                }
                if (catalogSpecs.length() > 0) {
                    hasCatalog = true
                }
            }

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
                catalogSpecsJson = catalogSpecs.toString(),
                isEnabled = true
            )
        }

        private fun inspectCatalogExtras(catObj: JSONObject): Pair<Boolean, Boolean> {
            var hasRequired = false
            var hasSearch = false

            val extraArr = catObj.optJSONArray("extra")
            if (extraArr != null) {
                for (i in 0 until extraArr.length()) {
                    val item = extraArr.opt(i)
                    when (item) {
                        is JSONObject -> {
                            val eName = item.optString("name").trim().lowercase(Locale.ROOT)
                            val req = item.optBoolean("isRequired", false)
                            if (req) hasRequired = true
                            if (eName == "search") hasSearch = true
                        }
                        is String -> {
                            if (item.trim().equals("search", ignoreCase = true)) hasSearch = true
                        }
                    }
                }
            }

            val legacySupported = catObj.optJSONArray("extraSupported")
            if (legacySupported != null) {
                for (i in 0 until legacySupported.length()) {
                    if (legacySupported.optString(i).trim().equals("search", ignoreCase = true)) {
                        hasSearch = true
                    }
                }
            }

            val legacyRequired = catObj.optJSONArray("extraRequired")
            if (legacyRequired != null && legacyRequired.length() > 0) {
                for (i in 0 until legacyRequired.length()) {
                    if (legacyRequired.optString(i).trim().isNotEmpty()) {
                        hasRequired = true
                    }
                }
            }

            return hasRequired to hasSearch
        }

        fun parseCatalogSpecs(rawJson: String): List<CatalogSpec> = runCatching {
            val arr = JSONArray(rawJson)
            val list = ArrayList<CatalogSpec>(arr.length())
            for (i in 0 until arr.length()) {
                val o = arr.optJSONObject(i) ?: continue
                val t = o.optString("type").trim()
                val id = o.optString("id").trim()
                if (t.isBlank() || id.isBlank()) continue
                list.add(
                    CatalogSpec(
                        rawType = t,
                        id = id,
                        name = o.optString("name").trim(),
                        isBrowseable = o.optBoolean("browseable", true),
                        supportsSearch = o.optBoolean("search", false)
                    )
                )
            }
            list
        }.getOrDefault(emptyList())

        fun countBrowseableCatalogs(addon: VodAddonEntity): Int {
            return parseCatalogSpecs(addon.catalogSpecsJson).count { it.isBrowseable }
        }

        fun specMatchesMediaType(spec: CatalogSpec, mediaType: MediaType): Boolean {
            val t = spec.rawType.lowercase(Locale.ROOT)
            val hint = "${spec.id} ${spec.name}".lowercase(Locale.ROOT)
            return when (t) {
                "movie" -> mediaType == MediaType.MOVIE
                "series" -> mediaType == MediaType.SERIES
                "anime", "tv", "channel" -> {
                    val looksMovie = hint.contains("movie") || hint.contains("pelicula") || hint.contains("película") || hint.contains("film")
                    if (looksMovie) mediaType == MediaType.MOVIE else mediaType == MediaType.SERIES
                }
                else -> false
            }
        }

        fun deduplicateCatalogCards(items: List<VodCatalogCardItem>): List<VodCatalogCardItem> {
            val seenImdb = HashSet<String>()
            val seenFallback = HashSet<String>()
            val out = ArrayList<VodCatalogCardItem>(items.size)
            for (item in items) {
                val imdb = item.imdbId.trim()
                if (imdb.startsWith("tt")) {
                    if (!seenImdb.add(imdb)) continue
                } else {
                    val fallbackKey = "${item.mediaType.name}|${item.title.trim().lowercase(Locale.ROOT)}|${item.year.take(4)}"
                    if (!seenFallback.add(fallbackKey)) continue
                }
                out.add(item)
            }
            return out
        }

        // --- Smart Stream Parsing & Sorting ---

        fun parseAddonStreamsResponse(addonName: String, rawJson: String): List<VodAddonStream> {
            return runCatching {
                val arr = JSONObject(rawJson).optJSONArray("streams") ?: return emptyList()
                val out = ArrayList<VodAddonStream>(arr.length())
                for (i in 0 until arr.length()) {
                    val s = arr.optJSONObject(i) ?: continue
                    val rawName = s.optString("name")
                    val rawTitle = s.optString("title").ifBlank { s.optString("description") }
                    val rawDesc = s.optString("description")
                    val combinedText = "$rawName $rawTitle $rawDesc".replace("\n", " • ").trim()

                    val directUrl = s.optString("url").trim()
                    val infoHash = s.optString("infoHash").trim()
                    val externalUrl = s.optString("externalUrl").trim()
                    val fileIdx = if (s.has("fileIdx") && !s.isNull("fileIdx")) {
                        s.optInt("fileIdx", -1).takeIf { it >= 0 }
                    } else null

                    val hints = s.optJSONObject("behaviorHints")
                    val videoHash = hints?.optString("videoHash").orEmpty()
                    val hintSizeBytes = hints?.optLong("videoSize", 0L)?.takeIf { it > 0L }
                    val headers = HashMap<String, String>()
                    hints?.optJSONObject("proxyHeaders")?.optJSONObject("request")?.let { reqHeaders ->
                        val keys = reqHeaders.keys()
                        while (keys.hasNext()) {
                            val k = keys.next()
                            val v = reqHeaders.optString(k)
                            if (k.isNotBlank() && v.isNotBlank()) {
                                headers[k] = v
                            }
                        }
                    }

                    val trackerSources = ArrayList<String>()
                    s.optJSONArray("sources")?.let { srcArr ->
                        for (j in 0 until srcArr.length()) {
                            val entry = srcArr.optString(j).trim()
                            if (entry.isNotBlank()) trackerSources.add(entry)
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
                            out.add(
                                VodAddonStream(
                                    addonName = addonName,
                                    title = cleanDisplayTitle,
                                    qualityBadge = quality,
                                    languageBadge = lang,
                                    directUrl = directUrl,
                                    isTorrent = false,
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
                    (s.qualityBadge == "1080p" || s.qualityBadge == "4K" || s.qualityBadge == "720p")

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
            // 1. Language priority (Español / Latino first)
            score += when (s.languageBadge) {
                "Latino" -> 520
                "Español", "Castellano" -> 460
                "Dual / Multi" -> 390
                "Subtitulado" -> 250
                else -> 100
            }

            // 2. Delivery & Google TV performance suitability
            if (s.requiresExternalApp) {
                score -= 500
            } else if (!s.isTorrent) {
                // Direct HTTP/HTTPS/HLS stream
                score += 330
            } else {
                // Sequential P2P Torrent: reward healthy seeds and 1-6 GB sweet spot, penalize >15 GB remuxes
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
                    gb > 15.0 -> -290 // Push giant >15 GB files below nimble TV-friendly files
                    else -> 20
                }
            }

            // 3. Video resolution
            score += when (s.qualityBadge) {
                "1080p" -> 115
                "4K" -> if (gb != null && gb > 15.0) 30 else 110
                "720p" -> 80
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
                    if (g.isNotBlank()) list.add(g)
                }
            }
            return list.take(3).joinToString(" • ")
        }

        private fun extractCinemetaYoutubeId(meta: JSONObject): String {
            meta.optJSONArray("trailers")?.let { arr ->
                for (i in 0 until arr.length()) {
                    val yt = arr.optJSONObject(i)?.optString("source").orEmpty().trim()
                    if (yt.isNotBlank()) return yt
                }
            }
            meta.optJSONArray("trailerStreams")?.let { arr ->
                for (i in 0 until arr.length()) {
                    val yt = arr.optJSONObject(i)?.optString("ytId").orEmpty().trim()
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
                if (!v.optString("site").equals("YouTube", ignoreCase = true)) continue
                val key = v.optString("key").trim()
                if (key.isBlank()) continue
                if (v.optString("type").equals("Trailer", ignoreCase = true)) {
                    return key
                }
                if (fallbackKey.isBlank()) fallbackKey = key
            }
            return fallbackKey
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
                    val v = obj.optString(k)
                    if (k.isNotBlank() && v.isNotBlank()) map[k] = v
                }
                map
            }.getOrDefault(emptyMap())
        }
    }
}
