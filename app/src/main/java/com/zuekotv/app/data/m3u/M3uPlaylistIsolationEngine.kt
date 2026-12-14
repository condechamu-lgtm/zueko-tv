package com.zuekotv.app.data.m3u

import androidx.compose.runtime.Immutable
import com.zuekotv.app.data.local.MediaItemEntity
import com.zuekotv.app.data.local.PlaylistSourceContentCounts
import com.zuekotv.app.data.local.PlaylistSourceEntity
import com.zuekotv.app.data.local.SeriesGroupSummary
import com.zuekotv.app.data.model.MediaType

/**
 * v1.4.7 PRO — Strict Multi-Playlist M3U Isolation Engine:
 *
 *  1. Every saved M3U playlist has a unique `playlistId` (`PlaylistSourceEntity.id`) and non-empty custom name.
 *  2. Every parsed item (`LIVE`, `MOVIE`, `SERIES`), `SeriesGroupSummary`, and `group-title` folder preserves
 *     its `playlistId` of origin so two playlists NEVER fuse their channels, movies, series, or folders.
 *  3. Disabling a playlist (`isEnabled = false`) or activating "Ver solo esta" (`enableOnly`) immediately hides
 *     100% of disabled playlists' items and `group-title` folders without affecting any active playlist.
 *  4. Supports instant D-Pad active-playlist scoping via the top quick-chip bar (`ALL_ACTIVE_PLAYLISTS_SCOPE` or a single `playlistId`).
 */
object M3uPlaylistIsolationEngine {

    /** Scope value representing all currently enabled (`isEnabled == true`) playlists, still isolated per folder by `playlistId`. */
    const val ALL_ACTIVE_PLAYLISTS_SCOPE: Long = 0L

    /**
     * Ensures every saved playlist receives a unique, human-readable custom name when the user omits one
     * or adds multiple playlists with the same label.
     */
    fun resolveDistinctCustomPlaylistName(
        requestedName: String,
        urlOrPath: String,
        existingNames: Collection<String>
    ): String {
        val normalizedExisting = existingNames.map { it.trim().lowercase() }.toHashSet()
        val trimmed = requestedName.trim()
        val baseName = if (trimmed.isNotBlank() &&
            !trimmed.equals("Lista M3U", ignoreCase = true) &&
            !trimmed.equals("Archivo M3U Local", ignoreCase = true)
        ) {
            trimmed
        } else {
            val derived = deriveReadableHintFromUrlOrPath(urlOrPath)
            if (derived.isNotBlank()) "Lista $derived" else "Lista M3U ${existingNames.size + 1}"
        }

        if (baseName.lowercase() !in normalizedExisting) {
            return baseName
        }
        var suffix = 2
        while ("$baseName ($suffix)".lowercase() in normalizedExisting) {
            suffix++
        }
        return "$baseName ($suffix)"
    }

    private fun deriveReadableHintFromUrlOrPath(raw: String): String {
        val clean = raw.trim().substringBefore('?').substringBefore('#')
        if (clean.isBlank()) return ""
        return if (clean.startsWith("http://", ignoreCase = true) || clean.startsWith("https://", ignoreCase = true)) {
            val host = clean.substringAfter("://").substringBefore('/').substringBefore(':')
                .removePrefix("www.")
                .trim()
            host.take(24)
        } else {
            val fileStem = clean.substringAfterLast('/').substringBeforeLast('.')
                .removePrefix("local_")
                .trim()
            if (fileStem.all { it.isDigit() }) "" else fileStem.take(24)
        }
    }

    /**
     * Resolves the effective active playlist filter scope:
     * - If 0 playlists are enabled -> [ALL_ACTIVE_PLAYLISTS_SCOPE] (yields empty filtered content).
     * - If exactly 1 playlist is enabled -> that single playlist's `playlistId`.
     * - If 2+ playlists are enabled -> `requestedScopeId` if it matches an enabled playlist, otherwise [ALL_ACTIVE_PLAYLISTS_SCOPE].
     */
    fun resolveEffectivePlaylistScope(
        sources: List<PlaylistSourceEntity>,
        requestedScopeId: Long
    ): Long {
        val enabled = sources.filter { it.isEnabled }
        if (enabled.isEmpty()) return ALL_ACTIVE_PLAYLISTS_SCOPE
        if (enabled.size == 1) return enabled.first().id
        return if (requestedScopeId > 0L && enabled.any { it.id == requestedScopeId }) {
            requestedScopeId
        } else {
            ALL_ACTIVE_PLAYLISTS_SCOPE
        }
    }

    /**
     * Computes the set of `playlistId`s whose items are allowed to appear right now.
     * Disabled (`!isEnabled`) playlists are NEVER included.
     */
    fun resolveVisiblePlaylistIds(
        sources: List<PlaylistSourceEntity>,
        requestedScopeId: Long = ALL_ACTIVE_PLAYLISTS_SCOPE
    ): Set<Long> {
        val enabledIds = sources.asSequence().filter { it.isEnabled }.map { it.id }.toHashSet()
        if (enabledIds.isEmpty()) return emptySet()
        val effectiveScope = resolveEffectivePlaylistScope(sources, requestedScopeId)
        return if (effectiveScope > 0L && effectiveScope in enabledIds) {
            setOf(effectiveScope)
        } else {
            enabledIds
        }
    }

