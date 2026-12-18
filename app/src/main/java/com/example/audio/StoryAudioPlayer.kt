package com.example.audio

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
    val durationMs: Long = 0L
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
                _state.value = current.copy(isPlaying = false)
                progressJob?.cancel()
            } else {
                runCatching { mediaPlayer?.start() }
                _state.value = current.copy(isPlaying = true)
                startProgressTicker()
            }
            return
        }

        stop()
        runCatching {
            val player = MediaPlayer().apply {
                setDataSource(filePath)
                prepare()
                setOnCompletionListener {
                    progressJob?.cancel()
                    _state.value = VoicePlaybackState(
                        activePath = filePath,
                        isPlaying = false,
                        positionMs = 0L,
                        durationMs = it.duration.toLong().coerceAtLeast(fallbackDurationMs)
                    )
                    runCatching { it.seekTo(0) }
                }
                start()
            }
            mediaPlayer = player
            val realDuration = player.duration.toLong().coerceAtLeast(fallbackDurationMs)
            _state.value = VoicePlaybackState(
                activePath = filePath,
                isPlaying = true,
                positionMs = 0L,
                durationMs = realDuration
            )
            startProgressTicker()
        }.onFailure {
            stop()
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

    fun stop() {
        progressJob?.cancel()
        progressJob = null
        runCatching { mediaPlayer?.stop() }
        runCatching { mediaPlayer?.release() }
        mediaPlayer = null
        _state.value = VoicePlaybackState()
    }
}
