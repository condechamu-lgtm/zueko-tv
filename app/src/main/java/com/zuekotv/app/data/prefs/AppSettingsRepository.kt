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
import com.zuekotv.app.data.ai.GroqAiService
import com.zuekotv.app.data.model.BundledWallpaper
import com.zuekotv.app.data.model.DeviceUiMode
import com.zuekotv.app.data.model.PresetWallpaper
import com.zuekotv.app.data.model.WeatherConditionKind
import com.zuekotv.app.data.model.WeatherInfo
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.security.MessageDigest

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "zueko_settings")

data class AppSettingsState(
    val isLoaded: Boolean = false,
    val deviceUiMode: DeviceUiMode = DeviceUiMode.UNSET,
    val glassOpacity: Float = 0.18f,
    val backgroundDim: Float = 0.56f,
    val backgroundBlur: Float = 0.0f, // 0% sharp by default!
    val presetWallpaper: PresetWallpaper = PresetWallpaper.COSMIC_NEBULA,
    val bundledWallpaper: BundledWallpaper = BundledWallpaper.WALLPAPER_01,
    val bundledBlurredPath: String = "",
    val customWallpaperPath: String = "",
    val customBlurredPath: String = "",
    val wallpaperTimestamp: Long = 0L,
    val enableRealBlurAndroid12: Boolean = true,
    val parentalPinHash: String = "",
    val groqApiKey: String = "",
    val groqModel: String = GroqAiService.PRIMARY_MODEL,
    val autoCheckUpdates: Boolean = true,
    val autoSyncHours: Int = 12,
    val lastLiveStreamKey: String = "",
    val previousLiveStreamKey: String = "",
    val cachedWeatherTempC: Int? = null,
    val cachedWeatherCity: String = "",
    val cachedWeatherCondition: WeatherConditionKind = WeatherConditionKind.SUN,
    val cachedWeatherFetchedAtMs: Long = 0L
) {
    val hasParentalPin: Boolean get() = parentalPinHash.isNotBlank()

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
        val GLASS_OPACITY = floatPreferencesKey("glass_opacity")
        val BACKGROUND_DIM = floatPreferencesKey("background_dim")
        val BACKGROUND_BLUR = floatPreferencesKey("background_blur")
        val PRESET_WALLPAPER = stringPreferencesKey("preset_wallpaper")
        val BUNDLED_WALLPAPER = stringPreferencesKey("bundled_wallpaper")
        val BUNDLED_BLURRED = stringPreferencesKey("bundled_blurred_path")
        val CUSTOM_WALLPAPER = stringPreferencesKey("custom_wallpaper_path")
        val CUSTOM_BLURRED = stringPreferencesKey("custom_blurred_path")
        val WALLPAPER_TIMESTAMP = longPreferencesKey("wallpaper_timestamp")
        val REAL_BLUR_12 = booleanPreferencesKey("enable_real_blur_12")
        val PARENTAL_PIN_HASH = stringPreferencesKey("parental_pin_hash")
        val GROQ_API_KEY = stringPreferencesKey("groq_api_key")
        val GROQ_MODEL = stringPreferencesKey("groq_model")
        val AUTO_CHECK_UPDATES = booleanPreferencesKey("auto_check_updates")
        val AUTO_SYNC_HOURS = intPreferencesKey("auto_sync_hours")
        val LAST_LIVE_KEY = stringPreferencesKey("last_live_stream_key")
        val PREV_LIVE_KEY = stringPreferencesKey("prev_live_stream_key")
        val WEATHER_TEMP_C = intPreferencesKey("weather_temp_c")
        val WEATHER_CITY = stringPreferencesKey("weather_city")
        val WEATHER_CONDITION = stringPreferencesKey("weather_condition")
        val WEATHER_FETCHED_AT = longPreferencesKey("weather_fetched_at")
    }

    val settingsFlow: Flow<AppSettingsState> = context.dataStore.data.map { prefs ->
        val modeName = prefs[Keys.DEVICE_UI_MODE] ?: DeviceUiMode.UNSET.name
        val uiMode = runCatching { DeviceUiMode.valueOf(modeName) }
            .getOrDefault(DeviceUiMode.UNSET)

        val presetName = prefs[Keys.PRESET_WALLPAPER] ?: PresetWallpaper.COSMIC_NEBULA.name
        val preset = runCatching { PresetWallpaper.valueOf(presetName) }
            .getOrDefault(PresetWallpaper.COSMIC_NEBULA)

        val bundledName = prefs[Keys.BUNDLED_WALLPAPER] ?: BundledWallpaper.WALLPAPER_01.name
        val bundled = runCatching { BundledWallpaper.valueOf(bundledName) }
            .getOrDefault(BundledWallpaper.WALLPAPER_01)

        val storedGroqModel = prefs[Keys.GROQ_MODEL].orEmpty()
        val effectiveGroqModel = if (
            storedGroqModel.isBlank() ||
            storedGroqModel.startsWith("llama-3.3-70b", ignoreCase = true) ||
            storedGroqModel.startsWith("llama-3.1-8b", ignoreCase = true)
        ) {
            GroqAiService.PRIMARY_MODEL
        } else {
            storedGroqModel
        }

        val weatherCondName = prefs[Keys.WEATHER_CONDITION] ?: WeatherConditionKind.SUN.name
        val weatherCond = runCatching { WeatherConditionKind.valueOf(weatherCondName) }
            .getOrDefault(WeatherConditionKind.SUN)

        AppSettingsState(
            isLoaded = true,
            deviceUiMode = uiMode,
            glassOpacity = (prefs[Keys.GLASS_OPACITY] ?: 0.18f).coerceIn(0.06f, 0.55f),
            backgroundDim = (prefs[Keys.BACKGROUND_DIM] ?: 0.56f).coerceIn(0.05f, 0.94f),
            backgroundBlur = (prefs[Keys.BACKGROUND_BLUR] ?: 0.0f).coerceIn(0.0f, 1.0f),
            presetWallpaper = preset,
            bundledWallpaper = bundled,
            bundledBlurredPath = prefs[Keys.BUNDLED_BLURRED] ?: "",
            customWallpaperPath = prefs[Keys.CUSTOM_WALLPAPER] ?: "",
            customBlurredPath = prefs[Keys.CUSTOM_BLURRED] ?: "",
            wallpaperTimestamp = prefs[Keys.WALLPAPER_TIMESTAMP] ?: 0L,
            enableRealBlurAndroid12 = prefs[Keys.REAL_BLUR_12] ?: true,
            parentalPinHash = prefs[Keys.PARENTAL_PIN_HASH] ?: "",
            groqApiKey = prefs[Keys.GROQ_API_KEY] ?: "",
            groqModel = effectiveGroqModel,
            autoCheckUpdates = prefs[Keys.AUTO_CHECK_UPDATES] ?: true,
            autoSyncHours = prefs[Keys.AUTO_SYNC_HOURS] ?: 12,
            lastLiveStreamKey = prefs[Keys.LAST_LIVE_KEY] ?: "",
            previousLiveStreamKey = prefs[Keys.PREV_LIVE_KEY] ?: "",
            cachedWeatherTempC = prefs[Keys.WEATHER_TEMP_C],
            cachedWeatherCity = prefs[Keys.WEATHER_CITY] ?: "",
            cachedWeatherCondition = weatherCond,
            cachedWeatherFetchedAtMs = prefs[Keys.WEATHER_FETCHED_AT] ?: 0L
        )
    }

    suspend fun setDeviceUiMode(mode: DeviceUiMode) {
        context.dataStore.edit { it[Keys.DEVICE_UI_MODE] = mode.name }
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
        context.dataStore.edit { it[Keys.BACKGROUND_DIM] = value.coerceIn(0.05f, 0.94f) }
    }

    suspend fun setBackgroundBlur(value: Float) {
        context.dataStore.edit { it[Keys.BACKGROUND_BLUR] = value.coerceIn(0.0f, 1.0f) }
    }

    suspend fun setPresetWallpaper(preset: PresetWallpaper) {
        context.dataStore.edit {
            it[Keys.PRESET_WALLPAPER] = preset.name
            it[Keys.WALLPAPER_TIMESTAMP] = System.currentTimeMillis()
        }
    }

    suspend fun setBundledWallpaper(wallpaper: BundledWallpaper, blurredPath: String = "") {
        context.dataStore.edit {
            it[Keys.BUNDLED_WALLPAPER] = wallpaper.name
            it[Keys.BUNDLED_BLURRED] = blurredPath
            it[Keys.PRESET_WALLPAPER] = PresetWallpaper.BUNDLED_IMAGE.name
            it[Keys.WALLPAPER_TIMESTAMP] = System.currentTimeMillis()
        }
    }

    suspend fun setCustomWallpaper(rawPath: String, blurredPath: String, timestamp: Long = System.currentTimeMillis()) {
        context.dataStore.edit {
            it[Keys.CUSTOM_WALLPAPER] = rawPath
            it[Keys.CUSTOM_BLURRED] = blurredPath
            it[Keys.PRESET_WALLPAPER] = PresetWallpaper.CUSTOM_IMAGE.name
            it[Keys.WALLPAPER_TIMESTAMP] = timestamp
        }
    }

    suspend fun clearCustomWallpaper() {
        context.dataStore.edit {
            it[Keys.CUSTOM_WALLPAPER] = ""
            it[Keys.CUSTOM_BLURRED] = ""
            it[Keys.PRESET_WALLPAPER] = PresetWallpaper.COSMIC_NEBULA.name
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

    suspend fun setGroqConfig(apiKey: String, model: String = GroqAiService.PRIMARY_MODEL) {
        context.dataStore.edit {
            it[Keys.GROQ_API_KEY] = apiKey.trim()
            it[Keys.GROQ_MODEL] = model.trim().ifBlank { GroqAiService.PRIMARY_MODEL }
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
        glassOpacity: Float,
        backgroundDim: Float,
        backgroundBlur: Float,
        presetWallpaper: String,
        bundledWallpaper: String,
        enableRealBlur: Boolean,
        parentalPinHash: String,
        autoSyncHours: Int
    ) {
        context.dataStore.edit { prefs ->
            if (deviceUiMode.isNotBlank()) {
                runCatching { DeviceUiMode.valueOf(deviceUiMode) }.getOrNull()?.let { mode ->
                    if (mode != DeviceUiMode.UNSET) {
                        prefs[Keys.DEVICE_UI_MODE] = mode.name
                    }
                }
            }
            prefs[Keys.GLASS_OPACITY] = glassOpacity.coerceIn(0.06f, 0.55f)
            prefs[Keys.BACKGROUND_DIM] = backgroundDim.coerceIn(0.05f, 0.94f)
            prefs[Keys.BACKGROUND_BLUR] = backgroundBlur.coerceIn(0.0f, 1.0f)
            prefs[Keys.PRESET_WALLPAPER] = presetWallpaper
            if (bundledWallpaper.isNotBlank()) {
                prefs[Keys.BUNDLED_WALLPAPER] = bundledWallpaper
            }
            prefs[Keys.REAL_BLUR_12] = enableRealBlur
            prefs[Keys.PARENTAL_PIN_HASH] = parentalPinHash
            prefs[Keys.AUTO_SYNC_HOURS] = autoSyncHours
        }
    }

    companion object {
        fun hashPin(pin: String): String {
            val digest = MessageDigest.getInstance("SHA-256")
            val bytes = digest.digest(("zueko_salt_" + pin.trim()).toByteArray(Charsets.UTF_8))
            return bytes.joinToString("") { "%02x".format(it) }
        }
    }
}
