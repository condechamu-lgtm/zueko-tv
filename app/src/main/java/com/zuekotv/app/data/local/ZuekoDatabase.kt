package com.zuekotv.app.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverter
import androidx.room.TypeConverters
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.zuekotv.app.data.model.MediaType
import com.zuekotv.app.data.model.SourceType
import com.zuekotv.app.data.model.UserAgentPreset

class ZuekoTypeConverters {
    @TypeConverter
    fun fromSourceType(value: SourceType): String = value.name

    @TypeConverter
    fun toSourceType(value: String): SourceType =
        runCatching { SourceType.valueOf(value) }.getOrDefault(SourceType.M3U_URL)

    @TypeConverter
    fun fromMediaType(value: MediaType): String = value.name

    @TypeConverter
    fun toMediaType(value: String): MediaType =
        runCatching { MediaType.valueOf(value) }.getOrDefault(MediaType.LIVE)

    @TypeConverter
    fun fromUserAgentPreset(value: UserAgentPreset): String = value.name

    @TypeConverter
    fun toUserAgentPreset(value: String): UserAgentPreset =
        runCatching { UserAgentPreset.valueOf(value) }.getOrDefault(UserAgentPreset.DEFAULT)
}

@Database(
    entities = [
        PlaylistSourceEntity::class,
        MediaItemEntity::class,
        WatchProgressEntity::class,
        VodAddonEntity::class,
        VodWatchlistEntity::class,
        AiSynopsisCacheEntity::class,
        AiChannelCleanCacheEntity::class,
        CategoryPrefEntity::class,
        EpgProgramEntity::class,
        TasteHistoryEventEntity::class,
        WeeklyPlanItemEntity::class,
        PlaybackMemoryEntity::class,
        UserProfileStateEntity::class
    ],
    version = 7,
    exportSchema = false
)
@TypeConverters(ZuekoTypeConverters::class)
abstract class ZuekoDatabase : RoomDatabase() {
    abstract fun dao(): ZuekoDao

    companion object {
        @Volatile
        private var INSTANCE: ZuekoDatabase? = null

        private val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `playlist_sources_new` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `name` TEXT NOT NULL,
                        `type` TEXT NOT NULL,
                        `url` TEXT NOT NULL,
                        `epgUrl` TEXT NOT NULL,
                        `userAgentPreset` TEXT NOT NULL,
                        `customUserAgent` TEXT NOT NULL,
                        `autoUpdateHours` INTEGER NOT NULL,
                        `isParentalLocked` INTEGER NOT NULL,
                        `isEnabled` INTEGER NOT NULL,
                        `lastSyncTimestamp` INTEGER NOT NULL,
                        `itemCount` INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    INSERT INTO `playlist_sources_new` (
                        `id`, `name`, `type`, `url`, `epgUrl`, `userAgentPreset`,
                        `customUserAgent`, `autoUpdateHours`, `isParentalLocked`,
                        `isEnabled`, `lastSyncTimestamp`, `itemCount`
                    )
                    SELECT
                        `id`, `name`, `type`, `url`, `epgUrl`, `userAgentPreset`,
                        `customUserAgent`, `autoUpdateHours`, `isParentalLocked`,
                        `isEnabled`, `lastSyncTimestamp`, `itemCount`
                    FROM `playlist_sources`
                    WHERE `type` IN ('M3U_URL', 'M3U_FILE')
                    """.trimIndent()
                )
                db.execSQL("DROP TABLE `playlist_sources`")
                db.execSQL("ALTER TABLE `playlist_sources_new` RENAME TO `playlist_sources`")

                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `media_items_new` (
                        `streamKey` TEXT NOT NULL,
                        `sourceId` INTEGER NOT NULL,
                        `title` TEXT NOT NULL,
                        `cleanTitle` TEXT NOT NULL,
                        `mediaType` TEXT NOT NULL,
                        `category` TEXT NOT NULL,
                        `streamUrl` TEXT NOT NULL,
                        `logoUrl` TEXT NOT NULL,
                        `backdropUrl` TEXT NOT NULL,
                        `epgChannelId` TEXT NOT NULL,
                        `seriesName` TEXT NOT NULL,
                        `seasonNumber` INTEGER NOT NULL,
                        `episodeNumber` INTEGER NOT NULL,
                        `genre` TEXT NOT NULL,
                        `year` TEXT NOT NULL,
                        `rating` TEXT NOT NULL,
                        `synopsis` TEXT NOT NULL,
                        `userAgent` TEXT NOT NULL,
                        `isFavorite` INTEGER NOT NULL,
                        `isDeadSignal` INTEGER NOT NULL,
                        PRIMARY KEY(`streamKey`)
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    INSERT INTO `media_items_new` (
                        `streamKey`, `sourceId`, `title`, `cleanTitle`, `mediaType`,
                        `category`, `streamUrl`, `logoUrl`, `backdropUrl`, `epgChannelId`,
                        `seriesName`, `seasonNumber`, `episodeNumber`, `genre`, `year`,
                        `rating`, `synopsis`, `userAgent`, `isFavorite`, `isDeadSignal`
                    )
                    SELECT
                        `streamKey`, `sourceId`, `title`, `cleanTitle`, `mediaType`,
                        `category`, `streamUrl`, `logoUrl`, `backdropUrl`, `epgChannelId`,
                        `seriesName`, `seasonNumber`, `episodeNumber`, `genre`, `year`,
                        `rating`, `synopsis`, `userAgent`, `isFavorite`, `isDeadSignal`
                    FROM `media_items`
                    WHERE `sourceId` IN (SELECT `id` FROM `playlist_sources`)
                    """.trimIndent()
                )
                db.execSQL("DROP TABLE `media_items`")
                db.execSQL("ALTER TABLE `media_items_new` RENAME TO `media_items`")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_media_items_sourceId` ON `media_items` (`sourceId`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_media_items_mediaType_isDeadSignal_category` ON `media_items` (`mediaType`, `isDeadSignal`, `category`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_media_items_mediaType_seriesName` ON `media_items` (`mediaType`, `seriesName`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_media_items_isFavorite` ON `media_items` (`isFavorite`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_media_items_epgChannelId` ON `media_items` (`epgChannelId`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_media_items_title` ON `media_items` (`title`)")
            }
        }

