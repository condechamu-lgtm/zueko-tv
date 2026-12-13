package com.zuekotv.app.data.live

import androidx.compose.runtime.Immutable
import com.zuekotv.app.data.local.MediaItemEntity
import com.zuekotv.app.data.model.MediaType
import com.zuekotv.app.data.model.PlaybackRequest
import com.zuekotv.app.data.model.VodAddonStream
import com.zuekotv.app.util.StreamPlayerHttp
import org.json.JSONArray
import org.json.JSONObject
import java.text.Normalizer
import java.util.Locale

/**
 * v1.4.0 PRO — Auto-updating 3-Block IPTV Engine:
 *  - Fila 1: 🇨🇴 TV Colombia
 *  - Fila 2: 🌎 TV Latina
 *  - Fila 3: ⭐ TV Premium / Personalizada
 *
 * Strictly isolated inside "Listas M3U" (NEVER mixed with Stremio add-ons).
 * Includes:
 *  - 1-Tap combinable Country (CO, MX, AR, CL, PE, EC, ES, Todos) + Genre filters
 *  - Smart Signal Doctor: groups duplicate channels into 1 card (Señal 1 / 2 / 3),
 *    6-hour dead-URL cache TTL, >5s silent startup failover, and "Solo señales activas".
 */
enum class IptvLiveBlock(
    val keyPrefix: String,
    val title: String,
    val emoji: String,
    val bundledAssetName: String,
    val githubOverrideUrl: String,
    val remoteSourceUrls: List<String>,
    val playbackCatalogType: String
) {
    COLOMBIA(
        keyPrefix = "co_tv_",
        title = "TV Colombia",
        emoji = "🇨🇴",
        bundledAssetName = "colombia-default.m3u",
        githubOverrideUrl = "https://raw.githubusercontent.com/condechamu-lgtm/zueko-tv/main/playlists/colombia-default.m3u",
        remoteSourceUrls = listOf(
            "https://iptv-org.github.io/iptv/countries/co.m3u",
            "https://www.m3u.cl/lista/CO.m3u"
        ),
        playbackCatalogType = "iptv_colombia"
    ),
    LATAM(
        keyPrefix = "latam_tv_",
        title = "TV Latina",
        emoji = "🌎",
        bundledAssetName = "latam-default.m3u",
        githubOverrideUrl = "https://raw.githubusercontent.com/condechamu-lgtm/zueko-tv/main/playlists/latam-default.m3u",
        remoteSourceUrls = listOf(
            "https://iptv-org.github.io/iptv/regions/latam.m3u",
            "https://iptv-org.github.io/iptv/languages/spa.m3u",
            "https://www.m3u.cl/lista/total.m3u"
        ),
        playbackCatalogType = "iptv_latam"
    ),
    PREMIUM_CUSTOM(
        keyPrefix = "prem_tv_",
        title = "TV Premium / Personalizada",
        emoji = "⭐",
        bundledAssetName = "premium-custom.m3u",
        githubOverrideUrl = "https://raw.githubusercontent.com/condechamu-lgtm/zueko-tv/main/playlists/premium-custom.m3u",
        remoteSourceUrls = emptyList(),
        playbackCatalogType = "iptv_premium"
    );

    val badgeLabel: String get() = "$emoji $title"
}

enum class IptvCountryFilter(val chipLabel: String, val isoCode: String) {
    ALL("🌎 Todos", ""),
    CO("🇨🇴 CO", "CO"),
    MX("🇲🇽 MX", "MX"),
    AR("🇦🇷 AR", "AR"),
    CL("🇨🇱 CL", "CL"),
    PE("🇵🇪 PE", "PE"),
    EC("🇪🇨 EC", "EC"),
    ES("🇪🇸 ES", "ES")
}

enum class IptvGenreFilter(val label: String) {
    ALL("Todos"),
    NOTICIAS("Noticias"),
    CINE("Cine"),
    DEPORTES("Deportes"),
    DOCUMENTALES("Documentales"),
    MUSICA("Música"),
    INFANTIL("Infantil"),
    ENTRETENIMIENTO("Entretenimiento")
}

@Immutable
data class MultiBlockSignal(
    val url: String,
    val userAgent: String,
    val referrer: String,
    val origin: String = "",
    val sourceLabel: String,
    val sourcePriority: Int,
    val qualityLabel: String,
    val qualityRank: Int,
    val isDead: Boolean = false
)

