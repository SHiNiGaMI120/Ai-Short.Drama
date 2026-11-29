package com.example.media

import android.content.Context
import android.os.Bundle
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import android.util.Log
import com.example.model.VideoProject
import com.example.model.VideoScene
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import java.io.File
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.coroutines.resume
import kotlin.math.PI
import kotlin.math.roundToInt
import kotlin.math.sin

private const val TAG = "ArabicVoiceSynthesizer"
const val TARGET_AUDIO_SAMPLE_RATE = 44100

data class WordHighlightWindow(
    val word: String,
    val startCharIndex: Int,
    val endCharIndex: Int,
    val startFraction: Float,
    val endFraction: Float,
    val isKeyword: Boolean
)

data class SynthesizedSceneAudio(
    val sceneIndex: Int,
    val pcm44100Mono: ShortArray,
    val durationMs: Long,
    val wordWindows: List<WordHighlightWindow>,
    val hasSpokenVoice: Boolean,
    val usedArabicLocale: Boolean
)

/**
 * 100% free on-device Arabic voice-over synthesizer backed by Android TextToSpeech.synthesizeToFile
 * plus a royalty-free procedural underscore bed mixed under the voice for real MP4 audio muxing.
 */
object ArabicVoiceSynthesizer {

    suspend fun synthesizeProjectScenes(
        context: Context,
        project: VideoProject,
        preferArabic: Boolean = true,
        onSceneProgress: (completed: Int, total: Int) -> Unit = { _, _ -> }
    ): List<SynthesizedSceneAudio> = withContext(Dispatchers.IO) {
        val tempDir = File(context.cacheDir, "tts_wavs").apply { mkdirs() }
        val scenes = project.scenes
        if (scenes.isEmpty()) return@withContext emptyList()

        val tts = initTts(context.applicationContext)
        val results = mutableListOf<SynthesizedSceneAudio>()

        try {
            val arabicReady = if (tts != null) {
                configureBestTtsLocale(tts, preferArabic = preferArabic)
            } else {
                false
            }

            scenes.forEachIndexed { idx, scene ->
                val wavFile = File(tempDir, "scene_${idx}_${System.currentTimeMillis()}.wav")
                val synthesizedPcm = if (tts != null && scene.voiceOverLine.isNotBlank()) {
                    val useArabicForScene = preferArabic || containsArabicScript(scene.voiceOverLine)
                    configureBestTtsLocale(tts, preferArabic = useArabicForScene)
                    applyCharacterVoice(tts, scene)

                    val ok = synthesizeSingleWav(tts, scene.voiceOverLine, wavFile, "synth_${idx}_${System.nanoTime()}")
                    if (ok && wavFile.exists() && wavFile.length() > 64L) {
                        parseWavToMono44100Pcm(wavFile)
                    } else {
                        null
                    }
                } else {
                    null
                }
                wavFile.delete()

                val hasVoice = synthesizedPcm != null && synthesizedPcm.isNotEmpty()
                val rawAudioDurationMs = if (hasVoice) {
                    (synthesizedPcm!!.size * 1000L) / TARGET_AUDIO_SAMPLE_RATE
                } else {
                    0L
                }

                // Match scene duration to actual Arabic voice duration + crisp 350ms breath pad
                val fallbackDurationMs = scene.durationSec.coerceIn(4L, 8L) * 1000L
                val targetDurationMs = if (hasVoice && rawAudioDurationMs >= 1200L) {
                    (rawAudioDurationMs + 350L).coerceIn(3200L, 12500L)
                } else {
                    fallbackDurationMs
                }

                val targetSampleCount = ((targetDurationMs * TARGET_AUDIO_SAMPLE_RATE) / 1000L).toInt()
                    .coerceAtLeast(TARGET_AUDIO_SAMPLE_RATE)
                val normalizedPcm = ShortArray(targetSampleCount)
                if (hasVoice && synthesizedPcm != null) {
                    val copyLen = minOf(synthesizedPcm.size, targetSampleCount)
                    System.arraycopy(synthesizedPcm, 0, normalizedPcm, 0, copyLen)
                }

                val wordWindows = computeWordHighlightWindows(
                    subtitleText = scene.onScreenText.ifBlank { scene.voiceOverLine },
                    highlightedKeyword = scene.highlightedKeyword
                )

                results.add(
                    SynthesizedSceneAudio(
                        sceneIndex = idx,
                        pcm44100Mono = normalizedPcm,
                        durationMs = targetDurationMs,
                        wordWindows = wordWindows,
                        hasSpokenVoice = hasVoice,
                        usedArabicLocale = arabicReady
                    )
                )
                onSceneProgress(idx + 1, scenes.size)
            }
        } finally {
            try {
                tts?.stop()
                tts?.shutdown()
            } catch (_: Exception) {
            }
        }

        results
    }

