package com.example.audio

import android.content.Context
import android.media.MediaRecorder
import android.os.Build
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

    fun startRecording(): Boolean {
        if (_isRecording.value) return false
        _error.value = null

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
                setAudioEncodingBitRate(128_000)
                setAudioSamplingRate(44_100)
                setOutputFile(outFile.absolutePath)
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
                    _elapsedMs.value = System.currentTimeMillis() - startTimeMs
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
        if (!_isRecording.value) return null
        timerJob?.cancel()
        val duration = (System.currentTimeMillis() - startTimeMs).coerceAtLeast(500L)
        val file = currentFile

        runCatching {
            recorder?.stop()
        }
        cleanupRecorder()
        _isRecording.value = false

        return if (file != null && file.exists() && file.length() > 0L) {
            RecordedVoiceNote(filePath = file.absolutePath, durationMs = duration)
        } else {
            file?.delete()
            null
        }
    }

    fun cancelRecording() {
        timerJob?.cancel()
        runCatching { recorder?.stop() }
        cleanupRecorder()
        currentFile?.delete()
        currentFile = null
        _isRecording.value = false
        _elapsedMs.value = 0L
    }

    private fun cleanupRecorder() {
        runCatching { recorder?.reset() }
        runCatching { recorder?.release() }
        recorder = null
    }
}
