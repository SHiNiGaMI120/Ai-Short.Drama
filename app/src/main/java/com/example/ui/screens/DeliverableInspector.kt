package com.example.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Lightbulb
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.RecordVoiceOver
import androidx.compose.material.icons.filled.Repeat
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material.icons.filled.Tag
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.model.VideoProject
import com.example.model.VideoScene
import com.example.ui.theme.KineticYellow
import com.example.ui.theme.MintLive
import com.example.ui.theme.TangerineGlow
import com.example.viewmodel.SceneArtUiState

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun DeliverableInspector(
    video: VideoProject,
    activeSceneIndex: Int,
    sceneArtStates: Map<String, SceneArtUiState>,
    onSelectScene: (Int) -> Unit,
    onGenerateSceneArt: (Int, VideoScene) -> Unit,
    onSwapHook: (String) -> Unit,
    onCopyMessage: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val clipboard = LocalClipboardManager.current
    var selectedTab by remember { mutableIntStateOf(0) }
    val tabs = listOf("Hooks & Idea", "Script & Shots", "Audio & Caption", "Schedule")

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            tabs.forEachIndexed { idx, label ->
                FilterChip(
                    selected = selectedTab == idx,
                    onClick = { selectedTab = idx },
                    label = { Text(label, style = MaterialTheme.typography.labelMedium) },
                    modifier = Modifier.testTag("inspector_tab_$idx")
                )
            }
        }

        when (selectedTab) {
            0 -> {
                // Deliverable 1: Idea & Viral Angle
                DeliverableCard(
                    stepBadge = "01",
                    title = "Viral Idea & Angle",
                    icon = Icons.Filled.Lightbulb
                ) {
                    Text(
                        text = video.ideaAndAngle,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }

                // Deliverable 2: Primary + 2 Alt Hooks
                DeliverableCard(
                    stepBadge = "02",
                    title = "First 2-Second Hook + 2 Alternatives",
                    icon = Icons.Filled.AutoAwesome
                ) {
                    Text(
                        text = "ACTIVE HOOK",
                        style = MaterialTheme.typography.labelSmall,
                        color = MintLive
                    )
                    Text(
                        text = "\"${video.primaryHook}\"",
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    video.altHooks.forEachIndexed { idx, altHook ->
                        Surface(
                            color = MaterialTheme.colorScheme.surfaceVariant,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 4.dp)
                        ) {
                            Row(
                                modifier = Modifier.padding(10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "ALT HOOK ${idx + 1}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = TangerineGlow
                                    )
                                    Text(
                                        text = "\"$altHook\"",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                }
                                if (video.status != "PUBLISHED") {
                                    IconButton(
                                        onClick = { onSwapHook(altHook) },
                                        modifier = Modifier.testTag("swap_alt_hook_$idx")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.SwapHoriz,
                                            contentDescription = "Use alternative hook",
                                            tint = MaterialTheme.colorScheme.primary
                                        )
                                    }
                                }
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Filled.Repeat,
                            contentDescription = null,
                            tint = TangerineGlow,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "Loop Ending: ${video.loopEndingCue}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            1 -> {
                // Deliverables 3, 4, 5, 6: Scene-by-scene Script, Shot List, Character TTS, Kinetic Subtitles
                video.scenes.forEachIndexed { idx, scene ->
                    val artKey = "${video.id}_$idx"
                    val artState = sceneArtStates[artKey] ?: SceneArtUiState.Idle
                    val isActive = idx == activeSceneIndex

                    Surface(
                        onClick = { onSelectScene(idx) },
                        color = if (isActive) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
                        else MaterialTheme.colorScheme.surface,
                        shape = RoundedCornerShape(18.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(
                                width = if (isActive) 1.5.dp else 1.dp,
                                color = if (isActive) MaterialTheme.colorScheme.primary
                                else MaterialTheme.colorScheme.outlineVariant,
                                shape = RoundedCornerShape(18.dp)
                            )
                            .testTag("scene_card_$idx")
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        imageVector = Icons.Filled.RecordVoiceOver,
                                        contentDescription = null,
                                        tint = TangerineGlow,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = "Scene ${scene.sceneNumber} • ${scene.characterName}",
                                        style = MaterialTheme.typography.titleSmall,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                }
                                Text(
                                    text = "${scene.durationSec}s · ${scene.voiceProfile}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MintLive
                                )
                            }

                            if (scene.emotionalBeat.isNotBlank() || scene.pacingCue.isNotBlank()) {
                                Surface(
                                    color = MaterialTheme.colorScheme.surfaceVariant,
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                                        verticalArrangement = Arrangement.spacedBy(2.dp)
                                    ) {
                                        if (scene.emotionalBeat.isNotBlank()) {
                                            Text(
                                                text = "Emotional Beat: ${scene.emotionalBeat}",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = TangerineGlow
                                            )
                                        }
                                        if (scene.pacingCue.isNotBlank()) {
                                            Text(
                                                text = "Pacing: ${scene.pacingCue}",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }
                                }
                            }
                            Text(
                                text = "VO: \"${scene.voiceOverLine}\"",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "SUBTITLE: ${scene.onScreenText}  (Highlight: ${scene.highlightedKeyword})",
                                style = MaterialTheme.typography.labelMedium,
                                color = KineticYellow
                            )
                            Row(verticalAlignment = Alignment.Top) {
                                Icon(
                                    imageVector = Icons.Filled.Videocam,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(15.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = "${scene.shotType} — ${scene.visualCue}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Text(
                                text = "Free Asset: ${scene.freeAssetSource}  |  SFX: ${scene.sfxCue}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )

                            Spacer(modifier = Modifier.height(4.dp))

                            when (artState) {
                                is SceneArtUiState.Loading -> {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier.padding(top = 4.dp)
                                    ) {
                                        CircularProgressIndicator(
                                            modifier = Modifier.size(18.dp),
                                            strokeWidth = 2.dp
                                        )
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text(
                                            text = "Generating AI scene artwork (30–60s)...",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                                is SceneArtUiState.Success -> {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        Image(
                                            bitmap = artState.bitmap.asImageBitmap(),
                                            contentDescription = "Generated scene ${scene.sceneNumber} art",
                                            contentScale = ContentScale.Crop,
                                            modifier = Modifier
                                                .size(54.dp, 84.dp)
                                                .clip(RoundedCornerShape(10.dp))
                                        )
                                        Column {
                                            Text(
                                                text = "AI Frame Ready in Preview & MP4",
                                                style = MaterialTheme.typography.labelMedium,
                                                color = MintLive
                                            )
                                            OutlinedButton(
                                                onClick = { onGenerateSceneArt(idx, scene) },
                                                modifier = Modifier.testTag("regen_scene_art_$idx")
                                            ) {
                                                Text("Regenerate")
                                            }
                                        }
                                    }
                                }
                                is SceneArtUiState.Error -> {
                                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                        Text(
                                            text = artState.message,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.error
                                        )
                                        OutlinedButton(
                                            onClick = { onGenerateSceneArt(idx, scene) },
                                            modifier = Modifier.testTag("retry_scene_art_$idx")
                                        ) {
                                            Icon(Icons.Filled.Image, contentDescription = null, modifier = Modifier.size(16.dp))
                                            Spacer(Modifier.width(6.dp))
                                            Text("Retry AI Frame")
                                        }
                                    }
                                }
                                is SceneArtUiState.Idle -> {
                                    OutlinedButton(
                                        onClick = { onGenerateSceneArt(idx, scene) },
                                        modifier = Modifier.testTag("gen_scene_art_$idx")
                                    ) {
                                        Icon(Icons.Filled.Image, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(6.dp))
                                        Text("Generate AI Scene Art")
                                    }
                                }
                            }
                        }
                    }
                }
            }

            2 -> {
                // Deliverable 7: Free Background Music & Safe License
                DeliverableCard(
                    stepBadge = "07",
                    title = "Free Music & Safe License",
                    icon = Icons.Filled.MusicNote
                ) {
                    Text(
                        text = video.musicTrackName,
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "${video.musicLicense}  •  Mood: ${video.musicMood}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MintLive
                    )
                }

                // Deliverable 8: Thumbnail, Caption, Hashtags & CTA
                DeliverableCard(
                    stepBadge = "08",
                    title = "Thumbnail, Caption, Hashtags & CTA",
                    icon = Icons.Filled.Tag
                ) {
                    Text(
                        text = "THUMBNAIL CONCEPT",
                        style = MaterialTheme.typography.labelSmall,
                        color = TangerineGlow
                    )
                    Text(
                        text = video.thumbnailConcept,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = "CAPTION & CTA",
                        style = MaterialTheme.typography.labelSmall,
                        color = TangerineGlow
                    )
                    Text(
                        text = "${video.caption}\n\n${video.callToAction}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        video.hashtags.forEach { tag ->
                            AssistChip(
                                onClick = {
                                    clipboard.setText(AnnotatedString(tag))
                                    onCopyMessage("Copied $tag")
                                },
                                label = { Text(tag, style = MaterialTheme.typography.labelSmall) }
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    Button(
                        onClick = {
                            val fullPost = "${video.caption}\n\n${video.callToAction}\n\n${video.hashtags.joinToString(" ")}"
                            clipboard.setText(AnnotatedString(fullPost))
                            onCopyMessage("Copied full caption, CTA & hashtags!")
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.secondary),
                        modifier = Modifier.testTag("copy_caption_button")
                    ) {
                        Icon(Icons.Filled.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Copy Caption & Hashtags")
                    }
                }
            }

            3 -> {
                // Deliverable 9: Posting Schedule & Auto-Posting Plan
                DeliverableCard(
                    stepBadge = "09",
                    title = "Posting Schedule & Automation Plan",
                    icon = Icons.Filled.Schedule
                ) {
                    Text(
                        text = "Assigned Pilot Slot: ${video.scheduledSlot}",
                        style = MaterialTheme.typography.titleSmall,
                        color = MintLive
                    )
                    Text(
                        text = "Best Posting Window: ${video.bestPostTime}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "Platforms: ${video.targetPlatforms.joinToString("  •  ")}",
                        style = MaterialTheme.typography.labelMedium,
                        color = TangerineGlow
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = video.automationNotes,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

@Composable
private fun DeliverableCard(
    stepBadge: String,
    title: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    content: @Composable () -> Unit
) {
    Surface(
        color = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(18.dp),
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(18.dp))
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Surface(
                    color = MaterialTheme.colorScheme.primaryContainer,
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Text(
                        text = stepBadge,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                }
                Spacer(modifier = Modifier.width(8.dp))
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
            content()
        }
    }
}
