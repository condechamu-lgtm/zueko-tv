package com.zuekotv.app.data.prefs

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.zuekotv.app.data.model.BufferProfile
import com.zuekotv.app.data.model.BundledWallpaper
import com.zuekotv.app.data.model.ChannelViewMode
import com.zuekotv.app.data.model.DeviceUiMode
import com.zuekotv.app.data.model.PreferredAudioLang
import com.zuekotv.app.data.model.PreferredSubtitleLang
import com.zuekotv.app.data.model.PresetWallpaper
import com.zuekotv.app.data.model.RandomWallpaperInterval
import com.zuekotv.app.data.model.SubtitleBgOption
import com.zuekotv.app.data.model.SubtitleColorOption
import com.zuekotv.app.data.model.SubtitleSizeOption
import com.zuekotv.app.data.model.WeatherConditionKind
import com.zuekotv.app.data.model.WeatherInfo
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.security.MessageDigest

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "zueko_settings")

data class AppSettingsState(
    val isLoaded: Boolean = false,
    val deviceUiMode: DeviceUiMode = DeviceUiMode.UNSET,
    val turboTvModeEnabled: Boolean = true,
    val cineOnlyMode: Boolean = false,
    val hideBaseCatalog: Boolean = false,
    val channelViewMode: ChannelViewMode = ChannelViewMode.GRID,
    val directHttpOnlyAddons: Boolean = false,
    val bufferProfile: BufferProfile = BufferProfile.TURBO_INSTANT,
    val torrentMaxPeers: Int = 45,
    val torrentMaxCacheMb: Int = 200,
    val voiceBoostEnabled: Boolean = false,
    val preferredAudioLang: PreferredAudioLang = PreferredAudioLang.LATINO_ES,
    val preferredSubtitleLang: PreferredSubtitleLang = PreferredSubtitleLang.SPANISH,
    val subtitleSize: SubtitleSizeOption = SubtitleSizeOption.NORMAL,
    val subtitleColor: SubtitleColorOption = SubtitleColorOption.WHITE,
    val subtitleBg: SubtitleBgOption = SubtitleBgOption.DARK,
    val tmdbApiKey: String = "",
    val glassOpacity: Float = 0.22f,
    val backgroundDim: Float = 0.15f,
    val backgroundBlur: Float = 0.0f,
    val presetWallpaper: PresetWallpaper = PresetWallpaper.BUNDLED_IMAGE,
    val bundledWallpaper: BundledWallpaper = BundledWallpaper.PACK_01,
    val bundledBlurredPath: String = "",
    val customWallpaperPath: String = "",
    val customBlurredPath: String = "",
    val wallpaperTimestamp: Long = 0L,
    val randomWallpaperEnabled: Boolean = true,
    val randomWallpaperInterval: RandomWallpaperInterval = RandomWallpaperInterval.EVERY_1_MIN,
    val excludedWallpaperKeys: Set<String> = emptySet(),
    val activeProfileMood: String = "Equilibrado",
    val dynamicAccentEnabled: Boolean = true,
    val enableRealBlurAndroid12: Boolean = true,
    val parentalPinHash: String = "",
    val groqEnabled: Boolean = true,
    val groqApiKey: String = "",
    val groqModel: String = DEFAULT_GROQ_MODEL,
    val groqVoiceWhisperEnabled: Boolean = true,
    val groqAutoTranslateSynopsis: Boolean = true,
    val groqSmartSearchEnabled: Boolean = true,
    val groqStreamAssistantEnabled: Boolean = true,
    val autoPlayBestUrlAi: Boolean = false,
    val autoCheckUpdates: Boolean = true,
    val autoSyncHours: Int = 12,
    val lastLiveStreamKey: String = "",
    val previousLiveStreamKey: String = "",
    val cachedWeatherTempC: Int? = null,
    val cachedWeatherCity: String = "",
    val cachedWeatherCondition: WeatherConditionKind = WeatherConditionKind.SUN,
    val cachedWeatherFetchedAtMs: Long = 0L,
    val cachedTodayForYouKey: String = "",
    val cachedTodayForYouJson: String = "",
    // v1.4.0 PRO: Hybrid 5-Image visual style, per-style wallpapers, GPU WallpaperTransformConfig & external Premium M3U URLs
    val homeVisualStyleMode: com.zuekotv.app.data.model.HomeVisualStyleMode =
        com.zuekotv.app.data.model.HomeVisualStyleMode.HYBRID_ORBIT_WAVES,
    val useGlobalFixedWallpaper: Boolean = false,
    val perStyleWallpaperBindingsJson: String = "",
    val wallpaperTransformsJson: String = "",
    val externalPremiumM3uUrls: List<String> = emptyList()
) {
    companion object {
        const val DEFAULT_GROQ_MODEL = "openai/gpt-oss-120b"
    }

    val hasParentalPin: Boolean get() = parentalPinHash.isNotBlank()
    val isGroqReady: Boolean get() = groqEnabled && groqApiKey.trim().isNotBlank()
    val isWhisperReady: Boolean get() = isGroqReady && groqVoiceWhisperEnabled
    val isSynopsisTranslateReady: Boolean get() = isGroqReady && groqAutoTranslateSynopsis
    val isSmartSearchReady: Boolean get() = isGroqReady && groqSmartSearchEnabled
    val isStreamAssistantReady: Boolean get() = isGroqReady && groqStreamAssistantEnabled

    fun resolveBindingForStyle(
        style: com.zuekotv.app.data.model.WallpaperVisualStyle
    ): com.zuekotv.app.data.model.StyleWallpaperBinding {
        return com.zuekotv.app.data.model.StyleWallpaperBinding.decodeMap(perStyleWallpaperBindingsJson)[style]
            ?: com.zuekotv.app.data.model.StyleWallpaperBinding()
    }

    fun resolveTransformForKey(key: String): com.zuekotv.app.data.model.WallpaperTransformConfig {
        val map = com.zuekotv.app.data.model.WallpaperTransformConfig.decodeMap(wallpaperTransformsJson)
        return map[key] ?: map["GLOBAL"] ?: com.zuekotv.app.data.model.WallpaperTransformConfig(
            veilDarkness = backgroundDim.coerceIn(
                com.zuekotv.app.data.model.WallpaperTransformConfig.MIN_VEIL,
                com.zuekotv.app.data.model.WallpaperTransformConfig.MAX_VEIL
            ),
            sideVignette = false
        )
    }

    val persistedWeatherInfo: WeatherInfo?
        get() = cachedWeatherTempC?.let { temp ->
            if (cachedWeatherFetchedAtMs > 0L) {
                WeatherInfo(
                    temperatureC = temp,
                    city = cachedWeatherCity,
                    condition = cachedWeatherCondition,
                    fetchedAtMs = cachedWeatherFetchedAtMs
                )
            } else null
        }
}

