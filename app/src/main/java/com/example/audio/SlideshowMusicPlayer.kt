package com.example.audio

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import android.media.MediaPlayer
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.io.File
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin

class SlideshowMusicPlayer(
    private val scope: CoroutineScope
) {
    private var mediaPlayer: MediaPlayer? = null
    private var synthJob: Job? = null

    private val _isPlaying = MutableStateFlow(false)
    val isPlaying: StateFlow<Boolean> = _isPlaying.asStateFlow()

    private val _isUsingCustomTrack = MutableStateFlow(false)
    val isUsingCustomTrack: StateFlow<Boolean> = _isUsingCustomTrack.asStateFlow()

    fun start(customAudioPath: String?) {
        stop()
        val hasValidCustom = !customAudioPath.isNullOrBlank() && File(customAudioPath).exists()
        if (hasValidCustom && customAudioPath != null) {
            val startedCustom = startCustomTrack(customAudioPath)
            if (startedCustom) return
        }
        startAmbientRomanticSynth()
    }

    private fun startCustomTrack(path: String): Boolean {
        return runCatching {
            val player = MediaPlayer().apply {
                setDataSource(path)
                isLooping = true
                setVolume(0.75f, 0.75f)
                prepare()
                start()
            }
            mediaPlayer = player
            _isUsingCustomTrack.value = true
            _isPlaying.value = true
            true
        }.getOrElse {
            false
        }
    }

    private fun startAmbientRomanticSynth() {
        _isUsingCustomTrack.value = false
        _isPlaying.value = true

        synthJob = scope.launch(Dispatchers.IO) {
            val sampleRate = 22_050
            val minBuffer = AudioTrack.getMinBufferSize(
                sampleRate,
                AudioFormat.CHANNEL_OUT_MONO,
                AudioFormat.ENCODING_PCM_16BIT
            ).coerceAtLeast(sampleRate / 2)

            val track = runCatching {
                AudioTrack.Builder()
                    .setAudioAttributes(
                        AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_MEDIA)
                            .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                            .build()
                    )
                    .setAudioFormat(
                        AudioFormat.Builder()
                            .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                            .setSampleRate(sampleRate)
                            .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                            .build()
                    )
                    .setBufferSizeInBytes(minBuffer)
                    .setTransferMode(AudioTrack.MODE_STREAM)
                    .build()
            }.getOrNull() ?: return@launch

            // Soft romantic piano-harp chord arpeggio (Fmaj7 -> G6 -> Em7 -> Am9)
            val chords = listOf(
                listOf(174.61, 220.00, 261.63, 329.63, 440.00), // Fmaj7
                listOf(196.00, 246.94, 293.66, 329.63, 493.88), // G6
                listOf(164.81, 246.94, 293.66, 392.00, 493.88), // Em7
                listOf(220.00, 261.63, 329.63, 392.00, 493.88)  // Am9
            )

            val samplesPerStep = (sampleRate * 0.48).toInt() // ~480ms per gentle arpeggio note
            val buffer = ShortArray(samplesPerStep)

            runCatching {
                track.play()
                var chordIndex = 0
                var noteIndex = 0
                val activeFreqs = mutableListOf<Pair<Double, Double>>() // freq to ageSec

                while (isActive && _isPlaying.value) {
                    val chord = chords[chordIndex % chords.size]
                    val newFreq = chord[noteIndex % chord.size]
                    activeFreqs.add(newFreq to 0.0)
                    if (activeFreqs.size > 6) {
                        activeFreqs.removeAt(0)
                    }

                    for (i in 0 until samplesPerStep) {
                        if (!isActive || !_isPlaying.value) break
                        val dt = 1.0 / sampleRate
                        var mix = 0.0
                        for (j in activeFreqs.indices) {
                            val (freq, age) = activeFreqs[j]
                            val newAge = age + dt
                            activeFreqs[j] = freq to newAge
                            val attack = (newAge / 0.035).coerceIn(0.0, 1.0)
                            val decay = exp(-newAge * 1.45)
                            val fundamental = sin(2.0 * PI * freq * newAge)
                            val softOvertone = 0.28 * sin(2.0 * PI * freq * 2.0 * newAge) * exp(-newAge * 2.8)
                            mix += (fundamental + softOvertone) * attack * decay
                        }
                        val scaled = (mix * 0.16 * Short.MAX_VALUE).toInt()
                            .coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt())
                        buffer[i] = scaled.toShort()
                    }

                    if (!isActive || !_isPlaying.value) break
                    track.write(buffer, 0, buffer.size)

                    noteIndex++
                    if (noteIndex % 5 == 0) {
                        chordIndex++
                    }
                }
            }

            runCatching {
                track.pause()
                track.flush()
                track.stop()
                track.release()
            }
        }
    }

    fun togglePlayPause(customAudioPath: String?) {
        if (_isPlaying.value) {
            stop()
        } else {
            start(customAudioPath)
        }
    }

    fun stop() {
        _isPlaying.value = false
        synthJob?.cancel()
        synthJob = null
        runCatching { mediaPlayer?.stop() }
        runCatching { mediaPlayer?.release() }
        mediaPlayer = null
    }
}
