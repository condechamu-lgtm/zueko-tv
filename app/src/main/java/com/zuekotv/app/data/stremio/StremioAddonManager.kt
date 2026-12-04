package com.zuekotv.app.data.stremio

import android.content.Context
import android.net.Uri
import com.zuekotv.app.data.local.VodAddonEntity
import com.zuekotv.app.data.model.ExternalSubtitleTrack
import com.zuekotv.app.data.model.MediaType
import com.zuekotv.app.data.model.VodAddonStream
import com.zuekotv.app.data.model.VodCatalogCardItem
import com.zuekotv.app.data.model.VodCatalogRow
import com.zuekotv.app.data.model.VodDetailedMeta
import com.zuekotv.app.data.model.VodEpisodeInfo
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
import java.security.MessageDigest
import java.util.Calendar
import java.util.Locale
import java.util.concurrent.TimeUnit

class VodCatalogAddonEngine(
    private val context: Context,
    baseHttpClient: OkHttpClient
) {

    private val client: OkHttpClient = baseHttpClient.newBuilder()
        .connectTimeout(10, TimeUnit.SECONDS)
        .readTimeout(14, TimeUnit.SECONDS)
        .build()

    private val cacheDir: File by lazy {
        File(context.cacheDir, "vod_catalog_v1").apply { mkdirs() }
    }

    // --- 1. Dynamic Catalog Rows (6-Hour Cache + Current Device Year + Custom Catalog Add-ons) ---

    suspend fun loadCatalogRows(
        mediaType: MediaType,
        tmdbApiKey: String,
        enabledAddons: List<VodAddonEntity>,
        forceRefresh: Boolean = false
    ): List<VodCatalogRow> = withContext(Dispatchers.IO) {
        val year = currentDeviceYear()
        val catalogAddons = enabledAddons.filter { it.isEnabled && it.supportsCatalog }
        val sig = buildCacheSignature(mediaType, year, tmdbApiKey, catalogAddons)
        val cacheFile = File(cacheDir, "rows_${mediaType.name.lowercase()}_$sig.json")
        val nowMs = System.currentTimeMillis()

        if (!forceRefresh && cacheFile.exists()) {
            val cachedRows = readCachedRows(cacheFile, nowMs)
            if (!cachedRows.isNullOrEmpty()) {
                return@withContext cachedRows
            }
        }

        val fetchedRows = coroutineScope {
            val cleanTmdb = tmdbApiKey.trim()
            val primaryDeferred = async {
                if (cleanTmdb.isNotBlank()) {
                    val tmdbRows = fetchPrimaryTmdbRows(mediaType, year, cleanTmdb)
                    if (tmdbRows.isNotEmpty()) tmdbRows else fetchPrimaryCinemetaRows(mediaType, year)
                } else {
                    fetchPrimaryCinemetaRows(mediaType, year)
                }
            }

            val addonRowDeferreds = catalogAddons.flatMap { addon ->
                parseCatalogSpecs(addon.catalogSpecsJson)
                    .filter { spec -> spec.type == stremioTypeString(mediaType) }
                    .take(4)
                    .map { spec ->
                        async {
                            withTimeoutOrNull(10_000L) {
                                fetchAddonCatalogRow(addon, mediaType, spec)
                            }
                        }
                    }
            }

            val baseRows = primaryDeferred.await()
            val extraRows = addonRowDeferreds.awaitAll().filterNotNull().filter { it.items.isNotEmpty() }
            baseRows + extraRows
        }

        if (fetchedRows.isNotEmpty()) {
            runCatching { writeCachedRows(cacheFile, fetchedRows, nowMs) }
        } else if (cacheFile.exists()) {
            // Offline graceful fallback to stale cache if available
            readCachedRows(cacheFile, nowMs, ignoreExpiry = true)?.let { return@withContext it }
        }

        fetchedRows
    }

    private suspend fun fetchPrimaryCinemetaRows(mediaType: MediaType, currentYear: Int): List<VodCatalogRow> =
        coroutineScope {
            val tStr = stremioTypeString(mediaType)
            val trendingDef = async {
                fetchCinemetaList("$CINEMETA_BASE/catalog/$tStr/top.json", mediaType)
            }
            val currentYearDef = async {
                val cur = fetchCinemetaList("$CINEMETA_BASE/catalog/$tStr/year/genre=$currentYear.json", mediaType)
                if (cur.size >= 12) {
                    cur
                } else {
                    val prev = fetchCinemetaList("$CINEMETA_BASE/catalog/$tStr/year/genre=${currentYear - 1}.json", mediaType)
                    (cur + prev).distinctBy { it.effectiveId }
                }
            }
            val topRatedDef = async {
                fetchCinemetaList("$CINEMETA_BASE/catalog/$tStr/imdbRating.json", mediaType)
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
        val tStr = stremioTypeString(mediaType)
        val url = "${addon.baseUrl.trimEnd('/')}/catalog/$tStr/${Uri.encode(spec.id)}.json"
        val items = fetchCinemetaList(url, mediaType)
        if (items.isEmpty()) return null
        val rowTitle = if (spec.name.isNotBlank() && !spec.name.equals(addon.name, ignoreCase = true)) {
            "${addon.name} • ${spec.name}"
        } else {
            addon.name
        }
        return VodCatalogRow(
            rowId = "addon_${addon.id}_${spec.id}",
            title = rowTitle,
            items = items
        )
    }

    suspend fun searchCatalog(
        mediaType: MediaType,
        query: String,
        tmdbApiKey: String
    ): List<VodCatalogCardItem> = withContext(Dispatchers.IO) {
        val q = query.trim()
        if (q.length < 2) return@withContext emptyList()
        val encoded = Uri.encode(q)
        val cleanTmdb = tmdbApiKey.trim()
        if (cleanTmdb.isNotBlank()) {
            val pathType = if (mediaType == MediaType.MOVIE) "movie" else "tv"
            val tmdbRes = fetchTmdbList("$TMDB_BASE/search/$pathType?language=es-MX&query=$encoded", mediaType, cleanTmdb)
            if (tmdbRes.isNotEmpty()) return@withContext tmdbRes
        }
        val tStr = stremioTypeString(mediaType)
        fetchCinemetaList("$CINEMETA_BASE/catalog/$tStr/top/search=$encoded.json", mediaType)
    }

    // --- 2. Detailed Metadata + TMDB es-MX Cross-Reference + Trailer + Episodes ---

    suspend fun fetchDetailedMeta(
        card: VodCatalogCardItem,
        tmdbApiKey: String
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

            // Step A: If TMDB key is configured (or item came from TMDB), enrich in Latin Spanish (es-MX) & cross-ref imdb_id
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
                        val extImdb = det.optJSONObject("external_ids")?.optString("imdb_id").orEmpty()
                            .ifBlank { det.optString("imdb_id") }
                        if (extImdb.startsWith("tt")) {
                            resolvedImdbId = extImdb
                        }
                        esTitle = det.optString("title").ifBlank { det.optString("name") }
                        esSynopsis = det.optString("overview")
                        det.optString("poster_path").takeIf { it.startsWith("/") }?.let {
                            esPoster = "$TMDB_IMG_W500$it"
                        }
                        det.optString("backdrop_path").takeIf { it.startsWith("/") }?.let {
                            esBackdrop = "$TMDB_IMG_W780$it"
                        }
                        val relDate = det.optString("release_date").ifBlank { det.optString("first_air_date") }
                        if (relDate.length >= 4) esYear = relDate.take(4)
                        val vote = det.optDouble("vote_average", 0.0)
                        if (vote > 0.1) esRating = String.format(Locale.US, "%.1f", vote)

                        val gArr = det.optJSONArray("genres")
                        if (gArr != null && gArr.length() > 0) {
                            val names = ArrayList<String>()
                            for (i in 0 until gArr.length()) {
                                gArr.optJSONObject(i)?.optString("name")?.takeIf { it.isNotBlank() }?.let { names.add(it) }
                            }
                            esGenres = names.joinToString(", ")
                        }

                        esYoutubeTrailer = extractTmdbYoutubeId(det.optJSONObject("videos"))
                        if (esYoutubeTrailer.isBlank()) {
                            // Fallback check English trailer videos on TMDB if none tagged es-MX
                            val enVideosRaw = httpGet("$TMDB_BASE/$tmdbPathType/$tmdbId/videos?language=en-US", cleanTmdb)
                            if (enVideosRaw != null) {
                                esYoutubeTrailer = extractTmdbYoutubeId(JSONObject(enVideosRaw))
                            }
                        }
                    }
                }
            }

            // Step B: Fetch Cinemeta /meta/{type}/{imdbId}.json for canonical imdbId, trailers & series episodes
            var cmTitle = ""
            var cmSynopsis = ""
            var cmPoster = ""
            var cmBackdrop = ""
            var cmYear = ""
            var cmRating = ""
            var cmGenres = ""
            var cmYoutubeTrailer = ""
            val episodes = ArrayList<VodEpisodeInfo>()

            if (resolvedImdbId.startsWith("tt")) {
                val tStr = stremioTypeString(card.mediaType)
                val cmRaw = httpGet("$CINEMETA_BASE/meta/$tStr/$resolvedImdbId.json")
                if (cmRaw != null) {
                    val meta = JSONObject(cmRaw).optJSONObject("meta")
                    if (meta != null) {
                        cmTitle = meta.optString("name")
                        cmSynopsis = meta.optString("description")
                        cmPoster = meta.optString("poster")
                        cmBackdrop = meta.optString("background")
                        cmYear = meta.optString("releaseInfo").ifBlank { meta.optString("year") }
                        cmRating = meta.optString("imdbRating")
                        cmGenres = parseGenresString(meta)
                        cmYoutubeTrailer = extractCinemetaYoutubeId(meta)

                        if (card.mediaType == MediaType.SERIES) {
                            val vids = meta.optJSONArray("videos")
                            if (vids != null) {
                                for (i in 0 until vids.length()) {
                                    val v = vids.optJSONObject(i) ?: continue
                                    val season = v.optInt("season", 0)
                                    val epNum = v.optInt("episode", v.optInt("number", 0))
                                    if (season <= 0 || epNum <= 0) continue
                                    val epId = v.optString("id").ifBlank { "$resolvedImdbId:$season:$epNum" }
                                    val epTitle = v.optString("name").ifBlank { v.optString("title") }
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

    // --- 3. Open HTTP/JSON Add-on Manifest Validation & Installation ---

    suspend fun validateAndBuildAddon(rawManifestUrl: String): Result<VodAddonEntity> = withContext(Dispatchers.IO) {
        runCatching {
            val normalizedUrl = normalizeManifestUrl(rawManifestUrl)
            if (normalizedUrl.isBlank()) {
                throw IllegalArgumentException("URL de manifest.json inválida")
            }
            val body = httpGet(normalizedUrl)
                ?: throw IllegalStateException("No se pudo conectar al manifiesto del add-on")
            val json = JSONObject(body)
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
                    }.lowercase(Locale.ROOT)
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
                    val cType = c.optString("type")
                    val cId = c.optString("id")
                    val cName = c.optString("name", cId)
                    if ((cType == "movie" || cType == "series") && cId.isNotBlank() && !requiresMandatoryExtra(c)) {
                        catalogSpecs.put(
                            JSONObject()
                                .put("type", cType)
                                .put("id", cId)
                                .put("name", cName)
                        )
                    }
                }
                if (catalogSpecs.length() > 0) {
                    hasCatalog = true
                }
            }

            val baseUrl = normalizedUrl.substringBefore("?").removeSuffix("/manifest.json").trimEnd('/')

            VodAddonEntity(
                addonId = addonId,
                name = name,
                description = description,
                logoUrl = logo,
                manifestUrl = normalizedUrl,
                baseUrl = baseUrl,
                supportsStream = hasStream,
                supportsSubtitles = hasSubtitles,
                supportsCatalog = hasCatalog,
                catalogSpecsJson = catalogSpecs.toString(),
                isEnabled = true
            )
        }
    }

    // --- 4. Parallel Add-on Stream & Subtitle Resolution ---

    suspend fun fetchStreamsForTarget(
        enabledAddons: List<VodAddonEntity>,
        mediaType: MediaType,
        targetId: String // imdbId ("tt12345") for movie, or "tt12345:1:2" for series episode
    ): List<VodAddonStream> = withContext(Dispatchers.IO) {
        if (!targetId.startsWith("tt")) return@withContext emptyList()
        val streamAddons = enabledAddons.filter { it.isEnabled && it.supportsStream }
        if (streamAddons.isEmpty()) return@withContext emptyList()

        val tStr = stremioTypeString(mediaType)
        val encodedTarget = Uri.encode(targetId)

        val allStreams = coroutineScope {
            streamAddons.map { addon ->
                async {
                    withTimeoutOrNull(12_000L) {
                        val url = "${addon.baseUrl.trimEnd('/')}/stream/$tStr/$encodedTarget.json"
                        val raw = httpGet(url) ?: return@withTimeoutOrNull emptyList()
                        parseAddonStreamsResponse(addon.name, raw)
                    } ?: emptyList()
                }
            }.awaitAll().flatten()
        }

        // Prioritize direct HTTP/HLS streams over external/magnet links, then sort by quality
        allStreams.sortedWith(
            compareBy<VodAddonStream> { it.requiresExternalApp }
                .thenByDescending { qualityRank(it.qualityBadge) }
                .thenByDescending { it.languageBadge.contains("Lat", ignoreCase = true) || it.languageBadge.contains("Esp", ignoreCase = true) }
        )
    }

    suspend fun fetchSubtitlesForTarget(
        enabledAddons: List<VodAddonEntity>,
        mediaType: MediaType,
        targetId: String,
        videoHash: String = ""
    ): List<ExternalSubtitleTrack> = withContext(Dispatchers.IO) {
        if (!targetId.startsWith("tt")) return@withContext emptyList()
        val subAddons = enabledAddons.filter { it.isEnabled && it.supportsSubtitles }
        if (subAddons.isEmpty()) return@withContext emptyList()

        val tStr = stremioTypeString(mediaType)
        val extraSuffix = if (videoHash.isNotBlank()) "/videoHash=${Uri.encode(videoHash)}" else ""
        val encodedTarget = Uri.encode(targetId)

        val tracks = coroutineScope {
            subAddons.map { addon ->
                async {
                    withTimeoutOrNull(8_000L) {
                        val url = "${addon.baseUrl.trimEnd('/')}/subtitles/$tStr/$encodedTarget$extraSuffix.json"
                        val raw = httpGet(url) ?: httpGet("${addon.baseUrl.trimEnd('/')}/subtitles/$tStr/$encodedTarget.json")
                            ?: return@withTimeoutOrNull emptyList()
                        parseAddonSubtitlesResponse(addon.name, raw)
                    } ?: emptyList()
                }
            }.awaitAll().flatten()
        }

        tracks.distinctBy { it.url }.sortedByDescending {
            val l = it.language.lowercase(Locale.ROOT)
            when {
                l.startsWith("es") || l.contains("spa") || l.contains("lat") -> 2
                l.startsWith("en") || l.contains("eng") -> 1
                else -> 0
            }
        }
    }

    // --- Internal Parsers & Helpers ---

    private fun fetchCinemetaList(url: String, mediaType: MediaType): List<VodCatalogCardItem> {
        val raw = httpGet(url) ?: return emptyList()
        return runCatching {
            val arr = JSONObject(raw).optJSONArray("metas") ?: return emptyList()
            val out = ArrayList<VodCatalogCardItem>(arr.length())
            for (i in 0 until arr.length()) {
                val m = arr.optJSONObject(i) ?: continue
                val id = m.optString("imdb_id").ifBlank { m.optString("id") }
                val name = m.optString("name").trim()
                val poster = m.optString("poster").trim()
                if (id.isBlank() || name.isBlank() || poster.isBlank()) continue
                out.add(
                    VodCatalogCardItem(
                        id = id,
                        imdbId = if (id.startsWith("tt")) id else "",
                        mediaType = mediaType,
                        title = name,
                        posterUrl = poster,
                        backdropUrl = m.optString("background").trim(),
                        year = m.optString("releaseInfo").ifBlank { m.optString("year") }.take(9),
                        rating = m.optString("imdbRating").trim(),
                        genre = parseGenresString(m),
                        synopsis = m.optString("description").trim()
                    )
                )
            }
            out
        }.getOrDefault(emptyList())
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

    private fun parseAddonStreamsResponse(addonName: String, rawJson: String): List<VodAddonStream> {
        return runCatching {
            val arr = JSONObject(rawJson).optJSONArray("streams") ?: return emptyList()
            val out = ArrayList<VodAddonStream>(arr.length())
            for (i in 0 until arr.length()) {
                val s = arr.optJSONObject(i) ?: continue
                val rawName = s.optString("name")
                val rawTitle = s.optString("title").ifBlank { s.optString("description") }
                val combinedText = "$rawName $rawTitle".replace("\n", " • ").trim()

                val directUrl = s.optString("url").trim()
                val infoHash = s.optString("infoHash").trim()
                val externalUrl = s.optString("externalUrl").trim()

                val hints = s.optJSONObject("behaviorHints")
                val videoHash = hints?.optString("videoHash").orEmpty()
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

                val quality = detectQualityBadge(combinedText)
                val lang = detectLanguageBadge(combinedText)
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
                                requiresExternalApp = false,
                                requestHeaders = headers,
                                videoHash = videoHash
                            )
                        )
                    }

                    directUrl.startsWith("magnet:", ignoreCase = true) -> {
                        out.add(
                            VodAddonStream(
                                addonName = addonName,
                                title = cleanDisplayTitle,
                                qualityBadge = quality,
                                languageBadge = lang,
                                externalOrMagnetUri = directUrl,
                                requiresExternalApp = true
                            )
                        )
                    }

                    infoHash.isNotBlank() -> {
                        val magnet = buildMagnetUri(infoHash, cleanDisplayTitle, s.optJSONArray("sources"))
                        out.add(
                            VodAddonStream(
                                addonName = addonName,
                                title = cleanDisplayTitle,
                                qualityBadge = quality,
                                languageBadge = lang,
                                externalOrMagnetUri = magnet,
                                requiresExternalApp = true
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
                                requiresExternalApp = true
                            )
                        )
                    }
                }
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
                val id = sub.optString("id").ifBlank { "${addonName}_${i}" }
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

    private fun httpGet(url: String, tmdbKeyOrToken: String = ""): String? = runCatching {
        val finalUrl = if (tmdbKeyOrToken.isNotBlank() && !tmdbKeyOrToken.startsWith("eyJ")) {
            val sep = if (url.contains('?')) "&" else "?"
            "${url}${sep}api_key=${Uri.encode(tmdbKeyOrToken)}"
        } else {
            url
        }

        val builder = Request.Builder()
            .url(finalUrl)
            .header("User-Agent", "ZuekoTV/1.0.4")
            .header("Accept", "application/json")

        if (tmdbKeyOrToken.startsWith("eyJ")) {
            builder.header("Authorization", "Bearer $tmdbKeyOrToken")
        }

        client.newCall(builder.build()).execute().use { resp ->
            if (!resp.isSuccessful) return null
            resp.body?.string()
        }
    }.getOrNull()

    private data class CatalogSpec(
        val type: String,
        val id: String,
        val name: String
    )

    private fun parseCatalogSpecs(rawJson: String): List<CatalogSpec> = runCatching {
        val arr = JSONArray(rawJson)
        val list = ArrayList<CatalogSpec>(arr.length())
        for (i in 0 until arr.length()) {
            val o = arr.optJSONObject(i) ?: continue
            list.add(CatalogSpec(o.optString("type"), o.optString("id"), o.optString("name")))
        }
        list
    }.getOrDefault(emptyList())

    private fun requiresMandatoryExtra(catObj: JSONObject): Boolean {
        val extraArr = catObj.optJSONArray("extra") ?: return false
        for (i in 0 until extraArr.length()) {
            val ex = extraArr.optJSONObject(i) ?: continue
            if (ex.optBoolean("isRequired", false)) return true
        }
        return false
    }

    private fun buildCacheSignature(
        mediaType: MediaType,
        year: Int,
        tmdbKey: String,
        catalogAddons: List<VodAddonEntity>
    ): String {
        val raw = buildString {
            append(mediaType.name).append('|').append(year).append('|')
            append(if (tmdbKey.isNotBlank()) tmdbKey.trim().take(8) else "cinemeta").append('|')
            catalogAddons.forEach { append(it.manifestUrl).append(',') }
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
                )
            }
            rowsArr.put(
                JSONObject()
                    .put("rowId", r.rowId)
                    .put("title", r.title)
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
                            synopsis = m.optString("synopsis")
                        )
                    )
                }
                if (items.isNotEmpty()) {
                    out.add(VodCatalogRow(rObj.optString("rowId"), rObj.optString("title"), items))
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
            val cleanBase = u.substringBefore("?").trimEnd('/')
            val querySuffix = if (u.contains('?')) "?" + u.substringAfter('?') else ""
            return if (cleanBase.endsWith("/manifest.json", ignoreCase = true)) {
                cleanBase + querySuffix
            } else {
                "$cleanBase/manifest.json$querySuffix"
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
                lower.contains("latino") || lower.contains("es-mx") || lower.contains("🇲🇽") -> "Latino"
                lower.contains("castellano") || lower.contains("español") || lower.contains("spa") || lower.contains("🇪🇸") -> "Español"
                lower.contains("dual") || lower.contains("multi") -> "Dual / Multi"
                lower.contains("sub") -> "Subtitulado"
                lower.contains("eng") || lower.contains("🇺🇸") || lower.contains("🇬🇧") -> "Inglés"
                else -> "Audio Original"
            }
        }

        private fun qualityRank(badge: String): Int = when (badge) {
            "4K" -> 4
            "1080p" -> 3
            "720p" -> 2
            "HD" -> 1
            else -> 0
        }

        private fun formatLanguageLabel(code: String): String {
            val c = code.lowercase(Locale.ROOT)
            return when {
                c.contains("lat") || c == "es-mx" || c == "es-419" -> "Español Latino"
                c == "spa" || c.startsWith("es") -> "Español"
                c == "eng" || c.startsWith("en") -> "Inglés"
                c == "por" || c.startsWith("pt") -> "Português"
                else -> code.uppercase(Locale.ROOT)
            }
        }

        private fun buildMagnetUri(infoHash: String, displayName: String, sources: JSONArray?): String {
            return buildString {
                append("magnet:?xt=urn:btih:").append(infoHash.trim())
                if (displayName.isNotBlank()) {
                    append("&dn=").append(Uri.encode(displayName.take(80)))
                }
                if (sources != null) {
                    for (i in 0 until sources.length()) {
                        val s = sources.optString(i)
                        if (s.startsWith("tracker:")) {
                            append("&tr=").append(Uri.encode(s.removePrefix("tracker:")))
                        }
                    }
                }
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
