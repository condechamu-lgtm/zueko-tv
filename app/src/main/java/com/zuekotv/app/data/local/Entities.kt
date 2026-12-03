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
    val username: String = "",
    val password: String = "",
    val epgUrl: String = "",
    val userAgentPreset: UserAgentPreset = UserAgentPreset.DEFAULT,
    val customUserAgent: String = "",
    val autoUpdateHours: Int = 12,
    val isParentalLocked: Boolean = false,
    val isEnabled: Boolean = true,
    val lastSyncTimestamp: Long = 0L,
    val itemCount: Int = 0,
    val addonId: String = "",
    val addonDescription: String = ""
) {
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
    val isDeadSignal: Boolean = false,
    val stremioMetaId: String = "",
    val stremioType: String = "",
    val xtreamSeriesId: String = ""
)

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
    val stremioMetaId: String,
    val xtreamSeriesId: String,
    val representativeKey: String
)
