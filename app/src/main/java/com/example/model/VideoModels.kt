package com.example.model

import androidx.annotation.Keep
import com.example.R
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.IgnoreExtraProperties

@Keep
@IgnoreExtraProperties
data class Niche(
    @DocumentId val id: String = "",
    val userId: String = "",
    val slotIndex: Long = 1L,
    val name: String = "",
    val premise: String = "",
    val toneStyle: String = "",
    val targetAudience: String = "",
    val languageCode: String = "en",
    val createdAt: Timestamp? = null,
    val updatedAt: Timestamp? = null
) {
    fun toCreateMap(ownerUid: String): Map<String, Any> = mapOf(
        "userId" to ownerUid,
        "slotIndex" to slotIndex.coerceIn(1L, 5L),
        "name" to name.trim().take(80).ifBlank { "Custom Niche" },
        "premise" to premise.trim().take(400).ifBlank { "Short emotional vertical stories." },
        "toneStyle" to toneStyle.trim().take(120).ifBlank { "Fast-paced emotional drama" },
        "targetAudience" to targetAudience.trim().take(120).ifBlank { "Short-form video viewers" },
        "languageCode" to if (languageCode == "ar") "ar" else "en",
        "createdAt" to FieldValue.serverTimestamp(),
        "updatedAt" to FieldValue.serverTimestamp()
    )
}

@Keep
@IgnoreExtraProperties
data class VideoScene(
    val sceneNumber: Long = 1L,
    val characterName: String = "Narrator",
    val voiceProfile: String = "NARRATOR_CRISP",
    val voicePitch: Double = 1.0,
    val voiceRate: Double = 1.0,
    val voiceOverLine: String = "",
    val onScreenText: String = "",
    val highlightedKeyword: String = "",
    val visualCue: String = "",
    val shotType: String = "Slow Zoom-In",
    val freeAssetSource: String = "Pexels CC0 / AI Frame",
    val sfxCue: String = "Soft Transition Whoosh (CC0)",
    val durationSec: Long = 8L,
    val bundledDrawableKey: String = "",
    val emotionalBeat: String = "Rising Tension",
    val pacingCue: String = "Fast 3s cut, crisp delivery"
) {
    fun toMap(): Map<String, Any> = mapOf(
        "sceneNumber" to sceneNumber.coerceIn(1L, 12L),
        "characterName" to characterName.trim().take(60).ifBlank { "Narrator" },
        "voiceProfile" to voiceProfile.trim().take(40).ifBlank { "NARRATOR_CRISP" },
        "voicePitch" to voicePitch.coerceIn(0.6, 1.6),
        "voiceRate" to voiceRate.coerceIn(0.75, 1.4),
        "voiceOverLine" to voiceOverLine.trim().take(320).ifBlank { "..." },
        "onScreenText" to onScreenText.trim().take(120).ifBlank { "..." },
        "highlightedKeyword" to highlightedKeyword.trim().take(40),
        "visualCue" to visualCue.trim().take(280).ifBlank { "Vertical 9:16 close-up shot" },
        "shotType" to shotType.trim().take(60).ifBlank { "Slow Zoom-In" },
        "freeAssetSource" to freeAssetSource.trim().take(140).ifBlank { "Free CC0 Stock / AI Art" },
        "sfxCue" to sfxCue.trim().take(120).ifBlank { "Subtle Riser (CC0)" },
        "durationSec" to durationSec.coerceIn(3L, 20L),
        "bundledDrawableKey" to bundledDrawableKey.trim().take(60),
        "emotionalBeat" to emotionalBeat.trim().take(80).ifBlank { "Rising Tension" },
        "pacingCue" to pacingCue.trim().take(140).ifBlank { "Fast 3s beat cut" }
    )
}

