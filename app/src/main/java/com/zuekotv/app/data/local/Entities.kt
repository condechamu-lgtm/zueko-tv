package com.zuekotv.app.data.local

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import com.zuekotv.app.data.model.MediaType
import com.zuekotv.app.data.model.SourceType
import com.zuekotv.app.data.model.UserAgentPreset

@Entity(tableName = "playlist_sources")
data class PlaylistSourceEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val type: SourceType,
    val url: String,
    val epgUrl: String = "",
    val userAgentPreset: UserAgentPreset = UserAgentPreset.DEFAULT,
    val customUserAgent: String = "",
    val autoUpdateHours: Int = 12,
    val isParentalLocked: Boolean = false,
    val isEnabled: Boolean = true,
    val lastSyncTimestamp: Long = 0L,
    val itemCount: Int = 0
) {
    val playlistId: Long get() = id
    fun resolvedUserAgent(): String = userAgentPreset.resolve(customUserAgent)
}

@Entity(
    tableName = "media_items",
    indices = [
        Index(value = ["sourceId"]),
        Index(value = ["mediaType", "isDeadSignal", "category"]),
        Index(value = ["mediaType", "seriesName"]),
        Index(value = ["isFavorite"]),
        Index(value = ["epgChannelId"]),
        Index(value = ["title"])
    ]
)
data class MediaItemEntity(
    @PrimaryKey val streamKey: String,
    val sourceId: Long,
    val title: String,
    val cleanTitle: String,
    val mediaType: MediaType,
    val category: String,
    val streamUrl: String,
    val logoUrl: String = "",
    val backdropUrl: String = "",
    val epgChannelId: String = "",
    val seriesName: String = "",
    val seasonNumber: Int = 0,
    val episodeNumber: Int = 0,
    val genre: String = "",
    val year: String = "",
    val rating: String = "",
    val synopsis: String = "",
    val userAgent: String = UserAgentPreset.DEFAULT.agentString,
    val isFavorite: Boolean = false,
    val isDeadSignal: Boolean = false
) {
    val playlistId: Long get() = sourceId
}

@Entity(tableName = "watch_progress")
data class WatchProgressEntity(
    @PrimaryKey val streamKey: String,
    val title: String,
    val subtitle: String = "",
    val seriesName: String = "",
    val seasonNumber: Int = 0,
    val episodeNumber: Int = 0,
    val mediaType: MediaType,
    val streamUrl: String,
    val logoUrl: String = "",
    val userAgent: String = UserAgentPreset.DEFAULT.agentString,
    val positionMs: Long,
    val durationMs: Long,
    val isCompleted: Boolean = false,
    val updatedAt: Long = System.currentTimeMillis(),
    val imdbId: String = "",
    val rawType: String = "",
    val sourceAddonId: Long = 0L,
    val backdropUrl: String = "",
    val addonName: String = "",
    val headersJson: String = "",
    val isNextUp: Boolean = false
)

@Entity(
    tableName = "vod_addons",
    indices = [Index(value = ["manifestUrl"], unique = true)]
)
data class VodAddonEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val addonId: String,
    val name: String,
    val description: String = "",
    val logoUrl: String = "",
    val manifestUrl: String,
    val baseUrl: String,
    val supportsStream: Boolean = true,
    val supportsSubtitles: Boolean = false,
    val supportsCatalog: Boolean = false,
    val supportsMeta: Boolean = false,
    val supportsConfigure: Boolean = false,
    val configurationRequired: Boolean = false,
    val typesJson: String = "[]",
    val idPrefixesJson: String = "[]",
    val resourcesDetailJson: String = "[]",
    val catalogSpecsJson: String = "[]",
    val sortOrder: Int = 0,
    val isEnabled: Boolean = true,
    val installedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "vod_watchlist")
data class VodWatchlistEntity(
    @PrimaryKey val imdbId: String,
    val rawType: String = "",
    val sourceAddonId: Long = 0L,
    val mediaType: MediaType,
    val title: String,
    val posterUrl: String = "",
    val backdropUrl: String = "",
    val year: String = "",
    val rating: String = "",
    val genre: String = "",
    val synopsis: String = "",
    val addedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "ai_synopsis_cache")
data class AiSynopsisCacheEntity(
    @PrimaryKey val itemId: String,
    val synopsisEs: String,
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "ai_channel_clean_cache")
data class AiChannelCleanCacheEntity(
    @PrimaryKey val rawSignature: String,
    val cleanName: String,
    val smartFolderCode: String,
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "category_prefs")
data class CategoryPrefEntity(
    @PrimaryKey val categoryKey: String,
    val mediaType: MediaType,
    val categoryName: String,
    val isVisible: Boolean = true,
    val sortOrder: Int = 0,
    val isParentalLocked: Boolean = false
)