class AppSettingsRepository(private val context: Context) {

    private object Keys {
        val DEVICE_UI_MODE = stringPreferencesKey("device_ui_mode")
        val TURBO_TV_MODE = booleanPreferencesKey("turbo_tv_mode_v121")
        val CINE_ONLY_MODE = booleanPreferencesKey("cine_only_mode")
        val HIDE_BASE_CATALOG = booleanPreferencesKey("hide_base_catalog")
        val CHANNEL_VIEW_MODE = stringPreferencesKey("channel_view_mode")
        val DIRECT_HTTP_ONLY_ADDONS = booleanPreferencesKey("direct_http_only_addons_v120")
        val BUFFER_PROFILE = stringPreferencesKey("buffer_profile")
        val TORRENT_MAX_PEERS = intPreferencesKey("torrent_max_peers")
        val TORRENT_MAX_CACHE_MB = intPreferencesKey("torrent_max_cache_mb_v121")
        val VOICE_BOOST = booleanPreferencesKey("voice_boost_enabled")
        val PREF_AUDIO_LANG = stringPreferencesKey("preferred_audio_lang")
        val PREF_SUBTITLE_LANG = stringPreferencesKey("preferred_subtitle_lang")
        val SUBTITLE_SIZE = stringPreferencesKey("subtitle_size")
        val SUBTITLE_COLOR = stringPreferencesKey("subtitle_color")
        val SUBTITLE_BG = stringPreferencesKey("subtitle_bg")
        val TMDB_API_KEY = stringPreferencesKey("tmdb_api_key")
        val GLASS_OPACITY = floatPreferencesKey("glass_opacity")
        val BACKGROUND_DIM = floatPreferencesKey("background_dim_v144")
        val VEIL_V144_MIGRATED = booleanPreferencesKey("wallpaper_veil_migrated_v144")
        val BACKGROUND_BLUR = floatPreferencesKey("background_blur")
        val PRESET_WALLPAPER = stringPreferencesKey("preset_wallpaper_v120")
        val PRESET_WALLPAPER_TV = stringPreferencesKey("preset_wallpaper_tv_v123")
        val BUNDLED_WALLPAPER = stringPreferencesKey("bundled_wallpaper_v120")
        val BUNDLED_BLURRED = stringPreferencesKey("bundled_blurred_path")
        val CUSTOM_WALLPAPER = stringPreferencesKey("custom_wallpaper_path")
        val CUSTOM_BLURRED = stringPreferencesKey("custom_blurred_path")
        val WALLPAPER_TIMESTAMP = longPreferencesKey("wallpaper_timestamp")
        val RANDOM_WALLPAPER_ENABLED = booleanPreferencesKey("random_wallpaper_enabled_v120")
        val RANDOM_WALLPAPER_ENABLED_TV = booleanPreferencesKey("random_wallpaper_enabled_tv_v123")
        val RANDOM_WALLPAPER_INTERVAL = stringPreferencesKey("random_wallpaper_interval_v120")
        val EXCLUDED_WALLPAPER_KEYS = stringPreferencesKey("excluded_wallpaper_keys")
        val ACTIVE_PROFILE_MOOD = stringPreferencesKey("active_profile_mood")
        val DYNAMIC_ACCENT_ENABLED = booleanPreferencesKey("dynamic_accent_enabled")
        val REAL_BLUR_12 = booleanPreferencesKey("enable_real_blur_12")
        val PARENTAL_PIN_HASH = stringPreferencesKey("parental_pin_hash")
        val GROQ_ENABLED = booleanPreferencesKey("groq_enabled")
        val GROQ_API_KEY = stringPreferencesKey("groq_api_key")
        val GROQ_MODEL = stringPreferencesKey("groq_model")
        val GROQ_VOICE_WHISPER = booleanPreferencesKey("groq_voice_whisper")
        val GROQ_TRANSLATE_SYNOPSIS = booleanPreferencesKey("groq_translate_synopsis")
        val GROQ_SMART_SEARCH = booleanPreferencesKey("groq_smart_search")
        val GROQ_STREAM_ASSISTANT = booleanPreferencesKey("groq_stream_assistant")
        val AUTO_PLAY_BEST_URL_AI = booleanPreferencesKey("auto_play_best_url_ai_v123")
        val AUTO_CHECK_UPDATES = booleanPreferencesKey("auto_check_updates")
        val AUTO_SYNC_HOURS = intPreferencesKey("auto_sync_hours")
        val LAST_LIVE_KEY = stringPreferencesKey("last_live_stream_key")
        val PREV_LIVE_KEY = stringPreferencesKey("prev_live_stream_key")
        val WEATHER_TEMP_C = intPreferencesKey("weather_temp_c")
        val WEATHER_CITY = stringPreferencesKey("weather_city")
        val WEATHER_CONDITION = stringPreferencesKey("weather_condition")
        val WEATHER_FETCHED_AT = longPreferencesKey("weather_fetched_at")
        val TODAY_FOR_YOU_KEY = stringPreferencesKey("today_for_you_key_v121")
        val TODAY_FOR_YOU_JSON = stringPreferencesKey("today_for_you_json_v121")
        val HOME_VISUAL_STYLE_MODE = stringPreferencesKey("home_visual_style_mode_v140")
        val USE_GLOBAL_FIXED_WALLPAPER = booleanPreferencesKey("use_global_fixed_wallpaper_v140")
        val PER_STYLE_WALLPAPER_BINDINGS = stringPreferencesKey("per_style_wallpaper_bindings_v140")
        val WALLPAPER_TRANSFORMS_JSON = stringPreferencesKey("wallpaper_transforms_json_v140")
        val EXTERNAL_PREMIUM_M3U_URLS = stringPreferencesKey("external_premium_m3u_urls_v140")
    }

