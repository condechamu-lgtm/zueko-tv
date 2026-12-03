package com.zuekotv.app.data.model

enum class SourceType(val label: String) {
    M3U_URL("Lista M3U / M3U8 (URL)"),
    M3U_FILE("Archivo M3U Local"),
    XTREAM("Xtream Codes"),
    STREMIO_ADDON("Plugin Stremio")
}

enum class MediaType(val label: String) {
    LIVE("TV en Vivo"),
    MOVIE("Películas"),
    SERIES("Series")
}

enum class UserAgentPreset(val label: String, val agentString: String) {
    DEFAULT("Por defecto (ZuekoTV)", "ZuekoTV/1.0 (Linux; Android; ExoPlayer)"),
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

enum class PresetWallpaper(val label: String) {
    COSMIC_NEBULA("Nebulosa Espacial"),
    QUANTUM_ABYSS("Abismo Cuántico"),
    AURORA_VIOLET("Aurora Violeta"),
    PURE_OLED("Negro Puro OLED"),
    CUSTOM_IMAGE("Imagen Personalizada")
}

data class StremioCatalogDef(
    val type: String,
    val id: String,
    val name: String,
    val genres: List<String> = emptyList()
)

data class StremioManifest(
    val id: String,
    val name: String,
    val version: String,
    val description: String,
    val logo: String?,
    val baseUrl: String,
    val manifestUrl: String,
    val types: List<String>,
    val catalogs: List<StremioCatalogDef>,
    val supportsMeta: Boolean,
    val supportsStream: Boolean
)

data class StremioStream(
    val addonName: String,
    val name: String,
    val title: String,
    val url: String,
    val headers: Map<String, String> = emptyMap()
)

data class StremioEpisodeMeta(
    val videoId: String,
    val season: Int,
    val episode: Int,
    val title: String,
    val overview: String,
    val thumbnail: String?,
    val released: String?
)

data class StremioDetailedMeta(
    val id: String,
    val type: String,
    val name: String,
    val poster: String?,
    val background: String?,
    val description: String,
    val releaseInfo: String,
    val imdbRating: String,
    val genres: List<String>,
    val episodes: List<StremioEpisodeMeta> = emptyList()
)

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
    data class XtreamAdded(val name: String, val serverUrl: String) : QrUploadEvent()
    data class StremioAdded(val manifestUrl: String) : QrUploadEvent()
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
