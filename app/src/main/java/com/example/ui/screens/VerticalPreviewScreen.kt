package com.example.ui.screens

import android.content.Intent
import android.graphics.Bitmap
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.MusicOff
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.RecordVoiceOver
import androidx.compose.material.icons.filled.Repeat
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.FileProvider
import com.example.media.ArabicVoiceSynthesizer
import com.example.media.MultiVoiceTtsEngine
import com.example.media.ProceduralScorePlayer
import com.example.media.containsArabicScript
import com.example.model.VideoProject
import com.example.model.VideoScene
import com.example.model.resolveBundledSceneDrawable
import com.example.ui.theme.AntonFontFamily
import com.example.ui.theme.CoralFlare
import com.example.ui.theme.KineticYellow
import com.example.ui.theme.MintLive
import com.example.ui.theme.TangerineGlow
import com.example.viewmodel.ExportUiState
import com.example.viewmodel.SceneArtUiState
import kotlinx.coroutines.delay

@Composable
fun VerticalPreviewScreen(
    videos: List<VideoProject>,
    activeVideo: VideoProject?,
    sceneArtStates: Map<String, SceneArtUiState>,
    exportState: ExportUiState,
    onSelectVideo: (String) -> Unit,
    onGenerateSceneArt: (VideoProject, Int, VideoScene) -> Unit,
    onAssembleFullArabicVideo: (VideoProject) -> Unit,
    onExportMp4: (VideoProject) -> Unit,
    onSaveToGallery: (VideoProject) -> Unit,
    onSwapHook: (VideoProject, String) -> Unit,
    onShowMessage: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val ttsEngine = remember(context) { MultiVoiceTtsEngine(context) }
    val scorePlayer = remember { ProceduralScorePlayer() }

    var isPlaying by remember { mutableStateOf(false) }
    var voiceEnabled by remember { mutableStateOf(true) }
    var musicEnabled by remember { mutableStateOf(true) }
    var loopEnabled by remember { mutableStateOf(true) }
    var activeSceneIdx by remember(activeVideo?.id) { mutableIntStateOf(0) }
    var sceneProgress by remember(activeVideo?.id) { mutableFloatStateOf(0f) }
    var showingRenderedMp4 by remember(activeVideo?.id) { mutableStateOf(false) }

    val readyExportForActive = (exportState as? ExportUiState.Ready)
        ?.takeIf { activeVideo != null && it.videoId == activeVideo.id && it.file.exists() }

    // Automatically open real MP4 preview when assembly finishes
    LaunchedEffect(readyExportForActive?.file?.absolutePath) {
        if (readyExportForActive != null) {
            isPlaying = false
            ttsEngine.stop()
            scorePlayer.stop()
            showingRenderedMp4 = true
        } else {
            showingRenderedMp4 = false
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            ttsEngine.release()
            scorePlayer.stop()
        }
    }

    // Stop playback when switching videos
    LaunchedEffect(activeVideo?.id) {
        isPlaying = false
        ttsEngine.stop()
        scorePlayer.stop()
        activeSceneIdx = 0
        sceneProgress = 0f
    }

    // Manage procedural BGM playback
    LaunchedEffect(isPlaying, musicEnabled, activeVideo?.musicMood) {
        if (isPlaying && musicEnabled && activeVideo != null) {
            scorePlayer.start(scope, activeVideo.musicMood)
        } else {
            scorePlayer.stop()
        }
    }

    // Drive scene timeline + multi-character TTS narration
    LaunchedEffect(isPlaying, activeSceneIdx, activeVideo?.id, voiceEnabled) {
        val video = activeVideo ?: return@LaunchedEffect
        val scenes = video.scenes
        if (!isPlaying || scenes.isEmpty()) {
            ttsEngine.stop()
            return@LaunchedEffect
        }
        val safeIdx = activeSceneIdx.coerceIn(0, scenes.lastIndex)
        val scene = scenes[safeIdx]
        sceneProgress = 0f

        var ttsFinished = false
        if (voiceEnabled) {
            val spoke = ttsEngine.speakScene(
                scene = scene,
                languageCode = video.languageCode,
                onWordRange = { _, _ -> },
                onFinished = { ttsFinished = true }
            )
            if (!spoke) ttsFinished = true
        } else {
            ttsEngine.stop()
            ttsFinished = true
        }

        val targetMs = (scene.durationSec.coerceIn(4L, 14L) * 1000L)
        val tickMs = 60L
        var elapsed = 0L
        while (isPlaying && elapsed < targetMs) {
            delay(tickMs)
            elapsed += tickMs
            sceneProgress = (elapsed.toFloat() / targetMs.toFloat()).coerceIn(0f, 1f)
            if (ttsFinished && elapsed >= (targetMs * 0.72f).toLong()) {
                break
            }
        }
        if (isPlaying) {
            sceneProgress = 1f
            if (safeIdx < scenes.lastIndex) {
                activeSceneIdx = safeIdx + 1
            } else if (loopEnabled) {
                activeSceneIdx = 0
            } else {
                isPlaying = false
            }
        }
    }

    if (activeVideo == null) {
        Box(
            modifier = modifier.fillMaxSize(),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = "Loading finished sample studio...",
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        return
    }

    val safeSceneIdx = activeSceneIdx.coerceIn(0, (activeVideo.scenes.size - 1).coerceAtLeast(0))
    val currentScene = activeVideo.scenes.getOrNull(safeSceneIdx)
    val generatedBitmap: Bitmap? = (sceneArtStates["${activeVideo.id}_$safeSceneIdx"] as? SceneArtUiState.Success)?.bitmap
    val readyImageCount = activeVideo.scenes.indices.count { idx ->
        sceneArtStates["${activeVideo.id}_$idx"] is SceneArtUiState.Success ||
            resolveBundledSceneDrawable(activeVideo.scenes[idx].bundledDrawableKey) != null
    }

    val shareMp4Action: (java.io.File) -> Unit = { file ->
        val uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            file
        )
        val shareIntent = Intent(Intent.ACTION_SEND).apply {
            type = "video/mp4"
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_TEXT, "${activeVideo.caption}\n${activeVideo.hashtags.joinToString(" ")}")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(shareIntent, "Share 9:16 Video"))
    }

    val openInGalleryAction: (android.net.Uri) -> Unit = { uri ->
        val viewIntent = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(uri, "video/mp4")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        runCatching { context.startActivity(viewIntent) }
            .onFailure { onShowMessage("Video saved in Gallery under Movies/ShortCraft.") }
    }

    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val isWide = maxWidth >= 760.dp

        if (isWide) {
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 20.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(20.dp)
            ) {
                Column(
                    modifier = Modifier
                        .width(340.dp)
                        .fillMaxHeight()
                        .verticalScroll(rememberScrollState()),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    if (showingRenderedMp4 && readyExportForActive != null) {
                        RenderedMp4StagePlayer(
                            mp4File = readyExportForActive.file,
                            totalDurationSec = readyExportForActive.totalDurationSec,
                            hasAudioTrack = readyExportForActive.hasAudioTrack
                        )
                    } else {
                        VerticalStagePlayer(
                            video = activeVideo,
                            scene = currentScene,
                            sceneIndex = safeSceneIdx,
                            sceneProgress = sceneProgress,
                            generatedBitmap = generatedBitmap,
                            isPlaying = isPlaying,
                            voiceEnabled = voiceEnabled,
                            musicEnabled = musicEnabled,
                            loopEnabled = loopEnabled,
                            onTogglePlay = { isPlaying = !isPlaying },
                            onNextScene = {
                                if (activeVideo.scenes.isNotEmpty()) {
                                    activeSceneIdx = (safeSceneIdx + 1) % activeVideo.scenes.size
                                }
                            },
                            onToggleVoice = { voiceEnabled = !voiceEnabled },
                            onToggleMusic = { musicEnabled = !musicEnabled },
                            onToggleLoop = { loopEnabled = !loopEnabled }
                        )
                    }
                    Spacer(modifier = Modifier.height(12.dp))
                    FullVideoProductionCard(
                        totalScenes = activeVideo.scenes.size,
                        readyImageCount = readyImageCount,
                        exportState = exportState,
                        showingRenderedMp4 = showingRenderedMp4 && readyExportForActive != null,
                        onAssembleFullArabicVideo = {
                            isPlaying = false
                            ttsEngine.stop()
                            scorePlayer.stop()
                            onAssembleFullArabicVideo(activeVideo)
                        },
                        onQuickRenderMp4 = {
                            isPlaying = false
                            ttsEngine.stop()
                            scorePlayer.stop()
                            onExportMp4(activeVideo)
                        },
                        onToggleMp4Preview = {
                            if (readyExportForActive != null) {
                                isPlaying = false
                                ttsEngine.stop()
                                scorePlayer.stop()
                                showingRenderedMp4 = !showingRenderedMp4
                            }
                        },
                        onSaveToGallery = { onSaveToGallery(activeVideo) },
                        onOpenInGallery = openInGalleryAction,
                        onShareFile = shareMp4Action
                    )
                }

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    EpisodePickerStrip(videos = videos, activeVideo = activeVideo, onSelectVideo = onSelectVideo)
                    DeliverableInspector(
                        video = activeVideo,
                        activeSceneIndex = safeSceneIdx,
                        sceneArtStates = sceneArtStates,
                        onSelectScene = { idx ->
                            showingRenderedMp4 = false
                            activeSceneIdx = idx
                        },
                        onGenerateSceneArt = { idx, sc -> onGenerateSceneArt(activeVideo, idx, sc) },
                        onSwapHook = { hook -> onSwapHook(activeVideo, hook) },
                        onCopyMessage = onShowMessage
                    )
                }
            }
        } else {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                EpisodePickerStrip(videos = videos, activeVideo = activeVideo, onSelectVideo = onSelectVideo)

                Box(modifier = Modifier.widthIn(max = 330.dp)) {
                    if (showingRenderedMp4 && readyExportForActive != null) {
                        RenderedMp4StagePlayer(
                            mp4File = readyExportForActive.file,
                            totalDurationSec = readyExportForActive.totalDurationSec,
                            hasAudioTrack = readyExportForActive.hasAudioTrack
                        )
                    } else {
                        VerticalStagePlayer(
                            video = activeVideo,
                            scene = currentScene,
                            sceneIndex = safeSceneIdx,
                            sceneProgress = sceneProgress,
                            generatedBitmap = generatedBitmap,
                            isPlaying = isPlaying,
                            voiceEnabled = voiceEnabled,
                            musicEnabled = musicEnabled,
                            loopEnabled = loopEnabled,
                            onTogglePlay = { isPlaying = !isPlaying },
                            onNextScene = {
                                if (activeVideo.scenes.isNotEmpty()) {
                                    activeSceneIdx = (safeSceneIdx + 1) % activeVideo.scenes.size
                                }
                            },
                            onToggleVoice = { voiceEnabled = !voiceEnabled },
                            onToggleMusic = { musicEnabled = !musicEnabled },
                            onToggleLoop = { loopEnabled = !loopEnabled }
                        )
                    }
                }

                FullVideoProductionCard(
                    totalScenes = activeVideo.scenes.size,
                    readyImageCount = readyImageCount,
                    exportState = exportState,
                    showingRenderedMp4 = showingRenderedMp4 && readyExportForActive != null,
                    onAssembleFullArabicVideo = {
                        isPlaying = false
                        ttsEngine.stop()
                        scorePlayer.stop()
                        onAssembleFullArabicVideo(activeVideo)
                    },
                    onQuickRenderMp4 = {
                        isPlaying = false
                        ttsEngine.stop()
                        scorePlayer.stop()
                        onExportMp4(activeVideo)
                    },
                    onToggleMp4Preview = {
                        if (readyExportForActive != null) {
                            isPlaying = false
                            ttsEngine.stop()
                            scorePlayer.stop()
                            showingRenderedMp4 = !showingRenderedMp4
                        }
                    },
                    onSaveToGallery = { onSaveToGallery(activeVideo) },
                    onOpenInGallery = openInGalleryAction,
                    onShareFile = shareMp4Action
                )

                DeliverableInspector(
                    video = activeVideo,
                    activeSceneIndex = safeSceneIdx,
                    sceneArtStates = sceneArtStates,
                    onSelectScene = { idx ->
                        showingRenderedMp4 = false
                        activeSceneIdx = idx
                    },
                    onGenerateSceneArt = { idx, sc -> onGenerateSceneArt(activeVideo, idx, sc) },
                    onSwapHook = { hook -> onSwapHook(activeVideo, hook) },
                    onCopyMessage = onShowMessage
                )

                Spacer(modifier = Modifier.height(16.dp))
            }
        }
    }
}