    val settingsFlow: Flow<AppSettingsState> = context.dataStore.data.map { prefs ->
        val modeName = prefs[Keys.DEVICE_UI_MODE] ?: DeviceUiMode.UNSET.name
        val uiMode = runCatching { DeviceUiMode.valueOf(modeName) }
            .getOrDefault(DeviceUiMode.UNSET)
        val isTvEffective = isEffectiveTvMode(uiMode, com.zuekotv.app.ZuekoApplication.isLeanbackTvDevice(context))

        val chViewName = prefs[Keys.CHANNEL_VIEW_MODE] ?: ChannelViewMode.GRID.name
        val chViewMode = runCatching { ChannelViewMode.valueOf(chViewName) }
            .getOrDefault(ChannelViewMode.GRID)

        val bufName = prefs[Keys.BUFFER_PROFILE] ?: BufferProfile.TURBO_INSTANT.name
        val bufProfile = runCatching { BufferProfile.valueOf(bufName) }
            .getOrDefault(BufferProfile.TURBO_INSTANT)

        val prefAudioName = prefs[Keys.PREF_AUDIO_LANG] ?: PreferredAudioLang.LATINO_ES.name
        val prefAudio = runCatching { PreferredAudioLang.valueOf(prefAudioName) }
            .getOrDefault(PreferredAudioLang.LATINO_ES)

        val prefSubName = prefs[Keys.PREF_SUBTITLE_LANG] ?: PreferredSubtitleLang.SPANISH.name
        val prefSub = runCatching { PreferredSubtitleLang.valueOf(prefSubName) }
            .getOrDefault(PreferredSubtitleLang.SPANISH)

        val subSizeName = prefs[Keys.SUBTITLE_SIZE] ?: SubtitleSizeOption.NORMAL.name
        val subSize = runCatching { SubtitleSizeOption.valueOf(subSizeName) }
            .getOrDefault(SubtitleSizeOption.NORMAL)

        val subColorName = prefs[Keys.SUBTITLE_COLOR] ?: SubtitleColorOption.WHITE.name
        val subColor = runCatching { SubtitleColorOption.valueOf(subColorName) }
            .getOrDefault(SubtitleColorOption.WHITE)

        val subBgName = prefs[Keys.SUBTITLE_BG] ?: SubtitleBgOption.DARK.name
        val subBg = runCatching { SubtitleBgOption.valueOf(subBgName) }
            .getOrDefault(SubtitleBgOption.DARK)

        val rawCustomWallpaperPath = prefs[Keys.CUSTOM_WALLPAPER]?.trim().orEmpty()
        val defaultPreset = defaultWallpaperPresetForDevice(isTvEffective)
        val presetName = if (isTvEffective) {
            prefs[Keys.PRESET_WALLPAPER_TV] ?: prefs[Keys.PRESET_WALLPAPER] ?: defaultPreset.name
        } else {
            prefs[Keys.PRESET_WALLPAPER] ?: prefs[Keys.PRESET_WALLPAPER_TV] ?: defaultPreset.name
        }
        val parsedPreset = runCatching { PresetWallpaper.valueOf(presetName) }
            .getOrDefault(defaultPreset)
        val preset = if (
            rawCustomWallpaperPath.isNotBlank() &&
            (parsedPreset == PresetWallpaper.CUSTOM_IMAGE ||
                prefs[Keys.PRESET_WALLPAPER] == PresetWallpaper.CUSTOM_IMAGE.name ||
                prefs[Keys.PRESET_WALLPAPER_TV] == PresetWallpaper.CUSTOM_IMAGE.name)
        ) {
            PresetWallpaper.CUSTOM_IMAGE
        } else {
            parsedPreset
        }

        val randomEnabled = if (isTvEffective) {
            prefs[Keys.RANDOM_WALLPAPER_ENABLED_TV] ?: defaultRandomRotationForDevice(true)
        } else {
            prefs[Keys.RANDOM_WALLPAPER_ENABLED] ?: defaultRandomRotationForDevice(false)
        }

        val bundledName = prefs[Keys.BUNDLED_WALLPAPER] ?: BundledWallpaper.PACK_01.name
        val bundled = runCatching { BundledWallpaper.valueOf(bundledName) }
            .getOrDefault(BundledWallpaper.PACK_01)

        val randIntervalName = prefs[Keys.RANDOM_WALLPAPER_INTERVAL] ?: RandomWallpaperInterval.EVERY_1_MIN.name
        val randInterval = runCatching { RandomWallpaperInterval.valueOf(randIntervalName) }
            .getOrDefault(RandomWallpaperInterval.EVERY_1_MIN)

        val excludedKeysRaw = prefs[Keys.EXCLUDED_WALLPAPER_KEYS]?.trim().orEmpty()
        val excludedSet = if (excludedKeysRaw.isBlank()) {
            emptySet()
        } else {
            excludedKeysRaw.split("|").map { it.trim() }.filter { it.isNotBlank() }.toSet()
        }

        val storedGroqModel = prefs[Keys.GROQ_MODEL]?.trim().orEmpty()
        val effectiveGroqModel = when {
            storedGroqModel.isBlank() || storedGroqModel.contains("llama", ignoreCase = true) ->
                AppSettingsState.DEFAULT_GROQ_MODEL
            else -> storedGroqModel
        }

        val weatherCondName = prefs[Keys.WEATHER_CONDITION] ?: WeatherConditionKind.SUN.name
        val weatherCond = runCatching { WeatherConditionKind.valueOf(weatherCondName) }
            .getOrDefault(WeatherConditionKind.SUN)

        val homeStyleName = prefs[Keys.HOME_VISUAL_STYLE_MODE]
            ?: com.zuekotv.app.data.model.HomeVisualStyleMode.HYBRID_ORBIT_WAVES.name
        val homeStyleMode = runCatching {
            com.zuekotv.app.data.model.HomeVisualStyleMode.valueOf(homeStyleName)
        }.getOrDefault(com.zuekotv.app.data.model.HomeVisualStyleMode.HYBRID_ORBIT_WAVES)

        val rawExtPrem = prefs[Keys.EXTERNAL_PREMIUM_M3U_URLS]?.trim().orEmpty()
        val extPremList = if (rawExtPrem.isBlank()) {
            emptyList()
        } else {
            rawExtPrem.split("\n").map { it.trim() }.filter { it.startsWith("http", ignoreCase = true) }.distinct()
        }

        val veilMigrated = prefs[Keys.VEIL_V144_MIGRATED] ?: false
        val rawTransformsJson = prefs[Keys.WALLPAPER_TRANSFORMS_JSON].orEmpty()
        val effectiveTransformsJson = if (veilMigrated || rawTransformsJson.isBlank()) {
            rawTransformsJson
        } else {
            com.zuekotv.app.data.model.WallpaperTransformConfig.migrateLegacyMapToV144BrightDefaults(rawTransformsJson)
        }

        AppSettingsState(
            isLoaded = true,
            deviceUiMode = uiMode,
            turboTvModeEnabled = prefs[Keys.TURBO_TV_MODE] ?: true,
            cineOnlyMode = prefs[Keys.CINE_ONLY_MODE] ?: false,
            hideBaseCatalog = prefs[Keys.HIDE_BASE_CATALOG] ?: false,
            channelViewMode = chViewMode,
            directHttpOnlyAddons = prefs[Keys.DIRECT_HTTP_ONLY_ADDONS] ?: false,
            bufferProfile = bufProfile,
            torrentMaxPeers = (prefs[Keys.TORRENT_MAX_PEERS] ?: 45).coerceIn(20, 100),
            torrentMaxCacheMb = (prefs[Keys.TORRENT_MAX_CACHE_MB] ?: 200).coerceIn(150, 2048),
            voiceBoostEnabled = prefs[Keys.VOICE_BOOST] ?: false,
            preferredAudioLang = prefAudio,
            preferredSubtitleLang = prefSub,
            subtitleSize = subSize,
            subtitleColor = subColor,
            subtitleBg = subBg,
            tmdbApiKey = prefs[Keys.TMDB_API_KEY] ?: "",
            glassOpacity = (prefs[Keys.GLASS_OPACITY] ?: 0.22f).coerceIn(0.06f, 0.55f),
            backgroundDim = (prefs[Keys.BACKGROUND_DIM] ?: 0.15f).coerceIn(0.0f, 0.85f),
            backgroundBlur = (prefs[Keys.BACKGROUND_BLUR] ?: 0.0f).coerceIn(0.0f, 1.0f),
            presetWallpaper = preset,
            bundledWallpaper = bundled,
            bundledBlurredPath = prefs[Keys.BUNDLED_BLURRED] ?: "",
            customWallpaperPath = prefs[Keys.CUSTOM_WALLPAPER] ?: "",
            customBlurredPath = prefs[Keys.CUSTOM_BLURRED] ?: "",
            wallpaperTimestamp = prefs[Keys.WALLPAPER_TIMESTAMP] ?: 0L,
            randomWallpaperEnabled = randomEnabled,
            randomWallpaperInterval = randInterval,
            excludedWallpaperKeys = excludedSet,
            activeProfileMood = prefs[Keys.ACTIVE_PROFILE_MOOD] ?: "Equilibrado",
            dynamicAccentEnabled = prefs[Keys.DYNAMIC_ACCENT_ENABLED] ?: true,
            enableRealBlurAndroid12 = prefs[Keys.REAL_BLUR_12] ?: true,
            parentalPinHash = prefs[Keys.PARENTAL_PIN_HASH] ?: "",
            groqEnabled = prefs[Keys.GROQ_ENABLED] ?: true,
            groqApiKey = prefs[Keys.GROQ_API_KEY] ?: "",
            groqModel = effectiveGroqModel,
            groqVoiceWhisperEnabled = prefs[Keys.GROQ_VOICE_WHISPER] ?: true,
            groqAutoTranslateSynopsis = prefs[Keys.GROQ_TRANSLATE_SYNOPSIS] ?: true,
            groqSmartSearchEnabled = prefs[Keys.GROQ_SMART_SEARCH] ?: true,
            groqStreamAssistantEnabled = prefs[Keys.GROQ_STREAM_ASSISTANT] ?: true,
            autoPlayBestUrlAi = prefs[Keys.AUTO_PLAY_BEST_URL_AI] ?: false,
            autoCheckUpdates = prefs[Keys.AUTO_CHECK_UPDATES] ?: true,
            autoSyncHours = prefs[Keys.AUTO_SYNC_HOURS] ?: 12,
            lastLiveStreamKey = prefs[Keys.LAST_LIVE_KEY] ?: "",
            previousLiveStreamKey = prefs[Keys.PREV_LIVE_KEY] ?: "",
            cachedWeatherTempC = prefs[Keys.WEATHER_TEMP_C],
            cachedWeatherCity = prefs[Keys.WEATHER_CITY] ?: "",
            cachedWeatherCondition = weatherCond,
            cachedWeatherFetchedAtMs = prefs[Keys.WEATHER_FETCHED_AT] ?: 0L,
            cachedTodayForYouKey = prefs[Keys.TODAY_FOR_YOU_KEY] ?: "",
            cachedTodayForYouJson = prefs[Keys.TODAY_FOR_YOU_JSON] ?: "",
            homeVisualStyleMode = homeStyleMode,
            useGlobalFixedWallpaper = prefs[Keys.USE_GLOBAL_FIXED_WALLPAPER] ?: false,
            perStyleWallpaperBindingsJson = prefs[Keys.PER_STYLE_WALLPAPER_BINDINGS] ?: "",
            wallpaperTransformsJson = effectiveTransformsJson,
            externalPremiumM3uUrls = extPremList
        )
    }

