package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [
        LoveNoteEntity::class,
        EnvelopeEntity::class,
        StoryMilestoneEntity::class,
        CountdownEntity::class,
        AlbumPhotoEntity::class,
        ChatMessageEntity::class,
        TruthOrDarePromptEntity::class
    ],
    version = 8,
    exportSchema = false
)
abstract class UsDatabase : RoomDatabase() {
    abstract fun usDao(): UsDao

    companion object {
        @Volatile
        private var INSTANCE: UsDatabase? = null

        private val MIGRATION_5_6 = object : Migration(5, 6) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE chat_messages ADD COLUMN mediaData TEXT")
            }
        }

        private val MIGRATION_6_7 = object : Migration(6, 7) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE envelopes ADD COLUMN openedAt INTEGER")
                db.execSQL("ALTER TABLE story_milestones ADD COLUMN milestoneDateMillis INTEGER NOT NULL DEFAULT 0")
                db.execSQL("UPDATE story_milestones SET milestoneDateMillis = createdAt WHERE milestoneDateMillis = 0")
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `truth_or_dare_prompts` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `remoteId` TEXT NOT NULL,
                        `type` TEXT NOT NULL,
                        `prompt` TEXT NOT NULL,
                        `addedBy` TEXT NOT NULL,
                        `isDefault` INTEGER NOT NULL,
                        `createdAt` INTEGER NOT NULL,
                        `updatedAt` INTEGER NOT NULL,
                        `isDeleted` INTEGER NOT NULL,
                        `pendingSync` INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
            }
        }

        val MIGRATION_7_8 = object : Migration(7, 8) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE envelopes ADD COLUMN voiceNotePath TEXT")
                db.execSQL("ALTER TABLE envelopes ADD COLUMN voiceData TEXT")
                db.execSQL("ALTER TABLE envelopes ADD COLUMN voiceDurationMs INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE envelopes ADD COLUMN isLiked INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE story_milestones ADD COLUMN isLiked INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE album_photos ADD COLUMN isLiked INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE chat_messages ADD COLUMN isLiked INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE chat_messages ADD COLUMN likedBy TEXT")
                db.execSQL("ALTER TABLE chat_messages ADD COLUMN likedAt INTEGER")
                db.execSQL("ALTER TABLE chat_messages ADD COLUMN updatedAt INTEGER NOT NULL DEFAULT 0")
                db.execSQL("UPDATE chat_messages SET updatedAt = COALESCE(NULLIF(updatedAt, 0), timestamp)")
            }
        }

        fun getInstance(context: Context): UsDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    UsDatabase::class.java,
                    "us_keepsake.db"
                )
                    .addMigrations(MIGRATION_5_6, MIGRATION_6_7, MIGRATION_7_8)
                    .fallbackToDestructiveMigration(dropAllTables = true)
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}
