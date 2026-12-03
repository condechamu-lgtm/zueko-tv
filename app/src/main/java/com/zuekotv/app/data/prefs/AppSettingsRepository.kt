package com.zuekotv.app.data.prefs

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.zuekotv.app.data.model.PresetWallpaper
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.security.MessageDigest

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "zueko_settings")

data class AppSettingsState(
    val glassOpacity: Float = 0.18f,
    val backgroundDim: Float = 0.56f,
    val presetWallpaper: PresetWallpaper = PresetWallpaper.COSMIC_NEBULA,
    val customWallpaperPath: String = "",
    val customBlurredPath: String = "",
    val enableRealBlurAndroid12: Boolean = true,
    val parentalPinHash: String = "",
    val groqApiKey: String = "",
    val groqModel: String = "llama-3.3-70b-versatile",
    val autoCheckUpdates: Boolean = true,
    val autoSyncHours: Int = 12,
    val lastLiveStreamKey: String = "",
    val previousLiveStreamKey: String = ""
) {
    val hasParentalPin: Boolean get() = parentalPinHash.isNotBlank()
}

class AppSettingsRepository(private val context: Context) {

    private object Keys {
        val GLASS_OPACITY = floatPreferencesKey("glass_opacity")
        val BACKGROUND_DIM = floatPreferencesKey("background_dim")
        val PRESET_WALLPAPER = stringPreferencesKey("preset_wallpaper")
        val CUSTOM_WALLPAPER = stringPreferencesKey("custom_wallpaper_path")
        val CUSTOM_BLURRED = stringPreferencesKey("custom_blurred_path")
        val REAL_BLUR_12 = booleanPreferencesKey("enable_real_blur_12")
        val PARENTAL_PIN_HASH = stringPreferencesKey("parental_pin_hash")
        val GROQ_API_KEY = stringPreferencesKey("groq_api_key")
        val GROQ_MODEL = stringPreferencesKey("groq_model")
        val AUTO_CHECK_UPDATES = booleanPreferencesKey("auto_check_updates")
        val AUTO_SYNC_HOURS = intPreferencesKey("auto_sync_hours")
        val LAST_LIVE_KEY = stringPreferencesKey("last_live_stream_key")
        val PREV_LIVE_KEY = stringPreferencesKey("prev_live_stream_key")
    }

    val settingsFlow: Flow<AppSettingsState> = context.dataStore.data.map { prefs ->
        val presetName = prefs[Keys.PRESET_WALLPAPER] ?: PresetWallpaper.COSMIC_NEBULA.name
        val preset = runCatching { PresetWallpaper.valueOf(presetName) }
            .getOrDefault(PresetWallpaper.COSMIC_NEBULA)
        AppSettingsState(
            glassOpacity = (prefs[Keys.GLASS_OPACITY] ?: 0.18f).coerceIn(0.06f, 0.55f),
            backgroundDim = (prefs[Keys.BACKGROUND_DIM] ?: 0.56f).coerceIn(0.15f, 0.94f),
            presetWallpaper = preset,
            customWallpaperPath = prefs[Keys.CUSTOM_WALLPAPER] ?: "",
            customBlurredPath = prefs[Keys.CUSTOM_BLURRED] ?: "",
            enableRealBlurAndroid12 = prefs[Keys.REAL_BLUR_12] ?: true,
            parentalPinHash = prefs[Keys.PARENTAL_PIN_HASH] ?: "",
            groqApiKey = prefs[Keys.GROQ_API_KEY] ?: "",
            groqModel = prefs[Keys.GROQ_MODEL] ?: "llama-3.3-70b-versatile",
            autoCheckUpdates = prefs[Keys.AUTO_CHECK_UPDATES] ?: true,
            autoSyncHours = prefs[Keys.AUTO_SYNC_HOURS] ?: 12,
            lastLiveStreamKey = prefs[Keys.LAST_LIVE_KEY] ?: "",
            previousLiveStreamKey = prefs[Keys.PREV_LIVE_KEY] ?: ""
        )
    }

    suspend fun setGlassOpacity(value: Float) {
        context.dataStore.edit { it[Keys.GLASS_OPACITY] = value.coerceIn(0.06f, 0.55f) }
    }

    suspend fun setBackgroundDim(value: Float) {
        context.dataStore.edit { it[Keys.BACKGROUND_DIM] = value.coerceIn(0.15f, 0.94f) }
    }

    suspend fun setPresetWallpaper(preset: PresetWallpaper) {
        context.dataStore.edit { it[Keys.PRESET_WALLPAPER] = preset.name }
    }

    suspend fun setCustomWallpaper(rawPath: String, blurredPath: String) {
        context.dataStore.edit {
            it[Keys.CUSTOM_WALLPAPER] = rawPath
            it[Keys.CUSTOM_BLURRED] = blurredPath
            it[Keys.PRESET_WALLPAPER] = PresetWallpaper.CUSTOM_IMAGE.name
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

    suspend fun setGroqConfig(apiKey: String, model: String = "llama-3.3-70b-versatile") {
        context.dataStore.edit {
            it[Keys.GROQ_API_KEY] = apiKey.trim()
            it[Keys.GROQ_MODEL] = model.trim().ifBlank { "llama-3.3-70b-versatile" }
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
        glassOpacity: Float,
        backgroundDim: Float,
        presetWallpaper: String,
        enableRealBlur: Boolean,
        parentalPinHash: String,
        autoSyncHours: Int
    ) {
        context.dataStore.edit { prefs ->
            prefs[Keys.GLASS_OPACITY] = glassOpacity.coerceIn(0.06f, 0.55f)
            prefs[Keys.BACKGROUND_DIM] = backgroundDim.coerceIn(0.15f, 0.94f)
            prefs[Keys.PRESET_WALLPAPER] = presetWallpaper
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
