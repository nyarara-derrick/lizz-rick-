package com.example.audio

import android.content.Context
import android.media.MediaRecorder
import android.os.Build
import com.example.media.ChatMediaHelper
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.io.File
import java.util.UUID

data class RecordedVoiceNote(
    val filePath: String,
    val durationMs: Long
)

class VoiceRecorderManager(
    private val context: Context,
    private val scope: CoroutineScope
) {
    companion object {
        const val MAX_DURATION_MS = ChatMediaHelper.MAX_VOICE_DURATION_MS // 30 seconds
        private const val MAX_FILE_SIZE_BYTES = 248_000L // Strictly under 250 KB
    }

    private var recorder: MediaRecorder? = null
    private var currentFile: File? = null
    private var startTimeMs: Long = 0L
    private var timerJob: Job? = null

    private val _isRecording = MutableStateFlow(false)
    val isRecording: StateFlow<Boolean> = _isRecording.asStateFlow()

    private val _elapsedMs = MutableStateFlow(0L)
    val elapsedMs: StateFlow<Long> = _elapsedMs.asStateFlow()

    private val _error = MutableStateFlow<String?>(null)
    val error: StateFlow<String?> = _error.asStateFlow()

    private val _autoCompletedNote = MutableStateFlow<RecordedVoiceNote?>(null)
    val autoCompletedNote: StateFlow<RecordedVoiceNote?> = _autoCompletedNote.asStateFlow()

    fun startRecording(): Boolean {
        if (_isRecording.value) return false
        _error.value = null
        _autoCompletedNote.value = null

        return runCatching {
            val dir = File(context.filesDir, "voice_notes").apply {
                if (!exists()) mkdirs()
            }
            val outFile = File(dir, "voice_${UUID.randomUUID()}.m4a")
            currentFile = outFile

            val newRecorder = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                MediaRecorder(context)
            } else {
                @Suppress("DEPRECATION")
                MediaRecorder()
            }

            newRecorder.apply {
                setAudioSource(MediaRecorder.AudioSource.MIC)
                setOutputFormat(MediaRecorder.OutputFormat.MPEG_4)
                setAudioEncoder(MediaRecorder.AudioEncoder.AAC)
                setAudioChannels(1)
                setAudioSamplingRate(ChatMediaHelper.VOICE_SAMPLE_RATE_HZ)
                setAudioEncodingBitRate(ChatMediaHelper.VOICE_BITRATE_BPS) // 16 kbps AAC
                setMaxDuration(MAX_DURATION_MS)
                setMaxFileSize(MAX_FILE_SIZE_BYTES)
                setOutputFile(outFile.absolutePath)
                setOnInfoListener { _, what, _ ->
                    if (what == MediaRecorder.MEDIA_RECORDER_INFO_MAX_DURATION_REACHED ||
                        what == MediaRecorder.MEDIA_RECORDER_INFO_MAX_FILESIZE_REACHED
                    ) {
                        val completed = finalizeRecordingLocked()
                        if (completed != null) {
                            _autoCompletedNote.value = completed
                        }
                    }
                }
                prepare()
                start()
            }

            recorder = newRecorder
            startTimeMs = System.currentTimeMillis()
            _elapsedMs.value = 0L
            _isRecording.value = true

            timerJob?.cancel()
            timerJob = scope.launch(Dispatchers.Main) {
                while (isActive && _isRecording.value) {
                    val elapsed = (System.currentTimeMillis() - startTimeMs)
                        .coerceAtMost(MAX_DURATION_MS.toLong())
                    _elapsedMs.value = elapsed
                    if (elapsed >= MAX_DURATION_MS.toLong()) {
                        val completed = finalizeRecordingLocked()
                        if (completed != null) {
                            _autoCompletedNote.value = completed
                        }
                        break
                    }
                    delay(100L)
                }
            }
            true
        }.getOrElse { ex ->
            _error.value = ex.message ?: "Unable to start microphone recording"
            cleanupRecorder()
            false
        }
    }

    fun stopRecording(): RecordedVoiceNote? {
        return finalizeRecordingLocked()
    }

    fun consumeAutoCompletedNote() {
        _autoCompletedNote.value = null
    }

    @Synchronized
    private fun finalizeRecordingLocked(): RecordedVoiceNote? {
        if (!_isRecording.value) return null
        timerJob?.cancel()
        timerJob = null
        val duration = (System.currentTimeMillis() - startTimeMs)
            .coerceIn(500L, MAX_DURATION_MS.toLong())
        val file = currentFile
        currentFile = null

        runCatching {
            recorder?.stop()
        }
        cleanupRecorder()
        _isRecording.value = false
        _elapsedMs.value = 0L

        return if (file != null && file.exists() && file.length() > 0L) {
            RecordedVoiceNote(filePath = file.absolutePath, durationMs = duration)
        } else {
            file?.delete()
            null
        }
    }

    fun cancelRecording() {
        timerJob?.cancel()
        timerJob = null
        runCatching { recorder?.stop() }
        cleanupRecorder()
        currentFile?.delete()
        currentFile = null
        _isRecording.value = false
        _elapsedMs.value = 0L
        _autoCompletedNote.value = null
    }

    private fun cleanupRecorder() {
        runCatching { recorder?.reset() }
        runCatching { recorder?.release() }
        recorder = null
    }
}