@Composable
private fun EpisodePickerStrip(
    videos: List<VideoProject>,
    activeVideo: VideoProject,
    onSelectVideo: (String) -> Unit
) {
    LazyRow(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        contentPadding = PaddingValues(vertical = 2.dp)
    ) {
        items(videos, key = { it.id }) { item ->
            val selected = item.id == activeVideo.id
            FilterChip(
                selected = selected,
                onClick = { onSelectVideo(item.id) },
                label = {
                    Text(
                        text = if (item.status == "SAMPLE") "Sample: ${item.title}" else "${item.nicheName.take(14)} #${item.episodeNumber}",
                        style = MaterialTheme.typography.labelMedium
                    )
                },
                modifier = Modifier.testTag("video_chip_${item.id}")
            )
        }
    }
}

@Composable
private fun VerticalStagePlayer(
    video: VideoProject,
    scene: VideoScene?,
    sceneIndex: Int,
    sceneProgress: Float,
    generatedBitmap: Bitmap?,
    isPlaying: Boolean,
    voiceEnabled: Boolean,
    musicEnabled: Boolean,
    loopEnabled: Boolean,
    onTogglePlay: () -> Unit,
    onNextScene: () -> Unit,
    onToggleVoice: () -> Unit,
    onToggleMusic: () -> Unit,
    onToggleLoop: () -> Unit
) {
    val infiniteTransition = rememberInfiniteTransition(label = "ken_burns")
    val kenBurnsScale by infiniteTransition.animateFloat(
        initialValue = 1.0f,
        targetValue = if (isPlaying) 1.10f else 1.02f,
        animationSpec = infiniteRepeatable(
            animation = tween(5500, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "scale"
    )

    val drawableRes = scene?.let { resolveBundledSceneDrawable(it.bundledDrawableKey) }

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(9f / 16f)
                .clip(RoundedCornerShape(26.dp))
                .border(
                    width = 1.5.dp,
                    brush = Brush.linearGradient(listOf(CoralFlare, TangerineGlow)),
                    shape = RoundedCornerShape(26.dp)
                )
                .clickable(onClick = onTogglePlay)
                .testTag("vertical_stage_player")
        ) {
            // Scene visual background
            when {
                generatedBitmap != null -> {
                    Image(
                        bitmap = generatedBitmap.asImageBitmap(),
                        contentDescription = scene?.visualCue ?: "Generated vertical scene",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .fillMaxSize()
                            .graphicsLayer(scaleX = kenBurnsScale, scaleY = kenBurnsScale)
                    )
                }
                drawableRes != null -> {
                    Image(
                        painter = painterResource(id = drawableRes),
                        contentDescription = scene?.visualCue ?: "Sample vertical scene",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .fillMaxSize()
                            .graphicsLayer(scaleX = kenBurnsScale, scaleY = kenBurnsScale)
                    )
                }
                else -> {
                    val bgColors = listOf(
                        listOf(Color(0xFF331438), Color(0xFF131122)),
                        listOf(Color(0xFF112D3E), Color(0xFF0E0D1B)),
                        listOf(Color(0xFF3D2111), Color(0xFF150E1D)),
                        listOf(Color(0xFF123328), Color(0xFF0E101C))
                    )[sceneIndex % 4]
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(Brush.verticalGradient(bgColors)),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(
                            modifier = Modifier.padding(24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                text = "SCENE ${scene?.sceneNumber ?: 1} VISUAL CUE",
                                style = MaterialTheme.typography.labelSmall,
                                color = TangerineGlow
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = scene?.visualCue.orEmpty(),
                                style = MaterialTheme.typography.bodyMedium,
                                color = Color.White.copy(alpha = 0.85f),
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                }
            }

            // Readability vignette scrim
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            0f to Color.Black.copy(alpha = 0.55f),
                            0.35f to Color.Transparent,
                            0.55f to Color.Transparent,
                            1f to Color.Black.copy(alpha = 0.88f)
                        )
                    )
            )

            // Top TikTok/Reels Segmented Progress Bar + Status Chip
            Column(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .fillMaxWidth()
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    val count = video.scenes.size.coerceAtLeast(1)
                    for (i in 0 until count) {
                        val fill = when {
                            i < sceneIndex -> 1f
                            i == sceneIndex -> sceneProgress
                            else -> 0f
                        }
                        LinearProgressIndicator(
                            progress = { fill },
                            modifier = Modifier
                                .weight(1f)
                                .height(3.5.dp)
                                .clip(CircleShape),
                            color = CoralFlare,
                            trackColor = Color.White.copy(alpha = 0.3f)
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        color = Color.Black.copy(alpha = 0.62f),
                        shape = CircleShape
                    ) {
                        Text(
                            text = "${video.nicheName} • ${video.durationSeconds}s",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                    Surface(
                        color = MintLive.copy(alpha = 0.22f),
                        shape = CircleShape,
                        modifier = Modifier.border(1.dp, MintLive.copy(alpha = 0.7f), CircleShape)
                    ) {
                        Text(
                            text = "NO WATERMARK",
                            style = MaterialTheme.typography.labelSmall,
                            color = MintLive,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }
                }
            }

            // Center Play/Pause overlay when paused
            if (!isPlaying) {
                Surface(
                    color = CoralFlare.copy(alpha = 0.92f),
                    shape = CircleShape,
                    modifier = Modifier
                        .align(Alignment.Center)
                        .size(68.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Filled.PlayArrow,
                            contentDescription = "Play vertical sample video",
                            tint = Color.White,
                            modifier = Modifier.size(38.dp)
                        )
                    }
                }
            }

            // Bottom Character Badge + Bold Kinetic Subtitles with Highlighted Keyword
            Column(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 18.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (scene != null) {
                    Surface(
                        color = Color.Black.copy(alpha = 0.72f),
                        shape = CircleShape,
                        modifier = Modifier.border(1.dp, TangerineGlow.copy(alpha = 0.7f), CircleShape)
                    ) {
                        Text(
                            text = "${scene.characterName}  •  ${scene.shotType}",
                            style = MaterialTheme.typography.labelSmall,
                            color = TangerineGlow,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
                        )
                    }

                    KineticSubtitleText(
                        text = scene.onScreenText,
                        highlightedKeyword = scene.highlightedKeyword,
                        sceneProgress = sceneProgress,
                        isPlaying = isPlaying
                    )

                    Text(
                        text = scene.voiceOverLine,
                        style = MaterialTheme.typography.bodySmall.copy(
                            textDirection = TextDirection.Content
                        ),
                        color = Color.White.copy(alpha = 0.88f),
                        textAlign = TextAlign.Center,
                        maxLines = 2
                    )
                }
            }
        }

        // Compact Playback Toolbar
        Surface(
            color = MaterialTheme.colorScheme.surface,
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier
                .fillMaxWidth()
                .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(16.dp))
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = onTogglePlay,
                    modifier = Modifier.testTag("play_pause_button")
                ) {
                    Icon(
                        imageVector = if (isPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                        contentDescription = if (isPlaying) "Pause preview" else "Play preview",
                        tint = CoralFlare
                    )
                }
                IconButton(
                    onClick = onNextScene,
                    modifier = Modifier.testTag("next_scene_button")
                ) {
                    Icon(
                        imageVector = Icons.Filled.SkipNext,
                        contentDescription = "Next scene",
                        tint = MaterialTheme.colorScheme.onSurface
                    )
                }
                IconButton(
                    onClick = onToggleVoice,
                    modifier = Modifier.testTag("toggle_voice_button")
                ) {
                    Icon(
                        imageVector = if (voiceEnabled) Icons.Filled.RecordVoiceOver else Icons.AutoMirrored.Filled.VolumeOff,
                        contentDescription = "Toggle multi-character voice-over",
                        tint = if (voiceEnabled) MintLive else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                IconButton(
                    onClick = onToggleMusic,
                    modifier = Modifier.testTag("toggle_music_button")
                ) {
                    Icon(
                        imageVector = if (musicEnabled) Icons.Filled.MusicNote else Icons.Filled.MusicOff,
                        contentDescription = "Toggle royalty-free background music",
                        tint = if (musicEnabled) TangerineGlow else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                IconButton(
                    onClick = onToggleLoop,
                    modifier = Modifier.testTag("toggle_loop_button")
                ) {
                    Icon(
                        imageVector = Icons.Filled.Repeat,
                        contentDescription = "Toggle seamless loop ending",
                        tint = if (loopEnabled) CoralFlare else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

@Composable
private fun KineticSubtitleText(
    text: String,
    highlightedKeyword: String,
    sceneProgress: Float,
    isPlaying: Boolean
) {
    val trimmed = text.trim()
    val isArabic = containsArabicScript(trimmed)
    val display = if (isArabic) trimmed else trimmed.uppercase()
    val windows = remember(display, highlightedKeyword) {
        ArabicVoiceSynthesizer.computeWordHighlightWindows(display, highlightedKeyword)
    }

    val activeWord = if (isPlaying && windows.isNotEmpty()) {
        val spokenPos = (sceneProgress / 0.92f).coerceIn(0f, 0.999f)
        windows.firstOrNull { spokenPos >= it.startFraction && spokenPos < it.endFraction }
            ?: windows.lastOrNull()
    } else {
        null
    }

    val annotated = buildAnnotatedString {
        if (windows.isEmpty()) {
            withStyle(SpanStyle(color = Color.White)) { append(display) }
        } else {
            var cursor = 0
            windows.forEach { win ->
                val start = win.startCharIndex.coerceIn(cursor, display.length)
                val end = win.endCharIndex.coerceIn(start, display.length)
                if (start > cursor) {
                    withStyle(SpanStyle(color = Color.White)) {
                        append(display.substring(cursor, start))
                    }
                }
                when {
                    win == activeWord -> {
                        withStyle(
                            SpanStyle(
                                color = Color(0xFF11101C),
                                background = KineticYellow,
                                fontWeight = FontWeight.ExtraBold
                            )
                        ) {
                            append(display.substring(start, end))
                        }
                    }
                    win.isKeyword -> {
                        withStyle(
                            SpanStyle(
                                color = KineticYellow,
                                background = Color.Black.copy(alpha = 0.55f),
                                fontWeight = FontWeight.Bold
                            )
                        ) {
                            append(display.substring(start, end))
                        }
                    }
                    else -> {
                        withStyle(SpanStyle(color = Color.White)) {
                            append(display.substring(start, end))
                        }
                    }
                }
                cursor = end
            }
            if (cursor < display.length) {
                withStyle(SpanStyle(color = Color.White)) {
                    append(display.substring(cursor))
                }
            }
        }
    }

    Surface(
        color = Color.Black.copy(alpha = 0.48f),
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Text(
            text = annotated,
            style = TextStyle(
                fontFamily = if (isArabic) FontFamily.SansSerif else AntonFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = if (isArabic) 22.sp else 25.sp,
                lineHeight = if (isArabic) 30.sp else 30.sp,
                textAlign = TextAlign.Center,
                textDirection = if (isArabic) TextDirection.Rtl else TextDirection.Content
            ),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 6.dp)
        )
    }
}

