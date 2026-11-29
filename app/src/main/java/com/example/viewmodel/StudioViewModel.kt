package com.example.viewmodel

import android.content.Context
import android.graphics.Bitmap
import android.net.Uri
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.R
import com.example.ai.VideoAiGenerator
import com.example.data.StudioRepository
import com.example.media.ArabicVoiceSynthesizer
import com.example.media.GalleryVideoSaver
import com.example.media.VerticalVideoExporter
import com.example.media.containsArabicScript
import com.example.model.Niche
import com.example.model.VideoProject
import com.example.model.VideoScene
import com.example.model.resolveBundledSceneDrawable
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.io.File

private const val TAG = "StudioViewModel"

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}


sealed interface SceneArtUiState {
    data object Idle : SceneArtUiState
    data object Loading : SceneArtUiState
    data class Success(val bitmap: Bitmap) : SceneArtUiState
    data class Error(val message: String) : SceneArtUiState
}

sealed interface ExportUiState {
    data object Idle : ExportUiState
    data class Exporting(
        val progress: Float,
        val stageLabel: String = "Assembling 9:16 video...",
        val stepIndex: Int = 1,
        val totalSteps: Int = 4
    ) : ExportUiState

    data class Ready(
        val file: File,
        val videoId: String,
        val hasAudioTrack: Boolean,
        val usedArabicVoice: Boolean,
        val totalDurationSec: Int,
        val isSavingToGallery: Boolean = false,
        val galleryUri: Uri? = null,
        val galleryLocationLabel: String? = null
    ) : ExportUiState

    data class Error(val message: String) : ExportUiState
}