    suspend fun setDeviceUiMode(mode: DeviceUiMode) {
        context.dataStore.edit { it[Keys.DEVICE_UI_MODE] = mode.name }
    }

    suspend fun setHomeVisualStyleMode(mode: com.zuekotv.app.data.model.HomeVisualStyleMode) {
        context.dataStore.edit { it[Keys.HOME_VISUAL_STYLE_MODE] = mode.name }
    }

    suspend fun setUseGlobalFixedWallpaper(useGlobal: Boolean) {
        context.dataStore.edit { it[Keys.USE_GLOBAL_FIXED_WALLPAPER] = useGlobal }
    }

    suspend fun saveStyleWallpaperBinding(
        style: com.zuekotv.app.data.model.WallpaperVisualStyle,
        binding: com.zuekotv.app.data.model.StyleWallpaperBinding
    ) {
        context.dataStore.edit { prefs ->
            val current = com.zuekotv.app.data.model.StyleWallpaperBinding.decodeMap(
                prefs[Keys.PER_STYLE_WALLPAPER_BINDINGS].orEmpty()
            ).toMutableMap()
            current[style] = binding
            prefs[Keys.PER_STYLE_WALLPAPER_BINDINGS] =
                com.zuekotv.app.data.model.StyleWallpaperBinding.encodeMap(current)
        }
    }