@Immutable
data class MultiBlockChannel(
    val key: String,
    val block: IptvLiveBlock,
    val name: String,
    val logoUrl: String,
    val countryCode: String,
    val genre: IptvGenreFilter,
    val groupTitle: String,
    val tvgId: String = "",
    val signals: List<MultiBlockSignal>,
    val isFavorite: Boolean = false
) {
    val isAlive: Boolean get() = signals.any { !it.isDead }
    val activeSignalsCount: Int get() = signals.count { !it.isDead }
    val bestQualityLabel: String get() = signals.firstOrNull { !it.isDead }?.qualityLabel
        ?.ifBlank { signals.firstOrNull()?.qualityLabel.orEmpty() }
        .orEmpty()
}

@Immutable
data class MultiBlockRawSignal(
    val block: IptvLiveBlock,
    val displayName: String,
    val normalizedKey: String,
    val logoUrl: String,
    val countryCode: String,
    val genre: IptvGenreFilter,
    val groupTitle: String,
    val tvgId: String,
    val url: String,
    val userAgent: String,
    val referrer: String,
    val origin: String,
    val sourceLabel: String,
    val sourcePriority: Int,
    val qualityRank: Int,
    val qualityLabel: String
)

@Immutable
data class MultiBlockIptvSnapshot(
    val colombiaChannels: List<MultiBlockChannel> = emptyList(),
    val latamChannels: List<MultiBlockChannel> = emptyList(),
    val premiumChannels: List<MultiBlockChannel> = emptyList(),
    val deadUrlTimestamps: Map<String, Long> = emptyMap(),
    val favoriteKeys: Set<String> = emptySet(),
    val savedAtMs: Long = 0L
)

object ZuekoMultiBlockIptvEngine {

    const val REFRESH_INTERVAL_MS = 12L * 60L * 60L * 1000L
    const val DEAD_URL_CACHE_TTL_MS = 6L * 60L * 60L * 1000L
    const val FAILOVER_TIMEOUT_MS = 5_000L
    const val MAX_CHANNELS_PER_ROW = 220

