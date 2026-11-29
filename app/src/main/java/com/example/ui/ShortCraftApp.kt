package com.example.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CloudQueue
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.PlayCircle
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.CloudQueue
import androidx.compose.material.icons.outlined.GridView
import androidx.compose.material.icons.outlined.PlayCircle
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.R
import com.example.firebase.authStateFlow
import com.example.firebase.signOutUser
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.AutomateGuideScreen
import com.example.ui.screens.CreateEpisodeScreen
import com.example.ui.screens.PilotBoardScreen
import com.example.ui.screens.VerticalPreviewScreen
import com.example.ui.theme.MintLive
import com.example.viewmodel.GenerationUiState
import com.example.viewmodel.ScriptGeneratorViewModel
import com.example.viewmodel.StudioViewModel
import com.example.viewmodel.UiState
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch

enum class StudioTab(
    val route: String,
    val labelRes: Int,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
) {
    PREVIEW("studio_preview", R.string.nav_preview, Icons.Filled.PlayCircle, Icons.Outlined.PlayCircle),
    PILOT("pilot_board", R.string.nav_pilot, Icons.Filled.GridView, Icons.Outlined.GridView),
    CREATE("ai_create", R.string.nav_create, Icons.Filled.AutoAwesome, Icons.Outlined.AutoAwesome),
    AUTOMATE("free_automate", R.string.nav_automate, Icons.Filled.CloudQueue, Icons.Outlined.CloudQueue)
}