    suspend fun saveWallpaperTransform(
        scopeKey: String,
        config: com.zuekotv.app.data.model.WallpaperTransformConfig
    ) {
        val clamped = config.clamped()
        context.dataStore.edit { prefs ->
            val raw = prefs[Keys.WALLPAPER_TRANSFORMS_JSON].orEmpty()
            val seedJson = if (prefs[Keys.VEIL_V144_MIGRATED] == true || raw.isBlank()) {
                raw
            } else {
                com.zuekotv.app.data.model.WallpaperTransformConfig.migrateLegacyMapToV144BrightDefaults(raw)
            }
            val current = com.zuekotv.app.data.model.WallpaperTransformConfig.decodeMap(seedJson).toMutableMap()
            current[scopeKey.ifBlank { "GLOBAL" }] = clamped
            prefs[Keys.WALLPAPER_TRANSFORMS_JSON] =
                com.zuekotv.app.data.model.WallpaperTransformConfig.encodeMap(current)
            prefs[Keys.BACKGROUND_DIM] = clamped.veilDarkness
            prefs[Keys.VEIL_V144_MIGRATED] = true
        }
    }

    suspend fun resetWallpaperTransform(scopeKey: String) {
        saveWallpaperTransform(scopeKey, com.zuekotv.app.data.model.WallpaperTransformConfig())
    }

    suspend fun addExternalPremiumM3uUrl(url: String) {
        val clean = url.trim()
        if (!clean.startsWith("http", ignoreCase = true)) return
        context.dataStore.edit { prefs ->
            val existing = prefs[Keys.EXTERNAL_PREMIUM_M3U_URLS].orEmpty()
                .split("\n")
                .map { it.trim() }
                .filter { it.startsWith("http", ignoreCase = true) }
                .toMutableList()
            if (existing.none { it.equals(clean, ignoreCase = true) }) {
                existing.add(clean)
            }
            prefs[Keys.EXTERNAL_PREMIUM_M3U_URLS] = existing.joinToString("\n")
        }
    }

    suspend fun removeExternalPremiumM3uUrl(url: String) {
        val clean = url.trim()
        context.dataStore.edit { prefs ->
            val updated = prefs[Keys.EXTERNAL_PREMIUM_M3U_URLS].orEmpty()
                .split("\n")
                .map { it.trim() }
                .filter { it.startsWith("http", ignoreCase = true) && !it.equals(clean, ignoreCase = true) }
            prefs[Keys.EXTERNAL_PREMIUM_M3U_URLS] = updated.joinToString("\n")
        }
    }

    suspend fun setAutoPlayBestUrlAi(enabled: Boolean) {
        context.dataStore.edit { it[Keys.AUTO_PLAY_BEST_URL_AI] = enabled }
    }

    suspend fun setTurboTvModeEnabled(enabled: Boolean) {
        context.dataStore.edit { it[Keys.TURBO_TV_MODE] = enabled }
    }

    suspend fun saveCachedTodayForYou(cacheKey: String, jsonPayload: String) {
        context.dataStore.edit {
            it[Keys.TODAY_FOR_YOU_KEY] = cacheKey
            it[Keys.TODAY_FOR_YOU_JSON] = jsonPayload
        }
    }

    suspend fun setCineOnlyMode(enabled: Boolean) {
        context.dataStore.edit { it[Keys.CINE_ONLY_MODE] = enabled }
    }

    suspend fun setHideBaseCatalog(hide: Boolean) {
        context.dataStore.edit { it[Keys.HIDE_BASE_CATALOG] = hide }
    }

    suspend fun setChannelViewMode(mode: ChannelViewMode) {
        context.dataStore.edit { it[Keys.CHANNEL_VIEW_MODE] = mode.name }
    }

    suspend fun setDirectHttpOnlyAddons(directOnly: Boolean) {
        context.dataStore.edit { it[Keys.DIRECT_HTTP_ONLY_ADDONS] = directOnly }
    }

    suspend fun setBufferProfile(profile: BufferProfile) {
        context.dataStore.edit { it[Keys.BUFFER_PROFILE] = profile.name }
    }

    suspend fun setTorrentMaxPeers(maxPeers: Int) {
        context.dataStore.edit { it[Keys.TORRENT_MAX_PEERS] = maxPeers.coerceIn(20, 100) }
    }

    suspend fun setTorrentMaxCacheMb(maxCacheMb: Int) {
        context.dataStore.edit { it[Keys.TORRENT_MAX_CACHE_MB] = maxCacheMb.coerceIn(150, 2048) }
    }

    suspend fun toggleWallpaperRotationExclusion(wallpaperKey: String) {
        context.dataStore.edit { prefs ->
            val currentRaw = prefs[Keys.EXCLUDED_WALLPAPER_KEYS]?.trim().orEmpty()
            val set = if (currentRaw.isBlank()) {
                mutableSetOf()
            } else {
                currentRaw.split("|").map { it.trim() }.filter { it.isNotBlank() }.toMutableSet()
            }
            if (!set.remove(wallpaperKey)) {
                set.add(wallpaperKey)
            }
            prefs[Keys.EXCLUDED_WALLPAPER_KEYS] = set.joinToString("|")
        }
    }

    suspend fun setActiveProfileMood(mood: String) {
        context.dataStore.edit { it[Keys.ACTIVE_PROFILE_MOOD] = mood.trim().ifBlank { "Equilibrado" } }
    }

    suspend fun setVoiceBoostEnabled(enabled: Boolean) {
        context.dataStore.edit { it[Keys.VOICE_BOOST] = enabled }
    }

    suspend fun setPreferredAudioLang(lang: PreferredAudioLang) {
        context.dataStore.edit { it[Keys.PREF_AUDIO_LANG] = lang.name }
    }

    suspend fun setPreferredSubtitleLang(lang: PreferredSubtitleLang) {
        context.dataStore.edit { it[Keys.PREF_SUBTITLE_LANG] = lang.name }
    }

