package com.zuekotv.app.data.stremio

import com.zuekotv.app.data.local.MediaItemEntity
import com.zuekotv.app.data.local.PlaylistSourceEntity
import com.zuekotv.app.data.model.MediaType
import com.zuekotv.app.data.model.StremioCatalogDef
import com.zuekotv.app.data.model.StremioDetailedMeta
import com.zuekotv.app.data.model.StremioEpisodeMeta
import com.zuekotv.app.data.model.StremioManifest
import com.zuekotv.app.data.model.StremioStream
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONArray
import org.json.JSONObject
import java.net.URLEncoder

class StremioAddonManager(private val httpClient: OkHttpClient) {

    fun normalizeManifestUrl(rawUrl: String): String {
        var cleaned = rawUrl.trim()
        if (cleaned.startsWith("stremio://", ignoreCase = true)) {
            cleaned = "https://" + cleaned.removePrefix("stremio://").removePrefix("STREMIO://")
        }
        if (!cleaned.startsWith("http://", ignoreCase = true) &&
            !cleaned.startsWith("https://", ignoreCase = true)
        ) {
            cleaned = "https://$cleaned"
        }
        if (!cleaned.substringBefore('?').endsWith("/manifest.json", ignoreCase = true)) {
            cleaned = cleaned.trimEnd('/') + "/manifest.json"
        }
        return cleaned
    }

    fun extractBaseUrl(manifestUrl: String): String {
        val noQuery = manifestUrl.substringBefore('?')
        return if (noQuery.endsWith("/manifest.json", ignoreCase = true)) {
            noQuery.dropLast("/manifest.json".length).trimEnd('/')
        } else {
            noQuery.trimEnd('/')
        }
    }

    suspend fun fetchManifest(rawUrl: String): StremioManifest = withContext(Dispatchers.IO) {
        val manifestUrl = normalizeManifestUrl(rawUrl)
        val baseUrl = extractBaseUrl(manifestUrl)
        val jsonStr = executeGet(manifestUrl)
            ?: throw IllegalStateException("No se pudo conectar al manifest del plugin Stremio")
        val obj = JSONObject(jsonStr)

        val id = obj.optString("id", baseUrl)
        val name = obj.optString("name", "Stremio Addon")
        val version = obj.optString("version", "1.0.0")
        val description = obj.optString("description", "")
        val logo = obj.optString("logo").takeIf { it.isNotBlank() }

        val types = jsonStringList(obj.optJSONArray("types"))
        val catalogsArr = obj.optJSONArray("catalogs") ?: JSONArray()
        val catalogs = ArrayList<StremioCatalogDef>(catalogsArr.length())
        for (i in 0 until catalogsArr.length()) {
            val c = catalogsArr.optJSONObject(i) ?: continue
            val cType = c.optString("type")
            val cId = c.optString("id")
            val cName = c.optString("name", cId)
            val genres = extractGenresFromCatalog(c)
            if (cType.isNotBlank() && cId.isNotBlank()) {
                catalogs.add(StremioCatalogDef(cType, cId, cName, genres))
            }
        }

        val resourcesArr = obj.optJSONArray("resources") ?: JSONArray()
        var supportsMeta = false
        var supportsStream = false
        for (i in 0 until resourcesArr.length()) {
            val item = resourcesArr.opt(i)
            val resName = when (item) {
                is String -> item
                is JSONObject -> item.optString("name")
                else -> ""
            }
            if (resName == "meta") supportsMeta = true
            if (resName == "stream") supportsStream = true
        }

        StremioManifest(
            id = id,
            name = name,
            version = version,
            description = description,
            logo = logo,
            baseUrl = baseUrl,
            manifestUrl = manifestUrl,
            types = types,
            catalogs = catalogs,
            supportsMeta = supportsMeta,
            supportsStream = supportsStream
        )
    }

