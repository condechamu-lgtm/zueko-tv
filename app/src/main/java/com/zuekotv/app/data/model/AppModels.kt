package com.zuekotv.app.data.model

import androidx.annotation.DrawableRes
import androidx.compose.runtime.Immutable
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

/**
 * 1-Tap Instant View Switcher inside M3U Playlists & Holographic Smart Folders.
 */
enum class ChannelViewMode(val label: String, val shortLabel: String) {
    GRID("Vista Cuadrícula", "Cuadrícula"),
    COMPACT_PRO("Lista Compacta Pro", "Compacta Pro"),
    ZAPPING_SPLIT("Zapping Rápido", "Zapping TV")
}

/**
 * Unified Explore Hub Sub-Tabs (Carpetas Holográficas 3D, Películas, Series, Gestor de Listas M3U).
 */
enum class ExploreSubTab(val label: String) {
    FOLDERS_3D("Carpetas 3D"),
    MOVIES("Películas"),
    SERIES("Series"),
    PLAYLISTS("Listas M3U")
}

/**
 * Automatic Holographic 3D Smart Folders for M3U channels, VOD, and Catalogs.
 */
enum class SmartFolderKind(
    val label: String,
    val subtitle: String
) {
    FAVORITES("Favoritos", "Tus canales y títulos destacados"),
    RECENTS("Recientes", "Últimos vistos y en progreso"),
    SPORTS("Deportes", "Fútbol, motor, ligas y eventos en vivo"),
    MOVIES_SERIES("Cine y Series", "Películas, estrenos y temporadas"),
    KIDS("Infantil", "Animación, familia y programación kids"),
    NEWS("Noticias", "Informativos 24h e internacionales"),
    MUSIC("Música", "Conciertos, hits y canales musicales"),
    ALL_LISTS("Todas las Listas", "Vista global de todas tus fuentes activas")
}

@Immutable
data class SmartFolderSummary(
    val kind: SmartFolderKind,
    val totalCount: Int,
    val activeHealthFraction: Float = 1.0f,
    val statusText: String = "Conectado"
)

@Immutable
data class HeroShowcaseItem(
    val key: String,
    val title: String,
    val synopsis: String,
    val backdropUrl: String,
    val posterUrl: String = "",
    val mediaType: MediaType,
    val qualityBadge: String = "HD",
    val languageBadge: String = "LATINO",
    val extraBadge: String = "",
    val vodCard: VodCatalogCardItem? = null,
    val m3uStreamKey: String = ""
)

@Immutable
data class AddonQuickPingState(
    val url: String = "",
    val isChecking: Boolean = false,
    val isReachable: Boolean? = null,
    val latencyMs: Long = 0L,
    val addonName: String = "",
    val message: String = ""
)

@Immutable
data class ZuekoAiUniversalReply(
    val answerEs: String,
    val matchedM3uKeys: List<String> = emptyList(),
    val recommendedTitles: List<AiSemanticTitleSuggestion> = emptyList()
)

enum class VodSectionFilter(val label: String) {
    ALL("Todos"),
    BY_ADDON("Por Add-on"),
    MY_M3U("Mis M3U"),
    MY_LIST("Mi Lista")
}

enum class VodStreamFilterChip(val label: String) {
    ALL("Todos"),
    LATIN_ESP("Latino/Esp"),
    Q_1080P("1080p"),
    Q_4K("4K"),
    DIRECT("Directo"),
    TORRENT("Torrent ⚡")
}

enum class RandomWallpaperInterval(val label: String, val minutes: Int) {
    EVERY_1_MIN("Aleatorio 1 min (Predeterminado)", 1),
    EVERY_3_MIN("Cada 3 min", 3),
    EVERY_5_MIN("Cada 5 min", 5),
    EVERY_15_MIN("Cada 15 min", 15),
    EVERY_30_MIN("Cada 30 min", 30),
    ON_APP_OPEN("Al abrir la app", 0)
}

enum class BufferProfile(
    val label: String,
    val shortLabel: String,
    val minBufferMs: Int,
    val maxBufferMs: Int,
    val bufferForPlaybackMs: Int,
    val bufferForPlaybackAfterRebufferMs: Int,
    val targetBufferBytes: Int
) {
    TURBO_INSTANT(
        label = "Turbo TV Inicio Rápido (1.5s • 15s-35s)",
        shortLabel = "Turbo TV",
        minBufferMs = 15_000,
        maxBufferMs = 35_000,
        bufferForPlaybackMs = 1_500,
        bufferForPlaybackAfterRebufferMs = 3_000,
        targetBufferBytes = 24 * 1024 * 1024
    ),
    LIGHT(
        label = "Ligero Extremo (TV 1-2 GB RAM • 16 MB)",
        shortLabel = "Ligero",
        minBufferMs = 10_000,
        maxBufferMs = 25_000,
        bufferForPlaybackMs = 1_500,
        bufferForPlaybackAfterRebufferMs = 3_000,
        targetBufferBytes = 16 * 1024 * 1024
    ),
    BALANCED(
        label = "Equilibrado (32 MB)",
        shortLabel = "Equilibrado",
        minBufferMs = 15_000,
        maxBufferMs = 50_000,
        bufferForPlaybackMs = 2_500,
        bufferForPlaybackAfterRebufferMs = 5_000,
        targetBufferBytes = 32 * 1024 * 1024
    ),
    HIGH(
        label = "Alto (Wi-Fi inestable • 48 MB)",
        shortLabel = "Alto",
        minBufferMs = 30_000,
        maxBufferMs = 90_000,
        bufferForPlaybackMs = 3_000,
        bufferForPlaybackAfterRebufferMs = 6_000,
        targetBufferBytes = 48 * 1024 * 1024
    )
}

