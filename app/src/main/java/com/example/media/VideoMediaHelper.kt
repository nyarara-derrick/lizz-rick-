package com.example.media

import android.content.Context
import android.graphics.Bitmap
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.util.Base64
import androidx.annotation.OptIn
import androidx.media3.common.MediaItem
import androidx.media3.common.MimeTypes
import androidx.media3.common.util.UnstableApi
import androidx.media3.effect.Presentation
import androidx.media3.transformer.Composition
import androidx.media3.transformer.DefaultEncoderFactory
import androidx.media3.transformer.EditedMediaItem
import androidx.media3.transformer.Effects
import androidx.media3.transformer.ExportException
import androidx.media3.transformer.ExportResult
import androidx.media3.transformer.Transformer
import androidx.media3.transformer.VideoEncoderSettings
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import java.io.File
import java.util.UUID
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

data class CompressedVideoPayload(
    val localFilePath: String,
    val base64Data: String,
    val durationMs: Long,
    val byteSize: Int
)

object VideoMediaHelper {

    private data class CompressionTier(
        val shortSidePx: Int,
        val videoBitrateBps: Int,
        val maxDurationMs: Long
    )

    private val compressionTiers = listOf(
        CompressionTier(shortSidePx = 360, videoBitrateBps = 260_000, maxDurationMs = 12_000L),
        CompressionTier(shortSidePx = 288, videoBitrateBps = 160_000, maxDurationMs = 8_000L),
        CompressionTier(shortSidePx = 240, videoBitrateBps = 110_000, maxDurationMs = 5_000L)
    )

    suspend fun compressAndTrimVideoUri(
        context: Context,
        uri: Uri,
        subfolder: String = "chat_videos",
        prefix: String = "video"
    ): Result<CompressedVideoPayload> = runCatching {
        val tempDir = File(context.cacheDir, "video_tmp").apply {
            if (!exists()) mkdirs()
        }
        val destDir = File(context.cacheDir, subfolder).apply {
            if (!exists()) mkdirs()
        }
        val tempInput = File(tempDir, "raw_${UUID.randomUUID()}.mp4")
        val finalOutput = File(destDir, "${prefix}_${UUID.randomUUID()}.mp4")

        try {
            withContext(Dispatchers.IO) {
                context.contentResolver.openInputStream(uri)?.use { input ->
                    tempInput.outputStream().use { output ->
                        input.copyTo(output)
                    }
                } ?: error("Couldn't read selected video.")
                require(tempInput.exists() && tempInput.length() > 0L) {
                    "Selected video file is empty."
                }
            }

            val sourceDurationMs = withContext(Dispatchers.IO) {
                extractDurationMs(tempInput.absolutePath)
            }

            // Fast path: if the clip is already small enough and short enough, reuse without quality loss
            if (tempInput.length() <= ChatMediaHelper.MAX_VIDEO_BYTES &&
                (sourceDurationMs <= 0L || sourceDurationMs <= ChatMediaHelper.MAX_VIDEO_DURATION_MS)
            ) {
                val bytes = withContext(Dispatchers.IO) {
                    tempInput.copyTo(finalOutput, overwrite = true)
                    finalOutput.readBytes()
                }
                val base64 = Base64.encodeToString(bytes, Base64.NO_WRAP)
                if (base64.length <= ChatMediaHelper.MAX_BASE64_CHARS) {
                    return@runCatching CompressedVideoPayload(
                        localFilePath = finalOutput.absolutePath,
                        base64Data = base64,
                        durationMs = sourceDurationMs.coerceAtLeast(1000L),
                        byteSize = bytes.size
                    )
                }
            }

            var chosenFile: File? = null
            var lastError: Throwable? = null

            for ((index, tier) in compressionTiers.withIndex()) {
                val candidate = File(tempDir, "tier_${index}_${UUID.randomUUID()}.mp4")
                val clipEndMs = if (sourceDurationMs > 0L) {
                    minOf(sourceDurationMs, tier.maxDurationMs)
                } else {
                    tier.maxDurationMs
                }

                val attempt = runCatching {
                    transcodeClip(
                        context = context,
                        inputFile = tempInput,
                        outputFile = candidate,
                        endPositionMs = clipEndMs,
                        shortSidePx = tier.shortSidePx,
                        videoBitrateBps = tier.videoBitrateBps
                    )
                }

                if (attempt.isSuccess && candidate.exists() && candidate.length() > 0L) {
                    if (candidate.length() <= ChatMediaHelper.MAX_VIDEO_BYTES) {
                        chosenFile = candidate
                        break
                    } else {
                        candidate.delete()
                    }
                } else {
                    lastError = attempt.exceptionOrNull()
                    candidate.delete()
                }
            }

            val compressedFile = chosenFile
                ?: throw IllegalStateException(
                    lastError?.localizedMessage
                        ?: "Video couldn't be compressed under 500 KB (700 KB Base64 limit). Try a shorter clip."
                )

            val bytes = withContext(Dispatchers.IO) {
                compressedFile.copyTo(finalOutput, overwrite = true)
                compressedFile.delete()
                finalOutput.readBytes()
            }
            require(bytes.size <= ChatMediaHelper.MAX_VIDEO_BYTES) {
                "Compressed video (${bytes.size / 1024} KB) exceeds 500 KB limit."
            }

            val base64 = Base64.encodeToString(bytes, Base64.NO_WRAP)
            require(base64.length <= ChatMediaHelper.MAX_BASE64_CHARS) {
                "Compressed video Base64 (${base64.length / 1024} KB) exceeds 700 KB limit."
            }

            val finalDuration = withContext(Dispatchers.IO) {
                extractDurationMs(finalOutput.absolutePath)
                    .takeIf { it > 0L }
                    ?: sourceDurationMs.coerceAtMost(ChatMediaHelper.MAX_VIDEO_DURATION_MS).coerceAtLeast(1000L)
            }

            CompressedVideoPayload(
                localFilePath = finalOutput.absolutePath,
                base64Data = base64,
                durationMs = finalDuration,
                byteSize = bytes.size
            )
        } finally {
            tempInput.delete()
        }
    }

