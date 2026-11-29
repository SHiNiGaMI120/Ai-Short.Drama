package com.example

import androidx.lifecycle.SavedStateHandle
import com.example.ai.EmotionalTone
import com.example.ai.HookStrategy
import com.example.ai.PacingPreset
import com.example.ai.PromptTemplateConfig
import com.example.ai.TargetPlatform
import com.example.model.Niche
import com.example.model.VideoProject
import com.example.model.VideoScene
import com.example.viewmodel.GenerationUiState
import com.example.viewmodel.ScriptGenerationGateway
import com.example.viewmodel.ScriptGeneratorViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ScriptGeneratorViewModelTest {

    private val testDispatcher = StandardTestDispatcher()

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    private class FakeScriptGateway : ScriptGenerationGateway {
        var counter = 0

        override suspend fun generateEpisode(
            userId: String,
            niche: Niche,
            episodeNumber: Long,
            customTopic: String,
            targetDurationSec: Int,
            languageCode: String,
            promptConfig: PromptTemplateConfig
        ): VideoProject {
            counter++
            return VideoProject(
                id = "",
                userId = userId,
                nicheId = niche.id,
                nicheName = niche.name,
                episodeNumber = episodeNumber,
                title = "Ep #$episodeNumber: ${customTopic.ifBlank { "Avocado Alibi" }}",
                durationSeconds = targetDurationSec.toLong(),
                languageCode = languageCode,
                ideaAndAngle = "Kitchen betrayal twist",
                primaryHook = "You framed me in front of the blender!",
                targetPlatforms = promptConfig.targetPlatform.platformList,
                musicMood = promptConfig.emotionalTone.recommendedMood,
                scenes = listOf(
                    VideoScene(
                        sceneNumber = 1L,
                        characterName = "Tomato",
                        voiceOverLine = "You framed me in front of the blender!",
                        onScreenText = "YOU FRAMED ME!",
                        highlightedKeyword = "FRAMED",
                        visualCue = "Close-up dramatic rim light on kitchen counter",
                        shotType = "Extreme Close-Up",
                        durationSec = 8L,
                        emotionalBeat = "Shock & Betrayal",
                        pacingCue = "Instant 1.5s punch-in"
                    )
                )
            )
        }

        override suspend fun saveVideoProject(project: VideoProject): Result<String> {
            return Result.success("video_id_$counter")
        }
    }

    @Test
    fun stateFlowAndSavedStateHandle_persistFormAndGeneratedScriptsAcrossRecreation() = runTest {
        val handle = SavedStateHandle()
        val gateway = FakeScriptGateway()
        val niche = Niche(id = "niche_2", slotIndex = 2L, name = "Kitchen Courtroom", languageCode = "en")

        val viewModel = ScriptGeneratorViewModel(
            savedStateHandle = handle,
            gateway = gateway,
            currentUserId = "user_123"
        )

        viewModel.selectNiche(niche)
        viewModel.selectTargetPlatform(TargetPlatform.YOUTUBE_SHORTS)
        viewModel.selectEmotionalTone(EmotionalTone.SUSPENSE_THRILLER)
        viewModel.selectHookStrategy(HookStrategy.CURIOSITY_GAP)
        viewModel.selectPacingPreset(PacingPreset.HYPER_CUT)
        viewModel.updateCustomTopic("Missing lime witness")
        viewModel.selectDuration(55)

        viewModel.generateSingleEpisode(niche = niche, existingVideosInNiche = 0)
        advanceUntilIdle()

        val afterGen = viewModel.uiState.value
        assertTrue(afterGen.generationState is GenerationUiState.Success)
        assertNotNull(afterGen.activeScript)
        assertEquals("video_id_1", afterGen.activeScript?.id)
        assertEquals(1, afterGen.generatedScriptsHistory.size)

        // Generate a second script and verify session history switching
        viewModel.updateCustomTopic("Second courtroom twist")
        viewModel.generateSingleEpisode(niche = niche, existingVideosInNiche = 1)
        advanceUntilIdle()

        assertEquals(2, viewModel.uiState.value.generatedScriptsHistory.size)
        assertEquals("video_id_2", viewModel.uiState.value.activeScript?.id)

        viewModel.selectScriptFromHistory("video_id_1")
        assertEquals("video_id_1", viewModel.uiState.value.activeScript?.id)

        // Simulate full Activity / process recreation with the same SavedStateHandle
        val recreatedViewModel = ScriptGeneratorViewModel(
            savedStateHandle = handle,
            gateway = gateway,
            currentUserId = "user_123"
        )

        val restored = recreatedViewModel.uiState.value
        assertEquals("niche_2", restored.selectedNicheId)
        assertEquals(TargetPlatform.YOUTUBE_SHORTS, restored.targetPlatform)
        assertEquals(EmotionalTone.SUSPENSE_THRILLER, restored.emotionalTone)
        assertEquals(HookStrategy.CURIOSITY_GAP, restored.hookStrategy)
        assertEquals(PacingPreset.HYPER_CUT, restored.pacingPreset)
        assertEquals("Second courtroom twist", restored.customTopic)
        assertEquals(55, restored.targetDurationSec)
        assertNotNull(restored.activeScript)
        assertEquals("video_id_1", restored.activeScript?.id)
        assertEquals("Ep #1: Missing lime witness", restored.activeScript?.title)
        assertEquals(1, restored.activeScript?.scenes?.size)
        assertEquals("Shock & Betrayal", restored.activeScript?.scenes?.first()?.emotionalBeat)
    }
}
