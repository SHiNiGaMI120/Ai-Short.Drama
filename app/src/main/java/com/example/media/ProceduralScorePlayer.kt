package com.example.media

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import android.util.Log
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin

private const val TAG = "ProceduralScorePlayer"
private const val SAMPLE_RATE = 22050

/**
 * Generates 100% free, zero-copyright background musical underscore on-device
 * using low-volume procedural synthesis ducked beneath character TTS voices.
 */
class ProceduralScorePlayer {
    private var playJob: Job? = null
    private var audioTrack: AudioTrack? = null

    fun start(scope: CoroutineScope, mood: String) {
        stop()
        playJob = scope.launch(Dispatchers.Default) {
            try {
                val minBuf = AudioTrack.getMinBufferSize(
                    SAMPLE_RATE,
                    AudioFormat.CHANNEL_OUT_MONO,
                    AudioFormat.ENCODING_PCM_16BIT
                ).coerceAtLeast(4096)

                val track = AudioTrack.Builder()
                    .setAudioAttributes(
                        AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_MEDIA)
                            .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                            .build()
                    )
                    .setAudioFormat(
                        AudioFormat.Builder()
                            .setSampleRate(SAMPLE_RATE)
                            .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                            .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                            .build()
                    )
                    .setBufferSizeInBytes(minBuf)
                    .setTransferMode(AudioTrack.MODE_STREAM)
                    .build()

                audioTrack = track
                track.play()

                val notes = when (mood) {
                    "COMEDY" -> doubleArrayOf(261.63, 329.63, 392.00, 329.63, 293.66, 349.23, 440.00, 392.00)
                    "SUSPENSE" -> doubleArrayOf(146.83, 155.56, 146.83, 138.59, 146.83, 174.61, 155.56, 138.59)
                    "HEARTWARMING" -> doubleArrayOf(220.00, 277.18, 329.63, 440.00, 246.94, 329.63, 369.99, 329.63)
                    else -> doubleArrayOf(196.00, 233.08, 293.66, 261.63, 174.61, 220.00, 261.63, 233.08) // DRAMATIC
                }

                val stepSamples = SAMPLE_RATE / 2 // 0.5s pulse per beat
                val buffer = ShortArray(stepSamples)
                var stepIndex = 0

                while (isActive) {
                    val freq = notes[stepIndex % notes.size]
                    val bassFreq = freq / 2.0
                    for (i in 0 until stepSamples) {
                        val t = i.toDouble() / SAMPLE_RATE
                        val env = exp(-t * 3.8)
                        val padEnv = 0.45 + 0.35 * sin(PI * t / 0.5)
                        val lead = sin(2.0 * PI * freq * t) * env * 0.42
                        val bass = sin(2.0 * PI * bassFreq * t) * padEnv * 0.38
                        // Subtle ducked volume so TTS stays crystal clear
                        val mixed = ((lead + bass) * 0.14 * Short.MAX_VALUE)
                            .toInt()
                            .coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt())
                        buffer[i] = mixed.toShort()
                    }
                    track.write(buffer, 0, buffer.size)
                    stepIndex++
                }
            } catch (e: Exception) {
                Log.w(TAG, "Procedural audio playback stopped: ${e.message}")
            }
        }
    }

    fun stop() {
        playJob?.cancel()
        playJob = null
        try {
            audioTrack?.pause()
            audioTrack?.flush()
            audioTrack?.stop()
            audioTrack?.release()
        } catch (_: Exception) {
        } finally {
            audioTrack = null
        }
    }
}
