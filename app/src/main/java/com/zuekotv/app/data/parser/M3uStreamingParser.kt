package com.zuekotv.app.data.parser

import com.zuekotv.app.data.local.MediaItemEntity
import com.zuekotv.app.data.model.MediaType
import java.io.BufferedReader
import java.io.InputStream
import java.io.InputStreamReader
import java.security.MessageDigest

data class M3uParseSummary(
    val totalInserted: Int,
    val discoveredEpgUrl: String
)

object M3uStreamingParser {

    private val ATTR_REGEX = Regex("""([a-zA-Z0-9_-]+)\s*=\s*(?:"([^"]*)"|'([^']*)')""")
    private val SERIES_PATTERNS = listOf(
        Regex("""^(.*?)\s*[-–:|]?\s*[Ss](\d{1,2})\s*[.\-_ ]?[Ee](\d{1,3})\b(.*)$"""),
        Regex("""^(.*?)\s*[-–:|]?\s*[Tt](\d{1,2})\s*[.\-_ ]?(?:[Ee]|[Ee][Pp]|[Cc][Aa][Pp])\.?\s*(\d{1,3})\b(.*)$"""),
        Regex("""^(.*?)\s*[-–:|]?\s*\b(\d{1,2})[xX](\d{2,3})\b(.*)$"""),
        Regex("""^(.*?)\s*[Tt]emporada\s*(\d{1,2})\s*[-–:| ]*(?:[Ee]pisodio|[Cc]ap[ií]tulo|[Ee]p\.?)\s*(\d{1,3})(.*)$""")
    )
    private val YEAR_REGEX = Regex("""\(?(19\d{2}|20\d{2})\)?""")
    private val QUALITY_NOISE_REGEX = Regex(
        """(?i)\b(4K|UHD|FHD|1080p|720p|480p|HD|SD|HEVC|H265|X264|LATINO|CASTELLANO|SUBTITULADO|DUAL)\b|\[\s*\]|\(\s*\)"""
    )
    private val VOD_EXTENSIONS = listOf(".mp4", ".mkv", ".avi", ".mov", ".m4v", ".webm", ".flv")
    private val VOD_GROUP_HINTS = listOf(
        "pelicula", "película", "pelis", "movie", "vod", "cinema", "estreno", "estrenos", "taquilla", "films", "4k cine"
    )
    private val SERIES_GROUP_HINTS = listOf(
        "serie", "novela", "dorama", "anime", "temporada", "season", "tv shows"
    )

