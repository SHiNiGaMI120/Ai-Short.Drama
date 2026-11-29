package com.example.model

object PilotStarterData {

    fun defaultNiches(userId: String): List<Pair<String, Niche>> = listOf(
        "niche_1" to Niche(
            id = "niche_1",
            userId = userId,
            slotIndex = 1L,
            name = "Fruit & Veggie Drama",
            premise = "Talking fruits and vegetables with expressive faces acting out funny, emotional 35-50s kitchen soap-opera stories with a twist ending.",
            toneStyle = "Fast-paced emotional comedy-drama, Pixar-style expressiveness",
            targetAudience = "All-ages short-form comedy & animated story lovers",
            languageCode = "en"
        ),
        "niche_2" to Niche(
            id = "niche_2",
            userId = userId,
            slotIndex = 2L,
            name = "Secret Life of Objects",
            premise = "Everyday items (a lonely left sock, exhausted alarm clock, jealous Wi-Fi router) revealing hilarious emotional confessions after humans leave the room.",
            toneStyle = "Relatable mockumentary drama with punchy comic timing",
            targetAudience = "Gen-Z & millennial comedy scrollers",
            languageCode = "en"
        ),
        "niche_3" to Niche(
            id = "niche_3",
            userId = userId,
            slotIndex = 3L,
            name = "60-Second History Twists",
            premise = "True forgotten turning points in history told like a tense thriller where one tiny mistake changed the world.",
            toneStyle = "High-stakes suspense narration with dramatic reveal",
            targetAudience = "Curiosity, edutainment & storytelling viewers",
            languageCode = "en"
        ),
        "niche_4" to Niche(
            id = "niche_4",
            userId = userId,
            slotIndex = 4L,
            name = "Street Psychology Facts",
            premise = "Everyday human habits and social mind tricks acted out as rapid 2-character mini-scenes that make viewers tag friends.",
            toneStyle = "Sharp, relatable, aha-moment pacing",
            targetAudience = "Self-improvement & social psychology audiences",
            languageCode = "en"
        ),
        "niche_5" to Niche(
            id = "niche_5",
            userId = userId,
            slotIndex = 5L,
            name = "Cozy Sci-Fi Dilemmas",
            premise = "Mini emotional stories set 10 years in the future where a smart home gadget tries to protect its human in an unexpectedly funny way.",
            toneStyle = "Heartwarming sci-fi tension with wholesome payoff",
            targetAudience = "Tech, sci-fi & emotional story viewers",
            languageCode = "en"
        )
    )