class StudioViewModel(
    private val repository: StudioRepository,
    private val aiGenerator: VideoAiGenerator,
    private val currentUserId: String
) : ViewModel() {

    val nichesState: StateFlow<UiState<List<Niche>>> = repository.observeNiches(currentUserId)
        .map<List<Niche>, UiState<List<Niche>>> { UiState.Success(it) }
        .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            val rootError = firestoreError ?: error
            Log.w(TAG, "Error observing niches", rootError)
            emit(UiState.Error(rootError.message ?: "Failed to load niches"))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = UiState.Loading
        )

    val videosState: StateFlow<UiState<List<VideoProject>>> = repository.observeVideos(currentUserId)
        .map<List<VideoProject>, UiState<List<VideoProject>>> { UiState.Success(it) }
        .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            val rootError = firestoreError ?: error
            Log.w(TAG, "Error observing videos", rootError)
            emit(UiState.Error(rootError.message ?: "Failed to load video projects"))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = UiState.Loading
        )

    private val _selectedVideoId = MutableStateFlow<String?>(null)
    val selectedVideoId: StateFlow<String?> = _selectedVideoId.asStateFlow()


    // Key format: "${videoId}_$sceneIndex"
    private val _sceneArtStates = MutableStateFlow<Map<String, SceneArtUiState>>(emptyMap())
    val sceneArtStates: StateFlow<Map<String, SceneArtUiState>> = _sceneArtStates.asStateFlow()

    private val _exportState = MutableStateFlow<ExportUiState>(ExportUiState.Idle)
    val exportState: StateFlow<ExportUiState> = _exportState.asStateFlow()

    private val _snackbarMessage = MutableStateFlow<String?>(null)
    val snackbarMessage: StateFlow<String?> = _snackbarMessage.asStateFlow()

    init {
        viewModelScope.launch {
            repository.seedPilotStarterIfEmpty(currentUserId)
                .onFailure { err ->
                    Log.w(TAG, "Starter seed failed", err)
                    _snackbarMessage.value = err.localizedMessage ?: "Failed to initialize starter pilot."
                }
        }
    }

    fun selectVideo(videoId: String) {
        val changed = _selectedVideoId.value != videoId
        _selectedVideoId.value = videoId
        if (changed) {
            val currentExport = _exportState.value
            if (currentExport !is ExportUiState.Ready || currentExport.videoId != videoId) {
                _exportState.value = ExportUiState.Idle
            }
        }
    }

    fun clearSnackbar() {
        _snackbarMessage.value = null
    }

    fun showSnackbar(message: String) {
        _snackbarMessage.value = message
    }

    fun resetExportState() {
        _exportState.value = ExportUiState.Idle
    }

    fun updateNiche(
        nicheId: String,
        name: String,
        premise: String,
        toneStyle: String,
        targetAudience: String,
        languageCode: String
    ) {
        viewModelScope.launch {
            repository.updateNiche(
                nicheId = nicheId,
                name = name,
                premise = premise,
                toneStyle = toneStyle,
                targetAudience = targetAudience,
                languageCode = languageCode
            ).onSuccess {
                _snackbarMessage.value = "Updated niche \"$name\""
            }.onFailure { err ->
                _snackbarMessage.value = err.localizedMessage ?: "Could not update niche."
            }
        }
    }


    fun generateSceneFrame(video: VideoProject, sceneIndex: Int, scene: VideoScene) {
        val key = "${video.id}_$sceneIndex"
        viewModelScope.launch {
            _sceneArtStates.value = _sceneArtStates.value + (key to SceneArtUiState.Loading)
            try {
                val bitmap = aiGenerator.generateSceneArtwork(video.nicheName, scene)
                _sceneArtStates.value = _sceneArtStates.value + (key to SceneArtUiState.Success(bitmap))
                _snackbarMessage.value = "AI 9:16 artwork generated for Scene ${scene.sceneNumber}!"
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Scene image generation timed out", e)
                _sceneArtStates.value = _sceneArtStates.value + (
                    key to SceneArtUiState.Error("Image generation timed out after 60 seconds.")
                )
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Scene image generation failed", e)
                _sceneArtStates.value = _sceneArtStates.value + (
                    key to SceneArtUiState.Error(e.localizedMessage ?: "Scene image generation failed.")
                )
            }
        }
    }

    /**
     * Full 100% free 9:16 production pipeline in one tap:
     * 1. Adapts script voice-over & subtitles to natural Arabic (if not already Arabic) via Gemini.
     * 2. Generates a 9:16 AI image for EVERY scene missing artwork via Firebase AI Logic.
     * 3. Synthesizes real Arabic voice-over WAVs per scene using free on-device Android TTS.
     * 4. Assembles a real H.264 + AAC 9:16 MP4 with Ken Burns motion & word-highlighted RTL subtitles.
     */
    fun assembleFullArabicVideo(
        context: Context,
        video: VideoProject,
        regenerateAllImages: Boolean = false
    ) {
        val appContext = context.applicationContext
        viewModelScope.launch {
            if (video.scenes.isEmpty()) {
                _exportState.value = ExportUiState.Error("This script has no scenes to assemble.")
                return@launch
            }

            try {
                // STEP 1/4: Ensure natural Arabic voice-over & word-highlighted subtitles
                var workingVideo = video
                val alreadyArabic = video.scenes.all {
                    containsArabicScript(it.voiceOverLine) && containsArabicScript(it.onScreenText)
                }
                if (!alreadyArabic) {
                    _exportState.value = ExportUiState.Exporting(
                        progress = 0.06f,
                        stageLabel = "Step 1/4: Adapting script & subtitles to Arabic...",
                        stepIndex = 1,
                        totalSteps = 4
                    )
                    val (arabicHook, arabicScenes) = aiGenerator.adaptScenesToArabic(video)
                    workingVideo = video.copy(
                        primaryHook = arabicHook,
                        scenes = arabicScenes
                    )
                    if (video.status != "PUBLISHED" && video.id.isNotBlank()) {
                        repository.updateVideoHookAndCaption(
                            videoId = video.id,
                            primaryHook = arabicHook,
                            caption = video.caption,
                            scenes = arabicScenes
                        )
                    }
                } else {
                    _exportState.value = ExportUiState.Exporting(
                        progress = 0.12f,
                        stageLabel = "Step 1/4: Arabic script verified!",
                        stepIndex = 1,
                        totalSteps = 4
                    )
                }

                // STEP 2/4: Generate a 9:16 AI image for every scene
                val totalScenes = workingVideo.scenes.size
                val frameBitmaps = mutableMapOf<Int, Bitmap>()

                workingVideo.scenes.forEachIndexed { idx, scene ->
                    val artKey = "${workingVideo.id}_$idx"
                    val existingSuccess = _sceneArtStates.value[artKey] as? SceneArtUiState.Success
                    val hasBundled = resolveBundledSceneDrawable(scene.bundledDrawableKey) != null

                    if (!regenerateAllImages && existingSuccess != null) {
                        frameBitmaps[idx] = existingSuccess.bitmap
                    } else if (!regenerateAllImages && hasBundled) {
                        // Sample video already has custom high-res 9:16 artwork bundled
                    } else {
                        val baseProgress = 0.14f + (idx.toFloat() / totalScenes.toFloat()) * 0.44f
                        _exportState.value = ExportUiState.Exporting(
                            progress = baseProgress,
                            stageLabel = "Step 2/4: Generating AI image for Scene ${idx + 1}/$totalScenes...",
                            stepIndex = 2,
                            totalSteps = 4
                        )
                        _sceneArtStates.value = _sceneArtStates.value + (artKey to SceneArtUiState.Loading)
                        val generatedBitmap = aiGenerator.generateSceneArtwork(workingVideo.nicheName, scene)
                        _sceneArtStates.value = _sceneArtStates.value + (artKey to SceneArtUiState.Success(generatedBitmap))
                        frameBitmaps[idx] = generatedBitmap
                    }
                }

                // STEP 3/4: Synthesize real Arabic voice-over audio per scene using free Android TTS
                _exportState.value = ExportUiState.Exporting(
                    progress = 0.60f,
                    stageLabel = "Step 3/4: Synthesizing Arabic voice-over (0/$totalScenes)...",
                    stepIndex = 3,
                    totalSteps = 4
                )
                val sceneAudios = ArabicVoiceSynthesizer.synthesizeProjectScenes(
                    context = appContext,
                    project = workingVideo,
                    preferArabic = true,
                    onSceneProgress = { done, total ->
                        val p = 0.60f + (done.toFloat() / total.coerceAtLeast(1)) * 0.14f
                        _exportState.value = ExportUiState.Exporting(
                            progress = p,
                            stageLabel = "Step 3/4: Synthesizing Arabic voice-over ($done/$total)...",
                            stepIndex = 3,
                            totalSteps = 4
                        )
                    }
                )

                // STEP 4/4: Encode & mux real 9:16 H.264 video + AAC Arabic audio + word-highlighted subtitles
                val exportResult = VerticalVideoExporter.exportMp4(
                    context = appContext,
                    project = workingVideo,
                    generatedFrames = frameBitmaps,
                    sceneAudios = sceneAudios,
                    onProgress = { encodeProgress ->
                        val p = 0.74f + encodeProgress * 0.26f
                        _exportState.value = ExportUiState.Exporting(
                            progress = p,
                            stageLabel = "Step 4/4: Assembling 9:16 video + Arabic audio (${(encodeProgress * 100).toInt()}%)...",
                            stepIndex = 4,
                            totalSteps = 4
                        )
                    }
                )

                exportResult.onSuccess { exported ->
                    _exportState.value = ExportUiState.Ready(
                        file = exported.file,
                        videoId = workingVideo.id,
                        hasAudioTrack = exported.hasAudioTrack,
                        usedArabicVoice = exported.usedArabicVoice,
                        totalDurationSec = exported.totalDurationSec
                    )
                    val audioTag = when {
                        exported.usedArabicVoice && exported.hasAudioTrack -> "with Arabic voice-over"
                        exported.hasAudioTrack -> "with audio track"
                        else -> "video ready"
                    }
                    _snackbarMessage.value = "9:16 MP4 assembled ($audioTag) — preview or export to Gallery!"
                }.onFailure { err ->
                    _exportState.value = ExportUiState.Error(
                        err.localizedMessage ?: "9:16 MP4 assembly failed on this device."
                    )
                }
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Full Arabic video pipeline timed out", e)
                _exportState.value = ExportUiState.Error(
                    "AI generation timed out after 60 seconds. Tap retry to continue from completed scenes."
                )
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Full Arabic video pipeline failed", e)
                _exportState.value = ExportUiState.Error(
                    e.localizedMessage ?: "Video assembly failed. Check your connection and retry."
                )
            }
        }
    }

    fun exportVideoToMp4(context: Context, video: VideoProject) {
        val appContext = context.applicationContext
        viewModelScope.launch {
            _exportState.value = ExportUiState.Exporting(
                progress = 0.08f,
                stageLabel = "Synthesizing voice-over audio...",
                stepIndex = 1,
                totalSteps = 2
            )
            val frameBitmaps = mutableMapOf<Int, Bitmap>()
            video.scenes.indices.forEach { idx ->
                val state = _sceneArtStates.value["${video.id}_$idx"]
                if (state is SceneArtUiState.Success) {
                    frameBitmaps[idx] = state.bitmap
                }
            }
            val preferArabic = video.languageCode == "ar" ||
                video.scenes.any { containsArabicScript(it.voiceOverLine) }
            val sceneAudios = ArabicVoiceSynthesizer.synthesizeProjectScenes(
                context = appContext,
                project = video,
                preferArabic = preferArabic
            )
            val result = VerticalVideoExporter.exportMp4(
                context = appContext,
                project = video,
                generatedFrames = frameBitmaps,
                sceneAudios = sceneAudios,
                onProgress = { progress ->
                    _exportState.value = ExportUiState.Exporting(
                        progress = 0.25f + progress * 0.75f,
                        stageLabel = "Encoding 9:16 MP4 + audio (${(progress * 100).toInt()}%)...",
                        stepIndex = 2,
                        totalSteps = 2
                    )
                }
            )
            result.onSuccess { exported ->
                _exportState.value = ExportUiState.Ready(
                    file = exported.file,
                    videoId = video.id,
                    hasAudioTrack = exported.hasAudioTrack,
                    usedArabicVoice = exported.usedArabicVoice,
                    totalDurationSec = exported.totalDurationSec
                )
                _snackbarMessage.value = "Rendered 9:16 MP4 (${exported.file.length() / 1024} KB) — ready to save to Gallery!"
            }.onFailure { err ->
                _exportState.value = ExportUiState.Error(
                    err.localizedMessage ?: "MP4 export failed on this device."
                )
            }
        }
    }

    fun saveExportedVideoToGallery(context: Context, videoTitle: String) {
        val current = _exportState.value as? ExportUiState.Ready ?: return
        if (current.isSavingToGallery) return

        viewModelScope.launch {
            _exportState.value = current.copy(isSavingToGallery = true)
            val saveResult = GalleryVideoSaver.saveVideoToGallery(
                context = context.applicationContext,
                mp4File = current.file,
                videoTitle = videoTitle
            )
            saveResult.onSuccess { exported ->
                _exportState.value = current.copy(
                    isSavingToGallery = false,
                    galleryUri = exported.uri,
                    galleryLocationLabel = exported.locationLabel
                )
                _snackbarMessage.value = "Saved to Gallery: ${exported.locationLabel}"
            }.onFailure { err ->
                _exportState.value = current.copy(isSavingToGallery = false)
                _snackbarMessage.value = err.localizedMessage ?: "Could not save video to Gallery."
            }
        }
    }

    fun updateVideoStatus(video: VideoProject, newStatus: String, newSlot: String = video.scheduledSlot) {
        viewModelScope.launch {
            if (video.status == "PUBLISHED") {
                _snackbarMessage.value = "Published videos are locked to preserve schedule history."
                return@launch
            }
            repository.updateVideoSchedule(
                videoId = video.id,
                status = newStatus,
                scheduledSlot = newSlot,
                bestPostTime = video.bestPostTime
            ).onSuccess {
                _snackbarMessage.value = "Updated status to $newStatus"
            }.onFailure { err ->
                _snackbarMessage.value = err.localizedMessage ?: "Failed to update status."
            }
        }
    }

    fun swapPrimaryHook(video: VideoProject, chosenHook: String) {
        viewModelScope.launch {
            if (video.status == "PUBLISHED") {
                _snackbarMessage.value = "Published videos cannot be edited."
                return@launch
            }
            val updatedScenes = video.scenes.mapIndexed { idx, scene ->
                if (idx == 0) scene.copy(voiceOverLine = chosenHook) else scene
            }
            repository.updateVideoHookAndCaption(
                videoId = video.id,
                primaryHook = chosenHook,
                caption = video.caption,
                scenes = updatedScenes
            ).onSuccess {
                _snackbarMessage.value = "Swapped primary 2-second hook!"
            }.onFailure { err ->
                _snackbarMessage.value = err.localizedMessage ?: "Failed to update hook."
            }
        }
    }

    fun deleteVideo(videoId: String) {
        viewModelScope.launch {
            repository.deleteVideoProject(videoId)
                .onSuccess {
                    if (_selectedVideoId.value == videoId) {
                        _selectedVideoId.value = null
                    }
                    _snackbarMessage.value = "Video deleted."
                }
                .onFailure { err ->
                    _snackbarMessage.value = err.localizedMessage ?: "Failed to delete video."
                }
        }
    }

    companion object {
        fun provideFactory(currentUserId: String): ViewModelProvider.Factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY]) {
                    "APPLICATION_KEY missing from CreationExtras"
                }
                val databaseId = app.getString(R.string.firestore_database_id)
                val db = FirebaseFirestore.getInstance(databaseId)
                StudioViewModel(
                    repository = StudioRepository(db),
                    aiGenerator = VideoAiGenerator(),
                    currentUserId = currentUserId
                )
            }
        }
    }
}