enum class SubtitleSizeOption(val label: String, val sizeSp: Float) {
    SMALL("Pequeño", 16f),
    NORMAL("Normal", 22f),
    LARGE("Grande", 29f)
}

enum class SubtitleColorOption(val label: String) {
    WHITE("Blanco"),
    YELLOW("Amarillo")
}

enum class SubtitleBgOption(val label: String) {
    TRANSPARENT("Transparente"),
    TRANSLUCENT("Translúcido"),
    DARK("Oscuro")
}

enum class PreferredAudioLang(val label: String, val isoCodes: List<String>) {
    LATINO_ES("Español / Latino", listOf("es-419", "es-MX", "es", "spa")),
    ENGLISH("Inglés", listOf("en", "eng")),
    ORIGINAL("Original", emptyList())
}

enum class PreferredSubtitleLang(val label: String, val isoCodes: List<String>) {
    SPANISH("Español", listOf("es-419", "es-MX", "es", "spa")),
    ENGLISH("Inglés", listOf("en", "eng")),
    DISABLED("Desactivados", emptyList())
}

enum class GroqMoodChip(val label: String, val promptHint: String) {
    SURPRISE("Sorpréndeme", "Sorpréndeme con una joya imperdible y muy entretenida"),
    ACTION("Acción", "Acción intensa, adrenalina y ritmo trepidante"),
    LAUGH("Reír", "Comedia ingeniosa y divertida para reír"),
    SUSPENSE("Suspenso", "Suspenso atrapante, misterio o giros inesperados"),
    SHORT("Corta (<95 min)", "Película ágil y corta de menos de 95 minutos"),
    ANIME("Anime", "Anime destacado con gran historia y animación")
}

enum class UserAgentPreset(val label: String, val agentString: String) {
    DEFAULT("Por defecto (VLC/3.0.18)", "VLC/3.0.18 LibVLC/3.0.18"),
    VLC("VLC Media Player", "VLC/3.0.18 LibVLC/3.0.18"),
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
    ZOOM("Zoom sin barras"),
    SIXTEEN_NINE("16:9"),
    FILL("Estirar");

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
    WALLPAPER_15("Fondo 15", R.drawable.bg_gallery_15),
    WALLPAPER_16("Fondo 16", R.drawable.bg_gallery_16),
    WALLPAPER_17("Fondo 17", R.drawable.bg_gallery_17),
    WALLPAPER_18("Fondo 18", R.drawable.bg_gallery_18),
    WALLPAPER_19("Fondo 19", R.drawable.bg_gallery_19),
    WALLPAPER_20("Fondo 20", R.drawable.bg_gallery_20),
    WALLPAPER_21("Fondo 21", R.drawable.bg_gallery_21),
    WALLPAPER_22("Fondo 22", R.drawable.bg_gallery_22),
    WALLPAPER_23("Fondo 23", R.drawable.bg_gallery_23),
    WALLPAPER_24("Fondo 24", R.drawable.bg_gallery_24),
    WALLPAPER_25("Fondo 25", R.drawable.bg_gallery_25),
    WALLPAPER_26("Fondo 26", R.drawable.bg_gallery_26),
    WALLPAPER_27("Fondo 27", R.drawable.bg_gallery_27),
    WALLPAPER_28("Fondo 28", R.drawable.bg_gallery_28),
    WALLPAPER_29("Fondo 29", R.drawable.bg_gallery_29),
    WALLPAPER_30("Fondo 30", R.drawable.bg_gallery_30),
    PACK_01("Pack 31", R.drawable.bg_pack_1),
    PACK_02("Pack 32", R.drawable.bg_pack_2),
    PACK_03("Pack 33", R.drawable.bg_pack_3),
    PACK_04("Pack 34", R.drawable.bg_pack_4),
    PACK_05("Pack 35", R.drawable.bg_pack_5),
    PACK_06("Pack 36", R.drawable.bg_pack_6),
    PACK_07("Pack 37", R.drawable.bg_pack_7),
    PACK_08("Pack 38", R.drawable.bg_pack_8),
    PACK_09("Pack 39", R.drawable.bg_pack_9),
    PACK_10("Pack 40", R.drawable.bg_pack_10),
    PACK_11("Pack 41", R.drawable.bg_pack_11),
    PACK_12("Pack 42", R.drawable.bg_pack_12),
    PACK_13("Pack 43", R.drawable.bg_pack_13),
    PACK_14("Pack 44", R.drawable.bg_pack_14),
    PACK_15("Pack 45", R.drawable.bg_pack_15)
}