@Entity(
    tableName = "epg_programs",
    indices = [
        Index(value = ["channelId", "startTimeMs", "endTimeMs"])
    ]
)
data class EpgProgramEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val sourceId: Long,
    val channelId: String,
    val title: String,
    val description: String = "",
    val startTimeMs: Long,
    val endTimeMs: Long
)

data class SeriesGroupSummary(
    val seriesName: String,
    val posterUrl: String,
    val category: String,
    val genre: String,
    val rating: String,
    val synopsis: String,
    val episodeCount: Int,
    val sourceId: Long,
    val representativeKey: String
) {
    val playlistId: Long get() = sourceId
}

data class PlaylistSourceContentCounts(
    val playlistId: Long,
    val liveCount: Int = 0,
    val movieCount: Int = 0,
    val seriesCount: Int = 0,
    val folderCount: Int = 0
) {
    val totalActiveCount: Int
        get() = liveCount + movieCount + seriesCount

    fun formatCompactCounterEs(fallbackItemCount: Int = 0): String {
        val parts = ArrayList<String>(3)
        if (liveCount > 0 || (movieCount == 0 && seriesCount == 0 && fallbackItemCount == 0)) {
            parts.add("$liveCount canales")
        }
        if (movieCount > 0 || (liveCount > 0 && seriesCount == 0 && parts.size == 1)) {
            if (movieCount > 0) parts.add("$movieCount películas")
        }
        if (seriesCount > 0) {
            parts.add("$seriesCount series")
        }
        if (parts.isEmpty() || (totalActiveCount == 0 && fallbackItemCount > 0)) {
            return "$fallbackItemCount ítems"
        }
        return parts.joinToString(" · ")
    }

    fun formatShortChipSummary(fallbackItemCount: Int = 0): String {
        val parts = ArrayList<String>(3)
        if (liveCount > 0) parts.add("$liveCount TV")
        if (movieCount > 0) parts.add("$movieCount Pelis")
        if (seriesCount > 0) parts.add("$seriesCount Series")
        return when {
            parts.isNotEmpty() -> parts.joinToString(" · ")
            fallbackItemCount > 0 -> "$fallbackItemCount"
            else -> "0"
        }
    }
}

@Entity(tableName = "taste_history_events")
data class TasteHistoryEventEntity(
    @PrimaryKey val itemKey: String,
    val title: String,
    val mediaType: MediaType,
    val genresCsv: String = "",
    val releaseYear: Int = 0,
    val durationMinutes: Int = 0,
    val languageTag: String = "",
    val completionRatio: Float = 0f,
    val hourOfDay: Int = 20,
    val quickFeedback: String = "",
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "weekly_plan_items")
data class WeeklyPlanItemEntity(
    @PrimaryKey val itemKey: String,
    val imdbId: String = "",
    val rawType: String = "",
    val sourceAddonId: Long = 0L,
    val mediaType: MediaType,
    val title: String,
    val posterUrl: String = "",
    val backdropUrl: String = "",
    val year: String = "",
    val rating: String = "",
    val genres: String = "",
    val priorityTier: String = "THIS_WEEK",
    val knownEpisodeCount: Int = 0,
    val hasNewEpisodeBadge: Boolean = false,
    val addedAt: Long = System.currentTimeMillis()
)

/**
 * v1.3.0 — Full playback memory per content (and per series as fallback): exact position, chosen audio track,
 * chosen subtitle and subtitle sync offset in milliseconds.
 */
@Entity(tableName = "playback_memory")
data class PlaybackMemoryEntity(
    @PrimaryKey val contentKey: String,
    val seriesKey: String = "",
    val positionMs: Long = 0L,
    val durationMs: Long = 0L,
    val audioTrackLabel: String = "",
    val audioLang: String = "",
    val subtitleLabel: String = "",
    val subtitleLang: String = "",
    val subtitleOffsetMs: Long = 0L,
    val updatedAt: Long = System.currentTimeMillis()
)

/** v1.3.0 — Ultra-light quick profiles (single row id=1): "MAIN" (Principal) or "KIDS" (Niños) + optional PIN hash. */
@Entity(tableName = "user_profile_state")
data class UserProfileStateEntity(
    @PrimaryKey val id: Int = 1,
    val profileId: String = "MAIN",
    val kidsPinHash: String = "",
    val updatedAt: Long = System.currentTimeMillis()
)
