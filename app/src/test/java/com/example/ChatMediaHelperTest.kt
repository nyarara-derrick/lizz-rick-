package com.example

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.util.Base64
import androidx.test.core.app.ApplicationProvider
import com.example.media.ChatMediaHelper
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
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

        // Simulate partner device receiving Base64 via Firestore without a local path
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
}
