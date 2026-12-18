package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [
        LoveNoteEntity::class,
        EnvelopeEntity::class,
        StoryMilestoneEntity::class,
        CountdownEntity::class,
        AlbumPhotoEntity::class
    ],
    version = 4,
    exportSchema = false
)
abstract class UsDatabase : RoomDatabase() {
    abstract fun usDao(): UsDao

    companion object {
        @Volatile
        private var INSTANCE: UsDatabase? = null

        fun getInstance(context: Context): UsDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    UsDatabase::class.java,
                    "us_keepsake.db"
                )
                    .fallbackToDestructiveMigration(dropAllTables = true)
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}