// --- Universal VOD Catalog & Open Add-on Models ---

@Immutable
data class AddonCatalogSpec(
    val rawType: String,
    val id: String,
    val name: String,
    val isBrowseable: Boolean = true,
    val defaultExtraKey: String = "",
    val defaultExtraVal: String = "",
    val supportsSearch: Boolean = false,
    val supportsSkip: Boolean = true,
    val filterExtraKey: String = "",
    val filterOptions: List<String> = emptyList()
)

@Immutable
data class VodCatalogCardItem(
    val id: String,
    val imdbId: String = "",
    val rawCatalogType: String = "",
    val mediaType: MediaType,
    val title: String,
    val posterUrl: String,
    val backdropUrl: String = "",
    val year: String = "",
    val rating: String = "",
    val genre: String = "",
    val synopsis: String = "",
    val sourceAddonId: Long = 0L,
    val sourceAddonName: String = "",
    val aiReason: String = "",
    /** v1.3.0: Stremio `runtime` (e.g. "118 min") for the 1.0s D-Pad focus preview strip. */
    val runtime: String = ""
) {
    val effectiveId: String get() = imdbId.ifBlank { id }
    val primaryMetaId: String get() = id.ifBlank { imdbId }
}

@Immutable
data class VodCatalogRow(
    val rowId: String,
    val title: String,
    val items: List<VodCatalogCardItem>,
    val isAddonRow: Boolean = false,
    val addonId: Long = 0L,
    val addonName: String = ""
)

/**
 * v1.2.4: One Inicio row slot per browseable catalog declared in the `manifest.json` of EVERY active add-on.
 * Built instantly from the Room-cached manifests (0 network); items are fetched lazily per viewport.
 */
@Immutable
data class HomeCatalogSlot(
    val key: String,
    val addonId: Long,
    val addonName: String,
    val title: String,
    val spec: AddonCatalogSpec
)

/** Lazy per-row load state for an Inicio catalog slot (placeholder while loading, 20-min freshness). */
@Immutable
data class HomeCatalogRowState(
    val items: List<VodCatalogCardItem> = emptyList(),
    val isLoading: Boolean = false,
    val fetchedAtMs: Long = 0L,
    val failed: Boolean = false
)

@Immutable
data class VodEpisodeInfo(
    val episodeId: String,
    val season: Int,
    val episode: Int,
    val title: String,
    val synopsis: String = "",
    val thumbnailUrl: String = "",
    val released: String = ""
)

@Immutable
data class VodDetailedMeta(
    val imdbId: String,
    val rawCatalogType: String = "",
    val sourceAddonId: Long = 0L,
    val mediaType: MediaType,
    val title: String,
    val posterUrl: String,
    val backdropUrl: String,
    val year: String,
    val rating: String,
    val genres: String,
    val synopsis: String,
    val isSynopsisAiTranslated: Boolean = false,
    val youtubeTrailerId: String = "",
    val episodes: List<VodEpisodeInfo> = emptyList(),
    val runtime: String = "",
    val ageCertification: String = "",
    val director: String = "",
    val cast: String = ""
)

@Immutable
data class VodAddonStream(
    val addonName: String,
    val title: String,
    val qualityBadge: String,
    val languageBadge: String,
    val directUrl: String = "",
    val externalOrMagnetUri: String = "",
    val isTorrent: Boolean = false,
    val isDebrid: Boolean = false,
    val isYouTube: Boolean = false,
    val ytId: String = "",
    val infoHash: String = "",
    val fileIdx: Int? = null,
    val trackerSources: List<String> = emptyList(),
    val sizeGb: Double? = null,
    val sizeLabel: String = "",
    val seeders: Int? = null,
    val isRecommendedForTv: Boolean = false,
    val isAiRecommended: Boolean = false,
    val smartScore: Int = 0,
    val requiresExternalApp: Boolean = false,
    val requestHeaders: Map<String, String> = emptyMap(),
    val videoHash: String = ""
) {
    val sourceKindBadge: String
        get() = when {
            isDebrid -> "DEBRID ⚡"
            isTorrent -> "TORRENT ⚡"
            isYouTube -> "YOUTUBE"
            else -> "DIRECTO"
        }
}

