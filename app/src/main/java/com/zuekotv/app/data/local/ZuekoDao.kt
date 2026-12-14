package com.zuekotv.app.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import com.zuekotv.app.data.model.MediaType
import kotlinx.coroutines.flow.Flow

@Dao
interface ZuekoDao {

    // --- Sources (Multiple M3U Playlists Manager with Instant Enable/Hide Toggle) ---
    @Query("SELECT * FROM playlist_sources ORDER BY id DESC")
    fun observeSources(): Flow<List<PlaylistSourceEntity>>

    @Query("SELECT * FROM playlist_sources")
    suspend fun getAllSources(): List<PlaylistSourceEntity>

    @Query("SELECT * FROM playlist_sources WHERE id = :id LIMIT 1")
    suspend fun getSourceById(id: Long): PlaylistSourceEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSource(source: PlaylistSourceEntity): Long

    @Update
    suspend fun updateSource(source: PlaylistSourceEntity)

    @Query("UPDATE playlist_sources SET isEnabled = :enabled WHERE id = :sourceId")
    suspend fun setSourceEnabled(sourceId: Long, enabled: Boolean)

    @Query("UPDATE playlist_sources SET isEnabled = CASE WHEN id = :playlistId THEN 1 ELSE 0 END")
    suspend fun enableOnlyPlaylistSource(playlistId: Long)

    @Query(
        """
        SELECT
            sourceId AS playlistId,
            COALESCE(SUM(CASE WHEN mediaType = 'LIVE' AND isDeadSignal = 0 THEN 1 ELSE 0 END), 0) AS liveCount,
            COALESCE(SUM(CASE WHEN mediaType = 'MOVIE' AND isDeadSignal = 0 THEN 1 ELSE 0 END), 0) AS movieCount,
            COUNT(DISTINCT CASE WHEN mediaType = 'SERIES' AND isDeadSignal = 0 THEN (CASE WHEN seriesName != '' THEN seriesName ELSE cleanTitle END) END) AS seriesCount,
            COUNT(DISTINCT CASE WHEN isDeadSignal = 0 AND category != '' THEN category END) AS folderCount
        FROM media_items
        GROUP BY sourceId
        """
    )
    fun observePlaylistContentCounts(): Flow<List<PlaylistSourceContentCounts>>

    @Query("DELETE FROM playlist_sources WHERE id = :sourceId")
    suspend fun deleteSourceById(sourceId: Long)

    @Query("DELETE FROM media_items WHERE sourceId = :sourceId")
    suspend fun deleteItemsForSource(sourceId: Long)

    @Query("DELETE FROM epg_programs WHERE sourceId = :sourceId")
    suspend fun deleteEpgForSource(sourceId: Long)

    @Transaction
    suspend fun removeSourceCompletely(sourceId: Long) {
        deleteItemsForSource(sourceId)
        deleteEpgForSource(sourceId)
        deleteSourceById(sourceId)
    }

    // --- VOD Add-ons (Stremio HTTP/JSON Protocol) ---
    @Query("SELECT * FROM vod_addons ORDER BY sortOrder ASC, installedAt ASC")
    fun observeVodAddons(): Flow<List<VodAddonEntity>>

    @Query("SELECT * FROM vod_addons ORDER BY sortOrder ASC, installedAt ASC")
    suspend fun getAllVodAddons(): List<VodAddonEntity>

    @Query("SELECT * FROM vod_addons WHERE isEnabled = 1 ORDER BY sortOrder ASC, installedAt ASC")
    suspend fun getEnabledVodAddons(): List<VodAddonEntity>

    @Query("SELECT * FROM vod_addons WHERE id = :id LIMIT 1")
    suspend fun getVodAddonById(id: Long): VodAddonEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertVodAddon(addon: VodAddonEntity): Long

    @Query("UPDATE vod_addons SET isEnabled = :enabled WHERE id = :addonRowId")
    suspend fun setVodAddonEnabled(addonRowId: Long, enabled: Boolean)

    @Query("UPDATE vod_addons SET sortOrder = :sortOrder WHERE id = :addonRowId")
    suspend fun updateVodAddonSortOrder(addonRowId: Long, sortOrder: Int)

    @Query("DELETE FROM vod_addons WHERE id = :addonRowId")
    suspend fun deleteVodAddon(addonRowId: Long)

