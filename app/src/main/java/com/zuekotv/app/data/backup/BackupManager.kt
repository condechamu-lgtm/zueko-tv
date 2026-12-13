package com.zuekotv.app.data.backup

import com.zuekotv.app.data.local.CategoryPrefEntity
import com.zuekotv.app.data.local.PlaylistSourceEntity
import com.zuekotv.app.data.local.VodAddonEntity
import com.zuekotv.app.data.local.VodWatchlistEntity
import com.zuekotv.app.data.local.WatchProgressEntity
import com.zuekotv.app.data.local.WeeklyPlanItemEntity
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

data class PortableBackupSnapshot(
    val settings: AppSettingsState,
    val includeGroqKey: Boolean = false,
    val sources: List<PlaylistSourceEntity> = emptyList(),
    val vodAddons: List<VodAddonEntity> = emptyList(),
    val vodWatchlist: List<VodWatchlistEntity> = emptyList(),
    val weeklyPlanItems: List<WeeklyPlanItemEntity> = emptyList(),
    val favoriteStreamKeys: List<String> = emptyList(),
    val multiBlockFavoriteKeys: Set<String> = emptySet(),
    val watchProgress: List<WatchProgressEntity> = emptyList(),
    val categoryPrefs: List<CategoryPrefEntity> = emptyList()
)

