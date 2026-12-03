package com.zuekotv.app.data.backup

import com.zuekotv.app.data.local.CategoryPrefEntity
import com.zuekotv.app.data.local.PlaylistSourceEntity
import com.zuekotv.app.data.local.WatchProgressEntity
import com.zuekotv.app.data.local.ZuekoDao
import com.zuekotv.app.data.model.MediaType
import com.zuekotv.app.data.model.SourceType
import com.zuekotv.app.data.model.UserAgentPreset
import com.zuekotv.app.data.prefs.AppSettingsRepository
import com.zuekotv.app.data.prefs.AppSettingsState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject

class BackupManager(
    private val dao: ZuekoDao,
    private val settingsRepo: AppSettingsRepository
) {

    suspend fun exportBackupJson(): String = withContext(Dispatchers.IO) {
        val settings: AppSettingsState = settingsRepo.settingsFlow.first()
        val sources = dao.getAllSources()
        val favorites = dao.getFavoriteStreamKeys()
        val watchProgress = dao.getAllWatchProgress()
        val categoryPrefs = dao.getAllCategoryPrefs()

        val root = JSONObject()
        root.put("app", "ZUEKO TV")
        root.put("backupVersion", 1)
        root.put("exportedAt", System.currentTimeMillis())

        val settingsJson = JSONObject()
            .put("glassOpacity", settings.glassOpacity.toDouble())
            .put("backgroundDim", settings.backgroundDim.toDouble())
            .put("backgroundBlur", settings.backgroundBlur.toDouble())
            .put("presetWallpaper", settings.presetWallpaper.name)
            .put("enableRealBlurAndroid12", settings.enableRealBlurAndroid12)
            .put("parentalPinHash", settings.parentalPinHash)
            .put("autoSyncHours", settings.autoSyncHours)
        root.put("settings", settingsJson)

        val sourcesArr = JSONArray()
        for (s in sources) {
            sourcesArr.put(
                JSONObject()
                    .put("name", s.name)
                    .put("type", s.type.name)
                    .put("url", s.url)
                    .put("username", s.username)
                    .put("password", s.password)
                    .put("epgUrl", s.epgUrl)
                    .put("userAgentPreset", s.userAgentPreset.name)
                    .put("customUserAgent", s.customUserAgent)
                    .put("autoUpdateHours", s.autoUpdateHours)
                    .put("isParentalLocked", s.isParentalLocked)
                    .put("isEnabled", s.isEnabled)
                    .put("addonId", s.addonId)
                    .put("addonDescription", s.addonDescription)
            )
        }
        root.put("sources", sourcesArr)

        val favArr = JSONArray()
        favorites.forEach { favArr.put(it) }
        root.put("favoriteStreamKeys", favArr)

        val wpArr = JSONArray()
        for (wp in watchProgress) {
            wpArr.put(
                JSONObject()
                    .put("streamKey", wp.streamKey)
                    .put("title", wp.title)
                    .put("subtitle", wp.subtitle)
                    .put("seriesName", wp.seriesName)
                    .put("seasonNumber", wp.seasonNumber)
                    .put("episodeNumber", wp.episodeNumber)
                    .put("mediaType", wp.mediaType.name)
                    .put("streamUrl", wp.streamUrl)
                    .put("logoUrl", wp.logoUrl)
                    .put("userAgent", wp.userAgent)
                    .put("positionMs", wp.positionMs)
                    .put("durationMs", wp.durationMs)
                    .put("isCompleted", wp.isCompleted)
                    .put("updatedAt", wp.updatedAt)
            )
        }
        root.put("watchProgress", wpArr)

        val catArr = JSONArray()
        for (cp in categoryPrefs) {
            catArr.put(
                JSONObject()
                    .put("categoryKey", cp.categoryKey)
                    .put("mediaType", cp.mediaType.name)
                    .put("categoryName", cp.categoryName)
                    .put("isVisible", cp.isVisible)
                    .put("sortOrder", cp.sortOrder)
                    .put("isParentalLocked", cp.isParentalLocked)
            )
        }
        root.put("categoryPrefs", catArr)

        root.toString(2)
    }

    suspend fun importBackupJson(rawJson: String): Result<List<Long>> = withContext(Dispatchers.IO) {
        runCatching {
            val root = JSONObject(rawJson)

            root.optJSONObject("settings")?.let { s ->
                settingsRepo.restoreFromBackup(
                    glassOpacity = s.optDouble("glassOpacity", 0.18).toFloat(),
                    backgroundDim = s.optDouble("backgroundDim", 0.56).toFloat(),
                    backgroundBlur = s.optDouble("backgroundBlur", 0.0).toFloat(),
                    presetWallpaper = s.optString("presetWallpaper", "COSMIC_NEBULA"),
                    enableRealBlur = s.optBoolean("enableRealBlurAndroid12", true),
                    parentalPinHash = s.optString("parentalPinHash", ""),
                    autoSyncHours = s.optInt("autoSyncHours", 12)
                )
            }

            val existingUrls = dao.getAllSources().map { "${it.type.name}|${it.url}|${it.username}" }.toHashSet()
            val newlyInsertedIds = ArrayList<Long>()

            val sourcesArr = root.optJSONArray("sources") ?: JSONArray()
            for (i in 0 until sourcesArr.length()) {
                val s = sourcesArr.optJSONObject(i) ?: continue
                val type = runCatching { SourceType.valueOf(s.optString("type")) }
                    .getOrDefault(SourceType.M3U_URL)
                val url = s.optString("url")
                val username = s.optString("username")
                val sig = "${type.name}|$url|$username"
                if (url.isNotBlank() && !existingUrls.contains(sig)) {
                    val id = dao.insertSource(
                        PlaylistSourceEntity(
                            name = s.optString("name", "Fuente Restaurada"),
                            type = type,
                            url = url,
                            username = username,
                            password = s.optString("password"),
                            epgUrl = s.optString("epgUrl"),
                            userAgentPreset = runCatching { UserAgentPreset.valueOf(s.optString("userAgentPreset")) }
                                .getOrDefault(UserAgentPreset.DEFAULT),
                            customUserAgent = s.optString("customUserAgent"),
                            autoUpdateHours = s.optInt("autoUpdateHours", 12),
                            isParentalLocked = s.optBoolean("isParentalLocked", false),
                            isEnabled = s.optBoolean("isEnabled", true),
                            addonId = s.optString("addonId"),
                            addonDescription = s.optString("addonDescription")
                        )
                    )
                    newlyInsertedIds.add(id)
                }
            }

            val wpArr = root.optJSONArray("watchProgress") ?: JSONArray()
            val wpList = ArrayList<WatchProgressEntity>(wpArr.length())
            for (i in 0 until wpArr.length()) {
                val w = wpArr.optJSONObject(i) ?: continue
                val key = w.optString("streamKey")
                if (key.isBlank()) continue
                wpList.add(
                    WatchProgressEntity(
                        streamKey = key,
                        title = w.optString("title"),
                        subtitle = w.optString("subtitle"),
                        seriesName = w.optString("seriesName"),
                        seasonNumber = w.optInt("seasonNumber", 0),
                        episodeNumber = w.optInt("episodeNumber", 0),
                        mediaType = runCatching { MediaType.valueOf(w.optString("mediaType")) }
                            .getOrDefault(MediaType.MOVIE),
                        streamUrl = w.optString("streamUrl"),
                        logoUrl = w.optString("logoUrl"),
                        userAgent = w.optString("userAgent", UserAgentPreset.DEFAULT.agentString),
                        positionMs = w.optLong("positionMs", 0L),
                        durationMs = w.optLong("durationMs", 0L),
                        isCompleted = w.optBoolean("isCompleted", false),
                        updatedAt = w.optLong("updatedAt", System.currentTimeMillis())
                    )
                )
            }
            if (wpList.isNotEmpty()) dao.upsertWatchProgressList(wpList)

            val catArr = root.optJSONArray("categoryPrefs") ?: JSONArray()
            val catList = ArrayList<CategoryPrefEntity>(catArr.length())
            for (i in 0 until catArr.length()) {
                val c = catArr.optJSONObject(i) ?: continue
                val key = c.optString("categoryKey")
                if (key.isBlank()) continue
                catList.add(
                    CategoryPrefEntity(
                        categoryKey = key,
                        mediaType = runCatching { MediaType.valueOf(c.optString("mediaType")) }
                            .getOrDefault(MediaType.LIVE),
                        categoryName = c.optString("categoryName"),
                        isVisible = c.optBoolean("isVisible", true),
                        sortOrder = c.optInt("sortOrder", 0),
                        isParentalLocked = c.optBoolean("isParentalLocked", false)
                    )
                )
            }
            if (catList.isNotEmpty()) dao.upsertCategoryPrefs(catList)

            newlyInsertedIds
        }
    }
}
