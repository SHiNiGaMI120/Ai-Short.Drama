package com.example.ai

import com.example.model.Niche

enum class TargetPlatform(
    val label: String,
    val shortLabel: String,
    val guidance: String,
    val platformList: List<String>
) {
    TIKTOK(
        label = "TikTok",
        shortLabel = "TikTok",
        guidance = "Optimize for TikTok: ultra-punchy 1.5s scroll-stop hook, conversational caption under 120 chars, 4-6 niche+trending hashtags, comment-bait CTA, seamless loop for rewatch boost.",
        platformList = listOf("TikTok")
    ),
    INSTAGRAM_REELS(
        label = "Instagram Reels",
        shortLabel = "Reels",
        guidance = "Optimize for Instagram Reels: polished cinematic 9:16 aesthetic, shareable relatable payoff ('Send this to...'), clean center-safe subtitles away from bottom caption overlay.",
        platformList = listOf("Instagram Reels")
    ),
    YOUTUBE_SHORTS(
        label = "YouTube Shorts",
        shortLabel = "Shorts",
        guidance = "Optimize for YouTube Shorts: strong curiosity title under 60 chars, clear narrative arc with high swipe-away defense in first 2s, crisp payoff that earns subscribe/comment.",
        platformList = listOf("YouTube Shorts")
    ),
    ALL_PLATFORMS(
        label = "All 3 Platforms",
        shortLabel = "All 3",
        guidance = "Cross-platform 9:16 optimization safe for TikTok, Instagram Reels, and YouTube Shorts simultaneously (center-safe bold captions, loopable cut, universal discovery hashtags).",
        platformList = listOf("TikTok", "Instagram Reels", "YouTube Shorts")
    )
}

enum class EmotionalTone(
    val label: String,
    val directive: String,
    val recommendedMood: String
) {
    DRAMATIC_BETRAYAL(
        label = "Dramatic",
        directive = "High-stakes soap-opera drama with over-the-top betrayal, expressive reactions, and a sharp comedic or emotional twist.",
        recommendedMood = "DRAMATIC"
    ),
    HILARIOUS_COMEDY(
        label = "Comedy",
        directive = "Snappy comedic timing, absurd escalating misunderstandings, expressive facial punchlines, and a laugh-out-loud payoff.",
        recommendedMood = "COMEDY"
    ),
    HEARTWARMING_TWIST(
        label = "Heartwarming",
        directive = "Warm emotional vulnerability that builds genuine empathy and lands on an uplifting, share-worthy twist ending.",
        recommendedMood = "HEARTWARMING"
    ),
    SUSPENSE_THRILLER(
        label = "Suspense",
        directive = "Tense thriller pacing, creeping mystery, micro-pauses before revelations, and a jaw-dropping final reveal.",
        recommendedMood = "SUSPENSE"
    ),
    RELATABLE_SHOCK(
        label = "Shock & Twist",
        directive = "Instant disbelief and curiosity gap, fast escalating stakes, and a surprise ending that forces immediate replays.",
        recommendedMood = "DRAMATIC"
    )
}

enum class HookStrategy(val label: String, val instruction: String) {
    PATTERN_INTERRUPT(
        label = "Pattern Interrupt",
        instruction = "Open mid-action in the first 1.5 seconds with an unexpected line or sudden visual disruption that breaks scrolling autopilot."
    ),
    CURIOSITY_GAP(
        label = "Curiosity Gap",
        instruction = "Pose an urgent unanswered question or forbidden secret in the first 2 seconds that can only be resolved at the final payoff."
    ),
    EMOTIONAL_CONFESSION(
        label = "Emotional Confession",
        instruction = "Start with a raw, vulnerable, or hilariously dramatic personal accusation right into the camera lens."
    ),
    VISUAL_SHOCK(
        label = "Visual Shock",
        instruction = "Lead with a high-contrast extreme close-up and bold 3-word on-screen text before explaining how the characters got there."
    )
}

enum class PacingPreset(val label: String, val wpmTarget: String, val cutCadence: String) {
    HYPER_CUT(
        label = "Hyper-Cut (2s beats)",
        wpmTarget = "165-185 WPM (snappy, zero filler)",
        cutCadence = "Visual change or camera punch-in every 2-3 seconds; remove all greetings and transitions."
    ),
    FAST_DRAMA(
        label = "Fast Drama (4s beats)",
        wpmTarget = "145-165 WPM (expressive comedic timing)",
        cutCadence = "Punchy 3-5 second dialogue turns with micro-pauses (0.3s) right before twist reveals."
    ),
    SUSPENSE_BUILD(
        label = "Suspense Build",
        wpmTarget = "130-150 WPM accelerating to 175 WPM at climax",
        cutCadence = "Deliberate slow push-in during setup, accelerating to rapid whip-cuts at the climax."
    )
}