    fun finishedSampleVideo(userId: String): Pair<String, VideoProject> = "sample_ep1_fruit_drama" to VideoProject(
        id = "sample_ep1_fruit_drama",
        userId = userId,
        nicheId = "niche_1",
        nicheName = "Fruit & Veggie Drama",
        episodeNumber = 1L,
        title = "The Betrayal on Shelf 3",
        status = "SAMPLE",
        durationSeconds = 36L,
        languageCode = "en",
        ideaAndAngle = "Talking kitchen produce triggers instant visual curiosity in the first 0.5 seconds. Combining soap-opera betrayal stakes with a relatable late-night snack twist drives massive completion rates, comments ('Team Onion!'), and seamless loop rewatches across TikTok, Reels, and Shorts.",
        primaryHook = "Wait... you promised we were going to the salad bowl, NOT the blender!",
        altHooks = listOf(
            "Never trust a purple onion who swears he isn't crying.",
            "At 11:59 PM, Shelf 3 found out who the real traitor was."
        ),
        scenes = listOf(
            VideoScene(
                sceneNumber = 1L,
                characterName = "Tommy Tomato",
                voiceProfile = "TOMATO_DRAMATIC",
                voicePitch = 1.24,
                voiceRate = 1.06,
                voiceOverLine = "Wait... you promised we were going to the salad bowl! Why is the chef knife out at midnight?!",
                onScreenText = "WHY IS THE KNIFE OUT AT MIDNIGHT?!",
                highlightedKeyword = "KNIFE",
                visualCue = "Extreme close-up of Tommy Tomato gasping on a wooden cutting board under a harsh kitchen spotlight.",
                shotType = "Fast Zoom-In + Subtle Shake",
                freeAssetSource = "Bundled 9:16 Sample Art (Original Zero-Copyright Asset)",
                sfxCue = "Suspense Violin Stab + Knife Scrape (Pixabay CC0)",
                durationSec = 8L,
                bundledDrawableKey = "tomato_hook",
                emotionalBeat = "0-2s Shock & Panic Hook",
                pacingCue = "Instant cold-open on gasp, fast 1.5s zoom-in, zero intro"
            ),
            VideoScene(
                sceneNumber = 2L,
                characterName = "Olivia Onion",
                voiceProfile = "ONION_TEARY",
                voicePitch = 1.38,
                voiceRate = 0.96,
                voiceOverLine = "Don't look at me, Tommy! I'm literally crying right now because you told the fridge I had too many layers!",
                onScreenText = "I'M CRYING BECAUSE YOU BETRAYED ME!",
                highlightedKeyword = "BETRAYED",
                visualCue = "Crying purple onion confronting a sweating red tomato on the twilight marble counter.",
                shotType = "Dramatic Two-Shot Push",
                freeAssetSource = "Bundled 9:16 Sample Art (Original Zero-Copyright Asset)",
                sfxCue = "Soap Opera Gasp + Soft Piano Chord (CC0)",
                durationSec = 9L,
                bundledDrawableKey = "onion_confrontation",
                emotionalBeat = "Dramatic Betrayal & Comic Tears",
                pacingCue = "Snap cut on accusation, 0.3s beat pause after 'crying right now'"
            ),
            VideoScene(
                sceneNumber = 3L,
                characterName = "Detective Broccoli",
                voiceProfile = "BROCCOLI_WISE",
                voicePitch = 0.78,
                voiceRate = 0.92,
                voiceOverLine = "Hold everything! Look up at that glowing blender. Nobody is making salsa tonight... the human wants a midnight smoothie!",
                onScreenText = "THE HUMAN WANTS A MIDNIGHT SMOOTHIE!",
                highlightedKeyword = "SMOOTHIE",
                visualCue = "Detective Broccoli with a magnifying glass and wide-eyed Tomato staring up at a towering glowing glass blender.",
                shotType = "Low-Angle Dramatic Tilt",
                freeAssetSource = "Bundled 9:16 Sample Art (Original Zero-Copyright Asset)",
                sfxCue = "Deep Bass Riser + Blender Hum (CC0)",
                durationSec = 10L,
                bundledDrawableKey = "blender_climax",
                emotionalBeat = "Rising Dread & Plot Reveal",
                pacingCue = "Slow dramatic tilt upward, drop music 0.4s before 'midnight smoothie'"
            ),
            VideoScene(
                sceneNumber = 4L,
                characterName = "Tommy Tomato",
                voiceProfile = "TOMATO_DRAMATIC",
                voicePitch = 1.28,
                voiceRate = 1.12,
                voiceOverLine = "Wait—nobody puts broccoli or onion in a berry smoothie! Run back to Shelf 3 before he realizes I'm technically a fruit... wait!",
                onScreenText = "I'M TECHNICALLY A FRUIT... WAIT!!",
                highlightedKeyword = "FRUIT",
                visualCue = "Tomato, Onion, and Broccoli cheering at the open glowing refrigerator door before Tommy freezes in realization.",
                shotType = "Warm Pull-Back + Loop Cut",
                freeAssetSource = "Bundled 9:16 Sample Art (Original Zero-Copyright Asset)",
                sfxCue = "Triumphant Chime + Record Scratch Loop (CC0)",
                durationSec = 9L,
                bundledDrawableKey = "fridge_payoff",
                emotionalBeat = "Relief -> Comedic Twist Payoff -> Loop",
                pacingCue = "Fast celebratory energy, hard record-scratch freeze right into Scene 1 loop"
            )
        ),
        musicTrackName = "Midnight Kitchen Strings (Built-in Procedural CC0)",
        musicLicense = "100% Free Original On-Device Synth — Safe for Monetization",
        musicMood = "DRAMATIC",
        thumbnailConcept = "Tight 9:16 frame of gasping red Tomato next to glowing blender with huge yellow Anton text: 'HE'S A FRUIT?!'",
        caption = "Tommy forgot the #1 rule of the kitchen: tomatoes are technically fruit! Watch until the fridge twist.",
        hashtags = listOf("#FruitDrama", "#TalkingVeggies", "#ShortStory", "#TikTokDrama", "#YouTubeShorts", "#ReelsComedy"),
        callToAction = "Comment which fruit or veggie should star in Episode 2!",
        loopEndingCue = "Tommy shouts '...wait!' right into Scene 1's 'Wait... you promised!' for a seamless infinite loop.",
        bestPostTime = "19:30 - 21:00 Local (Evening Peak)",
        targetPlatforms = listOf("TikTok", "Instagram Reels", "YouTube Shorts"),
        scheduledSlot = "Day 1 · 19:30 (Pilot Launch)",
        automationNotes = "Preview & export watermark-free 9:16 MP4 directly inside ShortCraft, or trigger the free GitHub Actions / Oracle Cloud cron workflow."
    )

