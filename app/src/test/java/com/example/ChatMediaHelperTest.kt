package com.example

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.util.Base64
import androidx.room.Room
import androidx.sqlite.db.SupportSQLiteDatabase
import androidx.sqlite.db.SupportSQLiteOpenHelper
import androidx.sqlite.db.framework.FrameworkSQLiteOpenHelperFactory
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.UsDatabase
import com.example.media.ChatMediaHelper
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class ChatMediaHelperTest {

    @Test
    fun scaleAndCompressBitmap_capsAt600pxAnd250Kb() {
        val largeBitmap = Bitmap.createBitmap(1800, 1200, Bitmap.Config.ARGB_8888)
        val jpegBytes = ChatMediaHelper.compressBitmapWithinBudget(
            source = largeBitmap,
            maxDimensionPx = ChatMediaHelper.MAX_IMAGE_DIMENSION_PX,
            initialQuality = ChatMediaHelper.DEFAULT_JPEG_QUALITY,
            maxBytes = ChatMediaHelper.MAX_MEDIA_BYTES
        )
        largeBitmap.recycle()

        assertTrue(
            "Expected compressed JPEG <= 250 KB, was ${jpegBytes.size}",
            jpegBytes.size <= ChatMediaHelper.MAX_MEDIA_BYTES
        )

        val decoded = BitmapFactory.decodeByteArray(jpegBytes, 0, jpegBytes.size)
        assertNotNull(decoded)
        assertEquals(600, decoded.width)
        assertEquals(400, decoded.height)
        decoded.recycle()
    }

    @Test
    fun encodeAndDecodeAudioBase64_roundTripsIntoCacheFile() = runTest {
        val context = ApplicationProvider.getApplicationContext<android.content.Context>()
        val sourceFile = File(context.filesDir, "test_voice.m4a")
        val fakeAacBytes = ByteArray(16_384) { (it % 127).toByte() }
        sourceFile.writeBytes(fakeAacBytes)

        val encoded = ChatMediaHelper.encodeAudioFileToBase64(sourceFile.absolutePath)
        assertTrue(encoded.isSuccess)
        val base64 = encoded.getOrThrow()
        assertTrue(
            "Expected Base64 under 700 KB, got ${base64.length}",
            base64.length <= ChatMediaHelper.MAX_BASE64_CHARS
        )

        val cachedPath = ChatMediaHelper.ensureAudioFilePath(
            context = context,
            remoteId = "msg_test_audio_01",
            localMediaPath = null,
            mediaData = base64
        )
        assertNotNull(cachedPath)
        val cachedFile = File(cachedPath!!)
        assertTrue(cachedFile.exists())
        assertTrue(cachedFile.absolutePath.startsWith(context.cacheDir.absolutePath))
        assertArrayEquals(fakeAacBytes, cachedFile.readBytes())
    }

    @Test
    fun encodeAudioFile_rejectsFilesOver250Kb() {
        val context = ApplicationProvider.getApplicationContext<android.content.Context>()
        val oversizedFile = File(context.filesDir, "oversized_voice.m4a")
        oversizedFile.writeBytes(ByteArray(ChatMediaHelper.MAX_MEDIA_BYTES + 1024) { 1 })

        val result = ChatMediaHelper.encodeAudioFileToBase64(oversizedFile.absolutePath)
        assertTrue("Expected oversized voice note to be rejected", result.isFailure)
        oversizedFile.delete()
    }

    @Test
    fun encodeAndDecodeVideoBase64_roundTripsUnder700KbAndRejectsOversized() = runTest {
        val context = ApplicationProvider.getApplicationContext<android.content.Context>()
        val validVideo = File(context.filesDir, "test_clip.mp4")
        val sampleBytes = ByteArray(48_000) { (it % 97).toByte() }
        validVideo.writeBytes(sampleBytes)

        val encoded = ChatMediaHelper.encodeVideoFileToBase64(validVideo.absolutePath)
        assertTrue(encoded.isSuccess)
        val base64 = encoded.getOrThrow()
        assertTrue(
            "Expected video Base64 <= 700 KB, got ${base64.length}",
            base64.length <= ChatMediaHelper.MAX_BASE64_CHARS
        )

        val cachedPath = ChatMediaHelper.ensureVideoFilePath(
            context = context,
            remoteId = "msg_test_video_01",
            localMediaPath = null,
            mediaData = base64
        )
        assertNotNull(cachedPath)
        val cachedFile = File(cachedPath!!)
        assertTrue(cachedFile.exists())
        assertTrue(cachedFile.name.endsWith(".mp4"))
        assertArrayEquals(sampleBytes, cachedFile.readBytes())
        validVideo.delete()

        val oversizedVideo = File(context.filesDir, "oversized_clip.mp4")
        oversizedVideo.writeBytes(ByteArray(ChatMediaHelper.MAX_VIDEO_BYTES + 1024) { 2 })
        val rejected = ChatMediaHelper.encodeVideoFileToBase64(oversizedVideo.absolutePath)
        assertTrue("Expected video > 500 KB to be rejected", rejected.isFailure)
        oversizedVideo.delete()
    }

    @Test
    fun decodeBase64ToBytesAndBitmap_decodesImageCleanly() {
        val raw = byteArrayOf(10, 20, 30, 40, 50)
        val encoded = Base64.encodeToString(raw, Base64.NO_WRAP)
        val decoded = ChatMediaHelper.decodeBase64ToBytes(encoded)
        assertNotNull(decoded)
        assertArrayEquals(raw, decoded)

        val src = Bitmap.createBitmap(120, 90, Bitmap.Config.ARGB_8888)
        val jpegBytes = ChatMediaHelper.compressBitmapWithinBudget(src)
        src.recycle()
        val imgBase64 = Base64.encodeToString(jpegBytes, Base64.NO_WRAP)
        assertTrue(imgBase64.length <= ChatMediaHelper.MAX_BASE64_CHARS)
        val decodedBmp = ChatMediaHelper.decodeBase64ToBitmap(imgBase64)
        assertNotNull(decodedBmp)
        assertEquals(120, decodedBmp!!.width)
        assertEquals(90, decodedBmp.height)
        decodedBmp.recycle()
    }

    @Test
    fun roomMigration7To8_preservesExistingRowsAndInitializesNewColumns(): Unit = runBlocking {
        val context = ApplicationProvider.getApplicationContext<android.content.Context>()
        val dbName = "migration_7_to_8_test.db"
        context.deleteDatabase(dbName)

        // Create authentic v7 schema database with sample user rows
        val openHelper = FrameworkSQLiteOpenHelperFactory().create(
            SupportSQLiteOpenHelper.Configuration.builder(context)
                .name(dbName)
                .callback(object : SupportSQLiteOpenHelper.Callback(7) {
                    override fun onCreate(db: SupportSQLiteDatabase) {
                        db.execSQL("CREATE TABLE IF NOT EXISTS `love_notes` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `remoteId` TEXT NOT NULL, `noteNumber` INTEGER NOT NULL, `text` TEXT NOT NULL, `hasBeenOpened` INTEGER NOT NULL, `isFavorite` INTEGER NOT NULL, `isDefault` INTEGER NOT NULL, `createdAt` INTEGER NOT NULL, `updatedAt` INTEGER NOT NULL, `pendingSync` INTEGER NOT NULL)")
                        db.execSQL("CREATE TABLE IF NOT EXISTS `envelopes` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `remoteId` TEXT NOT NULL, `title` TEXT NOT NULL, `content` TEXT NOT NULL, `unlockAtMillis` INTEGER, `isOpened` INTEGER NOT NULL, `openedAt` INTEGER, `isDefault` INTEGER NOT NULL, `createdAt` INTEGER NOT NULL, `updatedAt` INTEGER NOT NULL, `isDeleted` INTEGER NOT NULL, `pendingSync` INTEGER NOT NULL)")
                        db.execSQL("CREATE TABLE IF NOT EXISTS `story_milestones` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `remoteId` TEXT NOT NULL, `title` TEXT NOT NULL, `dateLabel` TEXT NOT NULL, `storyNote` TEXT NOT NULL, `category` TEXT NOT NULL, `addedBy` TEXT NOT NULL, `imageUri` TEXT, `remoteImageUrl` TEXT, `voiceNotePath` TEXT, `remoteVoiceUrl` TEXT, `voiceDurationMs` INTEGER NOT NULL, `isDefault` INTEGER NOT NULL, `milestoneDateMillis` INTEGER NOT NULL, `createdAt` INTEGER NOT NULL, `updatedAt` INTEGER NOT NULL, `isDeleted` INTEGER NOT NULL, `pendingSync` INTEGER NOT NULL)")
                        db.execSQL("CREATE TABLE IF NOT EXISTS `countdowns` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `remoteId` TEXT NOT NULL, `title` TEXT NOT NULL, `targetMillis` INTEGER NOT NULL, `isSelected` INTEGER NOT NULL, `isDefault` INTEGER NOT NULL, `createdAt` INTEGER NOT NULL, `updatedAt` INTEGER NOT NULL, `isDeleted` INTEGER NOT NULL, `pendingSync` INTEGER NOT NULL)")
                        db.execSQL("CREATE TABLE IF NOT EXISTS `album_photos` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `remoteId` TEXT NOT NULL, `imageUri` TEXT NOT NULL, `remoteImageUrl` TEXT, `caption` TEXT NOT NULL, `dateLabel` TEXT NOT NULL, `sourceMilestoneId` INTEGER, `createdAt` INTEGER NOT NULL, `updatedAt` INTEGER NOT NULL, `isDeleted` INTEGER NOT NULL, `pendingSync` INTEGER NOT NULL)")
                        db.execSQL("CREATE TABLE IF NOT EXISTS `chat_messages` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `remoteId` TEXT NOT NULL, `sender` TEXT NOT NULL, `text` TEXT NOT NULL, `mediaUrl` TEXT, `mediaData` TEXT, `localMediaPath` TEXT, `mediaType` TEXT NOT NULL, `voiceDurationMs` INTEGER NOT NULL, `timestamp` INTEGER NOT NULL, `isDeleted` INTEGER NOT NULL, `pendingSync` INTEGER NOT NULL)")
                        db.execSQL("CREATE TABLE IF NOT EXISTS `truth_or_dare_prompts` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `remoteId` TEXT NOT NULL, `type` TEXT NOT NULL, `prompt` TEXT NOT NULL, `addedBy` TEXT NOT NULL, `isDefault` INTEGER NOT NULL, `createdAt` INTEGER NOT NULL, `updatedAt` INTEGER NOT NULL, `isDeleted` INTEGER NOT NULL, `pendingSync` INTEGER NOT NULL)")

                        db.execSQL("INSERT INTO envelopes VALUES (1, 'env_old_1', 'Open When Tired', 'Rest easy love', NULL, 0, NULL, 0, 1000, 1000, 0, 0)")
                        db.execSQL("INSERT INTO story_milestones VALUES (1, 'ms_old_1', 'First Hug', 'Dec 1, 2026', 'So warm', 'Firsts', 'Rick', NULL, NULL, NULL, NULL, 0, 0, 1000, 1000, 1000, 0, 0)")
                        db.execSQL("INSERT INTO album_photos VALUES (1, 'alb_old_1', 'file:///photo.jpg', NULL, 'Sunset', 'Dec 2, 2026', NULL, 2000, 2000, 0, 0)")
                        db.execSQL("INSERT INTO chat_messages VALUES (1, 'msg_old_1', 'Rick', 'Hey Lizz!', NULL, NULL, NULL, 'text', 0, 5555, 0, 0)")
                    }

                    override fun onUpgrade(db: SupportSQLiteDatabase, oldVersion: Int, newVersion: Int) = Unit
                })
                .build()
        )
        openHelper.writableDatabase.close()
        openHelper.close()

        val migratedDb = Room.databaseBuilder(context, UsDatabase::class.java, dbName)
            .addMigrations(UsDatabase.MIGRATION_7_8)
            .allowMainThreadQueries()
            .build()

        val dao = migratedDb.usDao()
        val envelopes = dao.observeEnvelopes().first()
        val milestones = dao.observeMilestones().first()
        val photos = dao.observeAlbumPhotos().first()
        val messages = dao.observeChatMessages().first()

        assertEquals(1, envelopes.size)
        assertEquals("Open When Tired", envelopes[0].title)
        assertNull(envelopes[0].voiceNotePath)
        assertFalse(envelopes[0].isLiked)

        assertEquals(1, milestones.size)
        assertEquals("First Hug", milestones[0].title)
        assertFalse(milestones[0].isLiked)

        assertEquals(1, photos.size)
        assertEquals("Sunset", photos[0].caption)
        assertFalse(photos[0].isLiked)

        assertEquals(1, messages.size)
        assertEquals("Hey Lizz!", messages[0].text)
        assertFalse(messages[0].isLiked)
        assertEquals(5555L, messages[0].updatedAt)

        migratedDb.close()
        context.deleteDatabase(dbName)
    }
}
