package com.example.viewmodel

import android.util.Log
import androidx.compose.runtime.Immutable
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.createSavedStateHandle
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.R
import com.example.ai.EmotionalTone
import com.example.ai.HookStrategy
import com.example.ai.PacingPreset
import com.example.ai.PromptTemplateConfig
import com.example.ai.TargetPlatform
import com.example.ai.VideoAiGenerator
import com.example.data.StudioRepository
import com.example.model.Niche
import com.example.model.VideoProject
import com.example.model.VideoScene
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import org.json.JSONArray
import org.json.JSONObject

private const val TAG = "ScriptGeneratorVM"
private const val MAX_HISTORY_ITEMS = 20

sealed interface GenerationUiState {
    data object Idle : GenerationUiState
    data class Generating(
        val statusLabel: String,
        val completedCount: Int = 0,
        val totalCount: Int = 1
    ) : GenerationUiState

    data class Success(
        val createdVideoId: String,
        val message: String,
        val generatedProject: VideoProject? = null
    ) : GenerationUiState

    data class Error(val message: String) : GenerationUiState
}

@Immutable
data class ScriptGeneratorUiState(
    val selectedNicheId: String = "niche_1",
    val targetPlatform: TargetPlatform = TargetPlatform.TIKTOK,
    val emotionalTone: EmotionalTone = EmotionalTone.DRAMATIC_BETRAYAL,
    val customTopic: String = "",
    val targetDurationSec: Int = 40,
    val languageCode: String = "en",
    val hookStrategy: HookStrategy = HookStrategy.PATTERN_INTERRUPT,
    val pacingPreset: PacingPreset = PacingPreset.FAST_DRAMA,
    val emotionalBeatsArc: String = PromptTemplateConfig().emotionalBeatsArc,
    val sceneVisualStyle: String = PromptTemplateConfig().sceneVisualStyle,
    val showAdvancedTemplate: Boolean = false,
    val showPromptPreview: Boolean = false,
    val generationState: GenerationUiState = GenerationUiState.Idle,
    val activeScript: VideoProject? = null,
    val generatedScriptsHistory: List<VideoProject> = emptyList()
) {
    fun toPromptConfig(): PromptTemplateConfig = PromptTemplateConfig(
        targetPlatform = targetPlatform,
        emotionalTone = emotionalTone,
        hookStrategy = hookStrategy,
        pacingPreset = pacingPreset,
        emotionalBeatsArc = emotionalBeatsArc.ifBlank { PromptTemplateConfig().emotionalBeatsArc },
        sceneVisualStyle = sceneVisualStyle.ifBlank { PromptTemplateConfig().sceneVisualStyle }
    )
}

interface ScriptGenerationGateway {
    suspend fun generateEpisode(
        userId: String,
        niche: Niche,
        episodeNumber: Long,
        customTopic: String,
        targetDurationSec: Int,
        languageCode: String,
        promptConfig: PromptTemplateConfig
    ): VideoProject

    suspend fun saveVideoProject(project: VideoProject): Result<String>
}

class FirebaseScriptGenerationGateway(
    private val aiGenerator: VideoAiGenerator,
    private val repository: StudioRepository
) : ScriptGenerationGateway {
    override suspend fun generateEpisode(
        userId: String,
        niche: Niche,
        episodeNumber: Long,
        customTopic: String,
        targetDurationSec: Int,
        languageCode: String,
        promptConfig: PromptTemplateConfig
    ): VideoProject = aiGenerator.generateEpisode(
        userId = userId,
        niche = niche,
        episodeNumber = episodeNumber,
        customTopic = customTopic,
        targetDurationSec = targetDurationSec,
        languageCode = languageCode,
        promptConfig = promptConfig
    )

    override suspend fun saveVideoProject(project: VideoProject): Result<String> =
        repository.saveVideoProject(project)
}

/**
 * Local state manager for the 9:16 Gemini script generator screen.
 *
 * Uses [StateFlow] inside a lifecycle-aware [ViewModel] plus [SavedStateHandle] snapshots so all
 * form selections and generated script results persist reliably across screen configuration
 * changes (rotation, split-screen, foldable resize, dark/font changes), tab switches, and
 * process recreation.
 */