data class PromptTemplateConfig(
    val targetPlatform: TargetPlatform = TargetPlatform.TIKTOK,
    val emotionalTone: EmotionalTone = EmotionalTone.DRAMATIC_BETRAYAL,
    val hookStrategy: HookStrategy = HookStrategy.PATTERN_INTERRUPT,
    val pacingPreset: PacingPreset = PacingPreset.FAST_DRAMA,
    val emotionalBeatsArc: String = "0-2s Shock Hook -> 3-12s Betrayal & Stakes -> 13-25s Escalating Tension -> 26-34s Unexpected Payoff -> 35-40s Seamless Loop Cut",
    val sceneVisualStyle: String = "Vertical 9:16 framing, expressive Pixar-grade character close-ups, dramatic rim lighting, shallow depth of field, explicit camera motion per shot, zero copyrighted clips."
)

object GeminiPromptTemplate {

    fun buildPrompt(
        niche: Niche,
        episodeNumber: Long,
        customTopic: String,
        targetDurationSec: Int,
        languageCode: String,
        config: PromptTemplateConfig
    ): String {
        val languageDirective = if (languageCode == "ar") {
            "Write title, hooks, voiceOverLine, onScreenText, highlightedKeyword, caption, and callToAction in natural, punchy Arabic (conversational viral reel tone). Keep visualCue, freeAssetSource, pacingCue, emotionalBeat, and voiceProfile in English."
        } else {
            "Write all dialogue, hooks, on-screen subtitles, and captions in natural, high-retention spoken English."
        }

        val topicLine = if (customTopic.isNotBlank()) {
            customTopic.trim()
        } else {
            "Invent a fresh, high-curiosity viral conflict that fits the niche premise."
        }

        return """
# SYSTEM ROLE
You are an elite short-form vertical video director, scriptwriter, and retention strategist specializing in 9:16 vertical video (${config.targetPlatform.label}, 30-60 seconds).

# PROJECT BRIEF
- Video Niche #${niche.slotIndex}: ${niche.name}
- Episode Number: #$episodeNumber
- Premise: ${niche.premise}
- Target Platform: ${config.targetPlatform.label}
- Platform Optimization: ${config.targetPlatform.guidance}
- Emotional Tone: ${config.emotionalTone.label} — ${config.emotionalTone.directive}
- Base Style: ${niche.toneStyle}
- Target Audience: ${niche.targetAudience}
- Story Twist / Seed Idea: $topicLine
- Target Runtime: $targetDurationSec seconds (strictly 4 to 6 scenes)

# 1. HOOK ENGINEERING (FIRST 0-2 SECONDS)
- Strategy: ${config.hookStrategy.label}
- Directive: ${config.hookStrategy.instruction}
- Deliver 1 primary scroll-stopping hook AND 2 distinct alternative hooks for A/B testing.
- Zero warm-up phrases ("Hey guys", "Today we will..."). Drop straight into conflict.

# 2. PACING & RETENTION RHYTHM
- Pacing Preset: ${config.pacingPreset.label}
- Speech Speed Target: ${config.pacingPreset.wpmTarget}
- Cut Cadence: ${config.pacingPreset.cutCadence}
- For every scene, fill `pacingCue` with exact timing, cut rhythm, and pause cues (e.g., "Fast push-in, 0.3s beat drop before punchline").

# 3. EMOTIONAL BEATS ARC
- Emotional Tone Target: ${config.emotionalTone.label} (Suggested score mood: ${config.emotionalTone.recommendedMood})
- Required Emotional Arc: ${config.emotionalBeatsArc}
- Every scene MUST advance the emotional state. Fill `emotionalBeat` with the exact feeling shift (e.g., "Panic & Betrayal", "Comic Denial", "Rising Dread", "Twist Relief").
- Final scene MUST bridge seamlessly back into Scene 1's opening line for an infinite rewatch loop (`loopEndingCue`).

# 4. SCENE DESCRIPTIONS & VISUAL DIRECTION (9:16 VERTICAL)
- Visual Spec: ${config.sceneVisualStyle}
- For every scene, provide:
  - `visualCue`: Concrete foreground subject, facial expression/body language, lighting color, and background action framed for 9:16 vertical mobile screens.
  - `shotType`: Specific camera framing & motion (Extreme Close-Up, Slow Push-In, Low-Angle Tilt, Whip Pan).
  - `freeAssetSource`: Legal 100% free asset query (Pexels/Pixabay CC0) or original AI art prompt—NO copyrighted movies, TV clips, or watermarked stock.

# 5. MULTI-CHARACTER VOICE & KINETIC SUBTITLES
- Use at least 2 distinct speaking characters with unique `voiceProfile`, `voicePitch` (0.72-1.45), and `voiceRate` (0.88-1.22).
- `onScreenText`: Maximum 4-8 punchy words synced to the voice-over line.
- `highlightedKeyword`: Single strongest emotional/power word inside `onScreenText` to highlight in yellow.

# 6. AUDIO, PACKAGING & OUTPUT CONTRACT
- Set `musicMood` to match the emotional tone (`${config.emotionalTone.recommendedMood}` preferred; allowed: `DRAMATIC`, `COMEDY`, `SUSPENSE`, `HEARTWARMING`), safe license (`musicLicense`), and per-scene free `sfxCue`.
- Include a high-CTR vertical `thumbnailConcept`, engaging `caption`, 5-8 `hashtags`, comment-driving `callToAction`, and `bestPostTime` tailored to ${config.targetPlatform.label}.
- Language Rule: $languageDirective
- Return strictly valid JSON matching the enforced Gemini `responseSchema`.
        """.trimIndent()
    }
}