@Immutable
data class AddonDiagnosticResult(
    val addonId: Long,
    val isOk: Boolean,
    val summary: String,
    val latencyMs: Long = 0L,
    val typesDetected: List<String> = emptyList(),
    val idPrefixesDetected: List<String> = emptyList(),
    val catalogCount: Int = 0,
    val testedUrl: String = "",
    val httpCode: Int = 0,
    val itemsReturned: Int = 0,
    val rawError: String = "",
    val checkedAtMs: Long = System.currentTimeMillis()
)

@Immutable
data class ExternalSubtitleTrack(
    val id: String,
    val url: String,
    val language: String,
    val label: String
)

// --- Live Player Isolated Technical Monitor Metrics ---

@Immutable
data class LivePlayerMonitorMetrics(
    val torrentCacheBytes: Long = 0L,
    val freeDiskBytes: Long = 0L,
    val totalDiskBytes: Long = 0L,
    val usedRamBytes: Long = 0L,
    val totalRamBytes: Long = 0L,
    val isLowRam: Boolean = false,
    val bufferAheadSec: Long = 0L,
    val resolutionAndFps: String = "",
    val videoCodec: String = "",
    val audioCodec: String = ""
) {
    val isDiskCriticallyLow: Boolean
        get() = freeDiskBytes in 1L..(500L * 1024L * 1024L)
}

// --- Smart Roulette ("¿Qué veo hoy?") & Orbital Taste DNA Models ---

enum class RouletteFilterMode(val label: String) {
    ALL("Todo (7.0+)"),
    MOVIES("Películas"),
    SERIES("Series"),
    MY_LIST("Mi Lista")
}

enum class OrbitalRouletteMode(val label: String, val promptHint: String) {
    ANY("Cualquiera", "Equilibrio 75% afinidad a mi ADN Cinéfilo + 25% sorpresa imperdible"),
    FAST_UNDER_95("Rápida < 95 min", "Película ágil y directa de menos de 95 minutos sin relleno"),
    HIDDEN_GEM("Joya oculta", "Joya oculta o de culto muy bien valorada y sorprendente"),
    ADDICTIVE_SERIES("Serie adictiva", "Serie adictiva con capítulos que enganchan desde el minuto 1"),
    FAMILY("En familia", "Aventura, animación o cine ideal para disfrutar en familia")
}

enum class QuickTasteFeedback(val code: String, val label: String) {
    NONE("", "Sin valorar"),
    LOVED("LOVED", "Me encantó"),
    NOT_FOR_ME("NOT_FOR_ME", "No es para mí")
}

@Immutable
data class GenreAffinityScore(
    val genre: String,
    val weight: Float,
    val percentage: Int
)

@Immutable
data class UserTasteSnapshot(
    val totalInteractions: Int = 0,
    val completedCount: Int = 0,
    val abandonedCount: Int = 0,
    val lovedCount: Int = 0,
    val topGenres: List<GenreAffinityScore> = emptyList(),
    val paceAndTone: String = "Equilibrado • Explorador",
    val idealDurationMinutes: Int = 110,
    val movieAffinityPercent: Int = 55,
    val seriesAffinityPercent: Int = 45,
    val peakViewingSlot: String = "Noche Estelar (20:00 - 23:59)",
    val preferredLanguage: String = "Español Latino",
    val activeMood: String = "Equilibrado",
    val excludedKeys: Set<String> = emptySet()
) {
    fun toCompactGroqPromptContext(): String {
        val topG = if (topGenres.isEmpty()) {
            "Ciencia Ficción, Acción, Thriller, Aventura"
        } else {
            topGenres.take(5).joinToString(", ") { "${it.genre} (${it.percentage}%)" }
        }
        return "ADN Cinéfilo: Top géneros=[$topG] | Ritmo/Tono=$paceAndTone | " +
            "Duración ideal=~${idealDurationMinutes}min | Afinidad=${movieAffinityPercent}% Cine / ${seriesAffinityPercent}% Series | " +
            "Horario pico=$peakViewingSlot | Idioma=$preferredLanguage | Ánimo actual=$activeMood | " +
            "Completados=$completedCount, Favoritos=$lovedCount."
    }
}

enum class WeeklyPriorityTier(val label: String, val sortRank: Int) {
    WATCH_TODAY("Ver Hoy", 0),
    THIS_WEEK("Esta Semana", 1),
    BACKLOG("Pendientes", 2)
}

enum class CineProSubTab(val label: String) {
    SEMANA_ZUEKO("Semana Zueko"),
    TOP_RANKINGS("Top Año & Mes"),
    INTERACTIVE_RANKING("Ranking Detallado"),
    BEST_REMAKES("Mejores Remakes"),
    RELEASES_UPCOMING("Estrenos & Próximos"),
    MOVIES_CATALOG("Películas"),
    SERIES_CATALOG("Series"),
    FOLDERS_3D("Carpetas 3D")
}