    private val ATTR_REGEX = Regex("""([a-zA-Z0-9_-]+)\s*=\s*"([^"]*)"""")
    private val COUNTRY_PIPE_REGEX = Regex("""\|\s*([A-Za-z]{2})\s*$""")
    private val TVG_ID_COUNTRY_REGEX = Regex("""\.([a-zA-Z]{2})(?:@|$)""")

    fun isBuiltInMultiBlockKey(streamKey: String): Boolean {
        return streamKey.startsWith(IptvLiveBlock.COLOMBIA.keyPrefix) ||
            streamKey.startsWith(IptvLiveBlock.LATAM.keyPrefix) ||
            streamKey.startsWith(IptvLiveBlock.PREMIUM_CUSTOM.keyPrefix)
    }

    fun cleanUrlKey(url: String): String =
        url.trim().substringBefore('|').substringBefore("?PlaylistM3UCL").trimEnd('/').lowercase(Locale.ROOT)

    /**
     * Smart Signal Doctor: returns only dead URLs whose 6-hour TTL has not expired.
     */
    fun pruneExpiredDeadUrls(
        deadUrlTimestamps: Map<String, Long>,
        nowMs: Long,
        ttlMs: Long = DEAD_URL_CACHE_TTL_MS
    ): Map<String, Long> {
        if (deadUrlTimestamps.isEmpty()) return emptyMap()
        val kept = LinkedHashMap<String, Long>()
        for ((urlKey, markedAt) in deadUrlTimestamps) {
            if (urlKey.isNotBlank() && nowMs - markedAt in 0L until ttlMs) {
                kept[urlKey] = markedAt
            }
        }
        return kept
    }

    fun recordDeadUrl(
        deadUrlTimestamps: Map<String, Long>,
        rawUrl: String,
        nowMs: Long
    ): Map<String, Long> {
        val pruned = LinkedHashMap(pruneExpiredDeadUrls(deadUrlTimestamps, nowMs))
        val key = cleanUrlKey(rawUrl)
        if (key.isNotBlank()) {
            pruned[key] = nowMs
        }
        return pruned
    }

    /**
     * Parses any M3U/M3U8 playlist into [MultiBlockRawSignal] entries, supporting `#EXTINF`,
     * `#EXTVLCOPT:http-user-agent/http-referrer/http-origin`, `#KODIPROP`, and inline `|Referer=...` pipes.
     */
    fun parseM3uForBlock(
        text: String,
        block: IptvLiveBlock,
        sourceLabel: String,
        sourcePriority: Int,
        maxEntries: Int = 1_400
    ): List<MultiBlockRawSignal> {
        if (text.isBlank()) return emptyList()
        val out = ArrayList<MultiBlockRawSignal>(128)

        var title = ""
        var logo = ""
        var group = ""
        var tvgId = ""
        var tvgCountry = ""
        var ua = ""
        var referrer = ""
        var origin = ""

        fun reset() {
            title = ""
            logo = ""
            group = ""
            tvgId = ""
            tvgCountry = ""
            ua = ""
            referrer = ""
            origin = ""
        }

        for (raw in text.lineSequence()) {
            if (out.size >= maxEntries) break
            val line = raw.trim().trimEnd('\r')
            if (line.isEmpty()) continue

            when {
                line.startsWith("#EXTM3U", ignoreCase = true) -> Unit
                line.startsWith("#EXTINF:", ignoreCase = true) -> {
                    reset()
                    val attrs = HashMap<String, String>(10)
                    ATTR_REGEX.findAll(line).forEach { m ->
                        attrs[m.groupValues[1].lowercase(Locale.ROOT)] = m.groupValues[2]
                    }
                    logo = attrs["tvg-logo"].orEmpty()
                    group = attrs["group-title"].orEmpty()
                    tvgId = attrs["tvg-id"].orEmpty()
                    tvgCountry = attrs["tvg-country"].orEmpty()
                    ua = attrs["http-user-agent"] ?: attrs["user-agent"] ?: ""
                    referrer = attrs["http-referrer"] ?: attrs["http-referer"] ?: attrs["referrer"] ?: ""
                    origin = attrs["http-origin"] ?: attrs["origin"] ?: ""

                    val lastQuote = line.lastIndexOf('"')
                    val commaFromQuote = if (lastQuote >= 0) line.indexOf(',', lastQuote) else -1
                    val comma = if (commaFromQuote >= 0) commaFromQuote else line.indexOf(',')
                    title = if (comma >= 0 && comma + 1 < line.length) {
                        line.substring(comma + 1).trim()
                    } else {
                        attrs["tvg-name"].orEmpty()
                    }
                }
                line.startsWith("#EXTVLCOPT:", ignoreCase = true) || line.startsWith("#KODIPROP:", ignoreCase = true) -> {
                    val parsed = StreamPlayerHttp.parseExtVlcOptHeaders(listOf(line))
                    parsed["User-Agent"]?.takeIf { it.isNotBlank() }?.let { ua = it }
                    parsed["Referer"]?.takeIf { it.isNotBlank() }?.let { referrer = it }
                    parsed["Origin"]?.takeIf { it.isNotBlank() }?.let { origin = it }
                }
                line.startsWith("#EXTGRP:", ignoreCase = true) -> {
                    if (group.isBlank()) group = line.substringAfter(':').trim()
                }
                line.startsWith("#") -> Unit
                else -> {
                    val pipe = line.indexOf('|')
                    val base = (if (pipe > 0) line.substring(0, pipe) else line).trim()
                    if (pipe > 0) {
                        val spec = StreamPlayerHttp.parseStreamSpec(line, ua)
                        if (ua.isBlank()) ua = spec.userAgent
                        spec.headers["Referer"]?.takeIf { it.isNotBlank() }?.let { referrer = it }
                        spec.headers["Origin"]?.takeIf { it.isNotBlank() }?.let { origin = it }
                    }
                    val lower = base.lowercase(Locale.ROOT)
                    val playable = lower.startsWith("http://") || lower.startsWith("https://")
                    if (playable && title.isNotBlank()) {
                        val detectedCountry = inferCountryCode(
                            block = block,
                            rawTitle = title,
                            tvgCountry = tvgCountry,
                            tvgId = tvgId,
                            groupTitle = group
                        )
                        val keepInBlock = when (block) {
                            IptvLiveBlock.COLOMBIA -> detectedCountry.isBlank() || detectedCountry == "CO"
                            IptvLiveBlock.LATAM -> true
                            IptvLiveBlock.PREMIUM_CUSTOM -> true
                        }
                        if (keepInBlock) {
                            val display = ColombiaTvEngine.cleanDisplayName(title)
                            val normKey = ColombiaTvEngine.normalizeChannelKey(title)
                            if (display.isNotBlank() && normKey.isNotBlank()) {
                                val (qRank, qLabel) = ColombiaTvEngine.qualityOf(title)
                                val resolvedCountry = if (block == IptvLiveBlock.COLOMBIA) "CO" else detectedCountry
                                val genre = inferGenre(display, group)
                                out.add(
                                    MultiBlockRawSignal(
                                        block = block,
                                        displayName = display,
                                        normalizedKey = normKey,
                                        logoUrl = logo,
                                        countryCode = resolvedCountry,
                                        genre = genre,
                                        groupTitle = group,
                                        tvgId = tvgId,
                                        url = base,
                                        userAgent = ua,
                                        referrer = referrer,
                                        origin = origin,
                                        sourceLabel = sourceLabel,
                                        sourcePriority = sourcePriority,
                                        qualityRank = qRank,
                                        qualityLabel = qLabel
                                    )
                                )
                            }
                        }
                    }
                    reset()
                }
            }
        }
        return out
    }

    fun inferCountryCode(
        block: IptvLiveBlock,
        rawTitle: String,
        tvgCountry: String,
        tvgId: String,
        groupTitle: String
    ): String {
        val explicit = tvgCountry.trim().uppercase(Locale.ROOT).takeIf { it.length == 2 }
        if (explicit != null) return explicit

        val pipeMatch = COUNTRY_PIPE_REGEX.find(rawTitle)?.groupValues?.getOrNull(1)?.uppercase(Locale.ROOT)
        if (!pipeMatch.isNullOrBlank()) return pipeMatch

        val tvgMatch = TVG_ID_COUNTRY_REGEX.find(tvgId)?.groupValues?.getOrNull(1)?.uppercase(Locale.ROOT)
        if (!tvgMatch.isNullOrBlank()) return tvgMatch

        val hay = Normalizer.normalize("$rawTitle $groupTitle", Normalizer.Form.NFD)
            .replace(Regex("""\p{InCombiningDiacriticalMarks}+"""), "")
            .lowercase(Locale.ROOT)

        return when {
            block == IptvLiveBlock.COLOMBIA || hay.contains("colombia") -> "CO"
            hay.contains("mexico") || hay.contains("cdmx") -> "MX"
            hay.contains("argentina") -> "AR"
            hay.contains("chile") -> "CL"
            hay.contains("peru") -> "PE"
            hay.contains("ecuador") -> "EC"
            hay.contains("espana") || hay.contains("rtve") -> "ES"
            else -> ""
        }
    }

    fun inferGenre(displayName: String, groupTitle: String): IptvGenreFilter {
        val hay = Normalizer.normalize("$displayName $groupTitle", Normalizer.Form.NFD)
            .replace(Regex("""\p{InCombiningDiacriticalMarks}+"""), "")
            .lowercase(Locale.ROOT)

        return when {
            listOf("infantil", "kids", "child", "junior", "pakapaka", "clan", "cartoon", "nick", "ntv")
                .any { hay.contains(it) } -> IptvGenreFilter.INFANTIL
            listOf("deporte", "sport", "futbol", "espn", "fox sports", "win ", "red bull", "teledeporte", "gol")
                .any { hay.contains(it) } -> IptvGenreFilter.DEPORTES
            listOf("documental", "ciencia", "science", "documentary", "nasa", "natgeo", "discovery", "historia", "encuentro", "dw ")
                .any { hay.contains(it) } -> IptvGenreFilter.DOCUMENTALES
            listOf("cine", "movie", "pelicula", "series", "film", "runtime", "studio", "tnt", "golden")
                .any { hay.contains(it) } -> IptvGenreFilter.CINE
            listOf("noticia", "news", "24h", "24 horas", "ntn24", "milenio", "tn ", "t13", "cnn", "informacion")
                .any { hay.contains(it) } -> IptvGenreFilter.NOTICIAS
            listOf("music", "musica", "radionica", "vallenat", "salsa", "hit tv", "mtv", "htv", "radio", "fm")
                .any { hay.contains(it) } -> IptvGenreFilter.MUSICA
            else -> IptvGenreFilter.ENTRETENIMIENTO
        }
    }

    /**
     * Smart Signal Doctor: groups repeated channels across multiple sources into a single card with
     * ordered `Señal 1 / 2 / 3` backup signals, demoting any URL currently in the 6h dead-URL cache.
     */
    fun groupBlockChannels(
        block: IptvLiveBlock,
        sources: List<List<MultiBlockRawSignal>>,
        activeDeadUrls: Set<String> = emptySet(),
        favoriteKeys: Set<String> = emptySet(),
        maxChannels: Int = MAX_CHANNELS_PER_ROW
    ): List<MultiBlockChannel> {
        val byKey = LinkedHashMap<String, MutableList<MultiBlockRawSignal>>()
        for (srcList in sources) {
            for (sig in srcList) {
                byKey.getOrPut(sig.normalizedKey) { ArrayList(4) }.add(sig)
            }
        }

        val channels = ArrayList<MultiBlockChannel>(minOf(byKey.size, maxChannels))
        for ((normKey, rawList) in byKey) {
            val seenUrls = HashSet<String>()
            val unique = rawList.filter { seenUrls.add(cleanUrlKey(it.url)) }
            if (unique.isEmpty()) continue

            val orderedSignals = unique.sortedWith(
                compareBy<MultiBlockRawSignal> { cleanUrlKey(it.url) in activeDeadUrls }
                    .thenBy { it.sourcePriority }
                    .thenByDescending { it.qualityRank }
            )
            val bestMeta = unique.minByOrNull { it.sourcePriority } ?: unique.first()
            val key = block.keyPrefix + normKey.replace(' ', '_')
            val bestLogo = unique.firstOrNull { it.logoUrl.isNotBlank() }?.logoUrl.orEmpty()
            val bestCountry = unique.firstOrNull { it.countryCode.isNotBlank() }?.countryCode.orEmpty()

            channels.add(
                MultiBlockChannel(
                    key = key,
                    block = block,
                    name = bestMeta.displayName,
                    logoUrl = bestLogo,
                    countryCode = bestCountry,
                    genre = bestMeta.genre,
                    groupTitle = bestMeta.groupTitle,
                    tvgId = bestMeta.tvgId,
                    isFavorite = key in favoriteKeys,
                    signals = orderedSignals.take(6).map { s ->
                        MultiBlockSignal(
                            url = s.url,
                            userAgent = s.userAgent,
                            referrer = s.referrer,
                            origin = s.origin,
                            sourceLabel = s.sourceLabel,
                            sourcePriority = s.sourcePriority,
                            qualityLabel = s.qualityLabel,
                            qualityRank = s.qualityRank,
                            isDead = cleanUrlKey(s.url) in activeDeadUrls
                        )
                    }
                )
            )
        }

        return channels
            .sortedWith(
                compareByDescending<MultiBlockChannel> { it.isFavorite }
                    .thenBy { if (it.isAlive) 0 else 1 }
                    .thenBy { it.signals.minOfOrNull { s -> s.sourcePriority } ?: 99 }
                    .thenBy { it.name.lowercase(Locale.ROOT) }
            )
            .take(maxChannels)
    }

    /**
     * Merges user-added Room M3U live channels into Fila 3 (⭐ TV Premium / Personalizada)
     * without duplicating identical names/URLs.
     */
    fun mergeUserLiveItemsIntoPremium(
        premiumChannels: List<MultiBlockChannel>,
        userM3uLiveItems: List<MediaItemEntity>,
        activeDeadUrls: Set<String> = emptySet(),
        favoriteKeys: Set<String> = emptySet()
    ): List<MultiBlockChannel> {
        if (userM3uLiveItems.isEmpty()) return applyHealthAndFavorites(premiumChannels, activeDeadUrls, favoriteKeys)
        val userRaw = userM3uLiveItems.take(200).mapNotNull { entity ->
            if (entity.mediaType != MediaType.LIVE || entity.streamUrl.isBlank()) return@mapNotNull null
            val spec = StreamPlayerHttp.parseStreamSpec(entity.streamUrl, entity.userAgent)
            val cleanName = entity.cleanTitle.ifBlank { ColombiaTvEngine.cleanDisplayName(entity.title) }.ifBlank { entity.title }
            val normKey = ColombiaTvEngine.normalizeChannelKey(cleanName).ifBlank { entity.streamKey }
            val (qRank, qLabel) = ColombiaTvEngine.qualityOf(entity.title)
            MultiBlockRawSignal(
                block = IptvLiveBlock.PREMIUM_CUSTOM,
                displayName = cleanName,
                normalizedKey = normKey,
                logoUrl = entity.logoUrl,
                countryCode = inferCountryCode(IptvLiveBlock.PREMIUM_CUSTOM, entity.title, "", entity.epgChannelId, entity.category),
                genre = inferGenre(cleanName, entity.category),
                groupTitle = entity.category.ifBlank { "Mi Lista M3U" },
                tvgId = entity.epgChannelId,
                url = spec.cleanUrl,
                userAgent = spec.userAgent,
                referrer = spec.headers["Referer"].orEmpty(),
                origin = spec.headers["Origin"].orEmpty(),
                sourceLabel = "Mi Lista M3U",
                sourcePriority = 0,
                qualityRank = qRank,
                qualityLabel = qLabel
            )
        }
        val existingRaw = premiumChannels.flatMap { ch ->
            val norm = ColombiaTvEngine.normalizeChannelKey(ch.name).ifBlank { ch.key.removePrefix(IptvLiveBlock.PREMIUM_CUSTOM.keyPrefix) }
            ch.signals.map { s ->
                MultiBlockRawSignal(
                    block = IptvLiveBlock.PREMIUM_CUSTOM,
                    displayName = ch.name,
                    normalizedKey = norm,
                    logoUrl = ch.logoUrl,
                    countryCode = ch.countryCode,
                    genre = ch.genre,
                    groupTitle = ch.groupTitle,
                    tvgId = ch.tvgId,
                    url = s.url,
                    userAgent = s.userAgent,
                    referrer = s.referrer,
                    origin = s.origin,
                    sourceLabel = s.sourceLabel,
                    sourcePriority = s.sourcePriority.coerceAtLeast(1),
                    qualityRank = s.qualityRank,
                    qualityLabel = s.qualityLabel
                )
            }
        }
        val mergedFavs = favoriteKeys + userM3uLiveItems.filter { it.isFavorite }.map {
            IptvLiveBlock.PREMIUM_CUSTOM.keyPrefix +
                ColombiaTvEngine.normalizeChannelKey(it.cleanTitle.ifBlank { it.title }).replace(' ', '_')
        }
        return groupBlockChannels(
            block = IptvLiveBlock.PREMIUM_CUSTOM,
            sources = listOf(userRaw, existingRaw),
            activeDeadUrls = activeDeadUrls,
            favoriteKeys = mergedFavs,
            maxChannels = MAX_CHANNELS_PER_ROW + 80
        )
    }

    fun applyHealthAndFavorites(
        channels: List<MultiBlockChannel>,
        activeDeadUrls: Set<String>,
        favoriteKeys: Set<String>
    ): List<MultiBlockChannel> {
        return channels.map { ch ->
            val updatedSignals = ch.signals
                .map { s -> s.copy(isDead = cleanUrlKey(s.url) in activeDeadUrls) }
                .sortedBy { if (it.isDead) 1 else 0 }
            ch.copy(
                isFavorite = ch.key in favoriteKeys,
                signals = updatedSignals
            )
        }.sortedWith(
            compareByDescending<MultiBlockChannel> { it.isFavorite }
                .thenBy { if (it.isAlive) 0 else 1 }
                .thenBy { it.name.lowercase(Locale.ROOT) }
        )
    }

    /**
     * 1-Tap Combinable Filter: Country (CO, MX, AR, CL, PE, EC, ES, Todos) + Genre + "Solo señales activas" + Search.
     */
    fun filterChannels(
        channels: List<MultiBlockChannel>,
        country: IptvCountryFilter = IptvCountryFilter.ALL,
        genre: IptvGenreFilter = IptvGenreFilter.ALL,
        onlyActive: Boolean = false,
        searchQuery: String = ""
    ): List<MultiBlockChannel> {
        val q = searchQuery.trim().lowercase(Locale.ROOT)
        return channels.filter { ch ->
            val matchesCountry = country == IptvCountryFilter.ALL ||
                ch.countryCode.equals(country.isoCode, ignoreCase = true)
            val matchesGenre = genre == IptvGenreFilter.ALL || ch.genre == genre
            val matchesActive = !onlyActive || ch.isAlive
            val matchesQuery = q.isEmpty() ||
                ch.name.lowercase(Locale.ROOT).contains(q) ||
                ch.groupTitle.lowercase(Locale.ROOT).contains(q) ||
                ch.genre.label.lowercase(Locale.ROOT).contains(q)
            matchesCountry && matchesGenre && matchesActive && matchesQuery
        }
    }

    fun buildSignalHeaders(signal: MultiBlockSignal): Map<String, String> {
        val headers = LinkedHashMap<String, String>(3)
        headers["User-Agent"] = StreamPlayerHttp.sanitizeUserAgent(
            rawUa = signal.userAgent,
            fallback = ColombiaTvEngine.DEFAULT_BROWSER_USER_AGENT
        )
        val ref = StreamPlayerHttp.sanitizeHeaderValue(signal.referrer, isUrlLike = true)
        if (ref.isNotBlank()) headers["Referer"] = ref
        val org = StreamPlayerHttp.sanitizeHeaderValue(signal.origin, isUrlLike = true)
        if (org.isNotBlank()) headers["Origin"] = org
        return headers
    }

    fun toPlaybackRequest(
        channel: MultiBlockChannel,
        preferredSignalIndex: Int = 0,
        channelNumber: Int = 0,
        liveQueue: List<PlaybackRequest> = emptyList()
    ): PlaybackRequest? {
        if (channel.signals.isEmpty()) return null
        val safeIdx = preferredSignalIndex.coerceIn(0, channel.signals.lastIndex)
        val chosen = channel.signals[safeIdx]
        val queue = channel.signals.mapIndexed { idx, s ->
            VodAddonStream(
                addonName = channel.block.badgeLabel,
                title = "${channel.name} • Señal ${idx + 1} (${s.sourceLabel})",
                qualityBadge = s.qualityLabel.ifBlank { "Señal ${idx + 1}" },
                languageBadge = channel.countryCode.ifBlank { "LATAM" },
                directUrl = s.url,
                requestHeaders = buildSignalHeaders(s)
            )
        }
        val headers = buildSignalHeaders(chosen)
        val countryBadge = channel.countryCode.takeIf { it.isNotBlank() }?.let { "[$it] " }.orEmpty()
        return PlaybackRequest(
            streamKey = channel.key,
            rawCatalogType = channel.block.playbackCatalogType,
            title = channel.name,
            subtitle = "${channel.block.emoji} $countryBadge${channel.genre.label} • Señal ${safeIdx + 1} de ${channel.signals.size}",
            channelNumber = channelNumber,
            streamUrl = chosen.url,
            streamQueue = queue,
            activeStreamIndex = safeIdx,
            logoUrl = channel.logoUrl,
            mediaType = MediaType.LIVE,
            addonName = channel.block.badgeLabel,
            userAgent = headers["User-Agent"].orEmpty().ifBlank { ColombiaTvEngine.DEFAULT_BROWSER_USER_AGENT },
            extraHeaders = headers,
            liveChannelQueue = liveQueue,
            isMultiSignalLive = true,
            silentFailoverMs = FAILOVER_TIMEOUT_MS
        )
    }

    fun buildLiveQueue(channels: List<MultiBlockChannel>): List<PlaybackRequest> =
        channels.mapIndexedNotNull { idx, ch -> toPlaybackRequest(ch, channelNumber = idx + 1) }

    // ------------------------------------------------------------------------------------------
    // Instant JSON Snapshot Serialization
    // ------------------------------------------------------------------------------------------

    fun encodeSnapshot(snapshot: MultiBlockIptvSnapshot): String {
        fun encodeChannelList(list: List<MultiBlockChannel>): JSONArray {
            val arr = JSONArray()
            list.forEach { ch ->
                val sigs = JSONArray()
                ch.signals.forEach { s ->
                    sigs.put(
                        JSONObject()
                            .put("url", s.url)
                            .put("ua", s.userAgent)
                            .put("ref", s.referrer)
                            .put("org", s.origin)
                            .put("sl", s.sourceLabel)
                            .put("sp", s.sourcePriority)
                            .put("ql", s.qualityLabel)
                            .put("qr", s.qualityRank)
                            .put("dead", s.isDead)
                    )
                }
                arr.put(
                    JSONObject()
                        .put("key", ch.key)
                        .put("blk", ch.block.name)
                        .put("name", ch.name)
                        .put("logo", ch.logoUrl)
                        .put("cc", ch.countryCode)
                        .put("gn", ch.genre.name)
                        .put("grp", ch.groupTitle)
                        .put("tvg", ch.tvgId)
                        .put("fav", ch.isFavorite)
                        .put("signals", sigs)
                )
            }
            return arr
        }

        val deadObj = JSONObject()
        snapshot.deadUrlTimestamps.forEach { (k, v) -> deadObj.put(k, v) }
        val favArr = JSONArray()
        snapshot.favoriteKeys.forEach { favArr.put(it) }

        return JSONObject()
            .put("v", 1)
            .put("savedAtMs", snapshot.savedAtMs)
            .put("deadUrls", deadObj)
            .put("favorites", favArr)
            .put("colombia", encodeChannelList(snapshot.colombiaChannels))
            .put("latam", encodeChannelList(snapshot.latamChannels))
            .put("premium", encodeChannelList(snapshot.premiumChannels))
            .toString()
    }

    fun decodeSnapshot(raw: String, nowMs: Long = System.currentTimeMillis()): MultiBlockIptvSnapshot? = runCatching {
        if (raw.isBlank()) return null
        val root = JSONObject(raw)
        val rawDead = HashMap<String, Long>()
        root.optJSONObject("deadUrls")?.let { dObj ->
            val keys = dObj.keys()
            while (keys.hasNext()) {
                val k = keys.next()
                rawDead[k] = dObj.optLong(k, 0L)
            }
        }
        val activeDeadMap = pruneExpiredDeadUrls(rawDead, nowMs)
        val activeDeadSet = activeDeadMap.keys

        val favSet = LinkedHashSet<String>()
        root.optJSONArray("favorites")?.let { fArr ->
            for (i in 0 until fArr.length()) {
                val f = fArr.optString(i)
                if (f.isNotBlank()) favSet.add(f)
            }
        }

        fun decodeList(arr: JSONArray?, defaultBlock: IptvLiveBlock): List<MultiBlockChannel> {
            if (arr == null) return emptyList()
            val list = ArrayList<MultiBlockChannel>(arr.length())
            for (i in 0 until arr.length()) {
                val o = arr.optJSONObject(i) ?: continue
                val sArr = o.optJSONArray("signals") ?: continue
                val sigs = ArrayList<MultiBlockSignal>(sArr.length())
                for (j in 0 until sArr.length()) {
                    val s = sArr.optJSONObject(j) ?: continue
                    val url = s.optString("url")
                    if (url.isBlank()) continue
                    val isDead = cleanUrlKey(url) in activeDeadSet
                    sigs.add(
                        MultiBlockSignal(
                            url = url,
                            userAgent = s.optString("ua"),
                            referrer = s.optString("ref"),
                            origin = s.optString("org"),
                            sourceLabel = s.optString("sl", "Remota"),
                            sourcePriority = s.optInt("sp", 2),
                            qualityLabel = s.optString("ql"),
                            qualityRank = s.optInt("qr", 15),
                            isDead = isDead
                        )
                    )
                }
                if (sigs.isEmpty()) continue
                val blk = runCatching { IptvLiveBlock.valueOf(o.optString("blk")) }.getOrDefault(defaultBlock)
                val gn = runCatching { IptvGenreFilter.valueOf(o.optString("gn")) }
                    .getOrDefault(IptvGenreFilter.ENTRETENIMIENTO)
                val key = o.optString("key")
                list.add(
                    MultiBlockChannel(
                        key = key,
                        block = blk,
                        name = o.optString("name"),
                        logoUrl = o.optString("logo"),
                        countryCode = o.optString("cc"),
                        genre = gn,
                        groupTitle = o.optString("grp"),
                        tvgId = o.optString("tvg"),
                        isFavorite = key in favSet || o.optBoolean("fav", false),
                        signals = sigs.sortedBy { if (it.isDead) 1 else 0 }
                    )
                )
            }
            return list
        }

        MultiBlockIptvSnapshot(
            colombiaChannels = decodeList(root.optJSONArray("colombia"), IptvLiveBlock.COLOMBIA),
            latamChannels = decodeList(root.optJSONArray("latam"), IptvLiveBlock.LATAM),
            premiumChannels = decodeList(root.optJSONArray("premium"), IptvLiveBlock.PREMIUM_CUSTOM),
            deadUrlTimestamps = activeDeadMap,
            favoriteKeys = favSet,
            savedAtMs = root.optLong("savedAtMs", 0L)
        )
    }.getOrNull()

    fun isStale(savedAtMs: Long, nowMs: Long): Boolean =
        savedAtMs <= 0L || nowMs - savedAtMs !in 0L until REFRESH_INTERVAL_MS
}