    // --- AI Translated Synopsis & AI Channel Clean/Folder Local Caches ---
    @Query("SELECT synopsisEs FROM ai_synopsis_cache WHERE itemId = :itemId LIMIT 1")
    suspend fun getCachedAiSynopsis(itemId: String): String?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertCachedAiSynopsis(entry: AiSynopsisCacheEntity)

    @Query("SELECT * FROM ai_channel_clean_cache")
    suspend fun getAllAiChannelCleanCache(): List<AiChannelCleanCacheEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAiChannelCleanBatch(entries: List<AiChannelCleanCacheEntity>)

    @Query("UPDATE media_items SET cleanTitle = :cleanTitle, genre = :smartFolderTag WHERE streamKey = :streamKey")
    suspend fun updateCleanedChannelMeta(streamKey: String, cleanTitle: String, smartFolderTag: String)

    // --- VOD Watchlist ("Mi Lista") ---
    @Query("SELECT * FROM vod_watchlist ORDER BY addedAt DESC")
    fun observeVodWatchlist(): Flow<List<VodWatchlistEntity>>

    @Query("SELECT * FROM vod_watchlist WHERE mediaType = :type ORDER BY addedAt DESC")
    fun observeVodWatchlistByType(type: MediaType): Flow<List<VodWatchlistEntity>>

    @Query("SELECT * FROM vod_watchlist ORDER BY addedAt DESC")
    suspend fun getAllVodWatchlist(): List<VodWatchlistEntity>

