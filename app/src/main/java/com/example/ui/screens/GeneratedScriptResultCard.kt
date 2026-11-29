package com.example.ui.screens

import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Movie
import androidx.compose.material.icons.filled.PlayCircle
import androidx.compose.material.icons.filled.RecordVoiceOver
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.model.VideoProject
import com.example.ui.theme.CoralFlare
import com.example.ui.theme.KineticYellow
import com.example.ui.theme.MintLive
import com.example.ui.theme.TangerineGlow

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SessionScriptHistoryStrip(
    history: List<VideoProject>,
    activeScriptId: String?,
    onSelectScript: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    if (history.isEmpty()) return

    Surface(
        color = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(18.dp),
        modifier = modifier
            .fillMaxWidth()
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(18.dp))
            .testTag("session_script_history_strip")
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Filled.History,
                    contentDescription = null,
                    tint = MintLive,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(Modifier.width(6.dp))
                Text(
                    text = "RECENT GENERATED SCRIPTS (${history.size})",
                    style = MaterialTheme.typography.labelSmall,
                    color = MintLive
                )
            }
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                history.forEachIndexed { index, item ->
                    FilterChip(
                        selected = item.id == activeScriptId,
                        onClick = { onSelectScript(item.id) },
                        label = {
                            Text(
                                text = item.title.ifBlank { "Script #${index + 1}" },
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        },
                        modifier = Modifier.testTag("history_script_chip_$index")
                    )
                }
            }
        }
    }
}

@Composable
fun GeneratedScriptResultCard(
    statusBanner: String,
    project: VideoProject,
    onOpenInStudio: () -> Unit,
    onBuildArabicVideo: () -> Unit,
    onCopyScript: (String) -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        color = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(20.dp),
        modifier = modifier
            .fillMaxWidth()
            .border(1.5.dp, MintLive.copy(alpha = 0.65f), RoundedCornerShape(20.dp))
            .testTag("generated_script_result_card")
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = statusBanner.ifBlank { "STRUCTURED 9:16 SCRIPT READY" }.uppercase(),
                        style = MaterialTheme.typography.labelSmall,
                        color = MintLive
                    )
                    Text(
                        text = project.title.ifBlank { "Untitled 9:16 Script" },
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                }
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier.testTag("dismiss_generated_script_button")
                ) {
                    Icon(
                        imageVector = Icons.Filled.Close,
                        contentDescription = "Hide generated script card",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    color = MaterialTheme.colorScheme.primaryContainer,
                    shape = CircleShape
                ) {
                    Text(
                        text = "${project.durationSeconds}s · ${project.targetPlatforms.joinToString("/")}",
                        style = MaterialTheme.typography.labelSmall,
                        color = CoralFlare,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
                Surface(
                    color = MintLive.copy(alpha = 0.14f),
                    shape = CircleShape
                ) {
                    Text(
                        text = project.nicheName,
                        style = MaterialTheme.typography.labelSmall,
                        color = MintLive,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
            }

            Surface(
                color = MaterialTheme.colorScheme.surfaceVariant,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text("0-2s PRIMARY HOOK", style = MaterialTheme.typography.labelSmall, color = TangerineGlow)
                    Text("\"${project.primaryHook}\"", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                    Text(
                        text = "Angle: ${project.ideaAndAngle}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            project.scenes.forEach { scene ->
                Surface(
                    color = MaterialTheme.colorScheme.background,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(12.dp))
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Filled.RecordVoiceOver, contentDescription = null, tint = TangerineGlow, modifier = Modifier.size(15.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    text = "Scene ${scene.sceneNumber} · ${scene.characterName}",
                                    style = MaterialTheme.typography.labelLarge
                                )
                            }
                            Text(
                                text = "${scene.durationSec}s · ${scene.emotionalBeat}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MintLive
                            )
                        }
                        Text(
                            text = "VO: \"${scene.voiceOverLine}\"",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "ON-SCREEN: ${scene.onScreenText}",
                            style = MaterialTheme.typography.labelSmall,
                            color = KineticYellow
                        )
                        Text(
                            text = "VISUAL (${scene.shotType}): ${scene.visualCue}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        if (scene.pacingCue.isNotBlank()) {
                            Text(
                                text = "PACING: ${scene.pacingCue}",
                                style = MaterialTheme.typography.bodySmall,
                                color = TangerineGlow
                            )
                        }
                    }
                }
            }

            Button(
                onClick = onBuildArabicVideo,
                colors = ButtonDefaults.buttonColors(containerColor = CoralFlare),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("build_arabic_video_from_script_button")
            ) {
                Icon(Icons.Filled.Movie, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text("Build 9:16 Arabic Video (Images + Voice + Subs)")
            }

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedButton(
                    onClick = onOpenInStudio,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("open_generated_video_button")
                ) {
                    Icon(Icons.Filled.PlayCircle, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Open Studio")
                }

                OutlinedButton(
                    onClick = {
                        val formatted = buildString {
                            appendLine("TITLE: ${project.title}")
                            appendLine("NICHE: ${project.nicheName} | PLATFORM: ${project.targetPlatforms.joinToString(", ")}")
                            appendLine("HOOK: ${project.primaryHook}")
                            appendLine()
                            project.scenes.forEach { s ->
                                appendLine("SCENE ${s.sceneNumber} (${s.durationSec}s) - ${s.characterName} [${s.emotionalBeat}]")
                                appendLine("VO: ${s.voiceOverLine}")
                                appendLine("TEXT: ${s.onScreenText} (Highlight: ${s.highlightedKeyword})")
                                appendLine("VISUAL: ${s.shotType} - ${s.visualCue}")
                                appendLine("PACING: ${s.pacingCue}")
                                appendLine()
                            }
                            appendLine("CAPTION: ${project.caption} ${project.hashtags.joinToString(" ")}")
                        }
                        onCopyScript(formatted)
                    },
                    modifier = Modifier.testTag("copy_generated_script_button")
                ) {
                    Icon(Icons.Filled.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Copy")
                }
            }
        }
    }
}
