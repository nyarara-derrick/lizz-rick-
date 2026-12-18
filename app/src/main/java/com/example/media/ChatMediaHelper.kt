package com.example.media

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.media.ExifInterface
import android.net.Uri
import android.util.Base64
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.io.File
import java.util.UUID
import kotlin.math.max
import kotlin.math.roundToInt

data class CompressedMediaPayload(
    val localPathOrUri: String,
    val base64Data: String,
    val byteSize: Int
)

object ChatMediaHelper {
    const val MAX_MEDIA_BYTES = 250 * 1024 // 250 KB raw byte budget (~333 KB Base64)
    const val MAX_VIDEO_BYTES = 500 * 1024 // 500 KB raw MP4 budget (~667 KB Base64)
    const val MAX_VIDEO_DURATION_MS = 12_000L
    const val MAX_BASE64_CHARS = 700 * 1024 // 700 KB strict Base64 cap so Firestore doc stays well below 1 MiB
    const val MAX_IMAGE_DIMENSION_PX = 600
    const val DEFAULT_JPEG_QUALITY = 60
    const val MAX_VOICE_DURATION_MS = 30_000
    const val VOICE_BITRATE_BPS = 16_000
    const val VOICE_SAMPLE_RATE_HZ = 16_000

    suspend fun compressUriToJpegBase64(
        context: Context,
        uri: Uri,
        subfolder: String = "chat_photos",
        prefix: String = "chat"
    ): Result<CompressedMediaPayload> = withContext(Dispatchers.IO) {
        runCatching {
            val rawBitmap = decodeSampledBitmapFromUri(context, uri, MAX_IMAGE_DIMENSION_PX)
                ?: error("Couldn't read selected image.")
            val orientedBitmap = applyExifOrientation(context, uri, rawBitmap)
            if (orientedBitmap !== rawBitmap) {
                rawBitmap.recycle()
            }

            val compressed = compressBitmapWithinBudget(
                source = orientedBitmap,
                maxDimensionPx = MAX_IMAGE_DIMENSION_PX,
                initialQuality = DEFAULT_JPEG_QUALITY,
                maxBytes = MAX_MEDIA_BYTES
            )
            orientedBitmap.recycle()

            val dir = File(context.cacheDir, subfolder).apply {
                if (!exists()) mkdirs()
            }
            val outFile = File(dir, "${prefix}_${UUID.randomUUID()}.jpg")
            outFile.writeBytes(compressed)

            val base64 = Base64.encodeToString(compressed, Base64.NO_WRAP)
            require(base64.length <= MAX_BASE64_CHARS) {
                "Compressed photo Base64 (${base64.length / 1024} KB) exceeds 700 KB limit."
            }
            CompressedMediaPayload(
                localPathOrUri = Uri.fromFile(outFile).toString(),
                base64Data = base64,
                byteSize = compressed.size
            )
        }
    }

    suspend fun compressFileToJpegBase64(
        pathOrUri: String,
        maxDimensionPx: Int = MAX_IMAGE_DIMENSION_PX,
        initialQuality: Int = DEFAULT_JPEG_QUALITY,
        maxBytes: Int = MAX_MEDIA_BYTES
    ): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            val file = resolveLocalFile(pathOrUri)
                ?: error("Image file path is invalid.")
            require(file.exists() && file.length() > 0L) { "Image file does not exist." }

            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeFile(file.absolutePath, bounds)
            val sampleSize = calculateInSampleSize(bounds.outWidth, bounds.outHeight, maxDimensionPx)
            val opts = BitmapFactory.Options().apply { inSampleSize = sampleSize }
            val rawBitmap = BitmapFactory.decodeFile(file.absolutePath, opts)
                ?: error("Couldn't decode image.")

            val oriented = applyExifOrientationFromFile(file, rawBitmap)
            if (oriented !== rawBitmap) rawBitmap.recycle()

