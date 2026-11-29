package com.example.ai

import android.graphics.Bitmap
import android.util.Log
import com.example.model.Niche
import com.example.model.VideoProject
import com.example.model.VideoScene
import com.google.firebase.Firebase
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.ImagePart
import com.google.firebase.ai.type.ResponseModality
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.generationConfig
import kotlinx.coroutines.withTimeout
import org.json.JSONObject

private const val TAG = "VideoAiGenerator"

class VideoAiGenerator {

    private val sceneSchema = Schema.obj(
        properties = mapOf(
            "sceneNumber" to Schema.integer(description = "1-based scene number"),
            "characterName" to Schema.string(description = "Speaking character name (e.g., Tommy Tomato, Olivia Onion, Narrator)"),
            "voiceProfile" to Schema.enumeration(
                values = listOf(
                    "TOMATO_DRAMATIC",
                    "ONION_TEARY",
                    "BROCCOLI_WISE",
                    "NARRATOR_CRISP",
                    "EXCITED_YOUTH",
                    "DEEP_MYSTERY"
                ),
                description = "Distinct free TTS character voice preset"
            ),
            "voicePitch" to Schema.double(description = "TTS pitch from 0.72 to 1.45"),
            "voiceRate" to Schema.double(description = "TTS speaking speed from 0.88 to 1.22"),
            "voiceOverLine" to Schema.string(description = "Spoken dialogue line for this character"),
            "onScreenText" to Schema.string(description = "Short punchy subtitle text (4-8 words max) in ALL CAPS or bold phrasing"),
            "highlightedKeyword" to Schema.string(description = "Single highest-impact word inside onScreenText to highlight in yellow"),
            "visualCue" to Schema.string(description = "Detailed 9:16 vertical visual description for AI artwork or free stock clip"),
            "shotType" to Schema.string(description = "Camera framing and movement (e.g. Fast Zoom-In, Extreme Close-Up, Whip Pan)"),
            "freeAssetSource" to Schema.string(description = "Free-license stock search query (Pexels/Pixabay CC0) or original AI frame prompt"),
            "sfxCue" to Schema.string(description = "Free royalty-free sound effect cue (e.g. Dramatic Gasp, Violin Stab, Record Scratch)"),
            "durationSec" to Schema.integer(description = "Scene length in seconds (5 to 12)"),
            "emotionalBeat" to Schema.string(description = "Specific emotional shift in this scene (e.g. Shock Hook, Betrayal Tension, Twist Payoff)"),
            "pacingCue" to Schema.string(description = "Editing rhythm, cut speed, and micro-pause direction for this scene")
        )
    )

    private val videoSchema = Schema.obj(
        properties = mapOf(
            "title" to Schema.string(description = "Catchy short episode title"),
            "ideaAndAngle" to Schema.string(description = "Deliverable 1: Viral concept and why this angle hooks viewers right now"),
            "primaryHook" to Schema.string(description = "Deliverable 2: Scroll-stopping first 2-second spoken hook"),
            "altHooks" to Schema.array(
                items = Schema.string(),
                description = "Exactly 2 strong alternative opening hooks"
            ),
            "scenes" to Schema.array(
                items = sceneSchema,
                description = "4 to 6 tight scenes forming a hook -> tension -> emotional/funny payoff -> loopable ending arc"
            ),
            "musicTrackName" to Schema.string(description = "Suggested royalty-free background track style"),
            "musicLicense" to Schema.string(description = "Free commercial license source (Pixabay CC0 / YouTube Audio Library / Procedural Synth)"),
            "musicMood" to Schema.enumeration(
                values = listOf("DRAMATIC", "COMEDY", "SUSPENSE", "HEARTWARMING"),
                description = "Score mood for built-in synth player"
            ),
            "thumbnailConcept" to Schema.string(description = "Deliverable 8: High-CTR vertical thumbnail frame and 3-word cover text"),
            "caption" to Schema.string(description = "Deliverable 8: Platform-ready engaging caption"),
            "hashtags" to Schema.array(
                items = Schema.string(),
                description = "5 to 8 relevant discovery hashtags starting with #"
            ),
            "callToAction" to Schema.string(description = "Deliverable 8: Comment or share prompt for viewers"),
            "loopEndingCue" to Schema.string(description = "How the final second loops back into the opening hook seamlessly"),
            "bestPostTime" to Schema.string(description = "Deliverable 9: Recommended peak posting window"),
            "automationNotes" to Schema.string(description = "Simple explanation of how to render and schedule this episode for free")
        )
    )

