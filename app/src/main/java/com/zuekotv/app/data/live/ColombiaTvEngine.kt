package com.zuekotv.app.data.live

import androidx.compose.runtime.Immutable
import com.zuekotv.app.data.model.MediaType
import com.zuekotv.app.data.model.PlaybackRequest
import com.zuekotv.app.data.model.VodAddonStream
import org.json.JSONArray
import org.json.JSONObject
import java.text.Normalizer
import java.util.Locale

/**
 * v1.3.0 — "🇨🇴 TV Colombia (En Vivo)" built-in list engine (pure Kotlin, 100% unit-testable).
 *
 * Lives ONLY inside the "Listas M3U" box: it never touches Stremio add-ons, Películas PRO, Series or Inicio.
 *
 * Pipeline:
 *  1. Triple remote sync: GitHub override (editable without recompiling) → iptv-org (daily) → m3u.cl (backup),
 *     plus the bundled seed copy of `playlists/colombia-default.m3u` so the list is never empty offline.
 *  2. [parseM3u] reads `#EXTINF`, `tvg-logo`, `group-title`, `http-user-agent`/`http-referrer` attributes,
 *     `#EXTVLCOPT:http-user-agent=` / `#EXTVLCOPT:http-referrer=` and Kodi pipe headers (`url|Referer=..`).
 *  3. [groupChannels] normalizes names and merges repeated channels across sources into ONE card with
 *     ordered backup signals ("Señal 1", "Señal 2", …): active first, then HD/FHD, then 24/7, then source priority.
 *  4. [toPlaybackRequest] maps a channel to a multi-signal [PlaybackRequest] whose [PlaybackRequest.streamQueue]
 *     holds every backup signal, so the player silently fails over after [FAILOVER_START_TIMEOUT_MS].
 */
enum class ColombiaFolder(val label: String, val emoji: String) {
    NACIONALES("Nacionales", "🇨🇴"),
    NOTICIAS("Noticias", "📰"),
    REGIONALES("Regionales", "🏞️"),
    DEPORTES("Deportes", "⚽"),
    MUSICA("Música", "🎵"),
    OTROS("Otros", "📺")
}

enum class ColombiaSourceTag(val priority: Int, val label: String) {
    GITHUB_OVERRIDE(0, "Zueko GitHub"),
    IPTV_ORG(1, "iptv-org"),
    M3U_CL(2, "m3u.cl"),
    BUNDLED(3, "Integrada")
}

@Immutable
data class ColombiaRawSignal(
    val displayName: String,
    val normalizedKey: String,
    val logoUrl: String,
    val groupTitle: String,
    val tvgId: String,
    val url: String,
    val userAgent: String,
    val referrer: String,
    val source: ColombiaSourceTag,
    val qualityRank: Int,
    val qualityLabel: String,
    val notTwentyFourSeven: Boolean,
    val geoBlocked: Boolean
)

@Immutable
data class ColombiaSignal(
    val url: String,
    val userAgent: String,
    val referrer: String,
    val source: ColombiaSourceTag,
    val qualityLabel: String,
    val qualityRank: Int,
    val isDead: Boolean = false
)

@Immutable
data class ColombiaChannel(
    val key: String,
    val name: String,
    val logoUrl: String,
    val folder: ColombiaFolder,
    val signals: List<ColombiaSignal>,
    val tvgId: String = ""
) {
    /** A channel is "alive" while at least one of its backup signals is not marked dead by the health filter. */
    val isAlive: Boolean get() = signals.any { !it.isDead }
    val bestQualityLabel: String get() = signals.firstOrNull()?.qualityLabel.orEmpty()
}

@Immutable
data class ColombiaSnapshot(
    val channels: List<ColombiaChannel>,
    val savedAtMs: Long,
    val sourceCounts: Map<String, Int> = emptyMap(),
    val healthCheckedAtMs: Long = 0L
)

object ColombiaTvEngine {