enum class SettingsHubSubTab(val label: String) {
    STREMIO_ADDONS("Complementos Stremio"),
    M3U_LISTS("Listas M3U"),
    QR_BRIDGE("Puente QR Móvil↔TV"),
    DYNAMIC_BACKGROUNDS("Fondos Dinámicos"),
    SYSTEM_AI_PLAYER("Sistema, Caché & Groq AI")
}

@Immutable
data class AtmosphereWallpaperItem(
    val key: String,
    val label: String,
    val bundled: BundledWallpaper? = null,
    val customFilePath: String = "",
    val isIncludedInRotation: Boolean = true
) {
    val isCustomPhoto: Boolean get() = customFilePath.isNotBlank()
}

@Immutable
data class RemakeSpotlightItem(
    val id: String,
    val title: String,
    val originalYear: String,
    val remakeYear: String,
    val rating: String,
    val genre: String,
    val posterUrl: String,
    val backdropUrl: String,
    val director: String,
    val aiComparisonEs: String,
    val vodCard: VodCatalogCardItem
)

@Immutable
data class UpcomingReleaseItem(
    val id: String,
    val title: String,
    val releaseDateIso: String,
    val releaseDateDisplay: String,
    val daysRemaining: Int,
    val genre: String,
    val synopsisEs: String,
    val posterUrl: String,
    val backdropUrl: String,
    val youtubeTrailerId: String,
    val vodCard: VodCatalogCardItem? = null
)

@Immutable
data class DeviceHealthTelemetry(
    val availRamMb: Long = 1024L,
    val totalRamMb: Long = 2048L,
    val freeDiskMb: Long = 2048L,
    val torrentCacheMb: Long = 0L,
    val imageCacheMb: Long = 0L,
    val isTvOrLowRam: Boolean = true
) {
    val isRamTight: Boolean get() = availRamMb < 550L || isTvOrLowRam
    val isDiskTight: Boolean get() = freeDiskMb < 1200L
}

@Immutable
data class BestUrlSelectionResult(
    val bestIndex: Int,
    val score: Int,
    val latencyMs: Long = 0L,
    val httpStatus: Int = 0,
    val reasonEs: String,
    val isAiVerified: Boolean = false,
    val runnerUpIndex: Int = -1,
    val summaryLineEs: String = "",
    val ramSafeBadge: String = "Seguro para RAM del TV"
)

enum class MoviesGridFilterChip(val label: String, val genreToken: String = "") {
    RECENT_RELEASES("Estrenos"),
    TOP_YEAR("Top del Año"),
    TOP_MONTH("Top del Mes"),
    REMAKES("Remakes"),
    UPCOMING("Por Estrenar"),
    GENRE_ACTION("Acción", "Action"),
    GENRE_SCIFI("Ciencia Ficción", "Sci-Fi"),
    GENRE_THRILLER("Suspenso", "Thriller"),
    GENRE_COMEDY("Comedia", "Comedy"),
    GENRE_ANIMATION("Animación", "Animation"),
    GENRE_DRAMA("Drama", "Drama"),
    GENRE_HORROR("Terror", "Horror")
}

enum class TodayForYouMood(val label: String, val promptHint: String) {
    AUTO("Auto", "Equilibrio ideal según mi ADN Cinéfilo y la hora actual del día"),
    RELAXED("Relajado", "Algo fluido, entretenido y agradable para desconectar sin estrés"),
    ACTION("Acción", "Acción intensa, aventura y ritmo trepidante"),
    SUSPENSE("Suspenso", "Suspenso atrapante, misterio o giros inteligentes"),
    SHORT_UNDER_95("Corta < 95 min", "Historia ágil, directa y compacta de menos de 95 minutos"),
    FAMILY("En familia", "Aventura, comedia o animación ideal para disfrutar todos juntos")
}

@Immutable
data class TodayForYouPick(
    val key: String,
    val title: String,
    val year: String = "",
    val rating: String = "",
    val mediaType: MediaType = MediaType.MOVIE,
    val posterUrl: String = "",
    val backdropUrl: String = "",
    val reasonTodayEs: String,
    val sourceBadge: String = "Catálogo",
    val vodCard: VodCatalogCardItem? = null,
    val m3uStreamKey: String = ""
)

enum class DoctorHealthLevel(val label: String) {
    GREEN("Óptimo"),
    YELLOW("Atención"),
    RED("Acción recomendada")
}

enum class DoctorActionKind {
    DISABLE_DEAD_ADDONS,
    CLEAR_CACHE_AND_RAM,
    RECOVER_GROQ_MODEL,
    ENABLE_TURBO_TV
}

@Immutable
data class DoctorActionFix(
    val kind: DoctorActionKind,
    val buttonLabel: String,
    val descriptionEs: String,
    val targetAddonIds: List<Long> = emptyList()
)