    /**
     * Mixes all scene voice-over tracks with a gentle 100% free procedural score
     * (ducked to 14% under speech so Arabic narration remains crisp and clear).
     */
    fun mixMasterAudioTrack(
        sceneAudios: List<SynthesizedSceneAudio>,
        musicMood: String
    ): ShortArray {
        val totalSamples = sceneAudios.sumOf { it.pcm44100Mono.size }
        if (totalSamples <= 0) return ShortArray(0)

        val master = ShortArray(totalSamples)
        val progression = when (musicMood) {
            "COMEDY" -> listOf(
                doubleArrayOf(261.63, 329.63, 392.00),
                doubleArrayOf(293.66, 349.23, 440.00),
                doubleArrayOf(329.63, 392.00, 493.88),
                doubleArrayOf(261.63, 329.63, 523.25)
            )
            "SUSPENSE" -> listOf(
                doubleArrayOf(185.00, 220.00, 277.18),
                doubleArrayOf(174.61, 207.65, 261.63),
                doubleArrayOf(196.00, 233.08, 293.66),
                doubleArrayOf(185.00, 220.00, 261.63)
            )
            "HEARTWARMING" -> listOf(
                doubleArrayOf(261.63, 329.63, 392.00),
                doubleArrayOf(220.00, 261.63, 329.63),
                doubleArrayOf(174.61, 220.00, 261.63),
                doubleArrayOf(196.00, 246.94, 293.66)
            )
            else -> listOf(
                doubleArrayOf(220.00, 261.63, 329.63),
                doubleArrayOf(174.61, 220.00, 261.63),
                doubleArrayOf(196.00, 246.94, 293.66),
                doubleArrayOf(164.81, 207.65, 246.94)
            )
        }

        val chordDurationSamples = (TARGET_AUDIO_SAMPLE_RATE * 1.6).toInt()
        var offset = 0
        sceneAudios.forEach { sceneAudio ->
            val src = sceneAudio.pcm44100Mono
            val bgGain = if (sceneAudio.hasSpokenVoice) 0.085 else 0.16
            for (i in src.indices) {
                val globalSample = offset + i
                val chord = progression[(globalSample / chordDurationSamples) % progression.size]
                val posInChord = (globalSample % chordDurationSamples).toDouble() / chordDurationSamples.toDouble()
                val env = when {
                    posInChord < 0.08 -> posInChord / 0.08
                    posInChord > 0.85 -> (1.0 - posInChord) / 0.15
                    else -> 1.0
                }
                val t = globalSample.toDouble() / TARGET_AUDIO_SAMPLE_RATE.toDouble()
                val pad = (
                    sin(2.0 * PI * chord[0] * t) * 0.45 +
                        sin(2.0 * PI * chord[1] * t) * 0.30 +
                        sin(2.0 * PI * chord[2] * t) * 0.25
                    ) * env * bgGain * Short.MAX_VALUE

                val voiceSample = src[i].toDouble() * 1.15
                val mixed = (voiceSample + pad)
                    .roundToInt()
                    .coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt())
                master[globalSample] = mixed.toShort()
            }
            offset += src.size
        }
        return master
    }

    fun computeWordHighlightWindows(
        subtitleText: String,
        highlightedKeyword: String
    ): List<WordHighlightWindow> {
        val trimmed = subtitleText.trim()
        if (trimmed.isEmpty()) return emptyList()

        val matches = Regex("\\S+").findAll(trimmed).toList()
        if (matches.isEmpty()) return emptyList()

        val keywordClean = highlightedKeyword.trim().lowercase()
        val weights = matches.map { m -> (m.value.length.coerceAtLeast(2) + 1).toFloat() }
        val totalWeight = weights.sum().coerceAtLeast(1f)

        var cursor = 0f
        return matches.mapIndexed { idx, match ->
            val startFrac = cursor / totalWeight
            cursor += weights[idx]
            val endFrac = cursor / totalWeight
            val cleanWord = match.value.trim('.', ',', '!', '?', '؟', '،', '"', '\'', '«', '»').lowercase()
            val isKw = keywordClean.isNotEmpty() && (cleanWord == keywordClean || cleanWord.contains(keywordClean))
            WordHighlightWindow(
                word = match.value,
                startCharIndex = match.range.first,
                endCharIndex = match.range.last + 1,
                startFraction = startFrac,
                endFraction = endFrac,
                isKeyword = isKw
            )
        }
    }

    private fun applyCharacterVoice(engine: TextToSpeech, scene: VideoScene) {
        val (defaultPitch, defaultRate) = when (scene.voiceProfile) {
            "TOMATO_DRAMATIC" -> 1.22f to 1.05f
            "ONION_TEARY" -> 1.32f to 0.94f
            "BROCCOLI_WISE" -> 0.80f to 0.93f
            "EXCITED_YOUTH" -> 1.16f to 1.10f
            "DEEP_MYSTERY" -> 0.76f to 0.90f
            else -> 1.0f to 1.02f
        }
        val pitch = if (scene.voicePitch in 0.65..1.55) scene.voicePitch.toFloat() else defaultPitch
        val rate = if (scene.voiceRate in 0.75..1.35) scene.voiceRate.toFloat() else defaultRate
        engine.setPitch(pitch)
        engine.setSpeechRate(rate)
    }

    private suspend fun initTts(appContext: Context): TextToSpeech? = withTimeoutOrNull(8_000L) {
        suspendCancellableCoroutine { cont ->
            var engineRef: TextToSpeech? = null
            engineRef = TextToSpeech(appContext) { status ->
                if (cont.isActive) {
                    if (status == TextToSpeech.SUCCESS) {
                        cont.resume(engineRef)
                    } else {
                        Log.w(TAG, "TTS init failed with status=$status")
                        cont.resume(null)
                    }
                }
            }
            cont.invokeOnCancellation {
                runCatching { engineRef?.shutdown() }
            }
        }
    }

    private suspend fun synthesizeSingleWav(
        engine: TextToSpeech,
        text: String,
        outFile: File,
        utteranceId: String
    ): Boolean = withTimeoutOrNull(15_000L) {
        suspendCancellableCoroutine { cont ->
            engine.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                override fun onStart(id: String?) = Unit
                override fun onDone(id: String?) {
                    if (id == utteranceId && cont.isActive) cont.resume(true)
                }

                @Deprecated("Deprecated in Java")
                override fun onError(id: String?) {
                    if (id == utteranceId && cont.isActive) cont.resume(false)
                }

                override fun onError(id: String?, errorCode: Int) {
                    if (id == utteranceId && cont.isActive) cont.resume(false)
                }
            })
            val params = Bundle().apply {
                putString(TextToSpeech.Engine.KEY_PARAM_UTTERANCE_ID, utteranceId)
            }
            val queued = engine.synthesizeToFile(text, params, outFile, utteranceId)
            if (queued != TextToSpeech.SUCCESS && cont.isActive) {
                cont.resume(false)
            }
        }
    } ?: false

    internal fun parseWavToMono44100Pcm(wavFile: File): ShortArray? {
        return runCatching {
            val bytes = wavFile.readBytes()
            if (bytes.size < 44) return null
            val bb = ByteBuffer.wrap(bytes).order(ByteOrder.LITTLE_ENDIAN)

            // Validate RIFF / WAVE header
            if (bytes[0].toInt().toChar() != 'R' || bytes[1].toInt().toChar() != 'I' ||
                bytes[2].toInt().toChar() != 'F' || bytes[3].toInt().toChar() != 'F'
            ) {
                return null
            }

            var sampleRate = 22050
            var numChannels = 1
            var bitsPerSample = 16
            var dataOffset = -1
            var dataSize = 0

            var pos = 12
            while (pos + 8 <= bytes.size) {
                val chunkId = String(bytes, pos, 4, Charsets.US_ASCII)
                val chunkSize = bb.getInt(pos + 4)
                val chunkDataStart = pos + 8
                when (chunkId) {
                    "fmt " -> {
                        if (chunkDataStart + 16 <= bytes.size) {
                            numChannels = bb.getShort(chunkDataStart + 2).toInt().coerceAtLeast(1)
                            sampleRate = bb.getInt(chunkDataStart + 4).coerceIn(8000, 96000)
                            bitsPerSample = bb.getShort(chunkDataStart + 14).toInt()
                        }
                    }
                    "data" -> {
                        dataOffset = chunkDataStart
                        dataSize = minOf(chunkSize, bytes.size - chunkDataStart).coerceAtLeast(0)
                        break
                    }
                }
                val step = 8 + chunkSize + (chunkSize and 1)
                if (step <= 0) break
                pos += step
            }

            if (dataOffset < 0 || dataSize <= 0 || bitsPerSample != 16) return null

            val frameBytes = numChannels * 2
            val frameCount = dataSize / frameBytes
            if (frameCount <= 0) return null

            val monoRaw = ShortArray(frameCount)
            for (i in 0 until frameCount) {
                val base = dataOffset + i * frameBytes
                if (numChannels == 1) {
                    monoRaw[i] = bb.getShort(base)
                } else {
                    var sum = 0
                    for (c in 0 until numChannels) {
                        sum += bb.getShort(base + c * 2).toInt()
                    }
                    monoRaw[i] = (sum / numChannels).toShort()
                }
            }

            if (sampleRate == TARGET_AUDIO_SAMPLE_RATE) {
                monoRaw
            } else {
                resampleLinear(monoRaw, sampleRate, TARGET_AUDIO_SAMPLE_RATE)
            }
        }.onFailure { err ->
            Log.w(TAG, "Failed to parse WAV PCM from ${wavFile.name}", err)
        }.getOrNull()
    }

    private fun resampleLinear(input: ShortArray, srcRate: Int, dstRate: Int): ShortArray {
        if (input.isEmpty() || srcRate == dstRate) return input
        val ratio = srcRate.toDouble() / dstRate.toDouble()
        val outLen = ((input.size.toDouble() / ratio).toInt()).coerceAtLeast(1)
        val out = ShortArray(outLen)
        val lastIdx = input.size - 1
        for (i in 0 until outLen) {
            val srcPos = i * ratio
            val idx0 = srcPos.toInt().coerceIn(0, lastIdx)
            val idx1 = (idx0 + 1).coerceIn(0, lastIdx)
            val frac = srcPos - idx0
            val sample = input[idx0] * (1.0 - frac) + input[idx1] * frac
            out[i] = sample.roundToInt().coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
        }
        return out
    }
}