class ScriptGeneratorViewModel(
    private val savedStateHandle: SavedStateHandle,
    private val gateway: ScriptGenerationGateway,
    private val currentUserId: String
) : ViewModel() {

    private val _uiState = MutableStateFlow(restoreInitialState(savedStateHandle))
    val uiState: StateFlow<ScriptGeneratorUiState> = _uiState.asStateFlow()

    val activeScriptFlow: StateFlow<VideoProject?> = _uiState
        .map { it.activeScript }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = _uiState.value.activeScript
        )

    private val _events = MutableStateFlow<String?>(null)
    val eventMessage: StateFlow<String?> = _events.asStateFlow()

    fun consumeEventMessage() {
        _events.value = null
    }

    fun selectNiche(niche: Niche) {
        savedStateHandle[KEY_NICHE_ID] = niche.id
        savedStateHandle[KEY_LANGUAGE] = niche.languageCode
        _uiState.update {
            it.copy(
                selectedNicheId = niche.id,
                languageCode = niche.languageCode
            )
        }
    }

    fun selectTargetPlatform(platform: TargetPlatform) {
        savedStateHandle[KEY_PLATFORM] = platform.name
        _uiState.update { it.copy(targetPlatform = platform) }
    }

    fun selectEmotionalTone(tone: EmotionalTone) {
        savedStateHandle[KEY_TONE] = tone.name
        _uiState.update { it.copy(emotionalTone = tone) }
    }

    fun updateCustomTopic(topic: String) {
        val trimmed = topic.take(240)
        savedStateHandle[KEY_CUSTOM_TOPIC] = trimmed
        _uiState.update { it.copy(customTopic = trimmed) }
    }

    fun selectDuration(seconds: Int) {
        val safeSec = seconds.coerceIn(15, 90)
        savedStateHandle[KEY_DURATION] = safeSec
        _uiState.update { it.copy(targetDurationSec = safeSec) }
    }

    fun selectLanguage(languageCode: String) {
        val safeLang = if (languageCode == "ar") "ar" else "en"
        savedStateHandle[KEY_LANGUAGE] = safeLang
        _uiState.update { it.copy(languageCode = safeLang) }
    }

    fun selectHookStrategy(strategy: HookStrategy) {
        savedStateHandle[KEY_HOOK_STRATEGY] = strategy.name
        _uiState.update { it.copy(hookStrategy = strategy) }
    }

    fun selectPacingPreset(preset: PacingPreset) {
        savedStateHandle[KEY_PACING_PRESET] = preset.name
        _uiState.update { it.copy(pacingPreset = preset) }
    }

    fun updateEmotionalBeatsArc(arc: String) {
        val safeArc = arc.take(320)
        savedStateHandle[KEY_BEATS_ARC] = safeArc
        _uiState.update { it.copy(emotionalBeatsArc = safeArc) }
    }

    fun updateSceneVisualStyle(style: String) {
        val safeStyle = style.take(320)
        savedStateHandle[KEY_VISUAL_STYLE] = safeStyle
        _uiState.update { it.copy(sceneVisualStyle = safeStyle) }
    }

    fun toggleAdvancedTemplate() {
        _uiState.update { state ->
            val next = !state.showAdvancedTemplate
            savedStateHandle[KEY_SHOW_ADVANCED] = next
            state.copy(showAdvancedTemplate = next)
        }
    }

    fun togglePromptPreview() {
        _uiState.update { state ->
            val next = !state.showPromptPreview
            savedStateHandle[KEY_SHOW_PREVIEW] = next
            state.copy(showPromptPreview = next)
        }
    }

    fun selectScriptFromHistory(videoId: String) {
        _uiState.update { state ->
            val match = state.generatedScriptsHistory.firstOrNull { it.id == videoId }
                ?: return@update state
            persistActiveScriptSnapshot(match)
            state.copy(
                activeScript = match,
                generationState = GenerationUiState.Success(
                    createdVideoId = match.id,
                    message = "Restored \"${match.title}\"",
                    generatedProject = match
                )
            )
        }
    }

    fun dismissActiveScriptCard() {
        savedStateHandle.remove<String>(KEY_ACTIVE_SCRIPT_JSON)
        savedStateHandle.remove<String>(KEY_ACTIVE_SCRIPT_ID)
        _uiState.update { state ->
            state.copy(
                activeScript = null,
                generationState = if (state.generationState is GenerationUiState.Generating) {
                    state.generationState
                } else {
                    GenerationUiState.Idle
                }
            )
        }
    }

    fun clearError() {
        _uiState.update { state ->
            if (state.generationState is GenerationUiState.Error) {
                state.copy(generationState = GenerationUiState.Idle)
            } else {
                state
            }
        }
    }

    /**
     * Keeps locally cached generated script results in sync with live Firestore updates
     * (e.g., if a user edits a hook or deletes a video from another tab) and restores
     * the last active script by ID if memory was reclaimed.
     */
    fun reconcileWithSyncedVideos(videos: List<VideoProject>) {
        if (videos.isEmpty()) return
        val byId = videos.associateBy { it.id }
        val savedActiveId = savedStateHandle.get<String>(KEY_ACTIVE_SCRIPT_ID)

        _uiState.update { state ->
            val updatedHistory = state.generatedScriptsHistory.map { cached ->
                byId[cached.id] ?: cached
            }
            val currentActive = state.activeScript
            val resolvedActive = when {
                currentActive != null -> byId[currentActive.id] ?: currentActive
                savedActiveId != null -> byId[savedActiveId]
                else -> null
            }

            if (resolvedActive != currentActive || updatedHistory != state.generatedScriptsHistory) {
                if (resolvedActive != null) {
                    persistActiveScriptSnapshot(resolvedActive)
                }
                state.copy(
                    activeScript = resolvedActive,
                    generatedScriptsHistory = updatedHistory
                )
            } else {
                state
            }
        }
    }

    fun generateSingleEpisode(
        niche: Niche,
        existingVideosInNiche: Int,
        onVideoCreated: (String) -> Unit = {}
    ) {
        val snapshot = _uiState.value
        val promptConfig = snapshot.toPromptConfig()
        val customTopic = snapshot.customTopic
        val targetDurationSec = snapshot.targetDurationSec
        val languageCode = snapshot.languageCode

        viewModelScope.launch {
            val nextEp = (existingVideosInNiche + 1).toLong().coerceIn(1L, 100L)
            _uiState.update {
                it.copy(
                    generationState = GenerationUiState.Generating(
                        statusLabel = "Writing Episode #$nextEp for ${niche.name}...",
                        completedCount = 0,
                        totalCount = 1
                    )
                )
            }

            try {
                val generated = gateway.generateEpisode(
                    userId = currentUserId,
                    niche = niche,
                    episodeNumber = nextEp,
                    customTopic = customTopic,
                    targetDurationSec = targetDurationSec,
                    languageCode = languageCode,
                    promptConfig = promptConfig
                )
                val saveResult = gateway.saveVideoProject(generated)
                saveResult.onSuccess { newId ->
                    val savedProject = generated.copy(id = newId)
                    recordGeneratedScript(
                        project = savedProject,
                        statusMessage = "Created \"${savedProject.title}\"!"
                    )
                    _events.value = "Episode ready to preview: ${savedProject.title}"
                    onVideoCreated(newId)
                }.onFailure { err ->
                    _uiState.update {
                        it.copy(
                            generationState = GenerationUiState.Error(
                                err.localizedMessage ?: "Failed to save generated video."
                            )
                        )
                    }
                }
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Episode generation timed out", e)
                _uiState.update {
                    it.copy(
                        generationState = GenerationUiState.Error(
                            "AI generation timed out after 60 seconds. Please retry."
                        )
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Episode generation failed", e)
                _uiState.update {
                    it.copy(
                        generationState = GenerationUiState.Error(
                            e.localizedMessage ?: "AI episode generation failed."
                        )
                    )
                }
            }
        }
    }

    fun autoFillPilotBatch(
        niches: List<Niche>,
        existingVideos: List<VideoProject>,
        onLastVideoCreated: (String) -> Unit = {}
    ) {
        val snapshot = _uiState.value
        val promptConfig = snapshot.toPromptConfig()
        val targetDurationSec = snapshot.targetDurationSec
        val languageCode = snapshot.languageCode

        viewModelScope.launch {
            val tasks = mutableListOf<Pair<Niche, Long>>()
            niches.sortedBy { it.slotIndex }.forEach { niche ->
                val count = existingVideos.count { it.nicheId == niche.id }
                val missing = (2 - count).coerceAtLeast(0)
                for (m in 1..missing) {
                    tasks.add(niche to (count + m).toLong())
                }
            }
            if (tasks.isEmpty()) {
                _events.value = "All 10 pilot videos (2 per niche) are already generated!"
                return@launch
            }

            var lastCreatedProject: VideoProject? = null
            var createdCount = 0
            try {
                tasks.forEachIndexed { idx, (niche, epNum) ->
                    _uiState.update {
                        it.copy(
                            generationState = GenerationUiState.Generating(
                                statusLabel = "Generating ${idx + 1}/${tasks.size}: ${niche.name} Ep #$epNum...",
                                completedCount = idx,
                                totalCount = tasks.size
                            )
                        )
                    }
                    val project = gateway.generateEpisode(
                        userId = currentUserId,
                        niche = niche,
                        episodeNumber = epNum,
                        customTopic = "",
                        targetDurationSec = targetDurationSec,
                        languageCode = languageCode,
                        promptConfig = promptConfig
                    )
                    val savedId = gateway.saveVideoProject(project).getOrThrow()
                    val savedProject = project.copy(id = savedId)
                    lastCreatedProject = savedProject
                    createdCount++
                    appendToHistory(savedProject)
                }

                val latest = lastCreatedProject
                if (latest != null) {
                    recordGeneratedScript(
                        project = latest,
                        statusMessage = "Generated $createdCount new pilot videos!"
                    )
                    onLastVideoCreated(latest.id)
                }
                _events.value = "Pilot batch complete ($createdCount episodes added)."
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Batch generation timed out", e)
                _uiState.update {
                    it.copy(
                        generationState = GenerationUiState.Error(
                            "Timed out after creating $createdCount of ${tasks.size} videos. Tap again to finish the rest."
                        )
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Batch generation failed", e)
                _uiState.update {
                    it.copy(
                        generationState = GenerationUiState.Error(
                            e.localizedMessage ?: "Batch generation interrupted after $createdCount videos."
                        )
                    )
                }
            }
        }
    }

    private fun appendToHistory(project: VideoProject) {
        _uiState.update { state ->
            val updated = (listOf(project) + state.generatedScriptsHistory.filterNot { it.id == project.id })
                .take(MAX_HISTORY_ITEMS)
            state.copy(generatedScriptsHistory = updated)
        }
    }

    private fun recordGeneratedScript(project: VideoProject, statusMessage: String) {
        persistActiveScriptSnapshot(project)
        _uiState.update { state ->
            val updatedHistory = (listOf(project) + state.generatedScriptsHistory.filterNot { it.id == project.id })
                .take(MAX_HISTORY_ITEMS)
            state.copy(
                activeScript = project,
                generatedScriptsHistory = updatedHistory,
                generationState = GenerationUiState.Success(
                    createdVideoId = project.id,
                    message = statusMessage,
                    generatedProject = project
                )
            )
        }
    }

    private fun persistActiveScriptSnapshot(project: VideoProject) {
        savedStateHandle[KEY_ACTIVE_SCRIPT_ID] = project.id
        runCatching {
            savedStateHandle[KEY_ACTIVE_SCRIPT_JSON] = ScriptStateSerializer.encodeProject(project)
        }.onFailure { err ->
            Log.w(TAG, "Could not snapshot active script to SavedStateHandle", err)
        }
    }

    private fun restoreInitialState(handle: SavedStateHandle): ScriptGeneratorUiState {
        val defaults = PromptTemplateConfig()
        val platform = handle.get<String>(KEY_PLATFORM)
            ?.let { name -> TargetPlatform.entries.firstOrNull { it.name == name } }
            ?: TargetPlatform.TIKTOK
        val tone = handle.get<String>(KEY_TONE)
            ?.let { name -> EmotionalTone.entries.firstOrNull { it.name == name } }
            ?: EmotionalTone.DRAMATIC_BETRAYAL
        val hookStrategy = handle.get<String>(KEY_HOOK_STRATEGY)
            ?.let { name -> HookStrategy.entries.firstOrNull { it.name == name } }
            ?: HookStrategy.PATTERN_INTERRUPT
        val pacingPreset = handle.get<String>(KEY_PACING_PRESET)
            ?.let { name -> PacingPreset.entries.firstOrNull { it.name == name } }
            ?: PacingPreset.FAST_DRAMA

        val restoredScript = handle.get<String>(KEY_ACTIVE_SCRIPT_JSON)
            ?.let { json -> runCatching { ScriptStateSerializer.decodeProject(json) }.getOrNull() }

        val restoredGenState = if (restoredScript != null) {
            GenerationUiState.Success(
                createdVideoId = restoredScript.id,
                message = "Restored \"${restoredScript.title}\"",
                generatedProject = restoredScript
            )
        } else {
            GenerationUiState.Idle
        }

        return ScriptGeneratorUiState(
            selectedNicheId = handle.get<String>(KEY_NICHE_ID) ?: "niche_1",
            targetPlatform = platform,
            emotionalTone = tone,
            customTopic = handle.get<String>(KEY_CUSTOM_TOPIC) ?: "",
            targetDurationSec = handle.get<Int>(KEY_DURATION) ?: 40,
            languageCode = handle.get<String>(KEY_LANGUAGE) ?: "en",
            hookStrategy = hookStrategy,
            pacingPreset = pacingPreset,
            emotionalBeatsArc = handle.get<String>(KEY_BEATS_ARC) ?: defaults.emotionalBeatsArc,
            sceneVisualStyle = handle.get<String>(KEY_VISUAL_STYLE) ?: defaults.sceneVisualStyle,
            showAdvancedTemplate = handle.get<Boolean>(KEY_SHOW_ADVANCED) ?: false,
            showPromptPreview = handle.get<Boolean>(KEY_SHOW_PREVIEW) ?: false,
            generationState = restoredGenState,
            activeScript = restoredScript,
            generatedScriptsHistory = listOfNotNull(restoredScript)
        )
    }

    companion object {
        private const val KEY_NICHE_ID = "sg_niche_id"
        private const val KEY_PLATFORM = "sg_platform"
        private const val KEY_TONE = "sg_tone"
        private const val KEY_CUSTOM_TOPIC = "sg_custom_topic"
        private const val KEY_DURATION = "sg_duration_sec"
        private const val KEY_LANGUAGE = "sg_language"
        private const val KEY_HOOK_STRATEGY = "sg_hook_strategy"
        private const val KEY_PACING_PRESET = "sg_pacing_preset"
        private const val KEY_BEATS_ARC = "sg_beats_arc"
        private const val KEY_VISUAL_STYLE = "sg_visual_style"
        private const val KEY_SHOW_ADVANCED = "sg_show_advanced"
        private const val KEY_SHOW_PREVIEW = "sg_show_preview"
        private const val KEY_ACTIVE_SCRIPT_ID = "sg_active_script_id"
        private const val KEY_ACTIVE_SCRIPT_JSON = "sg_active_script_json"

        fun provideFactory(currentUserId: String): ViewModelProvider.Factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY]) {
                    "APPLICATION_KEY missing from CreationExtras"
                }
                val savedStateHandle = createSavedStateHandle()
                val databaseId = app.getString(R.string.firestore_database_id)
                val db = FirebaseFirestore.getInstance(databaseId)
                ScriptGeneratorViewModel(
                    savedStateHandle = savedStateHandle,
                    gateway = FirebaseScriptGenerationGateway(
                        aiGenerator = VideoAiGenerator(),
                        repository = StudioRepository(db)
                    ),
                    currentUserId = currentUserId
                )
            }
        }
    }
}