@Composable
fun ShortCraftRoot() {
    val auth = Firebase.auth
    val currentUser by auth.authStateFlow().collectAsStateWithLifecycle(initialValue = auth.currentUser)
    val user = currentUser

    if (user == null) {
        AuthScreen(onAuthSuccess = {})
    } else {
        val uid = user.uid
        key(uid) {
            ShortCraftWorkspace(currentUserId = uid)
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ShortCraftWorkspace(currentUserId: String) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    val studioViewModel: StudioViewModel = viewModel(
        key = currentUserId,
        factory = StudioViewModel.provideFactory(currentUserId)
    )
    val scriptGeneratorViewModel: ScriptGeneratorViewModel = viewModel(
        key = "script_gen_$currentUserId",
        factory = ScriptGeneratorViewModel.provideFactory(currentUserId)
    )

    val nichesState by studioViewModel.nichesState.collectAsStateWithLifecycle()
    val videosState by studioViewModel.videosState.collectAsStateWithLifecycle()
    val selectedVideoId by studioViewModel.selectedVideoId.collectAsStateWithLifecycle()
    val sceneArtStates by studioViewModel.sceneArtStates.collectAsStateWithLifecycle()
    val exportState by studioViewModel.exportState.collectAsStateWithLifecycle()
    val snackbarMessage by studioViewModel.snackbarMessage.collectAsStateWithLifecycle()

    val scriptGenState by scriptGeneratorViewModel.uiState.collectAsStateWithLifecycle()
    val scriptGenEvent by scriptGeneratorViewModel.eventMessage.collectAsStateWithLifecycle()

    var currentTab by rememberSaveable { mutableStateOf(StudioTab.PREVIEW) }
    val snackbarHostState = remember { SnackbarHostState() }

    // Return to main Studio tab on Back press from secondary tabs
    BackHandler(enabled = currentTab != StudioTab.PREVIEW) {
        currentTab = StudioTab.PREVIEW
    }

    LaunchedEffect(snackbarMessage) {
        snackbarMessage?.let { msg ->
            snackbarHostState.showSnackbar(msg)
            studioViewModel.clearSnackbar()
        }
    }

    LaunchedEffect(scriptGenEvent) {
        scriptGenEvent?.let { msg ->
            snackbarHostState.showSnackbar(msg)
            scriptGeneratorViewModel.consumeEventMessage()
        }
    }

    val niches = (nichesState as? UiState.Success)?.data.orEmpty()
    val videos = (videosState as? UiState.Success)?.data.orEmpty()
    val activeVideo = videos.firstOrNull { it.id == selectedVideoId } ?: videos.firstOrNull()

    LaunchedEffect(videos) {
        scriptGeneratorViewModel.reconcileWithSyncedVideos(videos)
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useRail = maxWidth >= 720.dp

        Scaffold(
            contentWindowInsets = WindowInsets.safeDrawing,
            snackbarHost = { SnackbarHost(snackbarHostState) },
            topBar = {
                TopAppBar(
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = MaterialTheme.colorScheme.background,
                        titleContentColor = MaterialTheme.colorScheme.onBackground
                    ),
                    title = {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = stringResource(R.string.app_name),
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold
                            )
                            Spacer(Modifier.width(10.dp))
                            Surface(
                                color = MintLive.copy(alpha = 0.16f),
                                shape = CircleShape
                            ) {
                                Text(
                                    text = "${videos.size}/10 Pilot",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MintLive,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                )
                            }
                        }
                    },
                    actions = {
                        IconButton(
                            onClick = { signOutUser(credentialManager, scope) },
                            modifier = Modifier.testTag("sign_out_button")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.Logout,
                                contentDescription = stringResource(R.string.sign_out),
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                )
            },
            bottomBar = {
                if (!useRail) {
                    NavigationBar(containerColor = MaterialTheme.colorScheme.surface) {
                        StudioTab.entries.forEach { tab ->
                            val selected = currentTab == tab
                            NavigationBarItem(
                                selected = selected,
                                onClick = { currentTab = tab },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = stringResource(tab.labelRes)
                                    )
                                },
                                label = { Text(stringResource(tab.labelRes)) },
                                modifier = Modifier.testTag("nav_tab_${tab.route}")
                            )
                        }
                    }
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (useRail) {
                    NavigationRail(containerColor = MaterialTheme.colorScheme.surface) {
                        StudioTab.entries.forEach { tab ->
                            val selected = currentTab == tab
                            NavigationRailItem(
                                selected = selected,
                                onClick = { currentTab = tab },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = stringResource(tab.labelRes)
                                    )
                                },
                                label = { Text(stringResource(tab.labelRes)) },
                                modifier = Modifier.testTag("rail_tab_${tab.route}")
                            )
                        }
                    }
                }

                Box(modifier = Modifier.weight(1f).fillMaxSize()) {
                    val loadingError = (nichesState as? UiState.Error)?.message
                        ?: (videosState as? UiState.Error)?.message

                    when {
                        loadingError != null -> {
                            Column(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(24.dp),
                                verticalArrangement = Arrangement.Center,
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Text(
                                    text = "Unable to sync workspace",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.error
                                )
                                Text(
                                    text = loadingError,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }

                        nichesState is UiState.Loading && videosState is UiState.Loading -> {
                            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                CircularProgressIndicator(modifier = Modifier.size(36.dp))
                            }
                        }

                        else -> {
                            when (currentTab) {
                                StudioTab.PREVIEW -> VerticalPreviewScreen(
                                    videos = videos,
                                    activeVideo = activeVideo,
                                    sceneArtStates = sceneArtStates,
                                    exportState = exportState,
                                    onSelectVideo = { studioViewModel.selectVideo(it) },
                                    onGenerateSceneArt = { video, idx, scene ->
                                        studioViewModel.generateSceneFrame(video, idx, scene)
                                    },
                                    onAssembleFullArabicVideo = { video ->
                                        studioViewModel.assembleFullArabicVideo(context, video)
                                    },
                                    onExportMp4 = { video ->
                                        studioViewModel.exportVideoToMp4(context, video)
                                    },
                                    onSaveToGallery = { video ->
                                        studioViewModel.saveExportedVideoToGallery(context, video.title)
                                    },
                                    onSwapHook = { video, hook ->
                                        studioViewModel.swapPrimaryHook(video, hook)
                                    },
                                    onShowMessage = { msg ->
                                        // Surface quick copy feedback via Snackbar
                                        scope.launchSnackbar(snackbarHostState, msg)
                                    }
                                )

                                StudioTab.PILOT -> PilotBoardScreen(
                                    niches = niches,
                                    videos = videos,
                                    isGenerating = scriptGenState.generationState is GenerationUiState.Generating,
                                    onEditNiche = { id, name, premise, tone, audience, lang ->
                                        studioViewModel.updateNiche(id, name, premise, tone, audience, lang)
                                    },
                                    onGenerateForNiche = { niche, existingCount ->
                                        scriptGeneratorViewModel.selectNiche(niche)
                                        currentTab = StudioTab.CREATE
                                        scriptGeneratorViewModel.generateSingleEpisode(
                                            niche = niche,
                                            existingVideosInNiche = existingCount,
                                            onVideoCreated = { newId -> studioViewModel.selectVideo(newId) }
                                        )
                                    },
                                    onOpenVideoPreview = { videoId ->
                                        studioViewModel.selectVideo(videoId)
                                        currentTab = StudioTab.PREVIEW
                                    },
                                    onDeleteVideo = { studioViewModel.deleteVideo(it) }
                                )

                                StudioTab.CREATE -> CreateEpisodeScreen(
                                    niches = niches,
                                    videos = videos,
                                    uiState = scriptGenState,
                                    onSelectNiche = scriptGeneratorViewModel::selectNiche,
                                    onSelectPlatform = scriptGeneratorViewModel::selectTargetPlatform,
                                    onSelectTone = scriptGeneratorViewModel::selectEmotionalTone,
                                    onUpdateCustomTopic = scriptGeneratorViewModel::updateCustomTopic,
                                    onSelectDuration = scriptGeneratorViewModel::selectDuration,
                                    onSelectLanguage = scriptGeneratorViewModel::selectLanguage,
                                    onSelectHookStrategy = scriptGeneratorViewModel::selectHookStrategy,
                                    onSelectPacingPreset = scriptGeneratorViewModel::selectPacingPreset,
                                    onUpdateEmotionalBeatsArc = scriptGeneratorViewModel::updateEmotionalBeatsArc,
                                    onUpdateSceneVisualStyle = scriptGeneratorViewModel::updateSceneVisualStyle,
                                    onToggleAdvancedTemplate = scriptGeneratorViewModel::toggleAdvancedTemplate,
                                    onTogglePromptPreview = scriptGeneratorViewModel::togglePromptPreview,
                                    onGenerateSingle = { niche, existingCount ->
                                        scriptGeneratorViewModel.generateSingleEpisode(
                                            niche = niche,
                                            existingVideosInNiche = existingCount,
                                            onVideoCreated = { newId -> studioViewModel.selectVideo(newId) }
                                        )
                                    },
                                    onAutoFillBatch = { allNiches, allVideos ->
                                        scriptGeneratorViewModel.autoFillPilotBatch(
                                            niches = allNiches,
                                            existingVideos = allVideos,
                                            onLastVideoCreated = { lastId -> studioViewModel.selectVideo(lastId) }
                                        )
                                    },
                                    onSelectHistoryScript = scriptGeneratorViewModel::selectScriptFromHistory,
                                    onDismissActiveScript = scriptGeneratorViewModel::dismissActiveScriptCard,
                                    onOpenCreatedVideo = { createdId ->
                                        studioViewModel.selectVideo(createdId)
                                        currentTab = StudioTab.PREVIEW
                                    },
                                    onBuildArabicVideo = { project ->
                                        studioViewModel.selectVideo(project.id)
                                        currentTab = StudioTab.PREVIEW
                                        studioViewModel.assembleFullArabicVideo(context, project)
                                    },
                                    onCopyMessage = { msg ->
                                        scope.launchSnackbar(snackbarHostState, msg)
                                    }
                                )

                                StudioTab.AUTOMATE -> AutomateGuideScreen(
                                    niches = niches,
                                    videos = videos,
                                    onUpdateStatus = { video, status ->
                                        studioViewModel.updateVideoStatus(video, status)
                                    },
                                    onCopyMessage = { msg ->
                                        scope.launchSnackbar(snackbarHostState, msg)
                                    }
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

private fun CoroutineScope.launchSnackbar(
    hostState: SnackbarHostState,
    message: String
) {
    launch {
        hostState.showSnackbar(message)
    }
}