@Immutable
data class DoctorZuekoReport(
    val level: DoctorHealthLevel,
    val headlineEs: String,
    val aiDiagnosisEs: String,
    val addonsChecked: Int,
    val addonsHealthy: Int,
    val avgAddonLatencyMs: Long,
    val m3uListsActive: Int,
    val m3uChannelsTotal: Int,
    val groqStatusEs: String,
    val activeGroqModel: String,
    val networkLatencyMs: Long,
    val availRamMb: Long,
    val totalRamMb: Long,
    val freeDiskMb: Long,
    val cacheUsedMb: Long,
    val actions: List<DoctorActionFix> = emptyList(),
    val checkedAtMs: Long = System.currentTimeMillis()
)

@Immutable
data class RoulettePick(
    val key: String,
    val title: String,
    val mediaType: MediaType,
    val posterUrl: String,
    val backdropUrl: String = "",
    val year: String = "",
    val rating: String = "",
    val genre: String = "",
    val synopsis: String = "",
    val aiReason: String = "",
    val sourceLabel: String = "",
    val affinityMatchPercent: Int = 88,
    val isSurpriseGem: Boolean = false,
    val vodCard: VodCatalogCardItem? = null,
    val m3uStreamKey: String = ""
)

@Immutable
data class AiSemanticTitleSuggestion(
    val title: String,
    val originalTitle: String = "",
    val year: String = "",
    val mediaType: MediaType = MediaType.MOVIE,
    val reason: String = ""
)

@Immutable
data class AiWhatIsItAboutInfo(
    val title: String,
    val premise: String,
    val toneTags: List<String>,
    val similarTitles: List<AiSemanticTitleSuggestion>
)

@Immutable
data class AiStreamAdvice(
    val recommendedIndex: Int,
    val explanation: String
)

@Immutable
data class LowStorageTorrentPrompt(
    val freeDiskMb: Long,
    val pendingStream: VodAddonStream,
    val forceFromStart: Boolean,
    val directAlternative: VodAddonStream? = null
)

// --- Native Sequential Torrent Streaming Engine State ---

enum class TorrentStreamPhase {
    IDLE,
    CONNECTING_PEERS,
    FETCHING_METADATA,
    PREBUFFERING,
    STREAMING,
    ERROR
}

@Immutable
data class TorrentSessionState(
    val phase: TorrentStreamPhase = TorrentStreamPhase.IDLE,
    val statusText: String = "",
    val peers: Int = 0,
    val seeds: Int = 0,
    val downloadSpeedBytesPerSec: Long = 0L,
    val bufferedBytes: Long = 0L,
    val targetPrebufferBytes: Long = 16L * 1024L * 1024L,
    val fileSizeBytes: Long = 0L,
    val progressFraction: Float = 0f,
    val localStreamUrl: String = "",
    val fileName: String = "",
    val errorMessage: String = ""
)

@Immutable
data class AiRecommendation(
    val streamKey: String,
    val title: String,
    val mediaType: MediaType,
    val reason: String,
    val synopsisEs: String
)

@Immutable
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
    data class AddonAdded(val name: String, val manifestUrl: String) : QrUploadEvent()
    data class WallpaperUpdated(val filePath: String) : QrUploadEvent()
    data class GalleryWallpaperAdded(val count: Int, val latestPath: String) : QrUploadEvent()
    data class RemoteSearchSent(val query: String) : QrUploadEvent()
}

enum class GlobalSearchSourceTab(val label: String) {
    STREMIO_CINE_SERIES("Stremio Cine/Series"),
    M3U_LISTS("Listas M3U")
}

enum class M3uExclusiveSubFilter(val label: String) {
    /** v1.3.0: Built-in auto-updating "🇨🇴 TV Colombia (En Vivo)" list — lives ONLY inside "Listas M3U". */
    TV_COLOMBIA("🇨🇴 TV Colombia"),
    LIVE_TV("TV en Vivo"),
    MOVIES_M3U("Películas M3U"),
    SERIES_M3U("Series M3U"),
    FAVORITES_M3U("Favoritos M3U")
}

@Immutable
data class PlaybackRequest(
    val streamKey: String,
    val imdbId: String = "",
    val rawCatalogType: String = "",
    val sourceAddonId: Long = 0L,
    val title: String,
    val subtitle: String = "",
    val channelNumber: Int = 0,
    val currentEpgTitle: String = "",
    val streamUrl: String,
    val isTorrentStream: Boolean = false,
    val torrentMagnetOrHash: String = "",
    val torrentFileIdx: Int? = null,
    val torrentTrackers: List<String> = emptyList(),
    val streamQueue: List<VodAddonStream> = emptyList(),
    val activeStreamIndex: Int = 0,
    val logoUrl: String = "",
    val backdropUrl: String = "",
    val mediaType: MediaType,
    val addonName: String = "",
    val userAgent: String = UserAgentPreset.DEFAULT.agentString,
    val extraHeaders: Map<String, String> = emptyMap(),
    val externalSubtitles: List<ExternalSubtitleTrack> = emptyList(),
    val seriesName: String = "",
    val seasonNumber: Int = 0,
    val episodeNumber: Int = 0,
    val nextVodEpisode: VodEpisodeInfo? = null,
    val vodSeriesMeta: VodDetailedMeta? = null,
    val startPositionMs: Long = 0L,
    val episodeQueue: List<PlaybackRequest> = emptyList(),
    val liveChannelQueue: List<PlaybackRequest> = emptyList(),
    val initialMultiviewSecond: PlaybackRequest? = null,
    /**
     * v1.3.0: Multi-signal live channel (TV Colombia): if the active signal does not start within
     * [silentFailoverMs] or fails, the player silently jumps to the next backup signal in [streamQueue].
     */
    val isMultiSignalLive: Boolean = false,
    val silentFailoverMs: Long = 0L
)

