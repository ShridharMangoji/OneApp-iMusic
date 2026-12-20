package com.example.core.database

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [
        SongEntity::class,
        PlaylistEntity::class,
        PlaylistSongCrossRef::class,
        FavoriteEntity::class,
        ListeningHistoryEntity::class,
        SearchHistoryEntity::class,
        AudioPresetEntity::class,
        LyricsEntity::class
    ],
    version = 1,
    exportSchema = false
)
abstract class IMusicDatabase : RoomDatabase() {
    abstract fun dao(): IMusicDao

    companion object {
        @Volatile
        private var INSTANCE: IMusicDatabase? = null

        fun getInstance(context: Context): IMusicDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    IMusicDatabase::class.java,
                    "oneapp_imusic.db"
                ).build().also { INSTANCE = it }
            }
        }
    }
}