class BackupManager(
    private val dao: ZuekoDao,
    private val settingsRepo: AppSettingsRepository
) {

    suspend fun exportBackupJson(
        includeGroqApiKey: Boolean = false,
        extraMultiBlockFavorites: Set<String> = emptySet()
    ): String = withContext(Dispatchers.IO) {
        val snapshot = PortableBackupSnapshot(
            settings = settingsRepo.settingsFlow.first(),
            includeGroqKey = includeGroqApiKey,
            sources = dao.getAllSources(),
            vodAddons = dao.getAllVodAddons(),
            vodWatchlist = dao.getAllVodWatchlist(),
            weeklyPlanItems = dao.getAllWeeklyPlanItems(),
            favoriteStreamKeys = dao.getFavoriteStreamKeys(),
            multiBlockFavoriteKeys = extraMultiBlockFavorites,
            watchProgress = dao.getAllWatchProgress(),
            categoryPrefs = dao.getAllCategoryPrefs()
        )
        encodePortableSnapshotJson(snapshot)
    }

    suspend fun importBackupJson(rawJson: String): Result<List<Long>> = withContext(Dispatchers.IO) {
        runCatching {
            val parsed = parsePortableSnapshotJson(rawJson)
            val s = parsed.settings
            val root = JSONObject(rawJson)
            val settingsObj = root.optJSONObject("settings")
            val importedGroqKey = if (settingsObj != null && settingsObj.has("groqApiKey")) {
                settingsObj.optString("groqApiKey").trim()
            } else null

            if (settingsObj != null) {
                settingsRepo.restoreFromBackup(
                    deviceUiMode = settingsObj.optString("deviceUiMode", s.deviceUiMode.name),
                    cineOnlyMode = s.cineOnlyMode,
                    hideBaseCatalog = s.hideBaseCatalog,
                    bufferProfile = s.bufferProfile.name,
                    torrentMaxPeers = s.torrentMaxPeers,
                    torrentMaxCacheMb = s.torrentMaxCacheMb,
                    turboTvModeEnabled = s.turboTvModeEnabled,
                    voiceBoostEnabled = s.voiceBoostEnabled,
                    preferredAudioLang = s.preferredAudioLang.name,
                    preferredSubtitleLang = s.preferredSubtitleLang.name,
                    subtitleSize = s.subtitleSize.name,
                    subtitleColor = s.subtitleColor.name,
                    subtitleBg = s.subtitleBg.name,
                    tmdbApiKey = s.tmdbApiKey,
                    glassOpacity = s.glassOpacity,
                    backgroundDim = s.backgroundDim,
                    backgroundBlur = s.backgroundBlur,
                    presetWallpaper = s.presetWallpaper.name,
                    bundledWallpaper = s.bundledWallpaper.name,
                    randomWallpaperEnabled = s.randomWallpaperEnabled,
                    randomWallpaperInterval = s.randomWallpaperInterval.name,
                    excludedWallpaperKeys = s.excludedWallpaperKeys,
                    dynamicAccentEnabled = s.dynamicAccentEnabled,
                    enableRealBlur = s.enableRealBlurAndroid12,
                    parentalPinHash = s.parentalPinHash,
                    groqEnabled = s.groqEnabled,
                    groqApiKey = importedGroqKey,
                    groqModel = s.groqModel,
                    groqVoiceWhisperEnabled = s.groqVoiceWhisperEnabled,
                    groqAutoTranslateSynopsis = s.groqAutoTranslateSynopsis,
                    groqSmartSearchEnabled = s.groqSmartSearchEnabled,
                    groqStreamAssistantEnabled = s.groqStreamAssistantEnabled,
                    autoPlayBestUrlAi = s.autoPlayBestUrlAi,
                    autoSyncHours = s.autoSyncHours,
                    homeVisualStyleMode = s.homeVisualStyleMode.name,
                    useGlobalFixedWallpaper = s.useGlobalFixedWallpaper,
                    perStyleWallpaperBindingsJson = s.perStyleWallpaperBindingsJson,
                    wallpaperTransformsJson = s.wallpaperTransformsJson,
                    externalPremiumM3uUrls = s.externalPremiumM3uUrls.joinToString("\n")
                )
            }

            val existingUrls = dao.getAllSources().map { "${it.type.name}|${it.url}" }.toHashSet()
            val newlyInsertedIds = ArrayList<Long>()

            for (src in parsed.sources) {
                val sig = "${src.type.name}|${src.url}"
                if (src.url.isNotBlank() && !existingUrls.contains(sig)) {
                    val id = dao.insertSource(src.copy(id = 0L))
                    newlyInsertedIds.add(id)
                    existingUrls.add(sig)
                }
            }

            for (addon in parsed.vodAddons) {
                if (addon.manifestUrl.isNotBlank()) {
                    dao.upsertVodAddon(addon.copy(id = 0L))
                }
            }

            if (parsed.vodWatchlist.isNotEmpty()) {
                dao.upsertVodWatchlistList(parsed.vodWatchlist)
            }

            for (weekly in parsed.weeklyPlanItems) {
                if (weekly.itemKey.isNotBlank()) {
                    dao.upsertWeeklyPlanItem(weekly)
                }
            }

            for (favKey in parsed.favoriteStreamKeys) {
                if (favKey.isNotBlank()) {
                    runCatching { dao.setFavorite(favKey, true) }
                }
            }

            if (parsed.watchProgress.isNotEmpty()) {
                dao.upsertWatchProgressList(parsed.watchProgress)
            }

            if (parsed.categoryPrefs.isNotEmpty()) {
                dao.upsertCategoryPrefs(parsed.categoryPrefs)
            }

            newlyInsertedIds
        }
    }

    companion object {
        const val DEFAULT_BACKUP_FILENAME = "zueko-backup.json"
        const val CURRENT_BACKUP_VERSION = 7

        fun encodePortableSnapshotJson(snapshot: PortableBackupSnapshot): String {
            val settings = snapshot.settings
            val root = JSONObject()
            root.put("app", "ZUEKO TV")
            root.put("backupName", DEFAULT_BACKUP_FILENAME)
            root.put("backupVersion", CURRENT_BACKUP_VERSION)
            root.put("exportedAt", System.currentTimeMillis())

            val excludedArr = JSONArray()
            settings.excludedWallpaperKeys.forEach { if (it.isNotBlank()) excludedArr.put(it) }

            val extPremArr = JSONArray()
            settings.externalPremiumM3uUrls.forEach { if (it.isNotBlank()) extPremArr.put(it) }

            val settingsJson = JSONObject()
                .put("deviceUiMode", settings.deviceUiMode.name)
                .put("cineOnlyMode", settings.cineOnlyMode)
                .put("hideBaseCatalog", settings.hideBaseCatalog)
                .put("bufferProfile", settings.bufferProfile.name)
                .put("torrentMaxPeers", settings.torrentMaxPeers)
                .put("torrentMaxCacheMb", settings.torrentMaxCacheMb)
                .put("turboTvModeEnabled", settings.turboTvModeEnabled)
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
                .put("excludedWallpaperKeys", excludedArr)
                .put("dynamicAccentEnabled", settings.dynamicAccentEnabled)
                .put("enableRealBlurAndroid12", settings.enableRealBlurAndroid12)
                .put("parentalPinHash", settings.parentalPinHash)
                .put("groqEnabled", settings.groqEnabled)
                .put("groqModel", settings.groqModel)
                .put("groqVoiceWhisperEnabled", settings.groqVoiceWhisperEnabled)
                .put("groqAutoTranslateSynopsis", settings.groqAutoTranslateSynopsis)
                .put("groqSmartSearchEnabled", settings.groqSmartSearchEnabled)
                .put("groqStreamAssistantEnabled", settings.groqStreamAssistantEnabled)
                .put("autoPlayBestUrlAi", settings.autoPlayBestUrlAi)
                .put("autoSyncHours", settings.autoSyncHours)
                .put("homeVisualStyleMode", settings.homeVisualStyleMode.name)
                .put("useGlobalFixedWallpaper", settings.useGlobalFixedWallpaper)
                .put("perStyleWallpaperBindingsJson", settings.perStyleWallpaperBindingsJson)
                .put("wallpaperTransformsJson", settings.wallpaperTransformsJson)
                .put("externalPremiumM3uUrls", extPremArr)
            if (snapshot.includeGroqKey && settings.groqApiKey.isNotBlank()) {
                settingsJson.put("groqApiKey", settings.groqApiKey)
            }
            root.put("settings", settingsJson)

            val sourcesArr = JSONArray()
            for (s in snapshot.sources) {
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
            for (a in snapshot.vodAddons) {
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
            for (wl in snapshot.vodWatchlist) {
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

            val weeklyArr = JSONArray()
            for (wpItem in snapshot.weeklyPlanItems) {
                weeklyArr.put(
                    JSONObject()
                        .put("itemKey", wpItem.itemKey)
                        .put("imdbId", wpItem.imdbId)
                        .put("rawType", wpItem.rawType)
                        .put("sourceAddonId", wpItem.sourceAddonId)
                        .put("mediaType", wpItem.mediaType.name)
                        .put("title", wpItem.title)
                        .put("posterUrl", wpItem.posterUrl)
                        .put("backdropUrl", wpItem.backdropUrl)
                        .put("year", wpItem.year)
                        .put("rating", wpItem.rating)
                        .put("genres", wpItem.genres)
                        .put("priorityTier", wpItem.priorityTier)
                        .put("knownEpisodeCount", wpItem.knownEpisodeCount)
                        .put("hasNewEpisodeBadge", wpItem.hasNewEpisodeBadge)
                        .put("addedAt", wpItem.addedAt)
                )
            }
            root.put("weeklyPlanItems", weeklyArr)

            val favArr = JSONArray()
            snapshot.favoriteStreamKeys.forEach { favArr.put(it) }
            root.put("favoriteStreamKeys", favArr)

            val multiFavArr = JSONArray()
            snapshot.multiBlockFavoriteKeys.forEach { if (it.isNotBlank()) multiFavArr.put(it) }
            root.put("multiBlockFavoriteKeys", multiFavArr)

            val wpArr = JSONArray()
            for (wp in snapshot.watchProgress) {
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
            for (cp in snapshot.categoryPrefs) {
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

            return root.toString(2)
        }

        fun parsePortableSnapshotJson(rawJson: String): PortableBackupSnapshot {
            val root = JSONObject(rawJson)
            val s = root.optJSONObject("settings")
            val parsedSettings = if (s != null) {
                val excludedSet = LinkedHashSet<String>()
                val exArr = s.optJSONArray("excludedWallpaperKeys")
                if (exArr != null) {
                    for (i in 0 until exArr.length()) {
                        val k = exArr.optString(i).trim()
                        if (k.isNotBlank()) excludedSet.add(k)
                    }
                }
                val parsedTransformsJson = run {
                    val rawTransforms = s.optString("wallpaperTransformsJson", "")
                    val decoded = com.zuekotv.app.data.model.WallpaperTransformConfig.decodeMap(rawTransforms)
                    if (decoded.isNotEmpty()) {
                        com.zuekotv.app.data.model.WallpaperTransformConfig.encodeMap(decoded)
                    } else ""
                }
                val parsedBindingsJson = run {
                    val rawBindings = s.optString("perStyleWallpaperBindingsJson", "")
                    val decoded = com.zuekotv.app.data.model.StyleWallpaperBinding.decodeMap(rawBindings)
                    if (decoded.isNotEmpty()) {
                        com.zuekotv.app.data.model.StyleWallpaperBinding.encodeMap(decoded)
                    } else ""
                }
                AppSettingsState(
                    isLoaded = true,
                    deviceUiMode = runCatching { com.zuekotv.app.data.model.DeviceUiMode.valueOf(s.optString("deviceUiMode")) }
                        .getOrDefault(com.zuekotv.app.data.model.DeviceUiMode.UNSET),
                    cineOnlyMode = s.optBoolean("cineOnlyMode", false),
                    hideBaseCatalog = s.optBoolean("hideBaseCatalog", false),
                    bufferProfile = runCatching { com.zuekotv.app.data.model.BufferProfile.valueOf(s.optString("bufferProfile")) }
                        .getOrDefault(com.zuekotv.app.data.model.BufferProfile.TURBO_INSTANT),
                    torrentMaxPeers = s.optInt("torrentMaxPeers", 45),
                    torrentMaxCacheMb = s.optInt("torrentMaxCacheMb", 512).coerceIn(256, 2048),
                    turboTvModeEnabled = s.optBoolean("turboTvModeEnabled", true),
                    voiceBoostEnabled = s.optBoolean("voiceBoostEnabled", false),
                    preferredAudioLang = runCatching { com.zuekotv.app.data.model.PreferredAudioLang.valueOf(s.optString("preferredAudioLang")) }
                        .getOrDefault(com.zuekotv.app.data.model.PreferredAudioLang.LATINO_ES),
                    preferredSubtitleLang = runCatching { com.zuekotv.app.data.model.PreferredSubtitleLang.valueOf(s.optString("preferredSubtitleLang")) }
                        .getOrDefault(com.zuekotv.app.data.model.PreferredSubtitleLang.SPANISH),
                    subtitleSize = runCatching { com.zuekotv.app.data.model.SubtitleSizeOption.valueOf(s.optString("subtitleSize")) }
                        .getOrDefault(com.zuekotv.app.data.model.SubtitleSizeOption.NORMAL),
                    subtitleColor = runCatching { com.zuekotv.app.data.model.SubtitleColorOption.valueOf(s.optString("subtitleColor")) }
                        .getOrDefault(com.zuekotv.app.data.model.SubtitleColorOption.WHITE),
                    subtitleBg = runCatching { com.zuekotv.app.data.model.SubtitleBgOption.valueOf(s.optString("subtitleBg")) }
                        .getOrDefault(com.zuekotv.app.data.model.SubtitleBgOption.DARK),
                    tmdbApiKey = s.optString("tmdbApiKey", ""),
                    glassOpacity = s.optDouble("glassOpacity", 0.22).toFloat(),
                    backgroundDim = s.optDouble("backgroundDim", 0.15).toFloat(),
                    backgroundBlur = s.optDouble("backgroundBlur", 0.0).toFloat(),
                    presetWallpaper = runCatching { com.zuekotv.app.data.model.PresetWallpaper.valueOf(s.optString("presetWallpaper")) }
                        .getOrDefault(com.zuekotv.app.data.model.PresetWallpaper.COSMIC_NEBULA),
                    bundledWallpaper = runCatching { com.zuekotv.app.data.model.BundledWallpaper.valueOf(s.optString("bundledWallpaper")) }
                        .getOrDefault(com.zuekotv.app.data.model.BundledWallpaper.PACK_01),
                    randomWallpaperEnabled = s.optBoolean("randomWallpaperEnabled", false),
                    randomWallpaperInterval = runCatching { com.zuekotv.app.data.model.RandomWallpaperInterval.valueOf(s.optString("randomWallpaperInterval")) }
                        .getOrDefault(com.zuekotv.app.data.model.RandomWallpaperInterval.EVERY_1_MIN),
                    excludedWallpaperKeys = excludedSet,
                    dynamicAccentEnabled = s.optBoolean("dynamicAccentEnabled", true),
                    enableRealBlurAndroid12 = s.optBoolean("enableRealBlurAndroid12", true),
                    parentalPinHash = s.optString("parentalPinHash", ""),
                    groqEnabled = s.optBoolean("groqEnabled", true),
                    groqApiKey = s.optString("groqApiKey", ""),
                    groqModel = s.optString("groqModel", AppSettingsState.DEFAULT_GROQ_MODEL).ifBlank { AppSettingsState.DEFAULT_GROQ_MODEL },
                    groqVoiceWhisperEnabled = s.optBoolean("groqVoiceWhisperEnabled", true),
                    groqAutoTranslateSynopsis = s.optBoolean("groqAutoTranslateSynopsis", true),
                    groqSmartSearchEnabled = s.optBoolean("groqSmartSearchEnabled", true),
                    groqStreamAssistantEnabled = s.optBoolean("groqStreamAssistantEnabled", true),
                    autoPlayBestUrlAi = s.optBoolean("autoPlayBestUrlAi", false),
                    autoSyncHours = s.optInt("autoSyncHours", 12),
                    homeVisualStyleMode = runCatching {
                        com.zuekotv.app.data.model.HomeVisualStyleMode.valueOf(s.optString("homeVisualStyleMode"))
                    }.getOrDefault(com.zuekotv.app.data.model.HomeVisualStyleMode.HYBRID_ORBIT_WAVES),
                    useGlobalFixedWallpaper = s.optBoolean("useGlobalFixedWallpaper", false),
                    perStyleWallpaperBindingsJson = parsedBindingsJson,
                    wallpaperTransformsJson = parsedTransformsJson,
                    externalPremiumM3uUrls = run {
                        val arr = s.optJSONArray("externalPremiumM3uUrls")
                        if (arr != null) {
                            val list = ArrayList<String>(arr.length())
                            for (i in 0 until arr.length()) {
                                val u = arr.optString(i).trim()
                                if (u.startsWith("http", ignoreCase = true)) list.add(u)
                            }
                            list.distinct()
                        } else {
                            s.optString("externalPremiumM3uUrls", "")
                                .split("\n")
                                .map { it.trim() }
                                .filter { it.startsWith("http", ignoreCase = true) }
                                .distinct()
                        }
                    }
                )
            } else {
                AppSettingsState()
            }

            val sourcesArr = root.optJSONArray("sources") ?: JSONArray()
            val sourcesList = ArrayList<PlaylistSourceEntity>(sourcesArr.length())
            for (i in 0 until sourcesArr.length()) {
                val src = sourcesArr.optJSONObject(i) ?: continue
                val typeStr = src.optString("type")
                val type = SourceType.entries.firstOrNull { it.name == typeStr } ?: SourceType.M3U_URL
                val url = src.optString("url")
                if (url.isBlank()) continue
                sourcesList.add(
                    PlaylistSourceEntity(
                        name = src.optString("name", "Lista M3U Restaurada"),
                        type = type,
                        url = url,
                        epgUrl = src.optString("epgUrl"),
                        userAgentPreset = runCatching { UserAgentPreset.valueOf(src.optString("userAgentPreset")) }
                            .getOrDefault(UserAgentPreset.DEFAULT),
                        customUserAgent = src.optString("customUserAgent"),
                        autoUpdateHours = src.optInt("autoUpdateHours", 12),
                        isParentalLocked = src.optBoolean("isParentalLocked", false),
                        isEnabled = src.optBoolean("isEnabled", true)
                    )
                )
            }

            val addonsArr = root.optJSONArray("vodAddons") ?: JSONArray()
            val addonsList = ArrayList<VodAddonEntity>(addonsArr.length())
            for (i in 0 until addonsArr.length()) {
                val a = addonsArr.optJSONObject(i) ?: continue
                val manifestUrl = a.optString("manifestUrl")
                if (manifestUrl.isBlank()) continue
                addonsList.add(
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

            val weeklyArr = root.optJSONArray("weeklyPlanItems") ?: JSONArray()
            val weeklyList = ArrayList<WeeklyPlanItemEntity>(weeklyArr.length())
            for (i in 0 until weeklyArr.length()) {
                val wk = weeklyArr.optJSONObject(i) ?: continue
                val itemKey = wk.optString("itemKey").ifBlank { wk.optString("imdbId") }
                if (itemKey.isBlank()) continue
                weeklyList.add(
                    WeeklyPlanItemEntity(
                        itemKey = itemKey,
                        imdbId = wk.optString("imdbId"),
                        rawType = wk.optString("rawType"),
                        sourceAddonId = wk.optLong("sourceAddonId", 0L),
                        mediaType = runCatching { MediaType.valueOf(wk.optString("mediaType")) }
                            .getOrDefault(MediaType.MOVIE),
                        title = wk.optString("title"),
                        posterUrl = wk.optString("posterUrl"),
                        backdropUrl = wk.optString("backdropUrl"),
                        year = wk.optString("year"),
                        rating = wk.optString("rating"),
                        genres = wk.optString("genres"),
                        priorityTier = wk.optString("priorityTier", "THIS_WEEK"),
                        knownEpisodeCount = wk.optInt("knownEpisodeCount", 0),
                        hasNewEpisodeBadge = wk.optBoolean("hasNewEpisodeBadge", false),
                        addedAt = wk.optLong("addedAt", System.currentTimeMillis())
                    )
                )
            }

            val favArr = root.optJSONArray("favoriteStreamKeys") ?: JSONArray()
            val favKeys = ArrayList<String>(favArr.length())
            for (i in 0 until favArr.length()) {
                val k = favArr.optString(i).trim()
                if (k.isNotBlank()) favKeys.add(k)
            }

            val multiFavArr = root.optJSONArray("multiBlockFavoriteKeys") ?: JSONArray()
            val multiFavSet = LinkedHashSet<String>()
            for (i in 0 until multiFavArr.length()) {
                val k = multiFavArr.optString(i).trim()
                if (k.isNotBlank()) multiFavSet.add(k)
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

            return PortableBackupSnapshot(
                settings = parsedSettings,
                includeGroqKey = s?.has("groqApiKey") == true,
                sources = sourcesList,
                vodAddons = addonsList,
                vodWatchlist = wlList,
                weeklyPlanItems = weeklyList,
                favoriteStreamKeys = favKeys,
                multiBlockFavoriteKeys = multiFavSet,
                watchProgress = wpList,
                categoryPrefs = catList
            )
        }
    }
}