// ==========================================================================================
// v1.4.0 PRO — Hybrid Visual Styles, Per-Style Wallpapers & GPU WallpaperTransformConfig
// ==========================================================================================

enum class HomeVisualStyleMode(val label: String, val shortLabel: String) {
    HYBRID_ORBIT_WAVES("🪐 Modo Híbrido (Órbita + Ondas)", "🪐 Híbrido"),
    ORBIT_ONLY("🌌 Solo Órbita Infinita", "🌌 Órbita"),
    WAVES_ONLY("🌊 Solo Ondas 3 Filas", "🌊 Ondas")
}

enum class WallpaperVisualStyle(val label: String, val defaultAtmosphereDesc: String) {
    ORBIT_INFINITE("🌌 Órbita Infinita", "Fondo cósmico espacial profundo"),
    FLUID_WAVES_SATURN("🪐 Ondas Fluidas", "Fondo espacial con Saturno luminoso"),
    M3U_NEON_SPHERES("🌐 Esferas M3U", "Fondo estelar oscuro neón")
}

enum class WallpaperFitMode(val label: String) {
    COVER("Cubrir Pantalla"),
    FIT("Ajustar Completa")
}

enum class StyleWallpaperSourceKind(val label: String) {
    STYLE_DEFAULT("Predeterminado del estilo"),
    BUNDLED_WEBP("Galería WebP integrada"),
    CUSTOM_IMAGE("Imagen personalizada")
}

@Immutable
data class StyleWallpaperBinding(
    val sourceKind: StyleWallpaperSourceKind = StyleWallpaperSourceKind.STYLE_DEFAULT,
    val bundledWallpaperName: String = BundledWallpaper.PACK_01.name,
    val customImagePath: String = ""
) {
    fun toJson(): org.json.JSONObject = org.json.JSONObject()
        .put("kind", sourceKind.name)
        .put("bundled", bundledWallpaperName)
        .put("custom", customImagePath)

    companion object {
        fun fromJson(obj: org.json.JSONObject?): StyleWallpaperBinding {
            if (obj == null) return StyleWallpaperBinding()
            val kind = runCatching {
                StyleWallpaperSourceKind.valueOf(obj.optString("kind", StyleWallpaperSourceKind.STYLE_DEFAULT.name))
            }.getOrDefault(StyleWallpaperSourceKind.STYLE_DEFAULT)
            return StyleWallpaperBinding(
                sourceKind = kind,
                bundledWallpaperName = obj.optString("bundled", BundledWallpaper.PACK_01.name),
                customImagePath = obj.optString("custom", "")
            )
        }

        fun encodeMap(map: Map<WallpaperVisualStyle, StyleWallpaperBinding>): String {
            val root = org.json.JSONObject()
            map.forEach { (style, binding) -> root.put(style.name, binding.toJson()) }
            return root.toString()
        }

        fun decodeMap(raw: String): Map<WallpaperVisualStyle, StyleWallpaperBinding> {
            if (raw.isBlank()) return emptyMap()
            return runCatching {
                val root = org.json.JSONObject(raw)
                val out = LinkedHashMap<WallpaperVisualStyle, StyleWallpaperBinding>()
                WallpaperVisualStyle.entries.forEach { style ->
                    root.optJSONObject(style.name)?.let { obj ->
                        out[style] = fromJson(obj)
                    }
                }
                out
            }.getOrDefault(emptyMap())
        }
    }
}