            val compressed = compressBitmapWithinBudget(
                source = oriented,
                maxDimensionPx = maxDimensionPx,
                initialQuality = initialQuality,
                maxBytes = maxBytes
            )
            oriented.recycle()
            val base64 = Base64.encodeToString(compressed, Base64.NO_WRAP)
            require(base64.length <= MAX_BASE64_CHARS) {
                "Image Base64 exceeds 700 KB limit."
            }
            base64
        }
    }

    fun encodeAudioFileToBase64(
        filePathOrUri: String,
        maxBytes: Int = MAX_MEDIA_BYTES
    ): Result<String> = runCatching {
        val file = resolveLocalFile(filePathOrUri)
            ?: error("Voice note file could not be found.")
        require(file.exists() && file.isFile && file.length() > 0L) {
            "Voice note recording is empty."
        }
        val bytes = file.readBytes()
        require(bytes.size <= maxBytes) {
            "Voice note is ${(bytes.size / 1024)} KB (limit is 250 KB). Keep notes under 30 seconds."
        }
        val base64 = Base64.encodeToString(bytes, Base64.NO_WRAP)
        require(base64.length <= MAX_BASE64_CHARS) {
            "Voice note Base64 exceeds 700 KB limit."
        }
        base64
    }

    fun encodeVideoFileToBase64(
        filePathOrUri: String,
        maxBytes: Int = MAX_VIDEO_BYTES
    ): Result<String> = runCatching {
        val file = resolveLocalFile(filePathOrUri)
            ?: error("Video file could not be found.")
        require(file.exists() && file.isFile && file.length() > 0L) {
            "Video file is empty."
        }
        val bytes = file.readBytes()
        require(bytes.size <= maxBytes) {
            "Video is ${(bytes.size / 1024)} KB (limit is 500 KB so Base64 stays under 700 KB)."
        }
        val base64 = Base64.encodeToString(bytes, Base64.NO_WRAP)
        require(base64.length <= MAX_BASE64_CHARS) {
            "Video Base64 (${base64.length / 1024} KB) exceeds 700 KB limit."
        }
        base64
    }

    fun compressBitmapWithinBudget(
        source: Bitmap,
        maxDimensionPx: Int = MAX_IMAGE_DIMENSION_PX,
        initialQuality: Int = DEFAULT_JPEG_QUALITY,
        maxBytes: Int = MAX_MEDIA_BYTES
    ): ByteArray {
        var currentDimension = maxDimensionPx
        var currentBitmap = scaleDownIfNeeded(source, currentDimension)
        var shouldRecycleCurrent = currentBitmap !== source

        try {
            while (true) {
                var quality = initialQuality
                while (quality >= 25) {
                    val out = ByteArrayOutputStream()
                    currentBitmap.compress(Bitmap.CompressFormat.JPEG, quality, out)
                    val bytes = out.toByteArray()
                    if (bytes.size <= maxBytes) {
                        return bytes
                    }
                    quality -= 10
                }
                if (currentDimension <= 240) {
                    val out = ByteArrayOutputStream()
                    currentBitmap.compress(Bitmap.CompressFormat.JPEG, 25, out)
                    val fallbackBytes = out.toByteArray()
                    require(fallbackBytes.size <= maxBytes) {
                        "Photo is still larger than 250 KB after compression."
                    }
                    return fallbackBytes
                }
                val nextDimension = (currentDimension * 0.75f).roundToInt().coerceAtLeast(240)
                val scaled = scaleDownIfNeeded(currentBitmap, nextDimension)
                if (shouldRecycleCurrent && scaled !== currentBitmap) {
                    currentBitmap.recycle()
                }
                currentBitmap = scaled
                shouldRecycleCurrent = currentBitmap !== source
                currentDimension = nextDimension
            }
        } finally {
            if (shouldRecycleCurrent && !currentBitmap.isRecycled) {
                currentBitmap.recycle()
            }
        }
    }

    fun scaleDownIfNeeded(bitmap: Bitmap, maxDimensionPx: Int): Bitmap {
        val width = bitmap.width
        val height = bitmap.height
        val longest = max(width, height)
        if (longest <= maxDimensionPx || longest <= 0) return bitmap

        val ratio = maxDimensionPx.toFloat() / longest.toFloat()
        val targetW = (width * ratio).roundToInt().coerceAtLeast(1)
        val targetH = (height * ratio).roundToInt().coerceAtLeast(1)
        return Bitmap.createScaledBitmap(bitmap, targetW, targetH, true)
    }

    private fun stripDataUriPrefix(base64Data: String): String {
        val trimmed = base64Data.trim()
        val commaIndex = trimmed.indexOf(',')
        return if (trimmed.startsWith("data:", ignoreCase = true) && commaIndex in 1..128) {
            trimmed.substring(commaIndex + 1).trim()
        } else {
            trimmed
        }
    }

    fun decodeBase64ToBytes(base64Data: String?): ByteArray? {
        if (base64Data.isNullOrBlank()) return null
        val clean = stripDataUriPrefix(base64Data)
        if (clean.isEmpty()) return null
        return runCatching {
            Base64.decode(clean, Base64.DEFAULT)
        }.getOrNull()?.takeIf { it.isNotEmpty() }
    }

    fun decodeBase64ToBitmap(base64Data: String?): Bitmap? {
        val bytes = decodeBase64ToBytes(base64Data) ?: return null
        return runCatching {
            BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
        }.getOrNull()
    }

    suspend fun decodeBase64ToCacheFile(
        context: Context,
        base64Data: String,
        cacheKey: String,
        extension: String,
        asFileUri: Boolean
    ): String? = withContext(Dispatchers.IO) {
        val tempDir = File(context.cacheDir, "synced_media").apply {
            if (!exists()) mkdirs()
        }
        val targetFile = File(tempDir, "$cacheKey$extension")
        if (targetFile.exists() && targetFile.length() > 0L) {
            return@withContext if (asFileUri) Uri.fromFile(targetFile).toString() else targetFile.absolutePath
        }
        val bytes = decodeBase64ToBytes(base64Data) ?: return@withContext null
        runCatching {
            targetFile.writeBytes(bytes)
            if (targetFile.exists() && targetFile.length() > 0L) {
                if (asFileUri) Uri.fromFile(targetFile).toString() else targetFile.absolutePath
            } else {
                null
            }
        }.getOrNull()
    }

    suspend fun ensureAudioFilePath(
        context: Context,
        remoteId: String,
        localMediaPath: String?,
        mediaData: String?,
        cachePrefix: String = "chat_audio_"
    ): String? = withContext(Dispatchers.IO) {
        if (!localMediaPath.isNullOrBlank()) {
            val file = resolveLocalFile(localMediaPath)
            if (file != null && file.exists() && file.length() > 0L) {
                return@withContext file.absolutePath
            }
        }
        if (!mediaData.isNullOrBlank()) {
            val key = remoteId.ifBlank { "audio_${mediaData.hashCode()}" }
            return@withContext decodeBase64ToCacheFile(
                context = context,
                base64Data = mediaData,
                cacheKey = "$cachePrefix$key",
                extension = ".m4a",
                asFileUri = false
            )
        }
        null
    }

    suspend fun ensureVideoFilePath(
        context: Context,
        remoteId: String,
        localMediaPath: String?,
        mediaData: String?
    ): String? = withContext(Dispatchers.IO) {
        if (!localMediaPath.isNullOrBlank()) {
            val file = resolveLocalFile(localMediaPath)
            if (file != null && file.exists() && file.length() > 0L) {
                return@withContext file.absolutePath
            }
        }
        if (!mediaData.isNullOrBlank()) {
            val key = remoteId.ifBlank { "video_${mediaData.hashCode()}" }
            return@withContext decodeBase64ToCacheFile(
                context = context,
                base64Data = mediaData,
                cacheKey = "chat_video_$key",
                extension = ".mp4",
                asFileUri = false
            )
        }
        null
    }

    fun isLocalMediaAvailable(pathOrUri: String?): Boolean {
        if (pathOrUri.isNullOrBlank()) return false
        val f = resolveLocalFile(pathOrUri) ?: return false
        return f.exists() && f.isFile && f.length() > 0L
    }

    fun resolveLocalFile(pathOrUri: String): File? {
        val path = if (pathOrUri.startsWith("file://")) {
            Uri.parse(pathOrUri).path
        } else {
            pathOrUri
        } ?: return null
        return File(path)
    }

    private fun decodeSampledBitmapFromUri(
        context: Context,
        uri: Uri,
        targetMaxDimension: Int
    ): Bitmap? {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        context.contentResolver.openInputStream(uri)?.use { stream ->
            BitmapFactory.decodeStream(stream, null, bounds)
        }
        val sampleSize = calculateInSampleSize(bounds.outWidth, bounds.outHeight, targetMaxDimension)
        val decodeOpts = BitmapFactory.Options().apply { inSampleSize = sampleSize }
        return context.contentResolver.openInputStream(uri)?.use { stream ->
            BitmapFactory.decodeStream(stream, null, decodeOpts)
        }
    }

    private fun calculateInSampleSize(width: Int, height: Int, reqMaxDim: Int): Int {
        if (width <= 0 || height <= 0) return 1
        var sampleSize = 1
        while ((width / sampleSize) > reqMaxDim * 2 || (height / sampleSize) > reqMaxDim * 2) {
            sampleSize *= 2
        }
        return sampleSize
    }

    private fun applyExifOrientation(context: Context, uri: Uri, bitmap: Bitmap): Bitmap {
        val orientation = runCatching {
            context.contentResolver.openInputStream(uri)?.use { input ->
                ExifInterface(input).getAttributeInt(
                    ExifInterface.TAG_ORIENTATION,
                    ExifInterface.ORIENTATION_NORMAL
                )
            }
        }.getOrNull() ?: ExifInterface.ORIENTATION_NORMAL
        return rotateBitmapForOrientation(bitmap, orientation)
    }

    private fun applyExifOrientationFromFile(file: File, bitmap: Bitmap): Bitmap {
        val orientation = runCatching {
            ExifInterface(file.absolutePath).getAttributeInt(
                ExifInterface.TAG_ORIENTATION,
                ExifInterface.ORIENTATION_NORMAL
            )
        }.getOrNull() ?: ExifInterface.ORIENTATION_NORMAL
        return rotateBitmapForOrientation(bitmap, orientation)
    }

    private fun rotateBitmapForOrientation(bitmap: Bitmap, orientation: Int): Bitmap {
        val degrees = when (orientation) {
            ExifInterface.ORIENTATION_ROTATE_90 -> 90f
            ExifInterface.ORIENTATION_ROTATE_180 -> 180f
            ExifInterface.ORIENTATION_ROTATE_270 -> 270f
            else -> 0f
        }
        if (degrees == 0f) return bitmap
        val matrix = Matrix().apply { postRotate(degrees) }
        return Bitmap.createBitmap(bitmap, 0, 0, bitmap.width, bitmap.height, matrix, true)
    }
}
