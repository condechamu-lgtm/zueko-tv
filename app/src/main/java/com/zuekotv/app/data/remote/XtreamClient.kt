package com.zuekotv.app.data.remote

import com.zuekotv.app.data.local.MediaItemEntity
import com.zuekotv.app.data.local.PlaylistSourceEntity
import com.zuekotv.app.data.model.MediaType
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONArray
import org.json.JSONObject
import java.net.URLEncoder

class XtreamClient(private val httpClient: OkHttpClient) {

    fun normalizeServerUrl(url: String): String {
        val trimmed = url.trim().trimEnd('/')
        return if (trimmed.startsWith("http://", ignoreCase = true) ||
            trimmed.startsWith("https://", ignoreCase = true)
        ) {
            trimmed
        } else {
            "http://$trimmed"
        }
    }

    fun buildXmlTvUrl(source: PlaylistSourceEntity): String {
        val base = normalizeServerUrl(source.url)
        val u = URLEncoder.encode(source.username, "UTF-8")
        val p = URLEncoder.encode(source.password, "UTF-8")
        return "$base/xmltv.php?username=$u&password=$p"
    }

    suspend fun syncXtreamCatalog(
        source: PlaylistSourceEntity,
        existingFavorites: Set<String>,
        existingDeadKeys: Set<String>,
        onBatch: suspend (List<MediaItemEntity>) -> Unit
    ): Int = withContext(Dispatchers.IO) {
        val base = normalizeServerUrl(source.url)
        val u = URLEncoder.encode(source.username, "UTF-8")
        val p = URLEncoder.encode(source.password, "UTF-8")
        val ua = source.resolvedUserAgent()
        val apiBase = "$base/player_api.php?username=$u&password=$p"

        var total = 0
        val batch = ArrayList<MediaItemEntity>(1000)

        suspend fun flushIfNeeded(force: Boolean = false) {
            if (batch.size >= 1000 || (force && batch.isNotEmpty())) {
                onBatch(ArrayList(batch))
                batch.clear()
            }
        }

        // 1. Live TV Categories + Streams
        val liveCats = fetchCategoryMap("$apiBase&action=get_live_categories", ua)
        val liveStreams = fetchJsonArray("$apiBase&action=get_live_streams", ua)
        for (i in 0 until liveStreams.length()) {
            val obj = liveStreams.optJSONObject(i) ?: continue
            val streamId = obj.optString("stream_id")
            if (streamId.isBlank()) continue
            val name = obj.optString("name", "Canal $streamId")
            val catId = obj.optString("category_id")
            val category = liveCats[catId] ?: "TV en Vivo"
            val icon = obj.optString("stream_icon")
            val epgId = obj.optString("epg_channel_id")
            val streamUrl = "$base/live/${source.username}/${source.password}/$streamId.m3u8"
            val key = "xt_live_${source.id}_$streamId"

            batch.add(
                MediaItemEntity(
                    streamKey = key,
                    sourceId = source.id,
                    title = name,
                    cleanTitle = name,
                    mediaType = MediaType.LIVE,
                    category = category,
                    streamUrl = streamUrl,
                    logoUrl = icon,
                    epgChannelId = epgId,
                    userAgent = ua,
                    isFavorite = existingFavorites.contains(key),
                    isDeadSignal = existingDeadKeys.contains(key)
                )
            )
            total++
            flushIfNeeded()
        }

        // 2. VOD Categories + Streams
        val vodCats = fetchCategoryMap("$apiBase&action=get_vod_categories", ua)
        val vodStreams = fetchJsonArray("$apiBase&action=get_vod_streams", ua)
        for (i in 0 until vodStreams.length()) {
            val obj = vodStreams.optJSONObject(i) ?: continue
            val streamId = obj.optString("stream_id")
            if (streamId.isBlank()) continue
            val name = obj.optString("name", "Película $streamId")
            val catId = obj.optString("category_id")
            val category = vodCats[catId] ?: "Películas"
            val icon = obj.optString("stream_icon")
            val ext = obj.optString("container_extension", "mp4").ifBlank { "mp4" }
            val rating = obj.optString("rating").takeIf { it != "0" }.orEmpty()
            val streamUrl = "$base/movie/${source.username}/${source.password}/$streamId.$ext"
            val key = "xt_vod_${source.id}_$streamId"

            batch.add(
                MediaItemEntity(
                    streamKey = key,
                    sourceId = source.id,
                    title = name,
                    cleanTitle = name,
                    mediaType = MediaType.MOVIE,
                    category = category,
                    streamUrl = streamUrl,
                    logoUrl = icon,
                    rating = rating,
                    userAgent = ua,
                    isFavorite = existingFavorites.contains(key),
                    isDeadSignal = existingDeadKeys.contains(key)
                )
            )
            total++
            flushIfNeeded()
        }

        // 3. Series Categories + Series Index
        val seriesCats = fetchCategoryMap("$apiBase&action=get_series_categories", ua)
        val seriesArr = fetchJsonArray("$apiBase&action=get_series", ua)
        for (i in 0 until seriesArr.length()) {
            val obj = seriesArr.optJSONObject(i) ?: continue
            val seriesId = obj.optString("series_id")
            if (seriesId.isBlank()) continue
            val name = obj.optString("name", "Serie $seriesId")
            val catId = obj.optString("category_id")
            val category = seriesCats[catId] ?: "Series"
            val cover = obj.optString("cover")
            val plot = obj.optString("plot")
            val genre = obj.optString("genre")
            val rating = obj.optString("rating").takeIf { it != "0" }.orEmpty()
            val key = "xt_series_${source.id}_$seriesId"

            batch.add(
                MediaItemEntity(
                    streamKey = key,
                    sourceId = source.id,
                    title = name,
                    cleanTitle = name,
                    mediaType = MediaType.SERIES,
                    category = category,
                    streamUrl = "",
                    logoUrl = cover,
                    seriesName = name,
                    seasonNumber = 1,
                    episodeNumber = 0,
                    genre = genre,
                    rating = rating,
                    synopsis = plot,
                    userAgent = ua,
                    isFavorite = existingFavorites.contains(key),
                    xtreamSeriesId = seriesId
                )
            )
            total++
            flushIfNeeded()
        }

        flushIfNeeded(force = true)
        total
    }