    @OptIn(UnstableApi::class)
    private suspend fun transcodeClip(
        context: Context,
        inputFile: File,
        outputFile: File,
        endPositionMs: Long,
        shortSidePx: Int,
        videoBitrateBps: Int
    ) = withContext(Dispatchers.Main) {
        suspendCancellableCoroutine { cont ->
            val mediaItemBuilder = MediaItem.Builder().setUri(Uri.fromFile(inputFile))
            if (endPositionMs > 0L) {
                mediaItemBuilder.setClippingConfiguration(
                    MediaItem.ClippingConfiguration.Builder()
                        .setStartPositionMs(0L)
                        .setEndPositionMs(endPositionMs)
                        .build()
                )
            }
            val editedMediaItem = EditedMediaItem.Builder(mediaItemBuilder.build())
                .setEffects(
                    Effects(
                        emptyList(),
                        listOf(Presentation.createForShortSide(shortSidePx))
                    )
                )
                .build()

            val encoderFactory = DefaultEncoderFactory.Builder(context)
                .setRequestedVideoEncoderSettings(
                    VideoEncoderSettings.Builder()
                        .setBitrate(videoBitrateBps)
                        .build()
                )
                .setEnableFallback(true)
                .build()

            val transformer = Transformer.Builder(context)
                .setEncoderFactory(encoderFactory)
                .setVideoMimeType(MimeTypes.VIDEO_H264)
                .setAudioMimeType(MimeTypes.AUDIO_AAC)
                .addListener(
                    object : Transformer.Listener {
                        override fun onCompleted(composition: Composition, exportResult: ExportResult) {
                            if (cont.isActive) cont.resume(Unit)
                        }

                        override fun onError(
                            composition: Composition,
                            exportResult: ExportResult,
                            exportException: ExportException
                        ) {
                            if (cont.isActive) cont.resumeWithException(exportException)
                        }
                    }
                )
                .build()

            cont.invokeOnCancellation {
                runCatching { transformer.cancel() }
            }

            transformer.start(editedMediaItem, outputFile.absolutePath)
        }
    }

    fun extractDurationMs(videoPath: String): Long {
        val retriever = MediaMetadataRetriever()
        return try {
            retriever.setDataSource(videoPath)
            retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)
                ?.toLongOrNull()
                ?.coerceAtLeast(0L)
                ?: 0L
        } catch (_: Exception) {
            0L
        } finally {
            runCatching { retriever.release() }
        }
    }

    suspend fun loadVideoThumbnail(videoPath: String): Bitmap? = withContext(Dispatchers.IO) {
        val retriever = MediaMetadataRetriever()
        try {
            retriever.setDataSource(videoPath)
            retriever.getFrameAtTime(0L, MediaMetadataRetriever.OPTION_CLOSEST_SYNC)
        } catch (_: Exception) {
            null
        } finally {
            runCatching { retriever.release() }
        }
    }
}