    suspend fun syncAddonCatalogsToEntities(
        source: PlaylistSourceEntity,
        manifest: StremioManifest,
        existingFavorites: Set<String>
    ): List<MediaItemEntity> = withContext(Dispatchers.IO) {
        val results = LinkedHashMap<String, MediaItemEntity>()
        val targetCatalogs = manifest.catalogs.filter {
            it.type == "movie" || it.type == "series" || it.type == "tv"
        }.take(8)

        for (cat in targetCatalogs) {
            val encodedCatId = encodePathSegment(cat.id)
            val url = "${manifest.baseUrl}/catalog/${cat.type}/$encodedCatId.json"
            val body = executeGet(url) ?: continue
            val root = runCatching { JSONObject(body) }.getOrNull() ?: continue
            val metas = root.optJSONArray("metas") ?: continue

            for (i in 0 until metas.length()) {
                val m = metas.optJSONObject(i) ?: continue
                val metaId = m.optString("id")
                val title = m.optString("name")
                if (metaId.isBlank() || title.isBlank()) continue

                val mType = when (m.optString("type", cat.type)) {
                    "series" -> MediaType.SERIES
                    "tv" -> MediaType.LIVE
                    else -> MediaType.MOVIE
                }
                val poster = m.optString("poster")
                val background = m.optString("background")
                val desc = m.optString("description")
                val releaseInfo = m.optString("releaseInfo")
                val imdbRating = m.optString("imdbRating")
                val genres = jsonStringList(m.optJSONArray("genres")).joinToString(", ")
                val categoryLabel = cat.name.ifBlank { manifest.name }

                // Direct stream inside meta if provided (common for Stremio live TV addons)
                val directUrl = m.optJSONArray("streams")
                    ?.optJSONObject(0)
                    ?.optString("url")
                    .orEmpty()

                val key = "stremio_${source.id}_${cat.type}_$metaId"
                results[key] = MediaItemEntity(
                    streamKey = key,
                    sourceId = source.id,
                    title = title,
                    cleanTitle = title,
                    mediaType = mType,
                    category = categoryLabel,
                    streamUrl = directUrl,
                    logoUrl = poster,
                    backdropUrl = background,
                    seriesName = if (mType == MediaType.SERIES) title else "",
                    seasonNumber = if (mType == MediaType.SERIES) 1 else 0,
                    episodeNumber = 0,
                    genre = genres,
                    year = releaseInfo,
                    rating = imdbRating,
                    synopsis = desc,
                    userAgent = source.resolvedUserAgent(),
                    isFavorite = existingFavorites.contains(key),
                    stremioMetaId = metaId,
                    stremioType = cat.type
                )
            }
        }
        results.values.toList()
    }

    suspend fun fetchDetailedMeta(
        addonSources: List<PlaylistSourceEntity>,
        type: String,
        metaId: String
    ): StremioDetailedMeta? = withContext(Dispatchers.IO) {
        val encodedId = encodePathSegment(metaId)
        for (addon in addonSources) {
            val base = extractBaseUrl(normalizeManifestUrl(addon.url))
            val url = "$base/meta/$type/$encodedId.json"
            val body = executeGet(url) ?: continue
            val metaObj = runCatching { JSONObject(body).optJSONObject("meta") }.getOrNull() ?: continue

            val episodes = ArrayList<StremioEpisodeMeta>()
            val videos = metaObj.optJSONArray("videos")
            if (videos != null) {
                for (i in 0 until videos.length()) {
                    val v = videos.optJSONObject(i) ?: continue
                    val vId = v.optString("id")
                    val season = v.optInt("season", 1)
                    val episode = v.optInt("episode", v.optInt("number", i + 1))
                    if (vId.isNotBlank() && season > 0) {
                        episodes.add(
                            StremioEpisodeMeta(
                                videoId = vId,
                                season = season,
                                episode = episode,
                                title = v.optString("title", v.optString("name", "Episodio $episode")),
                                overview = v.optString("overview", v.optString("description", "")),
                                thumbnail = v.optString("thumbnail").takeIf { it.isNotBlank() },
                                released = v.optString("released").takeIf { it.isNotBlank() }
                            )
                        )
                    }
                }
            }

            return@withContext StremioDetailedMeta(
                id = metaObj.optString("id", metaId),
                type = type,
                name = metaObj.optString("name", ""),
                poster = metaObj.optString("poster").takeIf { it.isNotBlank() },
                background = metaObj.optString("background").takeIf { it.isNotBlank() },
                description = metaObj.optString("description", ""),
                releaseInfo = metaObj.optString("releaseInfo", ""),
                imdbRating = metaObj.optString("imdbRating", ""),
                genres = jsonStringList(metaObj.optJSONArray("genres")),
                episodes = episodes.sortedWith(compareBy({ it.season }, { it.episode }))
            )
        }
        null
    }