    val freePipelineSteps: List<AutomationStep> = listOf(
        AutomationStep(
            number = 1,
            title = "AI Script, Hooks & Shot List",
            freeTool = "Gemini 3.8 Flash (Firebase AI Logic / Free Tier)",
            simpleExplanation = "Every day the pipeline asks Gemini to write a 35–55s story with a 2-second hook, 2 backup hooks, character lines, highlighted subtitle keywords, and captions.",
            costLabel = "$0 Free"
        ),
        AutomationStep(
            number = 2,
            title = "Multi-Character Natural Voice-Over",
            freeTool = "Android Free TTS (On-Device) or Microsoft Edge-TTS / Kokoro-82M (Server)",
            simpleExplanation = "Each character gets a unique voice, pitch, and speaking speed (e.g., dramatic high voice for Tomato, deep voice for Broccoli) with zero API bills or character caps.",
            costLabel = "$0 Unlimited"
        ),
        AutomationStep(
            number = 3,
            title = "Legal Visuals & Free Stock Footage",
            freeTool = "Pexels API + Pixabay API (CC0) + AI Generated 9:16 Scenes",
            simpleExplanation = "The script's visual cues automatically fetch license-safe vertical clips from Pexels/Pixabay or render original character artwork—no copyrighted movie clips ever.",
            costLabel = "$0 Legal CC0"
        ),
        AutomationStep(
            number = 4,
            title = "Auto-Editing & Kinetic Subtitles",
            freeTool = "FFmpeg + Faster-Whisper (Server) / MediaCodec (Android)",
            simpleExplanation = "Audio and visuals are stitched at 1080x1920 (9:16), Ken Burns motion is added, Whisper syncs every word, and bold yellow-highlight subtitles are burned in with zero watermark.",
            costLabel = "$0 Open Source"
        ),
        AutomationStep(
            number = 5,
            title = "Free Background Music & SFX",
            freeTool = "Procedural Synth (In-App) + Pixabay Audio / YouTube Audio Library",
            simpleExplanation = "Music plays quietly at -22 dB under voices with automatic ducking, using 100% royalty-free tracks cleared for TikTok, Reels, and YouTube monetization.",
            costLabel = "$0 Safe License"
        ),
        AutomationStep(
            number = 6,
            title = "Free Unlimited Cloud Automation",
            freeTool = "Oracle Cloud Always Free ARM VM (4 vCPU / 24GB RAM) or GitHub Actions Cron",
            simpleExplanation = "Run the Python + FFmpeg worker 24/7 on a free Oracle Cloud Ampere VM (unlimited renders) or scheduled GitHub Actions, then publish via official YouTube Data API v3, Meta Graph API, and TikTok Content Posting API.",
            costLabel = "$0 Forever"
        )
    )

