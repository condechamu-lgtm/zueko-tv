package com.zuekotv.app.data.backup

import com.zuekotv.app.data.local.CategoryPrefEntity
import com.zuekotv.app.data.local.PlaylistSourceEntity
import com.zuekotv.app.data.local.VodAddonEntity
import com.zuekotv.app.data.local.VodWatchlistEntity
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

    suspend fun exportBackupJson(includeGroqApiKey: Boolean = false): String = withContext(Dispatchers.IO) {
        val settings: AppSettingsState = settingsRepo.settingsFlow.first()
        val sources = dao.getAllSources()
        val vodAddons = dao.getAllVodAddons()
        val vodWatchlist = dao.getAllVodWatchlist()
        val favorites = dao.getFavoriteStreamKeys()
        val watchProgress = dao.getAllWatchProgress()
        val categoryPrefs = dao.getAllCategoryPrefs()

        val root = JSONObject()
        root.put("app", "ZUEKO TV")
        root.put("backupVersion", 5)
        root.put("exportedAt", System.currentTimeMillis())

        val settingsJson = JSONObject()
            .put("deviceUiMode", settings.deviceUiMode.name)
            .put("cineOnlyMode", settings.cineOnlyMode)
            .put("hideBaseCatalog", settings.hideBaseCatalog)
            .put("bufferProfile", settings.bufferProfile.name)
            .put("torrentMaxPeers", settings.torrentMaxPeers)
            .put("voiceBoostEnabled", settings.voiceBoostEnabled)
            .put("preferredAudioLang", settings.preferredAudioLang.name)
            .put("preferredSubtitleLang", settings.preferredSubtitleLang.name)
            .put("subtitleSize", settings.subtitleSize.name)
            .put("subtitleColor", settings.subtitleColor.name)
            .put("subtitleBg", settings.subtitleBg.name)
            .put("tmdbApiKey", settings.tmdbApiKey)
            .put("glassOpacity", settings.glassOpacity.toDouble())
            .put("backgroundDim", settings.backgroundDim.toDouble())
            .put("backgroundBlur", settings.backgroundBlur.toDouble())
            .put("presetWallpaper", settings.presetWallpaper.name)
            .put("bundledWallpaper", settings.bundledWallpaper.name)
            .put("randomWallpaperEnabled", settings.randomWallpaperEnabled)
            .put("randomWallpaperInterval", settings.randomWallpaperInterval.name)
            .put("dynamicAccentEnabled", settings.dynamicAccentEnabled)
            .put("enableRealBlurAndroid12", settings.enableRealBlurAndroid12)
            .put("parentalPinHash", settings.parentalPinHash)
            .put("groqEnabled", settings.groqEnabled)
            .put("groqModel", settings.groqModel)
            .put("groqVoiceWhisperEnabled", settings.groqVoiceWhisperEnabled)
            .put("groqAutoTranslateSynopsis", settings.groqAutoTranslateSynopsis)
            .put("groqSmartSearchEnabled", settings.groqSmartSearchEnabled)
            .put("groqStreamAssistantEnabled", settings.groqStreamAssistantEnabled)
            .put("autoSyncHours", settings.autoSyncHours)
        if (includeGroqApiKey && settings.groqApiKey.isNotBlank()) {
            settingsJson.put("groqApiKey", settings.groqApiKey)
        }
        root.put("settings", settingsJson)

        val sourcesArr = JSONArray()
        for (s in sources) {
            sourcesArr.put(
                JSONObject()
                    .put("name", s.name)
                    .put("type", s.type.name)
                    .put("url", s.url)
                    .put("epgUrl", s.epgUrl)
                    .put("userAgentPreset", s.userAgentPreset.name)
                    .put("customUserAgent", s.customUserAgent)
                    .put("autoUpdateHours", s.autoUpdateHours)
                    .put("isParentalLocked", s.isParentalLocked)
                    .put("isEnabled", s.isEnabled)
            )
        }
        root.put("sources", sourcesArr)

        val addonsArr = JSONArray()
        for (a in vodAddons) {
            addonsArr.put(
                JSONObject()
                    .put("addonId", a.addonId)
                    .put("name", a.name)
                    .put("description", a.description)
                    .put("logoUrl", a.logoUrl)
                    .put("manifestUrl", a.manifestUrl)
                    .put("baseUrl", a.baseUrl)
                    .put("supportsStream", a.supportsStream)
                    .put("supportsSubtitles", a.supportsSubtitles)
                    .put("supportsCatalog", a.supportsCatalog)
                    .put("supportsMeta", a.supportsMeta)
                    .put("supportsConfigure", a.supportsConfigure)
                    .put("configurationRequired", a.configurationRequired)
                    .put("typesJson", a.typesJson)
                    .put("idPrefixesJson", a.idPrefixesJson)
                    .put("resourcesDetailJson", a.resourcesDetailJson)
                    .put("catalogSpecsJson", a.catalogSpecsJson)
                    .put("sortOrder", a.sortOrder)
                    .put("isEnabled", a.isEnabled)
            )
        }
        root.put("vodAddons", addonsArr)

        val wlArr = JSONArray()
        for (wl in vodWatchlist) {
            wlArr.put(
                JSONObject()
                    .put("imdbId", wl.imdbId)
                    .put("rawType", wl.rawType)
                    .put("sourceAddonId", wl.sourceAddonId)
                    .put("mediaType", wl.mediaType.name)
                    .put("title", wl.title)
                    .put("posterUrl", wl.posterUrl)
                    .put("backdropUrl", wl.backdropUrl)
                    .put("year", wl.year)
                    .put("rating", wl.rating)
                    .put("genre", wl.genre)
                    .put("synopsis", wl.synopsis)
                    .put("addedAt", wl.addedAt)
            )
        }
        root.put("vodWatchlist", wlArr)

        val favArr = JSONArray()
        favorites.forEach { favArr.put(it) }
        root.put("favoriteStreamKeys", favArr)

        val wpArr = JSONArray()
        for (wp in watchProgress) {
            wpArr.put(
                JSONObject()
                    .put("streamKey", wp.streamKey)
                    .put("imdbId", wp.imdbId)
                    .put("rawType", wp.rawType)
                    .put("sourceAddonId", wp.sourceAddonId)
                    .put("title", wp.title)
                    .put("subtitle", wp.subtitle)
                    .put("seriesName", wp.seriesName)
                    .put("seasonNumber", wp.seasonNumber)
                    .put("episodeNumber", wp.episodeNumber)
                    .put("mediaType", wp.mediaType.name)
                    .put("streamUrl", wp.streamUrl)
                    .put("logoUrl", wp.logoUrl)
                    .put("backdropUrl", wp.backdropUrl)
                    .put("addonName", wp.addonName)
                    .put("headersJson", wp.headersJson)
                    .put("userAgent", wp.userAgent)
                    .put("positionMs", wp.positionMs)
                    .put("durationMs", wp.durationMs)
                    .put("isCompleted", wp.isCompleted)
                    .put("isNextUp", wp.isNextUp)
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
                val importedGroqKey = if (s.has("groqApiKey")) s.optString("groqApiKey").trim() else null
                settingsRepo.restoreFromBackup(
                    deviceUiMode = s.optString("deviceUiMode", ""),
                    cineOnlyMode = s.optBoolean("cineOnlyMode", false),
                    hideBaseCatalog = s.optBoolean("hideBaseCatalog", false),
                    bufferProfile = s.optString("bufferProfile", ""),
                    torrentMaxPeers = s.optInt("torrentMaxPeers", 50),
                    voiceBoostEnabled = s.optBoolean("voiceBoostEnabled", false),
                    preferredAudioLang = s.optString("preferredAudioLang", ""),
                    preferredSubtitleLang = s.optString("preferredSubtitleLang", ""),
                    subtitleSize = s.optString("subtitleSize", ""),
                    subtitleColor = s.optString("subtitleColor", ""),
                    subtitleBg = s.optString("subtitleBg", ""),
                    tmdbApiKey = s.optString("tmdbApiKey", ""),
                    glassOpacity = s.optDouble("glassOpacity", 0.18).toFloat(),
                    backgroundDim = s.optDouble("backgroundDim", 0.56).toFloat(),
                    backgroundBlur = s.optDouble("backgroundBlur", 0.0).toFloat(),
                    presetWallpaper = s.optString("presetWallpaper", "COSMIC_NEBULA"),
                    bundledWallpaper = s.optString("bundledWallpaper", "WALLPAPER_01"),
                    randomWallpaperEnabled = s.optBoolean("randomWallpaperEnabled", false),
                    randomWallpaperInterval = s.optString("randomWallpaperInterval", ""),
                    dynamicAccentEnabled = s.optBoolean("dynamicAccentEnabled", true),
                    enableRealBlur = s.optBoolean("enableRealBlurAndroid12", true),
                    parentalPinHash = s.optString("parentalPinHash", ""),
                    groqEnabled = s.optBoolean("groqEnabled", true),
                    groqApiKey = importedGroqKey,
                    groqModel = s.optString("groqModel", ""),
                    groqVoiceWhisperEnabled = s.optBoolean("groqVoiceWhisperEnabled", true),
                    groqAutoTranslateSynopsis = s.optBoolean("groqAutoTranslateSynopsis", true),
                    groqSmartSearchEnabled = s.optBoolean("groqSmartSearchEnabled", true),
                    groqStreamAssistantEnabled = s.optBoolean("groqStreamAssistantEnabled", true),
                    autoSyncHours = s.optInt("autoSyncHours", 12)
                )
            }

            val existingUrls = dao.getAllSources().map { "${it.type.name}|${it.url}" }.toHashSet()
            val newlyInsertedIds = ArrayList<Long>()

            val sourcesArr = root.optJSONArray("sources") ?: JSONArray()
            for (i in 0 until sourcesArr.length()) {
                val s = sourcesArr.optJSONObject(i) ?: continue
                val typeStr = s.optString("type")
                val type = SourceType.entries.firstOrNull { it.name == typeStr } ?: continue
                val url = s.optString("url")
                val sig = "${type.name}|$url"
                if (url.isNotBlank() && !existingUrls.contains(sig)) {
                    val id = dao.insertSource(
                        PlaylistSourceEntity(
                            name = s.optString("name", "Lista M3U Restaurada"),
                            type = type,
                            url = url,
                            epgUrl = s.optString("epgUrl"),
                            userAgentPreset = runCatching { UserAgentPreset.valueOf(s.optString("userAgentPreset")) }
                                .getOrDefault(UserAgentPreset.DEFAULT),
                            customUserAgent = s.optString("customUserAgent"),
                            autoUpdateHours = s.optInt("autoUpdateHours", 12),
                            isParentalLocked = s.optBoolean("isParentalLocked", false),
                            isEnabled = s.optBoolean("isEnabled", true)
                        )
                    )
                    newlyInsertedIds.add(id)
                }
            }

            val addonsArr = root.optJSONArray("vodAddons") ?: JSONArray()
            for (i in 0 until addonsArr.length()) {
                val a = addonsArr.optJSONObject(i) ?: continue
                val manifestUrl = a.optString("manifestUrl")
                if (manifestUrl.isBlank()) continue
                dao.upsertVodAddon(
                    VodAddonEntity(
                        addonId = a.optString("addonId", manifestUrl),
                        name = a.optString("name", "Add-on VOD"),
                        description = a.optString("description"),
                        logoUrl = a.optString("logoUrl"),
                        manifestUrl = manifestUrl,
                        baseUrl = a.optString("baseUrl", manifestUrl.removeSuffix("/manifest.json")),
                        supportsStream = a.optBoolean("supportsStream", true),
                        supportsSubtitles = a.optBoolean("supportsSubtitles", false),
                        supportsCatalog = a.optBoolean("supportsCatalog", false),
                        supportsMeta = a.optBoolean("supportsMeta", false),
                        supportsConfigure = a.optBoolean("supportsConfigure", false),
                        configurationRequired = a.optBoolean("configurationRequired", false),
                        typesJson = a.optString("typesJson", "[]"),
                        idPrefixesJson = a.optString("idPrefixesJson", "[]"),
                        resourcesDetailJson = a.optString("resourcesDetailJson", "[]"),
                        catalogSpecsJson = a.optString("catalogSpecsJson", "[]"),
                        sortOrder = a.optInt("sortOrder", i),
                        isEnabled = a.optBoolean("isEnabled", true)
                    )
                )
            }

            val wlArr = root.optJSONArray("vodWatchlist") ?: JSONArray()
            val wlList = ArrayList<VodWatchlistEntity>(wlArr.length())
            for (i in 0 until wlArr.length()) {
                val w = wlArr.optJSONObject(i) ?: continue
                val imdbId = w.optString("imdbId")
                if (imdbId.isBlank()) continue
                wlList.add(
                    VodWatchlistEntity(
                        imdbId = imdbId,
                        rawType = w.optString("rawType"),
                        sourceAddonId = w.optLong("sourceAddonId", 0L),
                        mediaType = runCatching { MediaType.valueOf(w.optString("mediaType")) }
                            .getOrDefault(MediaType.MOVIE),
                        title = w.optString("title"),
                        posterUrl = w.optString("posterUrl"),
                        backdropUrl = w.optString("backdropUrl"),
                        year = w.optString("year"),
                        rating = w.optString("rating"),
                        genre = w.optString("genre"),
                        synopsis = w.optString("synopsis"),
                        addedAt = w.optLong("addedAt", System.currentTimeMillis())
                    )
                )
            }
            if (wlList.isNotEmpty()) dao.upsertVodWatchlistList(wlList)

            val wpArr = root.optJSONArray("watchProgress") ?: JSONArray()
            val wpList = ArrayList<WatchProgressEntity>(wpArr.length())
            for (i in 0 until wpArr.length()) {
                val w = wpArr.optJSONObject(i) ?: continue
                val key = w.optString("streamKey")
                if (key.isBlank()) continue
                wpList.add(
                    WatchProgressEntity(
                        streamKey = key,
                        imdbId = w.optString("imdbId"),
                        rawType = w.optString("rawType"),
                        sourceAddonId = w.optLong("sourceAddonId", 0L),
                        title = w.optString("title"),
                        subtitle = w.optString("subtitle"),
                        seriesName = w.optString("seriesName"),
                        seasonNumber = w.optInt("seasonNumber", 0),
                        episodeNumber = w.optInt("episodeNumber", 0),
                        mediaType = runCatching { MediaType.valueOf(w.optString("mediaType")) }
                            .getOrDefault(MediaType.MOVIE),
                        streamUrl = w.optString("streamUrl"),
                        logoUrl = w.optString("logoUrl"),
                        backdropUrl = w.optString("backdropUrl"),
                        addonName = w.optString("addonName"),
                        headersJson = w.optString("headersJson"),
                        userAgent = w.optString("userAgent", UserAgentPreset.DEFAULT.agentString),
                        positionMs = w.optLong("positionMs", 0L),
                        durationMs = w.optLong("durationMs", 0L),
                        isCompleted = w.optBoolean("isCompleted", false),
                        isNextUp = w.optBoolean("isNextUp", false),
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