    suspend fun fetchXtreamSeriesEpisodes(
        source: PlaylistSourceEntity,
        xtreamSeriesId: String,
        seriesName: String,
        fallbackPoster: String,
        category: String
    ): List<MediaItemEntity> = withContext(Dispatchers.IO) {
        val base = normalizeServerUrl(source.url)
        val u = URLEncoder.encode(source.username, "UTF-8")
        val p = URLEncoder.encode(source.password, "UTF-8")
        val ua = source.resolvedUserAgent()
        val url = "$base/player_api.php?username=$u&password=$p&action=get_series_info&series_id=$xtreamSeriesId"

        val body = executeGet(url, ua) ?: return@withContext emptyList()
        val root = runCatching { JSONObject(body) }.getOrNull() ?: return@withContext emptyList()
        val episodesObj = root.optJSONObject("episodes") ?: return@withContext emptyList()
        val infoObj = root.optJSONObject("info")
        val plot = infoObj?.optString("plot").orEmpty()

        val result = ArrayList<MediaItemEntity>()
        val seasonKeys = episodesObj.keys()
        while (seasonKeys.hasNext()) {
            val seasonKey = seasonKeys.next()
            val seasonNum = seasonKey.toIntOrNull() ?: 1
            val epArray = episodesObj.optJSONArray(seasonKey) ?: continue
            for (i in 0 until epArray.length()) {
                val epObj = epArray.optJSONObject(i) ?: continue
                val epId = epObj.optString("id")
                if (epId.isBlank()) continue
                val epNum = epObj.optInt("episode_num", i + 1)
                val epTitle = epObj.optString("title", "$seriesName - T$seasonNum E$epNum")
                val ext = epObj.optString("container_extension", "mp4").ifBlank { "mp4" }
                val epInfo = epObj.optJSONObject("info")
                val thumb = epInfo?.optString("movie_image").orEmpty().ifBlank { fallbackPoster }
                val epPlot = epInfo?.optString("plot").orEmpty().ifBlank { plot }
                val streamUrl = "$base/series/${source.username}/${source.password}/$epId.$ext"

                result.add(
                    MediaItemEntity(
                        streamKey = "xt_ep_${source.id}_$epId",
                        sourceId = source.id,
                        title = epTitle,
                        cleanTitle = epTitle,
                        mediaType = MediaType.SERIES,
                        category = category,
                        streamUrl = streamUrl,
                        logoUrl = thumb,
                        seriesName = seriesName,
                        seasonNumber = seasonNum,
                        episodeNumber = epNum,
                        synopsis = epPlot,
                        userAgent = ua,
                        xtreamSeriesId = xtreamSeriesId
                    )
                )
            }
        }
        result.sortedWith(compareBy({ it.seasonNumber }, { it.episodeNumber }))
    }

    private fun fetchCategoryMap(url: String, userAgent: String): Map<String, String> {
        val arr = fetchJsonArray(url, userAgent)
        val map = HashMap<String, String>(arr.length())
        for (i in 0 until arr.length()) {
            val obj = arr.optJSONObject(i) ?: continue
            val id = obj.optString("category_id")
            val name = obj.optString("category_name")
            if (id.isNotBlank() && name.isNotBlank()) {
                map[id] = name
            }
        }
        return map
    }

    private fun fetchJsonArray(url: String, userAgent: String): JSONArray {
        val body = executeGet(url, userAgent) ?: return JSONArray()
        return runCatching { JSONArray(body) }.getOrDefault(JSONArray())
    }

    private fun executeGet(url: String, userAgent: String): String? {
        val req = Request.Builder()
            .url(url)
            .header("User-Agent", userAgent)
            .build()
        return runCatching {
            httpClient.newCall(req).execute().use { resp ->
                if (resp.isSuccessful) resp.body?.string() else null
            }
        }.getOrNull()
    }
}