    suspend fun setSubtitleStyle(
        size: SubtitleSizeOption? = null,
        color: SubtitleColorOption? = null,
        bg: SubtitleBgOption? = null
    ) {
        context.dataStore.edit { prefs ->
            size?.let { prefs[Keys.SUBTITLE_SIZE] = it.name }
            color?.let { prefs[Keys.SUBTITLE_COLOR] = it.name }
            bg?.let { prefs[Keys.SUBTITLE_BG] = it.name }
        }
    }

    suspend fun setTmdbApiKey(apiKey: String) {
        context.dataStore.edit { it[Keys.TMDB_API_KEY] = apiKey.trim() }
    }

    suspend fun saveCachedWeather(info: WeatherInfo) {
        context.dataStore.edit {
            it[Keys.WEATHER_TEMP_C] = info.temperatureC
            it[Keys.WEATHER_CITY] = info.city
            it[Keys.WEATHER_CONDITION] = info.condition.name
            it[Keys.WEATHER_FETCHED_AT] = info.fetchedAtMs
        }
    }

    suspend fun setGlassOpacity(value: Float) {
        context.dataStore.edit { it[Keys.GLASS_OPACITY] = value.coerceIn(0.06f, 0.55f) }
    }

    suspend fun setBackgroundDim(value: Float) {
        val clampedDim = value.coerceIn(0.0f, 0.85f)
        context.dataStore.edit { prefs ->
            prefs[Keys.BACKGROUND_DIM] = clampedDim
            val raw = prefs[Keys.WALLPAPER_TRANSFORMS_JSON].orEmpty()
            if (raw.isNotBlank()) {
                val seedJson = if (prefs[Keys.VEIL_V144_MIGRATED] == true) {
                    raw
                } else {
                    com.zuekotv.app.data.model.WallpaperTransformConfig.migrateLegacyMapToV144BrightDefaults(raw)
                }
                val current = com.zuekotv.app.data.model.WallpaperTransformConfig.decodeMap(seedJson)
                if (current.isNotEmpty()) {
                    val synced = current.mapValues { (_, cfg) ->
                        cfg.copy(veilDarkness = clampedDim).clamped()
                    }
                    prefs[Keys.WALLPAPER_TRANSFORMS_JSON] =
                        com.zuekotv.app.data.model.WallpaperTransformConfig.encodeMap(synced)
                }
            }
            prefs[Keys.VEIL_V144_MIGRATED] = true
        }
    }

    suspend fun setBackgroundBlur(value: Float) {
        context.dataStore.edit { it[Keys.BACKGROUND_BLUR] = value.coerceIn(0.0f, 1.0f) }
    }

    suspend fun setRandomWallpaperEnabled(enabled: Boolean) {
        context.dataStore.edit {
            it[Keys.RANDOM_WALLPAPER_ENABLED] = enabled
            it[Keys.RANDOM_WALLPAPER_ENABLED_TV] = enabled
        }
    }

    suspend fun setRandomWallpaperInterval(interval: RandomWallpaperInterval) {
        context.dataStore.edit { it[Keys.RANDOM_WALLPAPER_INTERVAL] = interval.name }
    }

    suspend fun setDynamicAccentEnabled(enabled: Boolean) {
        context.dataStore.edit { it[Keys.DYNAMIC_ACCENT_ENABLED] = enabled }
    }

    suspend fun setPresetWallpaper(preset: PresetWallpaper, keepRandomMode: Boolean = false) {
        context.dataStore.edit {
            it[Keys.PRESET_WALLPAPER] = preset.name
            it[Keys.PRESET_WALLPAPER_TV] = preset.name
            if (!keepRandomMode) {
                it[Keys.USE_GLOBAL_FIXED_WALLPAPER] = (preset != PresetWallpaper.COSMIC_NEBULA)
                it[Keys.RANDOM_WALLPAPER_ENABLED] = false
                it[Keys.RANDOM_WALLPAPER_ENABLED_TV] = false
            }
            it[Keys.WALLPAPER_TIMESTAMP] = System.currentTimeMillis()
        }
    }

    suspend fun setBundledWallpaper(
        wallpaper: BundledWallpaper,
        blurredPath: String = "",
        keepRandomMode: Boolean = false
    ) {
        context.dataStore.edit {
            it[Keys.BUNDLED_WALLPAPER] = wallpaper.name
            it[Keys.BUNDLED_BLURRED] = blurredPath
            it[Keys.PRESET_WALLPAPER] = PresetWallpaper.BUNDLED_IMAGE.name
            it[Keys.PRESET_WALLPAPER_TV] = PresetWallpaper.BUNDLED_IMAGE.name
            if (!keepRandomMode) {
                it[Keys.USE_GLOBAL_FIXED_WALLPAPER] = true
                it[Keys.RANDOM_WALLPAPER_ENABLED] = false
                it[Keys.RANDOM_WALLPAPER_ENABLED_TV] = false
            }
            it[Keys.WALLPAPER_TIMESTAMP] = System.currentTimeMillis()
        }
    }

    suspend fun setCustomWallpaper(
        rawPath: String,
        blurredPath: String,
        timestamp: Long = System.currentTimeMillis(),
        keepRandomMode: Boolean = false,
        setGlobalPriority: Boolean = true
    ) {
        context.dataStore.edit {
            it[Keys.CUSTOM_WALLPAPER] = rawPath
            it[Keys.CUSTOM_BLURRED] = blurredPath
            it[Keys.PRESET_WALLPAPER] = PresetWallpaper.CUSTOM_IMAGE.name
            it[Keys.PRESET_WALLPAPER_TV] = PresetWallpaper.CUSTOM_IMAGE.name
            if (setGlobalPriority) {
                it[Keys.USE_GLOBAL_FIXED_WALLPAPER] = true
            }
            if (!keepRandomMode) {
                it[Keys.RANDOM_WALLPAPER_ENABLED] = false
                it[Keys.RANDOM_WALLPAPER_ENABLED_TV] = false
            }
            it[Keys.WALLPAPER_TIMESTAMP] = timestamp
        }
    }

    suspend fun clearCustomWallpaper() {
        context.dataStore.edit {
            it[Keys.CUSTOM_WALLPAPER] = ""
            it[Keys.CUSTOM_BLURRED] = ""
            it[Keys.USE_GLOBAL_FIXED_WALLPAPER] = false
            it[Keys.PER_STYLE_WALLPAPER_BINDINGS] = ""
            it[Keys.PRESET_WALLPAPER] = PresetWallpaper.COSMIC_NEBULA.name
            it[Keys.PRESET_WALLPAPER_TV] = PresetWallpaper.COSMIC_NEBULA.name
            it[Keys.WALLPAPER_TIMESTAMP] = System.currentTimeMillis()
        }
    }