    /**
     * Pure state transformation for "Ver solo esta": activates [targetPlaylistId] and disables every other playlist.
     */
    fun applyEnableOnly(
        sources: List<PlaylistSourceEntity>,
        targetPlaylistId: Long
    ): List<PlaylistSourceEntity> {
        return sources.map { src ->
            src.copy(isEnabled = src.id == targetPlaylistId)
        }
    }

    /**
     * Pure state transformation for individual playlist Switch toggle.
     */
    fun applyTogglePlaylist(
        sources: List<PlaylistSourceEntity>,
        targetPlaylistId: Long,
        enabled: Boolean
    ): List<PlaylistSourceEntity> {
        return sources.map { src ->
            if (src.id == targetPlaylistId) src.copy(isEnabled = enabled) else src
        }
    }

    /**
     * Filters [MediaItemEntity] entries strictly to the currently active/scoped `playlistId`(s).
     */
    fun filterMediaItemsByActivePlaylists(
        items: List<MediaItemEntity>,
        sources: List<PlaylistSourceEntity>,
        requestedScopeId: Long = ALL_ACTIVE_PLAYLISTS_SCOPE
    ): List<MediaItemEntity> {
        if (items.isEmpty() || sources.isEmpty()) return emptyList()
        val visibleIds = resolveVisiblePlaylistIds(sources, requestedScopeId)
        if (visibleIds.isEmpty()) return emptyList()
        return items.filter { it.sourceId in visibleIds }
    }

    /**
     * Filters [SeriesGroupSummary] entries strictly to the currently active/scoped `playlistId`(s).
     */
    fun filterSeriesGroupsByActivePlaylists(
        groups: List<SeriesGroupSummary>,
        sources: List<PlaylistSourceEntity>,
        requestedScopeId: Long = ALL_ACTIVE_PLAYLISTS_SCOPE
    ): List<SeriesGroupSummary> {
        if (groups.isEmpty() || sources.isEmpty()) return emptyList()
        val visibleIds = resolveVisiblePlaylistIds(sources, requestedScopeId)
        if (visibleIds.isEmpty()) return emptyList()
        return groups.filter { it.sourceId in visibleIds }
    }

    /**
     * Computes exact per-playlist breakdown counts (`canales`, `películas`, `series`, `carpetas`) from a list of items.
     */
    fun computeCountsForPlaylist(
        playlistId: Long,
        items: List<MediaItemEntity>
    ): PlaylistSourceContentCounts {
        var live = 0
        var movies = 0
        val seriesNames = HashSet<String>()
        val folders = HashSet<String>()
        for (item in items) {
            if (item.sourceId != playlistId || item.isDeadSignal) continue
            if (item.category.isNotBlank()) folders.add(item.category.trim())
            when (item.mediaType) {
                MediaType.LIVE -> live++
                MediaType.MOVIE -> movies++
                MediaType.SERIES -> {
                    val sName = item.seriesName.ifBlank { item.cleanTitle.ifBlank { item.title } }
                    if (sName.isNotBlank()) seriesNames.add(sName)
                }
            }
        }
        return PlaylistSourceContentCounts(
            playlistId = playlistId,
            liveCount = live,
            movieCount = movies,
            seriesCount = seriesNames.size,
            folderCount = folders.size
        )
    }

    /**
     * Builds an isolated folder identifier encoding BOTH `playlistId` and exact `group-title` so
     * identically named folders (e.g. `"Deportes"` or `"Estrenos"`) from two different playlists NEVER merge.
     */
    fun buildIsolatedFolderToken(playlistId: Long, rawGroupTitle: String): String {
        val cleanGroup = rawGroupTitle.trim().ifEmpty { "General" }
        return "pl_${playlistId}::$cleanGroup"
    }

    /**
     * Formats the human-readable folder chip / row title:
     * - When viewing a single active playlist (`multiPlaylistView == false`): exact `group-title` (e.g. `"Estrenos 2026"`).
     * - When viewing 2+ active playlists simultaneously (`multiPlaylistView == true`): prefixes the playlist's
     *   custom name (e.g. `"IPTV Casa • Estrenos 2026"`) so folders from separate lists never collide visually either.
     */
    fun formatIsolatedFolderDisplayTitle(
        rawGroupTitle: String,
        playlistName: String,
        multiPlaylistView: Boolean
    ): String {
        val cleanGroup = rawGroupTitle.trim().ifEmpty { "General" }
        return if (multiPlaylistView && playlistName.isNotBlank()) {
            "${playlistName.trim()} • $cleanGroup"
        } else {
            cleanGroup
        }
    }
}

@Immutable
data class ActivePlaylistChipUiModel(
    val playlistId: Long,
    val name: String,
    val counterLabel: String,
    val shortChipBadge: String,
    val isSelected: Boolean
)