    const val PRIMARY_SOURCE_URL = "https://iptv-org.github.io/iptv/countries/co.m3u"
    const val SECONDARY_SOURCE_URL = "https://www.m3u.cl/lista/CO.m3u"
    const val GITHUB_OVERRIDE_URL =
        "https://raw.githubusercontent.com/condechamu-lgtm/zueko-tv/main/playlists/colombia-default.m3u"
    const val BUNDLED_ASSET_NAME = "colombia-default.m3u"

    /** Standard desktop-browser User-Agent injected by default on every TV Colombia signal. */
    const val DEFAULT_BROWSER_USER_AGENT =
        "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/124.0.0.0 Safari/537.36"

    const val REFRESH_INTERVAL_MS = 12L * 60L * 60L * 1000L
    const val FAILOVER_START_TIMEOUT_MS = 5_000L
    const val STREAM_KEY_PREFIX = "co_tv_"
    const val PLAYBACK_CATALOG_TYPE = "iptv_colombia"
    const val GUIDE_TAB_LABEL = "🇨🇴 TV Colombia"

    private val ATTR_REGEX = Regex("""([a-zA-Z0-9_-]+)\s*=\s*"([^"]*)"""")
    private val QUALITY_TAG_REGEX = Regex("""(?i)\(\s*(\d{3,4})p\s*\)|\b(\d{3,4})p\b""")
    private val BRACKET_NOTE_REGEX = Regex("""\[[^\]]*]""")
    private val COUNTRY_SUFFIX_REGEX = Regex("""\|\s*([A-Za-z]{2})\s*$""")
    private val NOISE_WORDS_REGEX = Regex("""(?i)\b(fhd|uhd|4k|hd|sd|hevc|h265|live|en vivo|señal|senal \d)\b""")

    private val NATIONAL_ORDER = listOf(
        "caracol tv", "canal rcn", "canal 1", "senal colombia", "canal institucional", "red mas"
    )

    private val KEY_ALIASES = mapOf(
        "caracol" to "caracol tv",
        "caracol television" to "caracol tv",
        "rcn" to "canal rcn",
        "rcn tv" to "canal rcn",
        "rcn television" to "canal rcn",
        "canal uno" to "canal 1",
        "canal 1 colombia" to "canal 1",
        "red" to "red mas",
        "red plus" to "red mas",
        "senal colombia tv" to "senal colombia",
        "cali tv" to "calitv",
        "telecafe colombia" to "telecafe"
    )

    // ------------------------------------------------------------------------------------------
    // Parsing
    // ------------------------------------------------------------------------------------------

    fun parseM3u(text: String, source: ColombiaSourceTag): List<ColombiaRawSignal> {
        if (text.isBlank()) return emptyList()
        val out = ArrayList<ColombiaRawSignal>(128)

        var title = ""
        var logo = ""
        var group = ""
        var tvgId = ""
        var ua = ""
        var referrer = ""

        fun reset() {
            title = ""; logo = ""; group = ""; tvgId = ""; ua = ""; referrer = ""
        }

        for (raw in text.lineSequence()) {
            val line = raw.trim().trimEnd('\r')
            if (line.isEmpty()) continue
            when {
                line.startsWith("#EXTM3U", ignoreCase = true) -> Unit
                line.startsWith("#EXTINF:", ignoreCase = true) -> {
                    reset()
                    val attrs = HashMap<String, String>(8)
                    ATTR_REGEX.findAll(line).forEach { m -> attrs[m.groupValues[1].lowercase(Locale.ROOT)] = m.groupValues[2] }
                    logo = attrs["tvg-logo"].orEmpty()
                    group = attrs["group-title"].orEmpty()
                    tvgId = attrs["tvg-id"].orEmpty()
                    ua = attrs["http-user-agent"] ?: attrs["user-agent"] ?: ""
                    referrer = attrs["http-referrer"] ?: attrs["http-referer"] ?: attrs["referrer"] ?: ""
                    val comma = findTitleComma(line)
                    title = if (comma >= 0 && comma + 1 < line.length) line.substring(comma + 1).trim()
                    else attrs["tvg-name"].orEmpty()
                }
                line.startsWith("#EXTVLCOPT:", ignoreCase = true) -> {
                    val opt = line.substringAfter(':').trim()
                    val k = opt.substringBefore('=').trim().lowercase(Locale.ROOT)
                    val v = opt.substringAfter('=', "").trim()
                    when (k) {
                        "http-user-agent" -> if (v.isNotBlank()) ua = v
                        "http-referrer", "http-referer" -> if (v.isNotBlank()) referrer = v
                    }
                }
                line.startsWith("#EXTGRP:", ignoreCase = true) -> {
                    if (group.isBlank()) group = line.substringAfter(':').trim()
                }
                line.startsWith("#") -> Unit
                else -> {
                    val pipe = line.indexOf('|')
                    val base = (if (pipe > 0) line.substring(0, pipe) else line).trim()
                    if (pipe > 0) {
                        line.substring(pipe + 1).split('&').forEach { pair ->
                            val k = pair.substringBefore('=').trim().lowercase(Locale.ROOT)
                            val v = pair.substringAfter('=', "").trim()
                            when (k) {
                                "user-agent", "http-user-agent" -> if (v.isNotBlank()) ua = v
                                "referer", "referrer", "http-referrer" -> if (v.isNotBlank()) referrer = v
                            }
                        }
                    }
                    val lower = base.lowercase(Locale.ROOT)
                    val playable = lower.startsWith("http://") || lower.startsWith("https://")
                    if (playable && title.isNotBlank()) {
                        val country = COUNTRY_SUFFIX_REGEX.find(title)?.groupValues?.getOrNull(1)?.uppercase(Locale.ROOT)
                        // m3u.cl style "Name | CL" → keep only Colombian (CO) channels
                        if (country == null || country == "CO") {
                            val display = cleanDisplayName(title)
                            val key = normalizeChannelKey(title)
                            if (display.isNotBlank() && key.isNotBlank()) {
                                val (rank, label) = qualityOf(title)
                                out.add(
                                    ColombiaRawSignal(
                                        displayName = display,
                                        normalizedKey = key,
                                        logoUrl = logo,
                                        groupTitle = group,
                                        tvgId = tvgId,
                                        url = base,
                                        userAgent = ua,
                                        referrer = referrer,
                                        source = source,
                                        qualityRank = rank,
                                        qualityLabel = label,
                                        notTwentyFourSeven = title.contains("not 24/7", ignoreCase = true),
                                        geoBlocked = title.contains("geo-blocked", ignoreCase = true) ||
                                            title.contains("geo blocked", ignoreCase = true)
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

    /** The title comma is the first comma AFTER the last closing quote of the attribute list. */
    private fun findTitleComma(line: String): Int {
        val lastQuote = line.lastIndexOf('"')
        val fromQuote = if (lastQuote >= 0) line.indexOf(',', lastQuote) else -1
        return if (fromQuote >= 0) fromQuote else line.indexOf(',')
    }

    fun cleanDisplayName(raw: String): String {
        return raw
            .replace(COUNTRY_SUFFIX_REGEX, "")
            .replace(BRACKET_NOTE_REGEX, "")
            .replace(QUALITY_TAG_REGEX, "")
            .replace("✪", "")
            .replace(Regex("""\(\s*Colombia\s*\)""", RegexOption.IGNORE_CASE), "")
            .replace(Regex("""\(\s*\)"""), "")
            .replace(Regex("""\s{2,}"""), " ")
            .trim()
            .trim('-', '|', ':')
            .trim()
    }

    fun normalizeChannelKey(raw: String): String {
        val base = cleanDisplayName(raw)
            .replace("+", " mas ")
            .replace("&", " y ")
        val noAccents = Normalizer.normalize(base, Normalizer.Form.NFD)
            .replace(Regex("""\p{InCombiningDiacriticalMarks}+"""), "")
            .lowercase(Locale.ROOT)
        val compact = noAccents
            .replace(NOISE_WORDS_REGEX, " ")
            .replace(Regex("""[^a-z0-9 ]"""), " ")
            .replace(Regex("""\s{2,}"""), " ")
            .trim()
        return KEY_ALIASES[compact] ?: compact
    }

    /** Returns (rank, label): 4K=40, 1080p=30, 720p=20, unknown=15, 480p=10, ≤360p=5. */
    fun qualityOf(rawTitle: String): Pair<Int, String> {
        val lower = rawTitle.lowercase(Locale.ROOT)
        val px = QUALITY_TAG_REGEX.find(rawTitle)?.let { m ->
            (m.groupValues[1].ifBlank { m.groupValues[2] }).toIntOrNull()
        }
        return when {
            lower.contains("4k") || lower.contains("uhd") || (px != null && px >= 2000) -> 40 to "4K"
            px != null && px >= 1000 -> 30 to "FHD"
            lower.contains("fhd") -> 30 to "FHD"
            px != null && px >= 700 -> 20 to "HD"
            Regex("""\bhd\b""").containsMatchIn(lower) -> 20 to "HD"
            px != null && px >= 400 -> 10 to "SD"
            px != null -> 5 to "SD"
            else -> 15 to ""
        }
    }

    fun classifyFolder(displayName: String, groupTitle: String): ColombiaFolder {
        val key = normalizeChannelKey(displayName)
        val g = groupTitle.lowercase(Locale.ROOT)
        if (key in NATIONAL_ORDER) return ColombiaFolder.NACIONALES
        return when {
            listOf("noticia", "news", "ntn24", "cablenoticias", "noticiero", "blu radio", "cm y", "90 minutos")
                .any { key.contains(it) } || g.contains("news") || g.contains("noticia") -> ColombiaFolder.NOTICIAS
            listOf("win sports", "win mas", "espn", "futbol", "deporte", "sports", "dsports")
                .any { key.contains(it) } || g.contains("sport") || g.contains("deporte") -> ColombiaFolder.DEPORTES
            listOf("music", "musica", "radionica", "vallenat", "salsa", "tropical", "rumba", "hits", "radio", "fm")
                .any { key.contains(it) } || g.contains("music") || g.contains("música") || g.contains("musica") -> ColombiaFolder.MUSICA
            listOf(
                "tele", "canal capital", "canal tro", "citytv", "calitv", "huila", "canal 12", "canal 8",
                "santiago", "bolivar", "telemedellin", "cosmovision"
            ).any { key.contains(it) } -> ColombiaFolder.REGIONALES
            g.contains("general") || g.contains("local") || g.contains("regional") -> ColombiaFolder.REGIONALES
            else -> ColombiaFolder.OTROS
        }
    }

    // ------------------------------------------------------------------------------------------
    // Multi-signal grouping
    // ------------------------------------------------------------------------------------------

    private fun cleanUrlKey(url: String): String =
        url.trim().substringBefore('|').substringBefore("?PlaylistM3UCL").trimEnd('/').lowercase(Locale.ROOT)

    fun stableChannelKey(normalizedKey: String): String = STREAM_KEY_PREFIX + normalizedKey.replace(' ', '_')

    fun isColombiaStreamKey(streamKey: String): Boolean = streamKey.startsWith(STREAM_KEY_PREFIX)

    /**
     * Merges every source into one card per channel. [deadUrls] (clean URL keys) come from the silent health filter.
     */
    fun groupChannels(
        sources: List<List<ColombiaRawSignal>>,
        deadUrls: Set<String> = emptySet()
    ): List<ColombiaChannel> {
        val byKey = LinkedHashMap<String, MutableList<ColombiaRawSignal>>()
        sources.flatten().forEach { sig -> byKey.getOrPut(sig.normalizedKey) { ArrayList(4) }.add(sig) }

        val channels = ArrayList<ColombiaChannel>(byKey.size)
        for ((normKey, rawList) in byKey) {
            val seenUrls = HashSet<String>()
            val unique = rawList.filter { seenUrls.add(cleanUrlKey(it.url)) }
            val ordered = unique.sortedWith(
                compareBy<ColombiaRawSignal> { cleanUrlKey(it.url) in deadUrls }
                    .thenByDescending { it.qualityRank }
                    .thenBy { if (it.geoBlocked) 1 else 0 }
                    .thenBy { if (it.notTwentyFourSeven) 1 else 0 }
                    .thenBy { it.source.priority }
            )
            val byPriority = unique.sortedBy { it.source.priority }
            val name = byPriority.first().displayName
            val logo = byPriority.firstOrNull { it.logoUrl.isNotBlank() }?.logoUrl.orEmpty()
            val group = byPriority.firstOrNull { it.groupTitle.isNotBlank() }?.groupTitle.orEmpty()
            channels.add(
                ColombiaChannel(
                    key = stableChannelKey(normKey),
                    name = name,
                    logoUrl = logo,
                    folder = classifyFolder(name, group),
                    tvgId = byPriority.firstOrNull { it.tvgId.isNotBlank() }?.tvgId.orEmpty(),
                    signals = ordered.map { s ->
                        ColombiaSignal(
                            url = s.url,
                            userAgent = s.userAgent,
                            referrer = s.referrer,
                            source = s.source,
                            qualityLabel = s.qualityLabel,
                            qualityRank = s.qualityRank,
                            isDead = cleanUrlKey(s.url) in deadUrls
                        )
                    }
                )
            )
        }
        return sortChannels(channels)
    }

    fun sortChannels(channels: List<ColombiaChannel>): List<ColombiaChannel> =
        channels.sortedWith(
            compareBy<ColombiaChannel> { it.folder.ordinal }
                .thenBy { ch ->
                    val idx = NATIONAL_ORDER.indexOf(ch.key.removePrefix(STREAM_KEY_PREFIX).replace('_', ' '))
                    if (idx >= 0) idx else Int.MAX_VALUE
                }
                .thenBy { it.name.lowercase(Locale.ROOT) }
        )

    /** Applies a fresh dead-URL set from the health filter: dead signals move to the end of each channel. */
    fun applyHealth(channels: List<ColombiaChannel>, deadUrls: Set<String>): List<ColombiaChannel> =
        channels.map { ch ->
            val marked = ch.signals.map { it.copy(isDead = cleanUrlKey(it.url) in deadUrls) }
            ch.copy(signals = marked.sortedBy { if (it.isDead) 1 else 0 })
        }

    fun signalUrlKey(signal: ColombiaSignal): String = cleanUrlKey(signal.url)

    /**
     * Folder + "Solo señales activas" filter. Dead channels always move to the end; with [onlyActive] they are hidden.
     */
    fun filterChannels(
        channels: List<ColombiaChannel>,
        folder: ColombiaFolder?,
        onlyActive: Boolean
    ): List<ColombiaChannel> {
        val byFolder = if (folder == null) channels else channels.filter { it.folder == folder }
        return if (onlyActive) byFolder.filter { it.isAlive }
        else byFolder.sortedBy { if (it.isAlive) 0 else 1 }
    }

    fun folderCounts(channels: List<ColombiaChannel>): Map<ColombiaFolder, Int> =
        channels.groupingBy { it.folder }.eachCount()

    // ------------------------------------------------------------------------------------------
    // Playback + silent failover
    // ------------------------------------------------------------------------------------------

    fun signalHeaders(signal: ColombiaSignal): Map<String, String> {
        val headers = LinkedHashMap<String, String>(2)
        val safeUa = com.zuekotv.app.util.StreamPlayerHttp.sanitizeUserAgent(
            rawUa = signal.userAgent,
            fallback = DEFAULT_BROWSER_USER_AGENT
        )
        headers["User-Agent"] = safeUa
        val safeReferer = com.zuekotv.app.util.StreamPlayerHttp.sanitizeHeaderValue(
            rawValue = signal.referrer,
            isUrlLike = true
        )
        if (safeReferer.isNotBlank()) headers["Referer"] = safeReferer
        return headers
    }

    fun signalLabel(index: Int): String = "Señal ${index + 1}"

    fun toPlaybackRequest(
        channel: ColombiaChannel,
        channelNumber: Int = 0,
        liveQueue: List<PlaybackRequest> = emptyList()
    ): PlaybackRequest? {
        val first = channel.signals.firstOrNull() ?: return null
        val queue = channel.signals.mapIndexed { idx, s ->
            VodAddonStream(
                addonName = GUIDE_TAB_LABEL,
                title = "${channel.name} • ${signalLabel(idx)}",
                qualityBadge = s.qualityLabel.ifBlank { signalLabel(idx) },
                languageBadge = "ES",
                directUrl = s.url,
                requestHeaders = signalHeaders(s)
            )
        }
        val headers = signalHeaders(first)
        val safeUa = headers["User-Agent"].orEmpty().ifBlank { DEFAULT_BROWSER_USER_AGENT }
        return PlaybackRequest(
            streamKey = channel.key,
            rawCatalogType = PLAYBACK_CATALOG_TYPE,
            title = channel.name,
            subtitle = "${channel.folder.emoji} ${channel.folder.label} • ${signalLabel(0)} de ${channel.signals.size}",
            channelNumber = channelNumber,
            streamUrl = first.url,
            streamQueue = queue,
            activeStreamIndex = 0,
            logoUrl = channel.logoUrl,
            mediaType = MediaType.LIVE,
            addonName = GUIDE_TAB_LABEL,
            userAgent = safeUa,
            extraHeaders = headers,
            liveChannelQueue = liveQueue,
            isMultiSignalLive = true,
            silentFailoverMs = FAILOVER_START_TIMEOUT_MS
        )
    }

    fun buildLiveQueue(channels: List<ColombiaChannel>): List<PlaybackRequest> =
        channels.mapIndexedNotNull { idx, ch -> toPlaybackRequest(ch, channelNumber = idx + 1) }

    /** Index of the next backup signal, or -1 when every signal of the channel was already tried. */
    fun nextSignalIndex(currentIndex: Int, totalSignals: Int): Int =
        if (currentIndex + 1 in 0 until totalSignals) currentIndex + 1 else -1

    /** True when a not-yet-started multi-signal live stream must silently jump to the next backup signal. */
    fun shouldSilentlyFailover(
        request: PlaybackRequest,
        elapsedSinceStartMs: Long,
        hasRenderedFirstFrame: Boolean
    ): Boolean = request.isMultiSignalLive &&
        request.silentFailoverMs > 0L &&
        !hasRenderedFirstFrame &&
        elapsedSinceStartMs >= request.silentFailoverMs &&
        nextSignalIndex(request.activeStreamIndex, request.streamQueue.size) >= 0

    /** Builds the request for the next backup signal (silent failover), or null when exhausted. */
    fun switchToNextSignal(request: PlaybackRequest): PlaybackRequest? {
        val nextIdx = nextSignalIndex(request.activeStreamIndex, request.streamQueue.size)
        if (nextIdx < 0) return null
        val next = request.streamQueue[nextIdx]
        val ua = com.zuekotv.app.util.StreamPlayerHttp.sanitizeUserAgent(
            rawUa = next.requestHeaders["User-Agent"],
            fallback = DEFAULT_BROWSER_USER_AGENT
        )
        return request.copy(
            streamUrl = next.directUrl,
            activeStreamIndex = nextIdx,
            userAgent = ua,
            extraHeaders = next.requestHeaders,
            subtitle = request.subtitle.substringBefore(" • Señal").let { base ->
                "$base • ${signalLabel(nextIdx)} de ${request.streamQueue.size}"
            }
        )
    }

    // ------------------------------------------------------------------------------------------
    // Disk cache (JSON, parsed result — opens instantly)
    // ------------------------------------------------------------------------------------------

    fun encodeSnapshot(snapshot: ColombiaSnapshot): String {
        val arr = JSONArray()
        snapshot.channels.forEach { ch ->
            val sigs = JSONArray()
            ch.signals.forEach { s ->
                sigs.put(
                    JSONObject()
                        .put("url", s.url)
                        .put("ua", s.userAgent)
                        .put("ref", s.referrer)
                        .put("src", s.source.name)
                        .put("ql", s.qualityLabel)
                        .put("qr", s.qualityRank)
                        .put("dead", s.isDead)
                )
            }
            arr.put(
                JSONObject()
                    .put("key", ch.key)
                    .put("name", ch.name)
                    .put("logo", ch.logoUrl)
                    .put("folder", ch.folder.name)
                    .put("tvg", ch.tvgId)
                    .put("signals", sigs)
            )
        }
        val counts = JSONObject()
        snapshot.sourceCounts.forEach { (k, v) -> counts.put(k, v) }
        return JSONObject()
            .put("v", 1)
            .put("savedAtMs", snapshot.savedAtMs)
            .put("healthAtMs", snapshot.healthCheckedAtMs)
            .put("counts", counts)
            .put("channels", arr)
            .toString()
    }

    fun decodeSnapshot(raw: String): ColombiaSnapshot? = runCatching {
        val root = JSONObject(raw)
        val arr = root.optJSONArray("channels") ?: return null
        val channels = ArrayList<ColombiaChannel>(arr.length())
        for (i in 0 until arr.length()) {
            val o = arr.optJSONObject(i) ?: continue
            val sArr = o.optJSONArray("signals") ?: continue
            val signals = ArrayList<ColombiaSignal>(sArr.length())
            for (j in 0 until sArr.length()) {
                val s = sArr.optJSONObject(j) ?: continue
                val url = s.optString("url")
                if (url.isBlank()) continue
                signals.add(
                    ColombiaSignal(
                        url = url,
                        userAgent = s.optString("ua"),
                        referrer = s.optString("ref"),
                        source = runCatching { ColombiaSourceTag.valueOf(s.optString("src")) }
                            .getOrDefault(ColombiaSourceTag.BUNDLED),
                        qualityLabel = s.optString("ql"),
                        qualityRank = s.optInt("qr", 15),
                        isDead = s.optBoolean("dead", false)
                    )
                )
            }
            if (signals.isEmpty()) continue
            channels.add(
                ColombiaChannel(
                    key = o.optString("key"),
                    name = o.optString("name"),
                    logoUrl = o.optString("logo"),
                    folder = runCatching { ColombiaFolder.valueOf(o.optString("folder")) }
                        .getOrDefault(ColombiaFolder.OTROS),
                    signals = signals,
                    tvgId = o.optString("tvg")
                )
            )
        }
        val countsObj = root.optJSONObject("counts")
        val counts = HashMap<String, Int>()
        countsObj?.keys()?.forEach { k -> counts[k] = countsObj.optInt(k) }
        ColombiaSnapshot(
            channels = channels,
            savedAtMs = root.optLong("savedAtMs", 0L),
            sourceCounts = counts,
            healthCheckedAtMs = root.optLong("healthAtMs", 0L)
        )
    }.getOrNull()

    fun isStale(savedAtMs: Long, nowMs: Long): Boolean = nowMs - savedAtMs !in 0L until REFRESH_INTERVAL_MS
}

/** v1.3.0 — One tab of the translucent live guide overlay (TV Colombia / Mis listas M3U). */
@Immutable
data class LiveGuideTab(
    val label: String,
    val channels: List<PlaybackRequest>,
    val isColombia: Boolean
)