    suspend fun setEnableRealBlurAndroid12(enabled: Boolean) {
        context.dataStore.edit { it[Keys.REAL_BLUR_12] = enabled }
    }

    suspend fun setParentalPin(rawPin: String) {
        context.dataStore.edit {
            it[Keys.PARENTAL_PIN_HASH] = if (rawPin.isBlank()) "" else hashPin(rawPin)
        }
    }

    fun verifyPin(rawPin: String, expectedHash: String): Boolean {
        if (expectedHash.isBlank()) return true
        return hashPin(rawPin) == expectedHash
    }

    suspend fun setGroqEnabled(enabled: Boolean) {
        context.dataStore.edit { it[Keys.GROQ_ENABLED] = enabled }
    }

    suspend fun setGroqConfig(apiKey: String, model: String = AppSettingsState.DEFAULT_GROQ_MODEL) {
        context.dataStore.edit {
            it[Keys.GROQ_API_KEY] = apiKey.trim()
            it[Keys.GROQ_MODEL] = model.trim().ifBlank { AppSettingsState.DEFAULT_GROQ_MODEL }
            if (apiKey.trim().isNotBlank()) {
                it[Keys.GROQ_ENABLED] = true
            }
        }
    }

    suspend fun setGroqFeatureFlags(
        voiceWhisper: Boolean? = null,
        autoTranslateSynopsis: Boolean? = null,
        smartSearch: Boolean? = null,
        streamAssistant: Boolean? = null
    ) {
        context.dataStore.edit { prefs ->
            voiceWhisper?.let { prefs[Keys.GROQ_VOICE_WHISPER] = it }
            autoTranslateSynopsis?.let { prefs[Keys.GROQ_TRANSLATE_SYNOPSIS] = it }
            smartSearch?.let { prefs[Keys.GROQ_SMART_SEARCH] = it }
            streamAssistant?.let { prefs[Keys.GROQ_STREAM_ASSISTANT] = it }
        }
    }

    suspend fun setAutoCheckUpdates(enabled: Boolean) {
        context.dataStore.edit { it[Keys.AUTO_CHECK_UPDATES] = enabled }
    }

    suspend fun setAutoSyncHours(hours: Int) {
        context.dataStore.edit { it[Keys.AUTO_SYNC_HOURS] = hours }
    }

    suspend fun recordLiveChannelVisit(streamKey: String) {
        context.dataStore.edit { prefs ->
            val currentLast = prefs[Keys.LAST_LIVE_KEY] ?: ""
            if (currentLast.isNotBlank() && currentLast != streamKey) {
                prefs[Keys.PREV_LIVE_KEY] = currentLast
            }
            prefs[Keys.LAST_LIVE_KEY] = streamKey
        }
    }