    suspend fun resolveStreamsFromAddons(
        addonSources: List<PlaylistSourceEntity>,
        type: String,
        videoId: String
    ): List<StremioStream> = coroutineScope {
        val encodedVideoId = encodePathSegment(videoId)
        addonSources.filter { it.isEnabled }.map { addon ->
            async(Dispatchers.IO) {
                val base = extractBaseUrl(normalizeManifestUrl(addon.url))
                val url = "$base/stream/$type/$encodedVideoId.json"
                val body = executeGet(url) ?: return@async emptyList()
                val arr = runCatching { JSONObject(body).optJSONArray("streams") }.getOrNull()
                    ?: return@async emptyList()

                val found = ArrayList<StremioStream>()
                for (i in 0 until arr.length()) {
                    val s = arr.optJSONObject(i) ?: continue
                    // Only direct HTTP / HLS (.m3u8) / MP4 / Debrid links (skip P2P infoHash-only torrents)
                    val directUrl = s.optString("url").trim()
                    if (!directUrl.startsWith("http://", ignoreCase = true) &&
                        !directUrl.startsWith("https://", ignoreCase = true)
                    ) {
                        continue
                    }

                    val headers = HashMap<String, String>()
                    val reqHeaders = s.optJSONObject("behaviorHints")
                        ?.optJSONObject("proxyHeaders")
                        ?.optJSONObject("request")
                    if (reqHeaders != null) {
                        val keys = reqHeaders.keys()
                        while (keys.hasNext()) {
                            val k = keys.next()
                            headers[k] = reqHeaders.optString(k)
                        }
                    }

                    val sName = s.optString("name", addon.name)
                    val sTitle = s.optString("description").ifBlank {
                        s.optString("title", "Stream directo HTTP/HLS")
                    }

                    found.add(
                        StremioStream(
                            addonName = addon.name,
                            name = sName,
                            title = sTitle,
                            url = directUrl,
                            headers = headers
                        )
                    )
                }
                found
            }
        }.awaitAll().flatten()
    }

    private fun extractGenresFromCatalog(catalogObj: JSONObject): List<String> {
        val direct = jsonStringList(catalogObj.optJSONArray("genres"))
        if (direct.isNotEmpty()) return direct
        val extra = catalogObj.optJSONArray("extra") ?: return emptyList()
        for (i in 0 until extra.length()) {
            val e = extra.optJSONObject(i) ?: continue
            if (e.optString("name") == "genre") {
                return jsonStringList(e.optJSONArray("options"))
            }
        }
        return emptyList()
    }

    private fun jsonStringList(arr: JSONArray?): List<String> {
        if (arr == null) return emptyList()
        val list = ArrayList<String>(arr.length())
        for (i in 0 until arr.length()) {
            val v = arr.optString(i)
            if (v.isNotBlank()) list.add(v)
        }
        return list
    }

    private fun encodePathSegment(raw: String): String {
        return URLEncoder.encode(raw, "UTF-8").replace("+", "%20")
    }

    private fun executeGet(url: String): String? {
        val req = Request.Builder()
            .url(url)
            .header("User-Agent", "ZuekoTV/1.0 (StremioHttpAddonClient)")
            .build()
        return runCatching {
            httpClient.newCall(req).execute().use { resp ->
                if (resp.isSuccessful) resp.body?.string() else null
            }
        }.getOrNull()
    }
}