    suspend fun parseStreamInBatches(
        inputStream: InputStream,
        sourceId: Long,
        defaultUserAgent: String,
        existingFavorites: Set<String>,
        existingDeadKeys: Set<String>,
        batchSize: Int = 1000,
        onBatch: suspend (List<MediaItemEntity>) -> Unit
    ): M3uParseSummary {
        val reader = BufferedReader(InputStreamReader(inputStream, Charsets.UTF_8), 65_536)
        val buffer = ArrayList<MediaItemEntity>(batchSize)
        var totalCount = 0
        var discoveredEpgUrl = ""

        var pendingTitle = ""
        var pendingLogo = ""
        var pendingGroup = ""
        var pendingTvgId = ""
        var pendingUserAgent = defaultUserAgent
        var pendingReferrer = ""

        reader.useLines { lines ->
            val iterator = lines.iterator()
            while (iterator.hasNext()) {
                val rawLine = iterator.next().trim()
                if (rawLine.isEmpty()) continue

                when {
                    rawLine.startsWith("#EXTM3U", ignoreCase = true) -> {
                        val attrs = parseAttributes(rawLine)
                        val rawTvg = attrs["url-tvg"] ?: attrs["x-tvg-url"] ?: attrs["tvg-url"] ?: ""
                        if (rawTvg.isNotBlank() && discoveredEpgUrl.isBlank()) {
                            discoveredEpgUrl = rawTvg.split(",")
                                .map { it.trim() }
                                .firstOrNull { it.startsWith("http://") || it.startsWith("https://") }
                                ?: ""
                        }
                    }

                    rawLine.startsWith("#EXTINF:", ignoreCase = true) -> {
                        val attrs = parseAttributes(rawLine)
                        pendingTvgId = attrs["tvg-id"].orEmpty().ifBlank { attrs["tvg-name"].orEmpty() }
                        pendingLogo = attrs["tvg-logo"].orEmpty()
                        pendingGroup = attrs["group-title"].orEmpty().trim()

                        val commaIdx = findTitleDelimiterCommaIndex(rawLine)
                        pendingTitle = if (commaIdx >= 0 && commaIdx + 1 < rawLine.length) {
                            rawLine.substring(commaIdx + 1).trim()
                        } else {
                            attrs["tvg-name"].orEmpty().ifBlank { "Canal ${totalCount + 1}" }
                        }
                        pendingUserAgent = attrs["user-agent"]?.takeIf { it.isNotBlank() }
                            ?: attrs["http-user-agent"]?.takeIf { it.isNotBlank() }
                            ?: defaultUserAgent
                        pendingReferrer = attrs["http-referrer"] ?: attrs["http-referer"] ?: ""
                    }

                    rawLine.startsWith("#EXTGRP:", ignoreCase = true) -> {
                        val grp = rawLine.substringAfter(":").trim()
                        if (grp.isNotBlank() && pendingGroup.isBlank()) {
                            pendingGroup = grp
                        }
                    }

                    rawLine.startsWith("#EXTVLCOPT:", ignoreCase = true) -> {
                        val opt = rawLine.substringAfter(":")
                        if (opt.startsWith("http-user-agent=", ignoreCase = true)) {
                            val ua = opt.substringAfter("=").trim()
                            if (ua.isNotBlank()) pendingUserAgent = ua
                        } else if (opt.startsWith("http-referrer=", ignoreCase = true) ||
                            opt.startsWith("http-referer=", ignoreCase = true)
                        ) {
                            val ref = opt.substringAfter("=").trim()
                            if (ref.isNotBlank()) pendingReferrer = ref
                        }
                    }

                    rawLine.startsWith("#KODIPROP:", ignoreCase = true) -> {
                        if (rawLine.contains("User-Agent=", ignoreCase = true)) {
                            val ua = rawLine.substringAfter("User-Agent=").substringBefore("&").trim()
                            if (ua.isNotBlank()) pendingUserAgent = ua
                        }
                    }

                    !rawLine.startsWith("#") -> {
                        // Keep inline Kodi/VLC pipe headers (url|User-Agent=...&Referer=...) intact for StreamPlayerHttp
                        val pipeIdx = rawLine.indexOf('|')
                        val basePart = if (pipeIdx > 0) rawLine.substring(0, pipeIdx).trim() else rawLine
                        if (pipeIdx > 0) {
                            val headerPart = rawLine.substring(pipeIdx + 1)
                            if (headerPart.contains("User-Agent=", ignoreCase = true)) {
                                val ua = headerPart.substringAfter("User-Agent=").substringBefore("&").trim()
                                if (ua.isNotBlank()) pendingUserAgent = ua
                            }
                        }

                        if (basePart.startsWith("http://", ignoreCase = true) ||
                            basePart.startsWith("https://", ignoreCase = true) ||
                            basePart.startsWith("rtmp://", ignoreCase = true) ||
                            basePart.startsWith("rtsp://", ignoreCase = true)
                        ) {
                            // v1.3.0: #EXTVLCOPT:http-referrer → Kodi pipe header (only when no inline headers exist)
                            val streamUrl = if (pendingReferrer.isNotBlank() && pipeIdx < 0) {
                                "$rawLine|Referer=$pendingReferrer"
                            } else {
                                rawLine
                            }
                            val finalTitle = pendingTitle.ifBlank {
                                basePart.substringAfterLast('/').substringBefore('?').ifBlank { "Stream ${totalCount + 1}" }
                            }
                            val finalCategory = pendingGroup.ifBlank { "General" }.trim()
                            val classification = classifyEntry(finalTitle, finalCategory, basePart)
                            val key = stableKey(sourceId, basePart, finalTitle, finalCategory)

                            buffer.add(
                                MediaItemEntity(
                                    streamKey = key,
                                    sourceId = sourceId,
                                    title = finalTitle,
                                    cleanTitle = classification.cleanTitle,
                                    mediaType = classification.mediaType,
                                    category = finalCategory,
                                    streamUrl = streamUrl,
                                    logoUrl = pendingLogo,
                                    epgChannelId = pendingTvgId,
                                    seriesName = classification.seriesName,
                                    seasonNumber = classification.season,
                                    episodeNumber = classification.episode,
                                    year = classification.year,
                                    userAgent = pendingUserAgent,
                                    isFavorite = existingFavorites.contains(key),
                                    isDeadSignal = existingDeadKeys.contains(key)
                                )
                            )
                            totalCount++

                            if (buffer.size >= batchSize) {
                                onBatch(ArrayList(buffer))
                                buffer.clear()
                            }
                        }

                        // Reset entry state
                        pendingTitle = ""
                        pendingLogo = ""
                        pendingGroup = ""
                        pendingTvgId = ""
                        pendingUserAgent = defaultUserAgent
                        pendingReferrer = ""
                    }
                }
            }
        }

        if (buffer.isNotEmpty()) {
            onBatch(ArrayList(buffer))
            buffer.clear()
        }

        return M3uParseSummary(
            totalInserted = totalCount,
            discoveredEpgUrl = discoveredEpgUrl
        )
    }