    suspend fun restoreFromBackup(
        deviceUiMode: String = "",
        cineOnlyMode: Boolean = false,
        hideBaseCatalog: Boolean = false,
        bufferProfile: String = "",
        torrentMaxPeers: Int = 50,
        torrentMaxCacheMb: Int = 512,
        turboTvModeEnabled: Boolean = true,
        voiceBoostEnabled: Boolean = false,
        preferredAudioLang: String = "",
        preferredSubtitleLang: String = "",
        subtitleSize: String = "",
        subtitleColor: String = "",
        subtitleBg: String = "",
        tmdbApiKey: String = "",
        glassOpacity: Float,
        backgroundDim: Float,
        backgroundBlur: Float,
        presetWallpaper: String,
        bundledWallpaper: String,
        randomWallpaperEnabled: Boolean = false,
        randomWallpaperInterval: String = "",
        excludedWallpaperKeys: Set<String> = emptySet(),
        dynamicAccentEnabled: Boolean = true,
        enableRealBlur: Boolean,
        parentalPinHash: String,
        groqEnabled: Boolean = true,
        groqApiKey: String? = null,
        groqModel: String = "",
        groqVoiceWhisperEnabled: Boolean = true,
        groqAutoTranslateSynopsis: Boolean = true,
        groqSmartSearchEnabled: Boolean = true,
        groqStreamAssistantEnabled: Boolean = true,
        autoPlayBestUrlAi: Boolean = false,
        autoSyncHours: Int,
        homeVisualStyleMode: String = "",
        useGlobalFixedWallpaper: Boolean = false,
        perStyleWallpaperBindingsJson: String = "",
        wallpaperTransformsJson: String = "",
        externalPremiumM3uUrls: String = ""
    ) {
        context.dataStore.edit { prefs ->
            if (deviceUiMode.isNotBlank()) {
                runCatching { DeviceUiMode.valueOf(deviceUiMode) }.getOrNull()?.let { mode ->
                    if (mode != DeviceUiMode.UNSET) {
                        prefs[Keys.DEVICE_UI_MODE] = mode.name
                    }
                }
            }
            prefs[Keys.CINE_ONLY_MODE] = cineOnlyMode
            prefs[Keys.HIDE_BASE_CATALOG] = hideBaseCatalog
            if (bufferProfile.isNotBlank()) {
                runCatching { BufferProfile.valueOf(bufferProfile) }.getOrNull()?.let {
                    prefs[Keys.BUFFER_PROFILE] = it.name
                }
            }
            prefs[Keys.TORRENT_MAX_PEERS] = torrentMaxPeers.coerceIn(20, 100)
            prefs[Keys.TORRENT_MAX_CACHE_MB] = torrentMaxCacheMb.coerceIn(256, 2048)
            prefs[Keys.TURBO_TV_MODE] = turboTvModeEnabled
            prefs[Keys.VOICE_BOOST] = voiceBoostEnabled
            if (preferredAudioLang.isNotBlank()) {
                runCatching { PreferredAudioLang.valueOf(preferredAudioLang) }.getOrNull()?.let {
                    prefs[Keys.PREF_AUDIO_LANG] = it.name
                }
            }
            if (preferredSubtitleLang.isNotBlank()) {
                runCatching { PreferredSubtitleLang.valueOf(preferredSubtitleLang) }.getOrNull()?.let {
                    prefs[Keys.PREF_SUBTITLE_LANG] = it.name
                }
            }
            if (subtitleSize.isNotBlank()) {
                runCatching { SubtitleSizeOption.valueOf(subtitleSize) }.getOrNull()?.let {
                    prefs[Keys.SUBTITLE_SIZE] = it.name
                }
            }
            if (subtitleColor.isNotBlank()) {
                runCatching { SubtitleColorOption.valueOf(subtitleColor) }.getOrNull()?.let {
                    prefs[Keys.SUBTITLE_COLOR] = it.name
                }
            }
            if (subtitleBg.isNotBlank()) {
                runCatching { SubtitleBgOption.valueOf(subtitleBg) }.getOrNull()?.let {
                    prefs[Keys.SUBTITLE_BG] = it.name
                }
            }
            if (tmdbApiKey.isNotBlank()) {
                prefs[Keys.TMDB_API_KEY] = tmdbApiKey.trim()
            }
            prefs[Keys.GLASS_OPACITY] = glassOpacity.coerceIn(0.06f, 0.55f)
            prefs[Keys.BACKGROUND_DIM] = backgroundDim.coerceIn(0.0f, 0.85f)
            prefs[Keys.VEIL_V144_MIGRATED] = true
            prefs[Keys.BACKGROUND_BLUR] = backgroundBlur.coerceIn(0.0f, 1.0f)
            prefs[Keys.PRESET_WALLPAPER] = presetWallpaper
            prefs[Keys.PRESET_WALLPAPER_TV] = presetWallpaper
            if (bundledWallpaper.isNotBlank()) {
                runCatching { BundledWallpaper.valueOf(bundledWallpaper) }.getOrNull()?.let {
                    prefs[Keys.BUNDLED_WALLPAPER] = it.name
                }
            }
            prefs[Keys.RANDOM_WALLPAPER_ENABLED] = randomWallpaperEnabled
            prefs[Keys.RANDOM_WALLPAPER_ENABLED_TV] = randomWallpaperEnabled
            if (randomWallpaperInterval.isNotBlank()) {
                runCatching { RandomWallpaperInterval.valueOf(randomWallpaperInterval) }.getOrNull()?.let {
                    prefs[Keys.RANDOM_WALLPAPER_INTERVAL] = it.name
                }
            }
            if (excludedWallpaperKeys.isNotEmpty()) {
                prefs[Keys.EXCLUDED_WALLPAPER_KEYS] = excludedWallpaperKeys.joinToString("\n")
            }
            prefs[Keys.DYNAMIC_ACCENT_ENABLED] = dynamicAccentEnabled
            prefs[Keys.REAL_BLUR_12] = enableRealBlur
            prefs[Keys.PARENTAL_PIN_HASH] = parentalPinHash
            prefs[Keys.GROQ_ENABLED] = groqEnabled
            if (!groqApiKey.isNullOrBlank()) {
                prefs[Keys.GROQ_API_KEY] = groqApiKey.trim()
            }
            if (groqModel.isNotBlank()) {
                prefs[Keys.GROQ_MODEL] = groqModel.trim()
            }
            prefs[Keys.GROQ_VOICE_WHISPER] = groqVoiceWhisperEnabled
            prefs[Keys.GROQ_TRANSLATE_SYNOPSIS] = groqAutoTranslateSynopsis
            prefs[Keys.GROQ_SMART_SEARCH] = groqSmartSearchEnabled
            prefs[Keys.GROQ_STREAM_ASSISTANT] = groqStreamAssistantEnabled
            prefs[Keys.AUTO_PLAY_BEST_URL_AI] = autoPlayBestUrlAi
            prefs[Keys.AUTO_SYNC_HOURS] = autoSyncHours
            if (homeVisualStyleMode.isNotBlank()) {
                runCatching { com.zuekotv.app.data.model.HomeVisualStyleMode.valueOf(homeVisualStyleMode) }
                    .getOrNull()
                    ?.let { prefs[Keys.HOME_VISUAL_STYLE_MODE] = it.name }
            }
            prefs[Keys.USE_GLOBAL_FIXED_WALLPAPER] = useGlobalFixedWallpaper
            if (perStyleWallpaperBindingsJson.isNotBlank()) {
                val validatedBindings = com.zuekotv.app.data.model.StyleWallpaperBinding.decodeMap(perStyleWallpaperBindingsJson)
                if (validatedBindings.isNotEmpty()) {
                    prefs[Keys.PER_STYLE_WALLPAPER_BINDINGS] =
                        com.zuekotv.app.data.model.StyleWallpaperBinding.encodeMap(validatedBindings)
                }
            }
            if (wallpaperTransformsJson.isNotBlank()) {
                val validatedTransforms = com.zuekotv.app.data.model.WallpaperTransformConfig.decodeMap(wallpaperTransformsJson)
                if (validatedTransforms.isNotEmpty()) {
                    prefs[Keys.WALLPAPER_TRANSFORMS_JSON] =
                        com.zuekotv.app.data.model.WallpaperTransformConfig.encodeMap(validatedTransforms)
                }
            }
            if (externalPremiumM3uUrls.isNotBlank()) {
                val cleanUrls = externalPremiumM3uUrls
                    .split("\n")
                    .map { it.trim() }
                    .filter { it.startsWith("http", ignoreCase = true) }
                    .distinct()
                prefs[Keys.EXTERNAL_PREMIUM_M3U_URLS] = cleanUrls.joinToString("\n")
            }
        }
    }

    companion object {
        fun isEffectiveTvMode(uiMode: DeviceUiMode, isLeanbackHardware: Boolean): Boolean {
            return uiMode == DeviceUiMode.TV || (uiMode == DeviceUiMode.UNSET && isLeanbackHardware)
        }

        fun defaultWallpaperPresetForDevice(isTvDevice: Boolean): PresetWallpaper {
            return if (isTvDevice) PresetWallpaper.COSMIC_NEBULA else PresetWallpaper.BUNDLED_IMAGE
        }

        fun defaultRandomRotationForDevice(isTvDevice: Boolean): Boolean {
            return !isTvDevice
        }

        fun hashPin(pin: String): String {
            val digest = MessageDigest.getInstance("SHA-256")
            val bytes = digest.digest(("zueko_salt_" + pin.trim()).toByteArray(Charsets.UTF_8))
            return bytes.joinToString("") { "%02x".format(it) }
        }
    }
}