@Keep
@IgnoreExtraProperties
data class VideoProject(
    @DocumentId val id: String = "",
    val userId: String = "",
    val nicheId: String = "niche_1",
    val nicheName: String = "Fruit & Veggie Drama",
    val episodeNumber: Long = 1L,
    val title: String = "",
    val status: String = "DRAFT",
    val durationSeconds: Long = 40L,
    val languageCode: String = "en",
    val ideaAndAngle: String = "",
    val primaryHook: String = "",
    val altHooks: List<String> = emptyList(),
    val scenes: List<VideoScene> = emptyList(),
    val musicTrackName: String = "Midnight Kitchen Strings (Procedural CC0)",
    val musicLicense: String = "100% Free Original Synth — Zero Copyright",
    val musicMood: String = "DRAMATIC",
    val thumbnailConcept: String = "",
    val caption: String = "",
    val hashtags: List<String> = emptyList(),
    val callToAction: String = "",
    val loopEndingCue: String = "",
    val bestPostTime: String = "19:00 - 21:00 Local",
    val targetPlatforms: List<String> = listOf("TikTok", "Instagram Reels", "YouTube Shorts"),
    val scheduledSlot: String = "Day 1 · 19:00",
    val automationNotes: String = "",
    val createdAt: Timestamp? = null,
    val updatedAt: Timestamp? = null
) {
    fun toCreateMap(ownerUid: String): Map<String, Any> {
        val safeStatus = if (status in ALLOWED_STATUSES) status else "DRAFT"
        val safeMood = if (musicMood in ALLOWED_MOODS) musicMood else "DRAMATIC"
        val safeNicheId = nicheId.replace(Regex("[^a-zA-Z0-9_\\-]"), "_").take(128).ifBlank { "niche_1" }
        val safeScenes = scenes.ifEmpty {
            listOf(
                VideoScene(
                    sceneNumber = 1L,
                    characterName = "Narrator",
                    voiceOverLine = primaryHook.ifBlank { "Watch what happens next." },
                    onScreenText = primaryHook.take(60).ifBlank { "WATCH THIS" },
                    highlightedKeyword = "WATCH",
                    visualCue = "Close-up vertical opening frame",
                    durationSec = 10L
                )
            )
        }.take(12).map { it.toMap() }

        return mapOf(
            "userId" to ownerUid,
            "nicheId" to safeNicheId,
            "nicheName" to nicheName.trim().take(80).ifBlank { "Short Drama" },
            "episodeNumber" to episodeNumber.coerceIn(1L, 100L),
            "title" to title.trim().take(120).ifBlank { "Untitled Short" },
            "status" to safeStatus,
            "durationSeconds" to durationSeconds.coerceIn(15L, 90L),
            "languageCode" to if (languageCode == "ar") "ar" else "en",
            "ideaAndAngle" to ideaAndAngle.trim().take(1000).ifBlank { "High-retention short drama." },
            "primaryHook" to primaryHook.trim().take(260).ifBlank { "Wait until you see the ending!" },
            "altHooks" to altHooks.map { it.trim().take(260) }.filter { it.isNotBlank() }.take(4),
            "scenes" to safeScenes,
            "musicTrackName" to musicTrackName.trim().take(160).ifBlank { "Free Procedural Score (CC0)" },
            "musicLicense" to musicLicense.trim().take(160).ifBlank { "CC0 Royalty-Free Commercial License" },
            "musicMood" to safeMood,
            "thumbnailConcept" to thumbnailConcept.trim().take(500).ifBlank { "Expressive close-up with bold 3-word caption." },
            "caption" to caption.trim().take(800).ifBlank { "Did you expect that twist?" },
            "hashtags" to hashtags.map { it.trim().take(60) }.filter { it.isNotBlank() }.take(15),
            "callToAction" to callToAction.trim().take(200).ifBlank { "Comment what should happen in Part 2!" },
            "loopEndingCue" to loopEndingCue.trim().take(300).ifBlank { "Final line loops seamlessly into opening hook." },
            "bestPostTime" to bestPostTime.trim().take(120).ifBlank { "19:00 - 21:00 Local" },
            "targetPlatforms" to targetPlatforms.map { it.trim().take(40) }.filter { it.isNotBlank() }.take(5),
            "scheduledSlot" to scheduledSlot.trim().take(120),
            "automationNotes" to automationNotes.trim().take(600),
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp()
        )
    }

    companion object {
        val ALLOWED_STATUSES = setOf("SAMPLE", "DRAFT", "READY", "SCHEDULED", "PUBLISHED")
        val ALLOWED_MOODS = setOf("DRAMATIC", "COMEDY", "SUSPENSE", "HEARTWARMING")
    }
}

fun resolveBundledSceneDrawable(key: String): Int? = when (key) {
    "tomato_hook" -> R.drawable.img_tomato_hook_1795960885841
    "onion_confrontation" -> R.drawable.img_onion_confrontation_1795960888088
    "blender_climax" -> R.drawable.img_blender_climax_1795960887847
    "fridge_payoff" -> R.drawable.img_fridge_payoff_1795960889063
    else -> null
}

data class AutomationStep(
    val number: Int,
    val title: String,
    val freeTool: String,
    val simpleExplanation: String,
    val costLabel: String
)