    private data class Classification(
        val mediaType: MediaType,
        val cleanTitle: String,
        val seriesName: String = "",
        val season: Int = 0,
        val episode: Int = 0,
        val year: String = ""
    )

    private fun classifyEntry(title: String, group: String, url: String): Classification {
        val lowerUrl = url.lowercase().substringBefore('?')
        val lowerGroup = group.lowercase()
        val yearMatch = YEAR_REGEX.find(title)?.groupValues?.getOrNull(1).orEmpty()

        // 1. Check Series regex patterns (S01E02, T1 E2, 1x02, Temporada 1 Capitulo 2)
        for (regex in SERIES_PATTERNS) {
            val match = regex.find(title)
            if (match != null) {
                val rawSeries = match.groupValues[1]
                val seasonNum = match.groupValues[2].toIntOrNull() ?: 1
                val epNum = match.groupValues[3].toIntOrNull() ?: 1
                val cleanedSeries = cleanName(rawSeries).ifBlank { cleanName(group).ifBlank { title } }
                return Classification(
                    mediaType = MediaType.SERIES,
                    cleanTitle = title,
                    seriesName = cleanedSeries,
                    season = seasonNum,
                    episode = epNum,
                    year = yearMatch
                )
            }
        }

        // 2. Check URL path `/series/` or series group with VOD file extension
        val hasVodExt = VOD_EXTENSIONS.any { lowerUrl.endsWith(it) }
        if (lowerUrl.contains("/series/") || (hasVodExt && SERIES_GROUP_HINTS.any { lowerGroup.contains(it) })) {
            val cleanedSeries = cleanName(group.substringAfterLast(':').substringAfterLast('|'))
                .ifBlank { cleanName(title) }
            return Classification(
                mediaType = MediaType.SERIES,
                cleanTitle = title,
                seriesName = cleanedSeries,
                season = 1,
                episode = 1,
                year = yearMatch
            )
        }

        // 3. Check Movies (VOD): `/movie/` path, VOD file extension, or VOD group with year/movie hint
        val isMoviePath = lowerUrl.contains("/movie/")
        val isVodGroup = VOD_GROUP_HINTS.any { lowerGroup.contains(it) }
        val isExplicitLiveStream = lowerUrl.contains("/live/") || lowerUrl.endsWith(".ts")
        if (isMoviePath || hasVodExt || (isVodGroup && !isExplicitLiveStream)) {
            return Classification(
                mediaType = MediaType.MOVIE,
                cleanTitle = cleanName(title).ifBlank { title },
                year = yearMatch
            )
        }

        // 4. Default -> Live TV Channel (with automatic clean display name)
        return Classification(
            mediaType = MediaType.LIVE,
            cleanTitle = com.zuekotv.app.util.SmartFolderClassifier.cleanIptvChannelName(title)
        )
    }

    private fun cleanName(raw: String): String {
        return raw
            .replace(QUALITY_NOISE_REGEX, " ")
            .replace(YEAR_REGEX, " ")
            .replace(Regex("""[\[\]()]"""), " ")
            .replace(Regex("""[-–:|]+\s*$"""), "")
            .replace(Regex("""\s{2,}"""), " ")
            .trim()
    }

    private fun findTitleDelimiterCommaIndex(line: String): Int {
        var inDoubleQuote = false
        var inSingleQuote = false
        for (i in line.indices) {
            val ch = line[i]
            if (ch == '"' && !inSingleQuote) {
                inDoubleQuote = !inDoubleQuote
            } else if (ch == '\'' && !inDoubleQuote) {
                inSingleQuote = !inSingleQuote
            } else if (ch == ',' && !inDoubleQuote && !inSingleQuote) {
                return i
            }
        }
        return line.lastIndexOf(',')
    }

    private fun parseAttributes(line: String): Map<String, String> {
        val map = HashMap<String, String>(6)
        ATTR_REGEX.findAll(line).forEach { m ->
            val key = m.groupValues[1].lowercase()
            val value = if (m.groups[2] != null) m.groupValues[2] else m.groupValues[3]
            map[key] = value
        }
        return map
    }

    fun stableKey(
        sourceId: Long,
        url: String,
        title: String,
        groupTitle: String = ""
    ): String {
        val md = MessageDigest.getInstance("MD5")
        val payload = if (groupTitle.isBlank() || groupTitle == "General") {
            "$sourceId|$url|$title"
        } else {
            "$sourceId|$groupTitle|$url|$title"
        }
        val digest = md.digest(payload.toByteArray(Charsets.UTF_8))
        return "m3u_${sourceId}_" + digest.take(10).joinToString("") { "%02x".format(it) }
    }
}