internal object ScriptStateSerializer {
    fun encodeProject(project: VideoProject): String {
        val root = JSONObject().apply {
            put("id", project.id)
            put("userId", project.userId)
            put("nicheId", project.nicheId)
            put("nicheName", project.nicheName)
            put("episodeNumber", project.episodeNumber)
            put("title", project.title)
            put("status", project.status)
            put("durationSeconds", project.durationSeconds)
            put("languageCode", project.languageCode)
            put("ideaAndAngle", project.ideaAndAngle)
            put("primaryHook", project.primaryHook)
            put("altHooks", JSONArray(project.altHooks))
            put("musicTrackName", project.musicTrackName)
            put("musicLicense", project.musicLicense)
            put("musicMood", project.musicMood)
            put("thumbnailConcept", project.thumbnailConcept)
            put("caption", project.caption)
            put("hashtags", JSONArray(project.hashtags))
            put("callToAction", project.callToAction)
            put("loopEndingCue", project.loopEndingCue)
            put("bestPostTime", project.bestPostTime)
            put("targetPlatforms", JSONArray(project.targetPlatforms))
            put("scheduledSlot", project.scheduledSlot)
            put("automationNotes", project.automationNotes)

            val scenesArr = JSONArray()
            project.scenes.forEach { s ->
                scenesArr.put(
                    JSONObject().apply {
                        put("sceneNumber", s.sceneNumber)
                        put("characterName", s.characterName)
                        put("voiceProfile", s.voiceProfile)
                        put("voicePitch", s.voicePitch)
                        put("voiceRate", s.voiceRate)
                        put("voiceOverLine", s.voiceOverLine)
                        put("onScreenText", s.onScreenText)
                        put("highlightedKeyword", s.highlightedKeyword)
                        put("visualCue", s.visualCue)
                        put("shotType", s.shotType)
                        put("freeAssetSource", s.freeAssetSource)
                        put("sfxCue", s.sfxCue)
                        put("durationSec", s.durationSec)
                        put("bundledDrawableKey", s.bundledDrawableKey)
                        put("emotionalBeat", s.emotionalBeat)
                        put("pacingCue", s.pacingCue)
                    }
                )
            }
            put("scenes", scenesArr)
        }
        return root.toString()
    }

