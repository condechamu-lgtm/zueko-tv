package com.zuekotv.app.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverter
import androidx.room.TypeConverters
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
        CategoryPrefEntity::class,
        EpgProgramEntity::class
    ],
    version = 1,
    exportSchema = false
)
@TypeConverters(ZuekoTypeConverters::class)
abstract class ZuekoDatabase : RoomDatabase() {
    abstract fun dao(): ZuekoDao

    companion object {
        @Volatile
        private var INSTANCE: ZuekoDatabase? = null

        fun getInstance(context: Context): ZuekoDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    ZuekoDatabase::class.java,
                    "zueko_tv.db"
                )
                    .fallbackToDestructiveMigration()
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}
