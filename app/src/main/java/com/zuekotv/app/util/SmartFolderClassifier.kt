package com.zuekotv.app.util

import com.zuekotv.app.data.local.MediaItemEntity
import com.zuekotv.app.data.model.MediaType
import com.zuekotv.app.data.model.SmartFolderKind
import java.util.Locale

/**
 * Deterministic & AI-cached M3U channel name cleaner + Holographic Smart Folder classifier.
 * Strips noisy IPTV prefixes/tags (`|ES| HD - `, `[VIP]`, `FHD`, `HEVC`, etc.) and maps channels/VOD
 * into Futuristic Smart Folders (Favoritos, Recientes, Deportes, Cine y Series, Infantil, Noticias, Música, Todas las Listas).
 */
object SmartFolderClassifier {

    private val LEADING_PIPE_TAG_REGEX = Regex(
        """^\s*(?:\|[A-Za-z0-9 _.-]{1,12}\|\s*|\[[A-Za-z0-9 _.-]{1,12}]\s*|\([A-Za-z0-9 _.-]{1,12}\)\s*|[●★▪►▶•=~-]+\s*)+"""
    )
    private val LEADING_COUNTRY_COLON_REGEX = Regex(
        """(?i)^\s*(?:ES|ESP|LAT|LATAM|MX|MEX|AR|ARG|CO|COL|CL|PE|US|USA|UK|VIP|TV|IPTV)\s*[:|-]+\s*"""
    )
    private val BRACKETED_NOISE_REGEX = Regex(
        """(?i)\[\s*(?:HD|FHD|UHD|4K|8K|SD|1080P|720P|480P|HEVC|H\.?265|H\.?264|VIP|RAW|60FPS|50FPS|LAT|LATINO|ES|ESP|SPA|BACKUP|OPCION\s*\d+)\s*]|\(\s*(?:HD|FHD|UHD|4K|8K|SD|1080P|720P|480P|HEVC|H\.?265|H\.?264|VIP|60FPS|50FPS)\s*\)"""
    )
    private val STANDALONE_TECH_NOISE_REGEX = Regex(
        """(?i)\b(?:UHD|FHD|1080P|720P|480P|HEVC|H\.?265|X264|X265|60FPS|50FPS|VIP)\b"""
    )
    private val TRAILING_HD_SD_REGEX = Regex(
        """(?i)(?:\s+[-|:]?\s*\b(?:HD|SD|4K)\b)+\s*$"""
    )
    private val SEPARATOR_EDGE_REGEX = Regex(
        """^\s*[-–:|/\\]+\s*|\s*[-–:|/\\]+\s*$"""
    )

    private val SPORTS_KEYWORDS = listOf(
        "deporte", "sport", "espn", "fox sport", "dazn", "futbol", "fútbol", "liga",
        "laliga", "champions", "premier", "tyc", "tudn", "gol", "win sport", "tnt sport",
        "directv sport", "dsports", "nba", "nfl", "mlb", "ufc", "f1", "formula 1",
        "motor", "red bull", "tenis", "golf", "boxeo", "wwe", "movistar liga", "vamos",
        "afizzionados", "claro sport", "sky sport", "bein"
    )

    private val KIDS_KEYWORDS = listOf(
        "infantil", "kids", "niños", "ninos", "junior", "disney", "nick", "nickelodeon",
        "cartoon", "boomerang", "discovery kids", "baby", "clan", "boing", "tooncast",
        "dreamworks", "pbs kids", "pakapaka", "bitme", "animacion infantil"
    )

    private val NEWS_KEYWORDS = listOf(
        "noticia", "news", "cnn", "bbc", "dw", "24h", "24 horas", "euronews", "telesur",
        "france 24", "rt ", "al jazeera", "ntn24", "c5n", "tn ", "todo noticias",
        "milenio", "foro tv", "adn 40", "caracol noticias", "informativo", "bloomberg", "cnbc"
    )

    private val MUSIC_KEYWORDS = listOf(
        "musica", "música", "music", "mtv", "vh1", "htv", "telehit", "bandamax",
        "ritmoson", "stingray", "vevo", "concierto", "concert", "radio", "hit", "urbano",
        "salsa", "rock", "pop ", "reggaeton", "melody"
    )

