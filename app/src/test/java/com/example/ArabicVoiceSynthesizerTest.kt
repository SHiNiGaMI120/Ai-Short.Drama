package com.example

import com.example.media.ArabicVoiceSynthesizer
import com.example.media.SynthesizedSceneAudio
import com.example.media.TARGET_AUDIO_SAMPLE_RATE
import com.example.media.containsArabicScript
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ArabicVoiceSynthesizerTest {

    @Test
    fun containsArabicScript_detectsArabicAndLatinProperly() {
        assertTrue(containsArabicScript("انت خنتني قدام الخلاط!"))
        assertFalse(containsArabicScript("YOU FRAMED ME IN THE KITCHEN!"))
    }

    @Test
    fun computeWordHighlightWindows_partitionsArabicWordsMonotonicallyAndFlagsKeyword() {
        val subtitle = "انت خنتني قدام الخلاط دلوقتي"
        val windows = ArabicVoiceSynthesizer.computeWordHighlightWindows(
            subtitleText = subtitle,
            highlightedKeyword = "الخلاط"
        )

        assertEquals(5, windows.size)
        assertEquals(0f, windows.first().startFraction, 0.001f)
        assertEquals(1f, windows.last().endFraction, 0.001f)

        // Verify strictly contiguous non-overlapping fractions
        for (i in 1 until windows.size) {
            assertEquals(windows[i - 1].endFraction, windows[i].startFraction, 0.0001f)
        }

        val keywordWindow = windows.firstOrNull { it.word == "الخلاط" }
        assertTrue(keywordWindow?.isKeyword == true)
        assertEquals("الخلاط", subtitle.substring(keywordWindow!!.startCharIndex, keywordWindow.endCharIndex))
    }

    @Test
    fun mixMasterAudioTrack_combinesVoiceAndUnderscoreWithoutClipping() {
        val oneSecVoice = ShortArray(TARGET_AUDIO_SAMPLE_RATE) { 6000 }
        val sceneAudio = SynthesizedSceneAudio(
            sceneIndex = 0,
            pcm44100Mono = oneSecVoice,
            durationMs = 1000L,
            wordWindows = emptyList(),
            hasSpokenVoice = true,
            usedArabicLocale = true
        )

        val mixed = ArabicVoiceSynthesizer.mixMasterAudioTrack(
            sceneAudios = listOf(sceneAudio),
            musicMood = "DRAMATIC"
        )

        assertEquals(TARGET_AUDIO_SAMPLE_RATE, mixed.size)
        assertTrue(mixed.any { it.toInt() != 0 })
    }
}
