package com.zuekotv.app.data.model

import androidx.annotation.DrawableRes
import com.zuekotv.app.R

enum class SourceType(val label: String) {
    M3U_URL("Lista M3U / M3U8 (URL)"),
    M3U_FILE("Archivo M3U Local")
}

enum class MediaType(val label: String) {
    LIVE("TV en Vivo"),
    MOVIE("Películas"),
    SERIES("Series")
}

enum class UserAgentPreset(val label: String, val agentString: String) {
    DEFAULT("Por defecto (IPTVSmartersPro)", "IPTVSmartersPro"),
    VLC("VLC Media Player", "VLC/3.0.20 LibVLC/3.0.20"),
    IPTV_SMARTERS("IPTV Smarters", "IPTVSmartersPlayer"),
    CUSTOM("Personalizado", "");

    fun resolve(customValue: String): String {
        return if (this == CUSTOM && customValue.isNotBlank()) {
            customValue.trim()
        } else if (this == CUSTOM) {
            DEFAULT.agentString
        } else {
            agentString
        }
    }
}

enum class AspectRatioMode(val label: String) {
    FIT("Ajustar"),
    FILL("Llenar"),
    RATIO_16_9("16:9"),
    RATIO_4_3("4:3");

    fun next(): AspectRatioMode {
        val all = entries
        return all[(ordinal + 1) % all.size]
    }
}

enum class DeviceUiMode(val label: String, val shortLabel: String) {
    UNSET("Sin seleccionar", "Auto"),
    MOBILE("Celular / Tablet", "Celular / Tablet"),
    TV("Televisor (Google TV / TV Box)", "Televisor / Google TV")
}

enum class WeatherConditionKind {
    SUN,
    NIGHT,
    CLOUD,
    RAIN,
    SNOW
}

data class WeatherInfo(
    val temperatureC: Int,
    val city: String,
    val condition: WeatherConditionKind,
    val fetchedAtMs: Long
)

enum class PresetWallpaper(val label: String) {
    COSMIC_NEBULA("Nebulosa Espacial"),
    QUANTUM_ABYSS("Abismo Cuántico"),
    AURORA_VIOLET("Aurora Violeta"),
    PURE_OLED("Negro Puro OLED"),
    BUNDLED_IMAGE("Galería Integrada"),
    CUSTOM_IMAGE("Imagen Personalizada")
}

enum class BundledWallpaper(
    val label: String,
    @DrawableRes val resId: Int
) {
    WALLPAPER_01("Fondo 1", R.drawable.bg_gallery_01),
    WALLPAPER_02("Fondo 2", R.drawable.bg_gallery_02),
    WALLPAPER_03("Fondo 3", R.drawable.bg_gallery_03),
    WALLPAPER_04("Fondo 4", R.drawable.bg_gallery_04),
    WALLPAPER_05("Fondo 5", R.drawable.bg_gallery_05),
    WALLPAPER_06("Fondo 6", R.drawable.bg_gallery_06),
    WALLPAPER_07("Fondo 7", R.drawable.bg_gallery_07),
    WALLPAPER_08("Fondo 8", R.drawable.bg_gallery_08),
    WALLPAPER_09("Fondo 9", R.drawable.bg_gallery_09),
    WALLPAPER_10("Fondo 10", R.drawable.bg_gallery_10),
    WALLPAPER_11("Fondo 11", R.drawable.bg_gallery_11),
    WALLPAPER_12("Fondo 12", R.drawable.bg_gallery_12),
    WALLPAPER_13("Fondo 13", R.drawable.bg_gallery_13),
    WALLPAPER_14("Fondo 14", R.drawable.bg_gallery_14),
    WALLPAPER_15("Fondo 15", R.drawable.bg_gallery_15)
}

data class AiRecommendation(
    val streamKey: String,
    val title: String,
    val mediaType: MediaType,
    val reason: String,
    val synopsisEs: String
)

data class UpdateReleaseInfo(
    val tagName: String,
    val versionClean: String,
    val releaseName: String,
    val releaseNotes: String,
    val apkDownloadUrl: String,
    val apkSizeBytes: Long,
    val isNewer: Boolean
)

sealed class QrUploadEvent {
    data class M3uAdded(val name: String, val url: String) : QrUploadEvent()
    data class WallpaperUpdated(val filePath: String) : QrUploadEvent()
}

data class PlaybackRequest(
    val streamKey: String,
    val title: String,
    val subtitle: String = "",
    val streamUrl: String,
    val logoUrl: String = "",
    val mediaType: MediaType,
    val userAgent: String = UserAgentPreset.DEFAULT.agentString,
    val extraHeaders: Map<String, String> = emptyMap(),
    val seriesName: String = "",
    val seasonNumber: Int = 0,
    val episodeNumber: Int = 0,
    val startPositionMs: Long = 0L,
    val episodeQueue: List<PlaybackRequest> = emptyList(),
    val liveChannelQueue: List<PlaybackRequest> = emptyList(),
    val initialMultiviewSecond: PlaybackRequest? = null
)