    private val MOVIES_SERIES_KEYWORDS = listOf(
        "cine", "pelicula", "película", "movie", "film", "serie", "novela", "hbo",
        "cinemax", "star channel", "warner", "sony", "universal", "axn", "tnt",
        "space", "paramount", "amc", "fx", "golden", "de pelicula", "studio universal",
        "syfy", "tcm", "cinema", "estreno", "vod", "taquilla", "drama", "comedia", "accion", "acción"
    )

    /**
     * Cleans dirty IPTV channel names (`"|ES| HD - ESPN 2 FHD [VIP]"` -> `"ESPN 2"`).
     */
    fun cleanIptvChannelName(raw: String): String {
        val original = raw.trim()
        if (original.isBlank()) return ""

        var s = original
        // Repeat leading tag cleanup up to 3 passes for stacked prefixes like "|ES| [VIP] HD - Canal"
        repeat(3) {
            s = s.replace(LEADING_PIPE_TAG_REGEX, "")
            s = s.replace(LEADING_COUNTRY_COLON_REGEX, "")
            s = s.replace(SEPARATOR_EDGE_REGEX, "")
        }
        // Strip leading bare "HD - " or "FHD | " prefix
        s = s.replace(Regex("""(?i)^\s*(?:4K|UHD|FHD|HD|SD)\s*[-–:|]+\s*"""), "")
        s = s.replace(BRACKETED_NOISE_REGEX, " ")
        s = s.replace(STANDALONE_TECH_NOISE_REGEX, " ")
        s = s.replace(Regex("""\|[A-Za-z0-9 _.-]{1,8}\|"""), " ")
        s = s.replace(TRAILING_HD_SD_REGEX, "")
        s = s.replace(SEPARATOR_EDGE_REGEX, "")
        s = s.replace(Regex("""\s{2,}"""), " ").trim()

        return s.ifBlank { original }
    }

    /**
     * Classifies an item into its primary thematic Holographic Smart Folder.
     */
    fun classifySmartFolder(
        title: String,
        category: String,
        mediaType: MediaType = MediaType.LIVE,
        explicitGenreHint: String = ""
    ): SmartFolderKind {
        if (explicitGenreHint.startsWith("FOLDER:", ignoreCase = true)) {
            val code = explicitGenreHint.removePrefix("FOLDER:").trim()
            runCatching { SmartFolderKind.valueOf(code) }.getOrNull()?.let { return it }
        }

        val haystack = "${title.lowercase(Locale.ROOT)} ${category.lowercase(Locale.ROOT)} ${explicitGenreHint.lowercase(Locale.ROOT)}"

        if (KIDS_KEYWORDS.any { haystack.contains(it) }) return SmartFolderKind.KIDS
        if (SPORTS_KEYWORDS.any { haystack.contains(it) }) return SmartFolderKind.SPORTS
        if (NEWS_KEYWORDS.any { haystack.contains(it) }) return SmartFolderKind.NEWS
        if (MUSIC_KEYWORDS.any { haystack.contains(it) }) return SmartFolderKind.MUSIC
        if (mediaType == MediaType.MOVIE || mediaType == MediaType.SERIES || MOVIES_SERIES_KEYWORDS.any { haystack.contains(it) }) {
            return SmartFolderKind.MOVIES_SERIES
        }
        return SmartFolderKind.ALL_LISTS
    }

    fun matchesSmartFolder(
        item: MediaItemEntity,
        folder: SmartFolderKind,
        recentKeys: Set<String>
    ): Boolean {
        return when (folder) {
            SmartFolderKind.ALL_LISTS -> true
            SmartFolderKind.FAVORITES -> item.isFavorite
            SmartFolderKind.RECENTS -> recentKeys.contains(item.streamKey)
            else -> classifySmartFolder(
                title = item.cleanTitle.ifBlank { item.title },
                category = item.category,
                mediaType = item.mediaType,
                explicitGenreHint = item.genre
            ) == folder
        }
    }
}