    fun decodeProject(rawJson: String): VideoProject {
        val root = JSONObject(rawJson)
        val scenesArr = root.optJSONArray("scenes") ?: JSONArray()
        val scenes = buildList {
            for (i in 0 until scenesArr.length()) {
                val obj = scenesArr.optJSONObject(i) ?: continue
                add(
                    VideoScene(
                        sceneNumber = obj.optLong("sceneNumber", (i + 1).toLong()),
                        characterName = obj.optString("characterName", "Narrator"),
                        voiceProfile = obj.optString("voiceProfile", "NARRATOR_CRISP"),
                        voicePitch = obj.optDouble("voicePitch", 1.0),
                        voiceRate = obj.optDouble("voiceRate", 1.0),
                        voiceOverLine = obj.optString("voiceOverLine", ""),
                        onScreenText = obj.optString("onScreenText", ""),
                        highlightedKeyword = obj.optString("highlightedKeyword", ""),
                        visualCue = obj.optString("visualCue", ""),
                        shotType = obj.optString("shotType", "Slow Zoom-In"),
                        freeAssetSource = obj.optString("freeAssetSource", "Free CC0 Stock / AI Art"),
                        sfxCue = obj.optString("sfxCue", "Soft Transition Whoosh (CC0)"),
                        durationSec = obj.optLong("durationSec", 8L),
                        bundledDrawableKey = obj.optString("bundledDrawableKey", ""),
                        emotionalBeat = obj.optString("emotionalBeat", "Rising Tension"),
                        pacingCue = obj.optString("pacingCue", "Fast 3s cut, crisp delivery")
                    )
                )
            }
        }

        return VideoProject(
            id = root.optString("id", ""),
            userId = root.optString("userId", ""),
            nicheId = root.optString("nicheId", "niche_1"),
            nicheName = root.optString("nicheName", "Fruit & Veggie Drama"),
            episodeNumber = root.optLong("episodeNumber", 1L),
            title = root.optString("title", ""),
            status = root.optString("status", "DRAFT"),
            durationSeconds = root.optLong("durationSeconds", 40L),
            languageCode = root.optString("languageCode", "en"),
            ideaAndAngle = root.optString("ideaAndAngle", ""),
            primaryHook = root.optString("primaryHook", ""),
            altHooks = jsonArrayToStrings(root.optJSONArray("altHooks")),
            scenes = scenes,
            musicTrackName = root.optString("musicTrackName", ""),
            musicLicense = root.optString("musicLicense", ""),
            musicMood = root.optString("musicMood", "DRAMATIC"),
            thumbnailConcept = root.optString("thumbnailConcept", ""),
            caption = root.optString("caption", ""),
            hashtags = jsonArrayToStrings(root.optJSONArray("hashtags")),
            callToAction = root.optString("callToAction", ""),
            loopEndingCue = root.optString("loopEndingCue", ""),
            bestPostTime = root.optString("bestPostTime", "19:00 - 21:00 Local"),
            targetPlatforms = jsonArrayToStrings(root.optJSONArray("targetPlatforms"))
                .ifEmpty { listOf("TikTok") },
            scheduledSlot = root.optString("scheduledSlot", "Day 1 · 19:00"),
            automationNotes = root.optString("automationNotes", "")
        )
    }

    private fun jsonArrayToStrings(array: JSONArray?): List<String> {
        if (array == null) return emptyList()
        return buildList {
            for (i in 0 until array.length()) {
                val item = array.optString(i, "")
                if (item.isNotBlank()) add(item)
            }
        }
    }
}
