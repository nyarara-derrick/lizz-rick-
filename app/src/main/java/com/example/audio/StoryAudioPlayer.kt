package com.example.audio

import android.media.AudioAttributes
import android.media.MediaPlayer
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

data class VoicePlaybackState(
    val activePath: String? = null,
    val isPlaying: Boolean = false,
    val positionMs: Long = 0L,
    val durationMs: Long = 0L,
    val errorMessage: String? = null
)

class StoryAudioPlayer(
    private val scope: CoroutineScope
) {
    private var mediaPlayer: MediaPlayer? = null
    private var progressJob: Job? = null

    private val _state = MutableStateFlow(VoicePlaybackState())
    val state: StateFlow<VoicePlaybackState> = _state.asStateFlow()

    fun togglePlayPause(filePath: String, fallbackDurationMs: Long = 0L) {
        val current = _state.value
        if (current.activePath == filePath && mediaPlayer != null) {
            if (current.isPlaying) {
                runCatching { mediaPlayer?.pause() }
                _state.value = current.copy(isPlaying = false, errorMessage = null)
                progressJob?.cancel()
            } else {
                runCatching { mediaPlayer?.start() }
                _state.value = current.copy(isPlaying = true, errorMessage = null)
                startProgressTicker()
            }
            return
        }

        stop()
        val isRemoteUrl = filePath.startsWith("http://") || filePath.startsWith("https://")
        runCatching {
            val player = MediaPlayer().apply {
                setAudioAttributes(
                    AudioAttributes.Builder()
                        .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                        .setUsage(AudioAttributes.USAGE_MEDIA)
                        .build()
                )
                setDataSource(filePath)
                setOnCompletionListener {
                    progressJob?.cancel()
                    _state.value = VoicePlaybackState(
                        activePath = filePath,
                        isPlaying = false,
                        positionMs = 0L,
                        durationMs = it.duration.toLong().coerceAtLeast(fallbackDurationMs),
                        errorMessage = null
                    )
                    runCatching { it.seekTo(0) }
                }
                setOnErrorListener { _, _, _ ->
                    stopWithError("Couldn't play this voice note.")
                    true
                }
                if (isRemoteUrl) {
                    setOnPreparedListener { mp ->
                        mp.start()
                        val realDuration = mp.duration.toLong().coerceAtLeast(fallbackDurationMs)
                        _state.value = VoicePlaybackState(
                            activePath = filePath,
                            isPlaying = true,
                            positionMs = 0L,
                            durationMs = realDuration,
                            errorMessage = null
                        )
                        startProgressTicker()
                    }
                    prepareAsync()
                } else {
                    prepare()
                    start()
                    val realDuration = duration.toLong().coerceAtLeast(fallbackDurationMs)
                    _state.value = VoicePlaybackState(
                        activePath = filePath,
                        isPlaying = true,
                        positionMs = 0L,
                        durationMs = realDuration,
                        errorMessage = null
                    )
                    startProgressTicker()
                }
            }
            mediaPlayer = player
        }.onFailure {
            stopWithError("Unable to play voice note. Check file or connection.")
        }
    }

    private fun startProgressTicker() {
        progressJob?.cancel()
        progressJob = scope.launch(Dispatchers.Main) {
            while (isActive) {
                val player = mediaPlayer ?: break
                val isPlaying = runCatching { player.isPlaying }.getOrDefault(false)
                if (!isPlaying) break
                val pos = runCatching { player.currentPosition.toLong() }.getOrDefault(0L)
                _state.value = _state.value.copy(positionMs = pos, isPlaying = true)
                delay(80L)
            }
        }
    }

    fun clearError() {
        _state.value = _state.value.copy(errorMessage = null)
    }

    private fun stopWithError(message: String) {
        progressJob?.cancel()
        progressJob = null
        runCatching { mediaPlayer?.stop() }
        runCatching { mediaPlayer?.release() }
        mediaPlayer = null
        _state.value = VoicePlaybackState(errorMessage = message)
    }

    fun stop() {
        progressJob?.cancel()
        progressJob = null
        runCatching { mediaPlayer?.stop() }
        runCatching { mediaPlayer?.release() }
        mediaPlayer = null
        _state.value = VoicePlaybackState()
    }
}