        private val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE `watch_progress` ADD COLUMN `imdbId` TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE `watch_progress` ADD COLUMN `backdropUrl` TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE `watch_progress` ADD COLUMN `addonName` TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE `watch_progress` ADD COLUMN `headersJson` TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE `watch_progress` ADD COLUMN `isNextUp` INTEGER NOT NULL DEFAULT 0")

                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `vod_addons` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `addonId` TEXT NOT NULL,
                        `name` TEXT NOT NULL,
                        `description` TEXT NOT NULL,
                        `logoUrl` TEXT NOT NULL,
                        `manifestUrl` TEXT NOT NULL,
                        `baseUrl` TEXT NOT NULL,
                        `supportsStream` INTEGER NOT NULL,
                        `supportsSubtitles` INTEGER NOT NULL,
                        `supportsCatalog` INTEGER NOT NULL,
                        `catalogSpecsJson` TEXT NOT NULL,
                        `isEnabled` INTEGER NOT NULL,
                        `installedAt` INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS `index_vod_addons_manifestUrl` ON `vod_addons` (`manifestUrl`)")

                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `vod_watchlist` (
                        `imdbId` TEXT NOT NULL,
                        `mediaType` TEXT NOT NULL,
                        `title` TEXT NOT NULL,
                        `posterUrl` TEXT NOT NULL,
                        `backdropUrl` TEXT NOT NULL,
                        `year` TEXT NOT NULL,
                        `rating` TEXT NOT NULL,
                        `genre` TEXT NOT NULL,
                        `synopsis` TEXT NOT NULL,
                        `addedAt` INTEGER NOT NULL,
                        PRIMARY KEY(`imdbId`)
                    )
                    """.trimIndent()
                )
            }
        }

        private val MIGRATION_3_4 = object : Migration(3, 4) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE `vod_addons` ADD COLUMN `supportsMeta` INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE `vod_addons` ADD COLUMN `supportsConfigure` INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE `vod_addons` ADD COLUMN `configurationRequired` INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE `vod_addons` ADD COLUMN `typesJson` TEXT NOT NULL DEFAULT '[]'")
                db.execSQL("ALTER TABLE `vod_addons` ADD COLUMN `idPrefixesJson` TEXT NOT NULL DEFAULT '[]'")
                db.execSQL("ALTER TABLE `vod_addons` ADD COLUMN `resourcesDetailJson` TEXT NOT NULL DEFAULT '[]'")
                db.execSQL("ALTER TABLE `vod_addons` ADD COLUMN `sortOrder` INTEGER NOT NULL DEFAULT 0")

                db.execSQL("ALTER TABLE `vod_watchlist` ADD COLUMN `rawType` TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE `vod_watchlist` ADD COLUMN `sourceAddonId` INTEGER NOT NULL DEFAULT 0")

                db.execSQL("ALTER TABLE `watch_progress` ADD COLUMN `rawType` TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE `watch_progress` ADD COLUMN `sourceAddonId` INTEGER NOT NULL DEFAULT 0")

                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `ai_synopsis_cache` (
                        `itemId` TEXT NOT NULL,
                        `synopsisEs` TEXT NOT NULL,
                        `updatedAt` INTEGER NOT NULL,
                        PRIMARY KEY(`itemId`)
                    )
                    """.trimIndent()
                )
            }
        }

        private val MIGRATION_4_5 = object : Migration(4, 5) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `ai_channel_clean_cache` (
                        `rawSignature` TEXT NOT NULL,
                        `cleanName` TEXT NOT NULL,
                        `smartFolderCode` TEXT NOT NULL,
                        `updatedAt` INTEGER NOT NULL,
                        PRIMARY KEY(`rawSignature`)
                    )
                    """.trimIndent()
                )
            }
        }

        private val MIGRATION_5_6 = object : Migration(5, 6) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `taste_history_events` (
                        `itemKey` TEXT NOT NULL,
                        `title` TEXT NOT NULL,
                        `mediaType` TEXT NOT NULL,
                        `genresCsv` TEXT NOT NULL,
                        `releaseYear` INTEGER NOT NULL,
                        `durationMinutes` INTEGER NOT NULL,
                        `languageTag` TEXT NOT NULL,
                        `completionRatio` REAL NOT NULL,
                        `hourOfDay` INTEGER NOT NULL,
                        `quickFeedback` TEXT NOT NULL,
                        `updatedAt` INTEGER NOT NULL,
                        PRIMARY KEY(`itemKey`)
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `weekly_plan_items` (
                        `itemKey` TEXT NOT NULL,
                        `imdbId` TEXT NOT NULL,
                        `rawType` TEXT NOT NULL,
                        `sourceAddonId` INTEGER NOT NULL,
                        `mediaType` TEXT NOT NULL,
                        `title` TEXT NOT NULL,
                        `posterUrl` TEXT NOT NULL,
                        `backdropUrl` TEXT NOT NULL,
                        `year` TEXT NOT NULL,
                        `rating` TEXT NOT NULL,
                        `genres` TEXT NOT NULL,
                        `priorityTier` TEXT NOT NULL,
                        `knownEpisodeCount` INTEGER NOT NULL,
                        `hasNewEpisodeBadge` INTEGER NOT NULL,
                        `addedAt` INTEGER NOT NULL,
                        PRIMARY KEY(`itemKey`)
                    )
                    """.trimIndent()
                )
            }
        }

        /** v1.3.0 — playback memory (position + audio/subtitle/offset) and quick profiles (Principal / Niños). */
        val MIGRATION_6_7 = object : Migration(6, 7) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `playback_memory` (
                        `contentKey` TEXT NOT NULL,
                        `seriesKey` TEXT NOT NULL,
                        `positionMs` INTEGER NOT NULL,
                        `durationMs` INTEGER NOT NULL,
                        `audioTrackLabel` TEXT NOT NULL,
                        `audioLang` TEXT NOT NULL,
                        `subtitleLabel` TEXT NOT NULL,
                        `subtitleLang` TEXT NOT NULL,
                        `subtitleOffsetMs` INTEGER NOT NULL,
                        `updatedAt` INTEGER NOT NULL,
                        PRIMARY KEY(`contentKey`)
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `user_profile_state` (
                        `id` INTEGER NOT NULL,
                        `profileId` TEXT NOT NULL,
                        `kidsPinHash` TEXT NOT NULL,
                        `updatedAt` INTEGER NOT NULL,
                        PRIMARY KEY(`id`)
                    )
                    """.trimIndent()
                )
            }
        }

        fun getInstance(context: Context): ZuekoDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    ZuekoDatabase::class.java,
                    "zueko_tv.db"
                )
                    .addMigrations(MIGRATION_1_2, MIGRATION_2_3, MIGRATION_3_4, MIGRATION_4_5, MIGRATION_5_6, MIGRATION_6_7)
                    .fallbackToDestructiveMigration()
                    .fallbackToDestructiveMigrationOnDowngrade()
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}