    @Query("SELECT EXISTS(SELECT 1 FROM vod_watchlist WHERE imdbId = :imdbId)")
    suspend fun isInVodWatchlist(imdbId: String): Boolean

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertVodWatchlist(item: VodWatchlistEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertVodWatchlistList(items: List<VodWatchlistEntity>)

    @Query("DELETE FROM vod_watchlist WHERE imdbId = :imdbId")
    suspend fun removeFromVodWatchlist(imdbId: String)

    // --- Media Items (High-Speed Streaming Batch Sync Preserving Favorites & Dead Flags) ---
    @Query("SELECT streamKey FROM media_items WHERE isFavorite = 1")
    suspend fun getFavoriteStreamKeys(): List<String>

    @Query("SELECT streamKey FROM media_items WHERE isDeadSignal = 1")
    suspend fun getDeadSignalStreamKeys(): List<String>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMediaBatch(items: List<MediaItemEntity>)

    @Query("SELECT COUNT(*) FROM media_items WHERE sourceId = :sourceId")
    suspend fun countItemsForSource(sourceId: Long): Int

    @Query("UPDATE playlist_sources SET itemCount = :count, lastSyncTimestamp = :timestamp WHERE id = :sourceId")
    suspend fun updateSourceSyncStats(sourceId: Long, count: Int, timestamp: Long)

    // --- Counts & Overview (Filtered by Enabled Playlists) ---
    @Query(
        """
        SELECT COUNT(*) FROM media_items
        WHERE mediaType = :type
            AND isDeadSignal = 0
            AND sourceId IN (SELECT id FROM playlist_sources WHERE isEnabled = 1)
        """
    )
    fun observeCountByType(type: MediaType): Flow<Int>

    @Query(
        """
        SELECT * FROM media_items
        WHERE isDeadSignal = 0
            AND sourceId IN (SELECT id FROM playlist_sources WHERE isEnabled = 1)
        ORDER BY isFavorite DESC, cleanTitle ASC
        LIMIT :limit
        """
    )
    fun observeAllActiveMediaItems(limit: Int = 4500): Flow<List<MediaItemEntity>>

    // --- Live TV ---
    @Query(
        """
        SELECT * FROM media_items
        WHERE mediaType = 'LIVE'
            AND isDeadSignal = :showDeadOnly
            AND sourceId IN (SELECT id FROM playlist_sources WHERE isEnabled = 1)
            AND (:category = '' OR category = :category)
        ORDER BY isFavorite DESC, rowid ASC
        LIMIT 15000
        """
    )
    fun observeLiveChannels(category: String, showDeadOnly: Boolean = false): Flow<List<MediaItemEntity>>

    @Query(
        """
        SELECT * FROM media_items
        WHERE mediaType = 'LIVE'
            AND isDeadSignal = 0
            AND sourceId = :playlistId
            AND sourceId IN (SELECT id FROM playlist_sources WHERE isEnabled = 1)
        ORDER BY isFavorite DESC, rowid ASC
        LIMIT 15000
        """
    )
    fun observeLiveChannelsForPlaylist(playlistId: Long): Flow<List<MediaItemEntity>>

    @Query(
        """
        SELECT COUNT(*) FROM media_items
        WHERE mediaType = 'LIVE'
            AND isDeadSignal = 1
            AND sourceId IN (SELECT id FROM playlist_sources WHERE isEnabled = 1)
        """
    )
    fun observeDeadChannelCount(): Flow<Int>

    @Query("SELECT * FROM media_items WHERE streamKey = :streamKey LIMIT 1")
    suspend fun getItemByKey(streamKey: String): MediaItemEntity?

    // --- Movies ---
    @Query(
        """
        SELECT * FROM media_items
        WHERE mediaType = 'MOVIE'
            AND isDeadSignal = 0
            AND sourceId IN (SELECT id FROM playlist_sources WHERE isEnabled = 1)
            AND (:category = '' OR category = :category OR genre LIKE '%' || :category || '%')
        ORDER BY isFavorite DESC, rowid ASC
        LIMIT 15000
        """
    )
    fun observeMovies(category: String): Flow<List<MediaItemEntity>>

    // --- Series Grouped (Strictly Isolated per `sourceId` / `playlistId` so two playlists NEVER merge series) ---
    @Query(
        """
        SELECT
            CASE WHEN seriesName != '' THEN seriesName ELSE cleanTitle END AS seriesName,
            MAX(logoUrl) AS posterUrl,
            MAX(category) AS category,
            MAX(genre) AS genre,
            MAX(rating) AS rating,
            MAX(synopsis) AS synopsis,
            COUNT(*) AS episodeCount,
            sourceId AS sourceId,
            MIN(streamKey) AS representativeKey
        FROM media_items
        WHERE mediaType = 'SERIES'
            AND isDeadSignal = 0
            AND sourceId IN (SELECT id FROM playlist_sources WHERE isEnabled = 1)
            AND (:category = '' OR category = :category OR genre LIKE '%' || :category || '%')
        GROUP BY sourceId, CASE WHEN seriesName != '' THEN seriesName ELSE cleanTitle END
        ORDER BY MIN(rowid) ASC
        LIMIT 15000
        """
    )
    fun observeSeriesGroups(category: String): Flow<List<SeriesGroupSummary>>

    @Query(
        """
        SELECT * FROM media_items
        WHERE mediaType = 'SERIES'
            AND sourceId IN (SELECT id FROM playlist_sources WHERE isEnabled = 1)
            AND (seriesName = :seriesName OR cleanTitle = :seriesName)
        ORDER BY seasonNumber ASC, episodeNumber ASC, title ASC
        """
    )
    fun observeEpisodesForSeries(seriesName: String): Flow<List<MediaItemEntity>>

    @Query(
        """
        SELECT * FROM media_items
        WHERE mediaType = 'SERIES'
            AND sourceId = :playlistId
            AND sourceId IN (SELECT id FROM playlist_sources WHERE isEnabled = 1)
            AND (seriesName = :seriesName OR cleanTitle = :seriesName)
        ORDER BY seasonNumber ASC, episodeNumber ASC, title ASC
        """
    )
    fun observeEpisodesForSeriesInPlaylist(playlistId: Long, seriesName: String): Flow<List<MediaItemEntity>>

    // --- Categories ---
    @Query(
        """
        SELECT DISTINCT category FROM media_items
        WHERE mediaType = :mediaType
            AND isDeadSignal = 0
            AND category != ''
            AND sourceId IN (SELECT id FROM playlist_sources WHERE isEnabled = 1)
        ORDER BY category ASC
        """
    )
    fun observeDistinctCategories(mediaType: MediaType): Flow<List<String>>

    @Query("SELECT * FROM category_prefs ORDER BY sortOrder ASC, categoryName ASC")
    fun observeCategoryPrefs(): Flow<List<CategoryPrefEntity>>

    @Query("SELECT * FROM category_prefs")
    suspend fun getAllCategoryPrefs(): List<CategoryPrefEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertCategoryPref(pref: CategoryPrefEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertCategoryPrefs(prefs: List<CategoryPrefEntity>)

    @Query("UPDATE category_prefs SET isVisible = 1")
    suspend fun restoreAllHiddenCategories()

    // --- Global Instant Search ---
    @Query(
        """
        SELECT * FROM media_items
        WHERE isDeadSignal = 0
            AND sourceId IN (SELECT id FROM playlist_sources WHERE isEnabled = 1)
            AND (title LIKE '%' || :query || '%' OR cleanTitle LIKE '%' || :query || '%' OR category LIKE '%' || :query || '%' OR seriesName LIKE '%' || :query || '%')
        ORDER BY isFavorite DESC, cleanTitle ASC
        LIMIT 150
        """
    )
    fun observeSearchResults(query: String): Flow<List<MediaItemEntity>>

    // --- Favorites & Signal State ---
    @Query(
        """
        SELECT * FROM media_items
        WHERE isFavorite = 1
            AND isDeadSignal = 0
            AND sourceId IN (SELECT id FROM playlist_sources WHERE isEnabled = 1)
        ORDER BY cleanTitle ASC
        """
    )
    fun observeFavorites(): Flow<List<MediaItemEntity>>

    @Query("UPDATE media_items SET isFavorite = :favorite WHERE streamKey = :streamKey")
    suspend fun setFavorite(streamKey: String, favorite: Boolean)

    @Query("UPDATE media_items SET isDeadSignal = :isDead WHERE streamKey = :streamKey")
    suspend fun setDeadSignal(streamKey: String, isDead: Boolean)

    @Query("UPDATE media_items SET synopsis = :synopsis WHERE streamKey = :streamKey")
    suspend fun updateSynopsis(streamKey: String, synopsis: String)

    // --- Watch Progress & Episode Watched / Next-Up State ---
    @Query(
        """
        SELECT * FROM watch_progress
        WHERE isCompleted = 0 AND (positionMs > 5000 OR isNextUp = 1)
        ORDER BY updatedAt DESC
        LIMIT 30
        """
    )
    fun observeContinueWatching(): Flow<List<WatchProgressEntity>>

    @Query("SELECT * FROM watch_progress")
    fun observeAllWatchProgress(): Flow<List<WatchProgressEntity>>

    @Query("SELECT * FROM watch_progress")
    suspend fun getAllWatchProgress(): List<WatchProgressEntity>

    @Query("SELECT * FROM watch_progress WHERE streamKey = :streamKey LIMIT 1")
    suspend fun getWatchProgress(streamKey: String): WatchProgressEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertWatchProgress(progress: WatchProgressEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertWatchProgressList(list: List<WatchProgressEntity>)

    @Query("DELETE FROM watch_progress WHERE streamKey = :streamKey")
    suspend fun deleteWatchProgress(streamKey: String)

    @Query("DELETE FROM watch_progress WHERE imdbId = :imdbId AND isCompleted = 0 AND streamKey != :keepKey")
    suspend fun clearOtherActiveEpisodesForImdb(imdbId: String, keepKey: String)

    @Query("DELETE FROM watch_progress WHERE seriesName = :seriesName AND seriesName != '' AND isCompleted = 0 AND streamKey != :keepKey")
    suspend fun clearOtherActiveEpisodesForSeriesName(seriesName: String, keepKey: String)

    // --- EPG ---
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertEpgBatch(programs: List<EpgProgramEntity>)

    @Query("DELETE FROM epg_programs WHERE endTimeMs < :cutoffMs")
    suspend fun pruneExpiredEpg(cutoffMs: Long)

    @Query(
        """
        SELECT * FROM epg_programs
        WHERE startTimeMs <= :windowEndMs AND endTimeMs >= :nowMs
        ORDER BY startTimeMs ASC
        """
    )
    fun observeActiveEpgWindow(nowMs: Long, windowEndMs: Long): Flow<List<EpgProgramEntity>>

    // --- Groq AI Candidate Sampling ---
    @Query(
        """
        SELECT * FROM media_items
        WHERE isDeadSignal = 0
            AND sourceId IN (SELECT id FROM playlist_sources WHERE isEnabled = 1)
            AND (mediaType = 'MOVIE' OR mediaType = 'SERIES' OR mediaType = 'LIVE')
        GROUP BY CASE WHEN seriesName != '' THEN seriesName ELSE streamKey END
        ORDER BY isFavorite DESC, RANDOM()
        LIMIT :limit
        """
    )
    suspend fun sampleCatalogForAi(limit: Int = 80): List<MediaItemEntity>

    @Query(
        """
        SELECT * FROM media_items
        WHERE isDeadSignal = 0
            AND mediaType = 'LIVE'
            AND sourceId IN (SELECT id FROM playlist_sources WHERE isEnabled = 1)
        LIMIT :limit
        """
    )
    suspend fun getLiveChannelsForAiClean(limit: Int = 250): List<MediaItemEntity>

    // --- Playlist Rename ---
    @Query("UPDATE playlist_sources SET name = :newName WHERE id = :sourceId")
    suspend fun renamePlaylistSource(sourceId: Long, newName: String)

    // --- ZuekoTasteEngine ("ADN Cinéfilo") Local Viewing History ---
    @Query("SELECT * FROM taste_history_events ORDER BY updatedAt DESC")
    fun observeTasteEvents(): Flow<List<TasteHistoryEventEntity>>

    @Query("SELECT * FROM taste_history_events ORDER BY updatedAt DESC")
    suspend fun getAllTasteEvents(): List<TasteHistoryEventEntity>

    @Query("SELECT * FROM taste_history_events WHERE itemKey = :itemKey LIMIT 1")
    suspend fun getTasteEventByKey(itemKey: String): TasteHistoryEventEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertTasteEvent(event: TasteHistoryEventEntity)

    @Query("UPDATE taste_history_events SET quickFeedback = :feedback, updatedAt = :updatedAt WHERE itemKey = :itemKey")
    suspend fun updateQuickFeedback(itemKey: String, feedback: String, updatedAt: Long = System.currentTimeMillis())

    @Query("DELETE FROM taste_history_events")
    suspend fun clearAllTasteEvents()

    // --- Weekly Plan ("Mi Plan de la Semana") ---
    @Query("SELECT * FROM weekly_plan_items ORDER BY addedAt DESC")
    fun observeWeeklyPlan(): Flow<List<WeeklyPlanItemEntity>>

    @Query("SELECT * FROM weekly_plan_items ORDER BY addedAt DESC")
    suspend fun getAllWeeklyPlanItems(): List<WeeklyPlanItemEntity>

    @Query("SELECT * FROM weekly_plan_items WHERE itemKey = :itemKey LIMIT 1")
    suspend fun getWeeklyPlanItem(itemKey: String): WeeklyPlanItemEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertWeeklyPlanItem(item: WeeklyPlanItemEntity)

    @Query("UPDATE weekly_plan_items SET priorityTier = :priorityTier WHERE itemKey = :itemKey")
    suspend fun updateWeeklyPriority(itemKey: String, priorityTier: String)

    @Query("UPDATE weekly_plan_items SET knownEpisodeCount = :episodeCount, hasNewEpisodeBadge = :hasBadge WHERE itemKey = :itemKey")
    suspend fun updateWeeklyNewEpisodeBadge(itemKey: String, episodeCount: Int, hasBadge: Boolean)

    @Query("DELETE FROM weekly_plan_items WHERE itemKey = :itemKey")
    suspend fun deleteWeeklyPlanItem(itemKey: String)

    // --- v1.3.0 Playback memory (position + audio/subtitle/offset) ---
    @Query("SELECT * FROM playback_memory WHERE contentKey = :contentKey LIMIT 1")
    suspend fun getPlaybackMemory(contentKey: String): PlaybackMemoryEntity?

    @Query("SELECT * FROM playback_memory WHERE seriesKey = :seriesKey AND seriesKey != '' ORDER BY updatedAt DESC LIMIT 1")
    suspend fun getLatestSeriesPlaybackMemory(seriesKey: String): PlaybackMemoryEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertPlaybackMemory(memory: PlaybackMemoryEntity)

    // --- v1.3.0 Quick profiles (Principal / Niños) ---
    @Query("SELECT * FROM user_profile_state WHERE id = 1 LIMIT 1")
    fun observeUserProfileState(): Flow<UserProfileStateEntity?>

    @Query("SELECT * FROM user_profile_state WHERE id = 1 LIMIT 1")
    suspend fun getUserProfileState(): UserProfileStateEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertUserProfileState(state: UserProfileStateEntity)
}
