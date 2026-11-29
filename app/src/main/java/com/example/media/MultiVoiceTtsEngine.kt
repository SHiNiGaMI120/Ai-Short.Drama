package com.example.media

import android.content.Context
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import android.util.Log
import com.example.model.VideoScene
import java.util.Locale

private const val TAG = "MultiVoiceTtsEngine"
private val ARABIC_REGEX = Regex("[\\u0600-\\u06FF]")

fun containsArabicScript(text: String): Boolean = ARABIC_REGEX.containsMatchIn(text)

fun configureBestTtsLocale(engine: TextToSpeech, preferArabic: Boolean): Boolean {
    if (preferArabic) {
        val arabicLocales = listOf(
            Locale.forLanguageTag("ar-EG"),
            Locale.forLanguageTag("ar-SA"),
            Locale.forLanguageTag("ar-AE"),
            Locale.forLanguageTag("ar")
        )
        for (loc in arabicLocales) {
            val res = engine.setLanguage(loc)
            if (res != TextToSpeech.LANG_MISSING_DATA && res != TextToSpeech.LANG_NOT_SUPPORTED) {
                return true
            }
        }
        val arabicVoice = runCatching {
            engine.voices?.firstOrNull { it.locale?.language?.equals("ar", ignoreCase = true) == true }
        }.getOrNull()
        if (arabicVoice != null) {
            engine.voice = arabicVoice
            return true
        }
        Log.w(TAG, "Arabic TTS voice not installed on device; falling back to default locale.")
        engine.setLanguage(Locale.US)
        return false
    } else {
        engine.setLanguage(Locale.US)
        return true
    }
}

class MultiVoiceTtsEngine(context: Context) {
    private var tts: TextToSpeech? = null
    private var isReady: Boolean = false
    private var activeOnDone: (() -> Unit)? = null
    private var activeOnWordRange: ((Int, Int) -> Unit)? = null

    init {
        tts = TextToSpeech(context.applicationContext) { status ->
            isReady = status == TextToSpeech.SUCCESS
            if (!isReady) {
                Log.w(TAG, "Android TextToSpeech initialization status: $status")
            }
        }.apply {
            setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                override fun onStart(utteranceId: String?) = Unit

                override fun onDone(utteranceId: String?) {
                    activeOnDone?.invoke()
                }

                @Deprecated("Deprecated in Java")
                override fun onError(utteranceId: String?) {
                    activeOnDone?.invoke()
                }

                override fun onRangeStart(utteranceId: String?, start: Int, end: Int, frame: Int) {
                    activeOnWordRange?.invoke(start, end)
                }
            })
        }
    }

    fun speakScene(
        scene: VideoScene,
        languageCode: String,
        onWordRange: (Int, Int) -> Unit,
        onFinished: () -> Unit
    ): Boolean {
        val engine = tts
        if (!isReady || engine == null) return false

        activeOnWordRange = onWordRange
        activeOnDone = onFinished

        val useArabic = languageCode == "ar" || containsArabicScript(scene.voiceOverLine)
        configureBestTtsLocale(engine, preferArabic = useArabic)

        val (defaultPitch, defaultRate) = when (scene.voiceProfile) {
            "TOMATO_DRAMATIC" -> 1.24f to 1.06f
            "ONION_TEARY" -> 1.36f to 0.94f
            "BROCCOLI_WISE" -> 0.78f to 0.92f
            "EXCITED_YOUTH" -> 1.18f to 1.12f
            "DEEP_MYSTERY" -> 0.74f to 0.88f
            else -> 1.0f to 1.02f
        }

        val pitch = if (scene.voicePitch in 0.65..1.55) scene.voicePitch.toFloat() else defaultPitch
        val rate = if (scene.voiceRate in 0.75..1.35) scene.voiceRate.toFloat() else defaultRate

        engine.setPitch(pitch)
        engine.setSpeechRate(rate)

        val utteranceId = "scene_${scene.sceneNumber}_${System.currentTimeMillis()}"
        engine.speak(scene.voiceOverLine, TextToSpeech.QUEUE_FLUSH, null, utteranceId)
        return true
    }

    fun stop() {
        activeOnDone = null
        activeOnWordRange = null
        tts?.stop()
    }

    fun release() {
        stop()
        tts?.shutdown()
        tts = null
    }
}