@Immutable
data class WallpaperTransformConfig(
    val zoom: Float = 1.0f,
    val offsetX: Float = 0.0f,
    val offsetY: Float = 0.0f,
    val flipHorizontal: Boolean = false,
    val flipVertical: Boolean = false,
    val rotationDegrees: Float = 0.0f,
    val fitMode: WallpaperFitMode = WallpaperFitMode.COVER,
    val veilDarkness: Float = DEFAULT_VEIL,
    val sideVignette: Boolean = false
) {
    fun clamped(): WallpaperTransformConfig {
        val safeZoom = if (zoom.isFinite()) zoom.coerceIn(MIN_ZOOM, MAX_ZOOM) else 1.0f
        val safeOx = if (offsetX.isFinite()) offsetX.coerceIn(MIN_OFFSET, MAX_OFFSET) else 0.0f
        val safeOy = if (offsetY.isFinite()) offsetY.coerceIn(MIN_OFFSET, MAX_OFFSET) else 0.0f
        val safeRot = if (rotationDegrees.isFinite()) {
            val mod = rotationDegrees % 360f
            if (mod < 0f) mod + 360f else mod
        } else 0.0f
        val safeVeil = if (veilDarkness.isFinite()) veilDarkness.coerceIn(MIN_VEIL, MAX_VEIL) else DEFAULT_VEIL
        return copy(
            zoom = safeZoom,
            offsetX = safeOx,
            offsetY = safeOy,
            rotationDegrees = safeRot,
            veilDarkness = safeVeil
        )
    }

    fun rotate90(): WallpaperTransformConfig = copy(rotationDegrees = rotationDegrees + 90f).clamped()
    fun nudgeRotation(deltaDeg: Float): WallpaperTransformConfig = copy(rotationDegrees = rotationDegrees + deltaDeg).clamped()
    fun nudgeZoom(delta: Float): WallpaperTransformConfig = copy(zoom = zoom + delta).clamped()
    fun nudgeOffset(dx: Float, dy: Float): WallpaperTransformConfig =
        copy(offsetX = offsetX + dx, offsetY = offsetY + dy).clamped()

    fun toJson(): org.json.JSONObject {
        val c = clamped()
        return org.json.JSONObject()
            .put("zoom", c.zoom.toDouble())
            .put("ox", c.offsetX.toDouble())
            .put("oy", c.offsetY.toDouble())
            .put("fh", c.flipHorizontal)
            .put("fv", c.flipVertical)
            .put("rot", c.rotationDegrees.toDouble())
            .put("fit", c.fitMode.name)
            .put("veil", c.veilDarkness.toDouble())
            .put("vig", c.sideVignette)
    }

    companion object {
        const val MIN_ZOOM = 0.5f
        const val MAX_ZOOM = 3.0f
        const val MIN_OFFSET = -1.0f
        const val MAX_OFFSET = 1.0f
        const val MIN_VEIL = 0.0f
        const val MAX_VEIL = 0.85f
        const val DEFAULT_VEIL = 0.15f

        fun fromJson(obj: org.json.JSONObject?): WallpaperTransformConfig {
            if (obj == null) return WallpaperTransformConfig()
            val fit = runCatching {
                WallpaperFitMode.valueOf(obj.optString("fit", WallpaperFitMode.COVER.name))
            }.getOrDefault(WallpaperFitMode.COVER)
            return WallpaperTransformConfig(
                zoom = obj.optDouble("zoom", 1.0).toFloat(),
                offsetX = obj.optDouble("ox", 0.0).toFloat(),
                offsetY = obj.optDouble("oy", 0.0).toFloat(),
                flipHorizontal = obj.optBoolean("fh", false),
                flipVertical = obj.optBoolean("fv", false),
                rotationDegrees = obj.optDouble("rot", 0.0).toFloat(),
                fitMode = fit,
                veilDarkness = obj.optDouble("veil", DEFAULT_VEIL.toDouble()).toFloat(),
                sideVignette = obj.optBoolean("vig", false)
            ).clamped()
        }

        /**
         * Preserves user Zoom, Position, Flip, Rotation, and Fit/Cover mode across upgrades while resetting
         * pre-v1.4.4 dark veil (`56%`/`45%`) and vignette (`true`) to `15%` veil + `sideVignette = false`.
         */
        fun migrateLegacyMapToV144BrightDefaults(rawJson: String): String {
            if (rawJson.isBlank()) return ""
            val decoded = decodeMap(rawJson)
            if (decoded.isEmpty()) return ""
            val migrated = decoded.mapValues { (_, cfg) ->
                cfg.copy(
                    veilDarkness = DEFAULT_VEIL,
                    sideVignette = false
                ).clamped()
            }
            return encodeMap(migrated)
        }

        fun encodeMap(map: Map<String, WallpaperTransformConfig>): String {
            val root = org.json.JSONObject()
            map.forEach { (key, cfg) ->
                if (key.isNotBlank()) {
                    root.put(key, cfg.toJson())
                }
            }
            return root.toString()
        }

        fun decodeMap(raw: String): Map<String, WallpaperTransformConfig> {
            if (raw.isBlank()) return emptyMap()
            return runCatching {
                val root = org.json.JSONObject(raw)
                val out = LinkedHashMap<String, WallpaperTransformConfig>()
                val keys = root.keys()
                while (keys.hasNext()) {
                    val k = keys.next()
                    root.optJSONObject(k)?.let { obj ->
                        out[k] = fromJson(obj)
                    }
                }
                out
            }.getOrDefault(emptyMap())
        }
    }
}

