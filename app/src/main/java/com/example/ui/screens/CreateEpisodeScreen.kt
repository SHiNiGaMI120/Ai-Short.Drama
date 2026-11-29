package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Devices
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Mood
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.ai.EmotionalTone
import com.example.ai.GeminiPromptTemplate
import com.example.ai.HookStrategy
import com.example.ai.PacingPreset
import com.example.ai.TargetPlatform
import com.example.model.Niche
import com.example.model.VideoProject
import com.example.ui.theme.CoralFlare
import com.example.ui.theme.MintLive
import com.example.ui.theme.TangerineGlow
import com.example.viewmodel.GenerationUiState
import com.example.viewmodel.ScriptGeneratorUiState

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CreateEpisodeScreen(
    niches: List<Niche>,
    videos: List<VideoProject>,
    uiState: ScriptGeneratorUiState,
    onSelectNiche: (Niche) -> Unit,
    onSelectPlatform: (TargetPlatform) -> Unit,
    onSelectTone: (EmotionalTone) -> Unit,
    onUpdateCustomTopic: (String) -> Unit,
    onSelectDuration: (Int) -> Unit,
    onSelectLanguage: (String) -> Unit,
    onSelectHookStrategy: (HookStrategy) -> Unit,
    onSelectPacingPreset: (PacingPreset) -> Unit,
    onUpdateEmotionalBeatsArc: (String) -> Unit,
    onUpdateSceneVisualStyle: (String) -> Unit,
    onToggleAdvancedTemplate: () -> Unit,
    onTogglePromptPreview: () -> Unit,
    onGenerateSingle: (Niche, Int) -> Unit,
    onAutoFillBatch: (List<Niche>, List<VideoProject>) -> Unit,
    onSelectHistoryScript: (String) -> Unit,
    onDismissActiveScript: () -> Unit,
    onOpenCreatedVideo: (String) -> Unit,
    onBuildArabicVideo: (VideoProject) -> Unit,
    onCopyMessage: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val clipboard = LocalClipboardManager.current

    val selectedNiche = niches.firstOrNull { it.id == uiState.selectedNicheId } ?: niches.firstOrNull()
    val missingPilotCount = niches.sumOf { n -> (2 - videos.count { it.nicheId == n.id }).coerceAtLeast(0) }
    val generationState = uiState.generationState
    val isBusy = generationState is GenerationUiState.Generating
    val promptConfig = remember(uiState) { uiState.toPromptConfig() }

    val compiledPrompt = remember(
        selectedNiche,
        uiState.customTopic,
        uiState.targetDurationSec,
        uiState.languageCode,
        promptConfig,
        videos.size
    ) {
        selectedNiche?.let { niche ->
            val nextEp = (videos.count { it.nicheId == niche.id } + 1).toLong()
            GeminiPromptTemplate.buildPrompt(
                niche = niche,
                episodeNumber = nextEp,
                customTopic = uiState.customTopic,
                targetDurationSec = uiState.targetDurationSec,
                languageCode = uiState.languageCode,
                config = promptConfig
            )
        }.orEmpty()
    }

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 720.dp)
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Primary Form Card: Niche + Target Platform + Emotional Tone + Gemini Action
            Surface(
                color = MaterialTheme.colorScheme.surface,
                shape = RoundedCornerShape(22.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(22.dp))
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Text(
                        text = "GEMINI AI SCRIPT GENERATOR",
                        style = MaterialTheme.typography.labelSmall,
                        color = TangerineGlow
                    )
                    Text(
                        text = "Generate Structured 9:16 Video Script",
                        style = MaterialTheme.typography.headlineSmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )

                    // 1. Video Niche Selector
                    Text(
                        text = "1. Video Niche",
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        niches.forEach { niche ->
                            FilterChip(
                                selected = niche.id == selectedNiche?.id,
                                onClick = { onSelectNiche(niche) },
                                label = { Text("N${niche.slotIndex}: ${niche.name}") },
                                modifier = Modifier.testTag("create_niche_chip_${niche.slotIndex}")
                            )
                        }
                    }
                    selectedNiche?.let {
                        Text(
                            text = it.premise,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    // 2. Target Platform Selector
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Filled.Devices,
                            contentDescription = null,
                            tint = MintLive,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = "2. Target Platform",
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        TargetPlatform.entries.forEach { platform ->
                            FilterChip(
                                selected = uiState.targetPlatform == platform,
                                onClick = { onSelectPlatform(platform) },
                                label = { Text(platform.label) },
                                modifier = Modifier.testTag("platform_chip_${platform.name}")
                            )
                        }
                    }

                    // 3. Emotional Tone Selector
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Filled.Mood,
                            contentDescription = null,
                            tint = TangerineGlow,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = "3. Emotional Tone",
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        EmotionalTone.entries.forEach { tone ->
                            FilterChip(
                                selected = uiState.emotionalTone == tone,
                                onClick = { onSelectTone(tone) },
                                label = { Text(tone.label) },
                                modifier = Modifier.testTag("tone_chip_${tone.name}")
                            )
                        }
                    }
                    Text(
                        text = uiState.emotionalTone.directive,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    // Optional Story Twist + Runtime & Language
                    OutlinedTextField(
                        value = uiState.customTopic,
                        onValueChange = onUpdateCustomTopic,
                        label = { Text("Optional Story Idea / Twist") },
                        placeholder = { Text("e.g., A jealous strawberry frames a banana before brunch...") },
                        minLines = 2,
                        maxLines = 3,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("custom_topic_input")
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Duration", style = MaterialTheme.typography.labelLarge)
                            Spacer(modifier = Modifier.height(6.dp))
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                listOf(30, 40, 55).forEach { sec ->
                                    FilterChip(
                                        selected = uiState.targetDurationSec == sec,
                                        onClick = { onSelectDuration(sec) },
                                        label = { Text("${sec}s") },
                                        modifier = Modifier.testTag("duration_chip_$sec")
                                    )
                                }
                            }
                        }

                        Column(modifier = Modifier.weight(1f)) {
                            Text("Language", style = MaterialTheme.typography.labelLarge)
                            Spacer(modifier = Modifier.height(6.dp))
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                FilterChip(
                                    selected = uiState.languageCode == "en",
                                    onClick = { onSelectLanguage("en") },
                                    label = { Text("English") },
                                    modifier = Modifier.testTag("lang_chip_en")
                                )
                                FilterChip(
                                    selected = uiState.languageCode == "ar",
                                    onClick = { onSelectLanguage("ar") },
                                    label = { Text("العربية") },
                                    modifier = Modifier.testTag("lang_chip_ar")
                                )
                            }
                        }
                    }

                    // Primary Gemini AI Logic Call CTA
                    Button(
                        onClick = {
                            if (selectedNiche != null) {
                                val existingCount = videos.count { it.nicheId == selectedNiche.id }
                                onGenerateSingle(selectedNiche, existingCount)
                            }
                        },
                        enabled = !isBusy && selectedNiche != null,
                        colors = ButtonDefaults.buttonColors(containerColor = CoralFlare),
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(54.dp)
                            .testTag("generate_single_episode_button")
                    ) {
                        if (isBusy) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(20.dp),
                                color = MaterialTheme.colorScheme.onPrimary,
                                strokeWidth = 2.dp
                            )
                            Spacer(Modifier.width(10.dp))
                            Text("Generating with Gemini AI...")
                        } else {
                            Icon(Icons.Filled.AutoAwesome, contentDescription = null, modifier = Modifier.size(20.dp))
                            Spacer(Modifier.width(8.dp))
                            Text("Generate Structured 9:16 Script")
                        }
                    }
                }
            }

            // Live Generation Progress & Error Banner
            when (generationState) {
                is GenerationUiState.Generating -> {
                    Surface(
                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f),
                        shape = RoundedCornerShape(18.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Text(
                                text = generationState.statusLabel,
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            if (generationState.totalCount > 1) {
                                LinearProgressIndicator(
                                    progress = {
                                        (generationState.completedCount.toFloat() / generationState.totalCount.toFloat())
                                            .coerceIn(0.05f, 1f)
                                    },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(6.dp)
                                        .clip(CircleShape)
                                )
                            } else {
                                LinearProgressIndicator(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(6.dp)
                                        .clip(CircleShape)
                                )
                            }
                        }
                    }
                }

                is GenerationUiState.Error -> {
                    Surface(
                        color = MaterialTheme.colorScheme.error.copy(alpha = 0.14f),
                        shape = RoundedCornerShape(18.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = generationState.message,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.error,
                            modifier = Modifier.padding(14.dp)
                        )
                    }
                }

                else -> Unit
            }

            // Persisted Session History Strip (survives rotation & tab switches via ViewModel StateFlow)
            if (uiState.generatedScriptsHistory.size > 1 || (uiState.activeScript == null && uiState.generatedScriptsHistory.isNotEmpty())) {
                SessionScriptHistoryStrip(
                    history = uiState.generatedScriptsHistory,
                    activeScriptId = uiState.activeScript?.id,
                    onSelectScript = onSelectHistoryScript
                )
            }

            // Persisted Generated 9:16 Script Result Card
            uiState.activeScript?.let { persistedProject ->
                val bannerText = (generationState as? GenerationUiState.Success)?.message
                    ?: "Structured 9:16 Script Ready"
                GeneratedScriptResultCard(
                    statusBanner = bannerText,
                    project = persistedProject,
                    onOpenInStudio = { onOpenCreatedVideo(persistedProject.id) },
                    onBuildArabicVideo = { onBuildArabicVideo(persistedProject) },
                    onCopyScript = { scriptText ->
                        clipboard.setText(AnnotatedString(scriptText))
                        onCopyMessage("Copied full 9:16 structured script!")
                    },
                    onDismiss = onDismissActiveScript
                )
            }

            // Collapsible Prompt Engineering Template Studio (Hooks, Pacing, Emotional Beats, Scene Spec)
            Surface(
                color = MaterialTheme.colorScheme.surface,
                shape = RoundedCornerShape(22.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(22.dp))
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Filled.Tune, contentDescription = null, tint = CoralFlare, modifier = Modifier.size(20.dp))
                            Spacer(Modifier.width(8.dp))
                            Column {
                                Text(
                                    text = "PROMPT ENGINEERING TEMPLATE",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MintLive
                                )
                                Text(
                                    text = "Hooks, Pacing, Scene Spec & Emotional Beats",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                        TextButton(
                            onClick = onToggleAdvancedTemplate,
                            modifier = Modifier.testTag("toggle_prompt_studio_button")
                        ) {
                            Text(if (uiState.showAdvancedTemplate) "Hide" else "Customize")
                            Icon(
                                imageVector = if (uiState.showAdvancedTemplate) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }

                    AnimatedVisibility(visible = uiState.showAdvancedTemplate) {
                        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            Text("Hook Framework (0-2s Scroll Stopper)", style = MaterialTheme.typography.titleSmall)
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                HookStrategy.entries.forEach { strategy ->
                                    FilterChip(
                                        selected = uiState.hookStrategy == strategy,
                                        onClick = { onSelectHookStrategy(strategy) },
                                        label = { Text(strategy.label) },
                                        modifier = Modifier.testTag("hook_strategy_${strategy.name}")
                                    )
                                }
                            }

                            Text("Pacing & Retention Cadence", style = MaterialTheme.typography.titleSmall)
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                PacingPreset.entries.forEach { preset ->
                                    FilterChip(
                                        selected = uiState.pacingPreset == preset,
                                        onClick = { onSelectPacingPreset(preset) },
                                        label = { Text(preset.label) },
                                        modifier = Modifier.testTag("pacing_preset_${preset.name}")
                                    )
                                }
                            }

                            OutlinedTextField(
                                value = uiState.emotionalBeatsArc,
                                onValueChange = onUpdateEmotionalBeatsArc,
                                label = { Text("Emotional Beats Arc") },
                                minLines = 2,
                                maxLines = 3,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("emotional_beats_input")
                            )

                            OutlinedTextField(
                                value = uiState.sceneVisualStyle,
                                onValueChange = onUpdateSceneVisualStyle,
                                label = { Text("9:16 Scene Descriptions & Camera Spec") },
                                minLines = 2,
                                maxLines = 3,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("scene_visual_spec_input")
                            )

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                TextButton(
                                    onClick = onTogglePromptPreview,
                                    modifier = Modifier.testTag("toggle_prompt_preview_button")
                                ) {
                                    Text(if (uiState.showPromptPreview) "Hide Compiled Prompt" else "View Compiled Prompt")
                                }
                                OutlinedButton(
                                    onClick = {
                                        if (compiledPrompt.isNotBlank()) {
                                            clipboard.setText(AnnotatedString(compiledPrompt))
                                            onCopyMessage("Copied Gemini Prompt Engineering Template!")
                                        }
                                    },
                                    modifier = Modifier.testTag("copy_prompt_template_button")
                                ) {
                                    Icon(Icons.Filled.ContentCopy, contentDescription = null, modifier = Modifier.size(15.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("Copy Prompt")
                                }
                            }

                            AnimatedVisibility(visible = uiState.showPromptPreview && compiledPrompt.isNotBlank()) {
                                Surface(
                                    color = MaterialTheme.colorScheme.background,
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(14.dp))
                                ) {
                                    Column(modifier = Modifier.padding(12.dp)) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Icon(Icons.Filled.Code, contentDescription = null, tint = MintLive, modifier = Modifier.size(16.dp))
                                            Spacer(Modifier.width(6.dp))
                                            Text("LIVE GEMINI PROMPT PAYLOAD", style = MaterialTheme.typography.labelSmall, color = MintLive)
                                        }
                                        Spacer(Modifier.height(6.dp))
                                        Box(modifier = Modifier.horizontalScroll(rememberScrollState())) {
                                            Text(
                                                text = compiledPrompt,
                                                fontFamily = FontFamily.Monospace,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.9f)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Batch Auto-Fill Pilot Card
            Surface(
                color = MaterialTheme.colorScheme.surface,
                shape = RoundedCornerShape(20.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(20.dp))
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Filled.Bolt,
                            contentDescription = null,
                            tint = TangerineGlow,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = "Pilot Batch Autopilot (5 Niches × 2 Videos)",
                            style = MaterialTheme.typography.titleSmall
                        )
                    }
                    Text(
                        text = if (missingPilotCount > 0) {
                            "Run your active configuration across the remaining $missingPilotCount pilot slots to complete the 10-video launch batch."
                        } else {
                            "All 10 pilot videos across your 5 niches are complete! You can keep generating unlimited episodes anytime."
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    OutlinedButton(
                        onClick = { onAutoFillBatch(niches, videos) },
                        enabled = !isBusy && missingPilotCount > 0,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("batch_autofill_pilot_button")
                    ) {
                        Text(
                            if (missingPilotCount > 0) "Auto-Generate Remaining $missingPilotCount Pilot Videos"
                            else "10-Video Pilot Complete"
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}