    fun buildFreeServerWorkflowYaml(niches: List<Niche>): String {
        val nicheList = niches.ifEmpty { defaultNiches("demo").map { it.second } }
            .sortedBy { it.slotIndex }
            .joinToString("\n") { "          - \"${it.slotIndex}: ${it.name.replace("\"", "'")}\"" }

        return """
# .github/workflows/shortcraft_autopilot.yml
# 100% Free Automated 9:16 Video Pipeline (Zero Watermarks, Zero Paid Tools)
name: ShortCraft Free Autopilot

on:
  schedule:
    # Runs daily at 16:00 UTC (renders before 19:00 peak posting slot)
    - cron: '0 16 * * *'
  workflow_dispatch:

jobs:
  produce-and-publish:
    runs-on: ubuntu-latest
    steps:
      - uses: actions/checkout@v4

      - name: Install FFmpeg & Free Python Stack
        run: |
          sudo apt-get update && sudo apt-get install -y ffmpeg
          pip install edge-tts faster-whisper requests google-genai google-api-python-client

      - name: Generate Script, Multi-Voice Audio & 9:16 MP4
        env:
          PEXELS_API_KEY: ${'$'}{{ secrets.PEXELS_API_KEY }}
          GEMINI_API_KEY: ${'$'}{{ secrets.GEMINI_API_KEY }}
        run: |
          python scripts/shortcraft_worker.py --review-before-post true

      # Active Pilot Niches synced from ShortCraft:
$nicheList

      - name: Upload Finished 9:16 Sample Artifact for Review
        uses: actions/upload-artifact@v4
        with:
          name: ready-short-video-9x16
          path: output/final_9x16.mp4
        """.trimIndent()
    }

    fun buildFreePythonWorkerSnippet(): String = """
# scripts/shortcraft_worker.py (Runs free on Oracle Cloud Always Free VM or GitHub Actions)
# 100% Free Stack: edge-tts (multi-voice) + faster-whisper (synced captions) + FFmpeg (9:16 render)

import asyncio, subprocess, edge_tts

CHARACTER_VOICES = {
    "TOMATO_DRAMATIC": ("en-US-GuyNeural", "+12Hz", "+8%"),
    "ONION_TEARY":     ("en-US-JennyNeural", "+18Hz", "-4%"),
    "BROCCOLI_WISE":   ("en-GB-RyanNeural", "-14Hz", "-6%"),
    "NARRATOR_CRISP":  ("en-US-AriaNeural", "+0Hz", "+4%"),
}

async def render_character_line(text: str, profile: str, out_mp3: str):
    voice, pitch, rate = CHARACTER_VOICES.get(profile, CHARACTER_VOICES["NARRATOR_CRISP"])
    tts = edge_tts.Communicate(text, voice=voice, pitch=pitch, rate=rate)
    await tts.save(out_mp3)

def stitch_vertical_9x16(image_list, audio_path, ass_subtitles, out_mp4):
    # Hardware-free 1080x1920 vertical render with bold ASS kinetic subtitles & zero watermark
    cmd = [
        "ffmpeg", "-y", "-f", "concat", "-safe", "0", "-i", image_list,
        "-i", audio_path, "-vf",
        f"scale=1080:1920:force_original_aspect_ratio=increase,crop=1080:1920,ass={ass_subtitles}",
        "-c:v", "libx264", "-pix_fmt", "yuv420p", "-c:a", "aac", "-shortest", out_mp4
    ]
    subprocess.run(cmd, check=True)
    """.trimIndent()
}