    private val scriptModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-3.8-flash",
            generationConfig = generationConfig {
                responseMimeType = "application/json"
                responseSchema = videoSchema
            }
        )
    }

    private val sceneImageModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-nano-banana-2.1",
            generationConfig = generationConfig {
                responseModalities = listOf(ResponseModality.IMAGE)
            }
        )
    }

    suspend fun generateEpisode(
        userId: String,
        niche: Niche,
        episodeNumber: Long,
        customTopic: String,
        targetDurationSec: Int,
        languageCode: String,
        promptConfig: PromptTemplateConfig = PromptTemplateConfig()
    ): VideoProject {
        val prompt = GeminiPromptTemplate.buildPrompt(
            niche = niche,
            episodeNumber = episodeNumber,
            customTopic = customTopic,
            targetDurationSec = targetDurationSec,
            languageCode = languageCode,
            config = promptConfig
        )

        val response = withTimeout(60_000L) {
            scriptModel.generateContent(prompt)
        }
        val rawJson = response.text
            ?: throw IllegalStateException("Gemini returned an empty response.")

        return parseEpisodeJson(
            rawJson = rawJson,
            userId = userId,
            niche = niche,
            episodeNumber = episodeNumber,
            targetDurationSec = targetDurationSec,
            languageCode = languageCode,
            promptConfig = promptConfig
        )
    }

    suspend fun generateSceneArtwork(
        nicheName: String,
        scene: VideoScene
    ): Bitmap {
        val prompt = buildString {
            append("Vibrant vertical 9:16 stylized 3D Pixar-inspired cinematic movie still for short-form video niche '$nicheName'. ")
            append("Scene: ${scene.visualCue}. ")
            append("Shot framing: ${scene.shotType}. ")
            append("Expressive lighting, rich color grading, shallow depth of field, NO text, NO captions, NO watermarks.")
        }

        val response = withTimeout(60_000L) {
            sceneImageModel.generateContent(prompt)
        }
        val imagePart = response.candidates.firstOrNull()
            ?.content?.parts?.filterIsInstance<ImagePart>()
            ?.firstOrNull()

        return imagePart?.image
            ?: throw IllegalStateException("No scene image was returned by the model.")
    }

    private val arabicAdaptSchema = Schema.obj(
        properties = mapOf(
            "primaryHook" to Schema.string(description = "Punchy scroll-stopping Arabic opening hook"),
            "scenes" to Schema.array(
                items = Schema.obj(
                    properties = mapOf(
                        "sceneNumber" to Schema.integer(description = "Matching 1-based scene number"),
                        "voiceOverLine" to Schema.string(description = "Natural, expressive spoken Arabic voice-over line"),
                        "onScreenText" to Schema.string(description = "Short punchy Arabic subtitle (4-8 words max) synced to the voice-over"),
                        "highlightedKeyword" to Schema.string(description = "Single highest-impact Arabic word taken verbatim from onScreenText")
                    )
                ),
                description = "Arabic adaptation for every scene in exact order"
            )
        )
    )

    private val arabicAdaptModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-3.8-flash",
            generationConfig = generationConfig {
                responseMimeType = "application/json"
                responseSchema = arabicAdaptSchema
            }
        )
    }

    suspend fun adaptScenesToArabic(project: VideoProject): Pair<String, List<VideoScene>> {
        val arabicRegex = Regex("[\\u0600-\\u06FF]")
        val alreadyArabic = project.scenes.isNotEmpty() && project.scenes.all {
            arabicRegex.containsMatchIn(it.voiceOverLine) && arabicRegex.containsMatchIn(it.onScreenText)
        }
        if (alreadyArabic) {
            return project.primaryHook to project.scenes
        }

        val scenesSummary = project.scenes.joinToString("\n") { s ->
            "Scene ${s.sceneNumber} (${s.characterName}, beat=${s.emotionalBeat}): VO=\"${s.voiceOverLine}\" | Subtitle=\"${s.onScreenText}\" | Keyword=\"${s.highlightedKeyword}\""
        }
        val prompt = """
            You are an expert Arabic short-form vertical video script adapter for TikTok, Instagram Reels, and YouTube Shorts.
            Adapt the following short-form video into natural, expressive, dramatic spoken Arabic (Modern/Egyptian viral reel style, easy for Arabic TTS to pronounce clearly, NO English words, NO emojis).
            Keep the exact same number of scenes (${project.scenes.size}) and exact emotional punch.
            Make sure `highlightedKeyword` appears verbatim inside `onScreenText`.

            Title: ${project.title}
            Niche: ${project.nicheName}
            Primary Hook: ${project.primaryHook}
            Scenes:
            $scenesSummary

            Return strictly valid JSON matching the schema.
        """.trimIndent()

        val response = withTimeout(60_000L) {
            arabicAdaptModel.generateContent(prompt)
        }
        val rawJson = response.text
            ?: throw IllegalStateException("Gemini returned an empty Arabic adaptation response.")
        val json = JSONObject(rawJson)
        val arabicHook = json.optString("primaryHook", project.primaryHook).trim()
            .ifBlank { project.primaryHook }
        val scenesArr = json.optJSONArray("scenes")
            ?: throw IllegalStateException("Arabic adaptation returned no scenes.")

        val adaptedByNumber = mutableMapOf<Long, JSONObject>()
        for (i in 0 until scenesArr.length()) {
            val obj = scenesArr.optJSONObject(i) ?: continue
            val num = obj.optLong("sceneNumber", (i + 1).toLong())
            adaptedByNumber[num] = obj
        }

        val updatedScenes = project.scenes.mapIndexed { idx, original ->
            val obj = adaptedByNumber[original.sceneNumber] ?: scenesArr.optJSONObject(idx)
            if (obj != null) {
                val vo = obj.optString("voiceOverLine", original.voiceOverLine).trim()
                    .ifBlank { original.voiceOverLine }
                val sub = obj.optString("onScreenText", original.onScreenText).trim()
                    .ifBlank { vo.split(" ").take(6).joinToString(" ") }
                val kw = obj.optString("highlightedKeyword", original.highlightedKeyword).trim()
                    .ifBlank { sub.split(" ").lastOrNull().orEmpty() }
                original.copy(
                    voiceOverLine = vo,
                    onScreenText = sub,
                    highlightedKeyword = kw
                )
            } else {
                original
            }
        }

        return arabicHook to updatedScenes
    }

    private fun parseEpisodeJson(
        rawJson: String,
        userId: String,
        niche: Niche,
        episodeNumber: Long,
        targetDurationSec: Int,
        languageCode: String,
        promptConfig: PromptTemplateConfig
    ): VideoProject {
        val json = JSONObject(rawJson)

        val altHooksArray = json.optJSONArray("altHooks")
        val altHooks = buildList {
            if (altHooksArray != null) {
                for (i in 0 until altHooksArray.length()) {
                    val h = altHooksArray.optString(i).trim()
                    if (h.isNotEmpty()) add(h)
                }
            }
        }.take(4)

        val hashtagsArray = json.optJSONArray("hashtags")
        val hashtags = buildList {
            if (hashtagsArray != null) {
                for (i in 0 until hashtagsArray.length()) {
                    val tag = hashtagsArray.optString(i).trim()
                    if (tag.isNotEmpty()) add(if (tag.startsWith("#")) tag else "#$tag")
                }
            }
        }.take(15)

        val scenesArray = json.optJSONArray("scenes")
        val parsedScenes = buildList {
            if (scenesArray != null) {
                for (i in 0 until scenesArray.length()) {
                    val obj = scenesArray.optJSONObject(i) ?: continue
                    add(
                        VideoScene(
                            sceneNumber = obj.optLong("sceneNumber", (i + 1).toLong()),
                            characterName = obj.optString("characterName", "Character ${i + 1}"),
                            voiceProfile = obj.optString("voiceProfile", "NARRATOR_CRISP"),
                            voicePitch = obj.optDouble("voicePitch", 1.0),
                            voiceRate = obj.optDouble("voiceRate", 1.02),
                            voiceOverLine = obj.optString("voiceOverLine", ""),
                            onScreenText = obj.optString("onScreenText", ""),
                            highlightedKeyword = obj.optString("highlightedKeyword", ""),
                            visualCue = obj.optString("visualCue", ""),
                            shotType = obj.optString("shotType", "Slow Zoom-In"),
                            freeAssetSource = obj.optString("freeAssetSource", "Pexels CC0 / AI Frame"),
                            sfxCue = obj.optString("sfxCue", "Soft Transition Whoosh (CC0)"),
                            durationSec = obj.optLong("durationSec", 8L).coerceIn(4L, 16L),
                            bundledDrawableKey = "",
                            emotionalBeat = obj.optString("emotionalBeat", "Escalating Tension"),
                            pacingCue = obj.optString("pacingCue", "Fast 3s beat cut, tight delivery")
                        )
                    )
                }
            }
        }

        if (parsedScenes.isEmpty()) {
            Log.w(TAG, "AI returned zero scenes; throwing parse error.")
            throw IllegalStateException("Generated script did not contain scene lines. Please try again.")
        }

        val totalSec = parsedScenes.sumOf { it.durationSec }.coerceIn(15L, 90L)
        val daySlot = ((niche.slotIndex - 1) * 2 + episodeNumber).coerceIn(1L, 14L)

        return VideoProject(
            userId = userId,
            nicheId = niche.id.ifBlank { "niche_${niche.slotIndex}" },
            nicheName = niche.name,
            episodeNumber = episodeNumber,
            title = json.optString("title", "${niche.name} Ep $episodeNumber"),
            status = "READY",
            durationSeconds = totalSec.takeIf { it > 0 } ?: targetDurationSec.toLong(),
            languageCode = languageCode,
            ideaAndAngle = json.optString("ideaAndAngle", ""),
            primaryHook = json.optString("primaryHook", parsedScenes.first().voiceOverLine),
            altHooks = altHooks,
            scenes = parsedScenes,
            musicTrackName = json.optString("musicTrackName", "Free Procedural Score (CC0)"),
            musicLicense = json.optString("musicLicense", "100% Free Royalty-Free Commercial License"),
            musicMood = json.optString("musicMood", promptConfig.emotionalTone.recommendedMood),
            thumbnailConcept = json.optString("thumbnailConcept", ""),
            caption = json.optString("caption", ""),
            hashtags = hashtags,
            callToAction = json.optString("callToAction", ""),
            loopEndingCue = json.optString("loopEndingCue", ""),
            bestPostTime = json.optString("bestPostTime", "19:30 - 21:00 Local"),
            targetPlatforms = promptConfig.targetPlatform.platformList,
            scheduledSlot = "Day $daySlot · 19:30",
            automationNotes = json.optString(
                "automationNotes",
                "Render free 9:16 MP4 inside ShortCraft or schedule via GitHub Actions + Edge-TTS + FFmpeg."
            )
        )
    }
}
