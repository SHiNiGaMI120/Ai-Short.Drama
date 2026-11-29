package com.example.ui.screens

import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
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
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.model.Niche
import com.example.model.PilotStarterData
import com.example.model.VideoProject
import com.example.ui.theme.CoralFlare
import com.example.ui.theme.MintLive
import com.example.ui.theme.TangerineGlow

@Composable
fun AutomateGuideScreen(
    niches: List<Niche>,
    videos: List<VideoProject>,
    onUpdateStatus: (VideoProject, String) -> Unit,
    onCopyMessage: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val clipboard = LocalClipboardManager.current
    var selectedSection by remember { mutableIntStateOf(0) }
    val workflowYaml = remember(niches) { PilotStarterData.buildFreeServerWorkflowYaml(niches) }
    val pythonWorker = remember { PilotStarterData.buildFreePythonWorkerSnippet() }

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .widthIn(max = 760.dp)
                .fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                Surface(
                    color = MaterialTheme.colorScheme.surface,
                    shape = RoundedCornerShape(22.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(22.dp))
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Filled.CloudDone,
                                contentDescription = null,
                                tint = MintLive,
                                modifier = Modifier.size(22.dp)
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = "100% FREE UNLIMITED AUTOMATION",
                                style = MaterialTheme.typography.labelSmall,
                                color = MintLive
                            )
                        }
                        Text(
                            text = "Zero Paid Tools • Zero Watermarks",
                            style = MaterialTheme.typography.headlineSmall
                        )
                        Text(
                            text = "Every step explained in simple words—plus your posting calendar and ready-to-deploy free server automation scripts.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )

                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            FilterChip(
                                selected = selectedSection == 0,
                                onClick = { selectedSection = 0 },
                                label = { Text("Simple Guide") },
                                modifier = Modifier.testTag("automate_tab_guide")
                            )
                            FilterChip(
                                selected = selectedSection == 1,
                                onClick = { selectedSection = 1 },
                                label = { Text("Schedule (${videos.size})") },
                                modifier = Modifier.testTag("automate_tab_schedule")
                            )
                            FilterChip(
                                selected = selectedSection == 2,
                                onClick = { selectedSection = 2 },
                                label = { Text("Free Server Code") },
                                modifier = Modifier.testTag("automate_tab_code")
                            )
                        }
                    }
                }
            }

            when (selectedSection) {
                0 -> {
                    items(PilotStarterData.freePipelineSteps, key = { it.number }) { step ->
                        Surface(
                            color = MaterialTheme.colorScheme.surface,
                            shape = RoundedCornerShape(18.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(18.dp))
                        ) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "Step ${step.number}: ${step.title}",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Surface(
                                        color = MintLive.copy(alpha = 0.16f),
                                        shape = CircleShape
                                    ) {
                                        Text(
                                            text = step.costLabel,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MintLive,
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                        )
                                    }
                                }
                                Text(
                                    text = "Free Tool: ${step.freeTool}",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = TangerineGlow
                                )
                                Text(
                                    text = step.simpleExplanation,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }

                1 -> {
                    item {
                        Surface(
                            color = MaterialTheme.colorScheme.surfaceVariant,
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Filled.Schedule, contentDescription = null, tint = TangerineGlow, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("Best Peak Posting Times (TikTok • Reels • Shorts)", style = MaterialTheme.typography.titleSmall)
                                }
                                Text(
                                    text = "• Slot A: 12:30 PM (Lunch scroll break)\n• Slot B: 19:30 – 21:00 (Evening peak retention)\n• Rule: Review finished sample MP4 before toggling Scheduled/Published.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }

                    items(videos, key = { it.id }) { video ->
                        Surface(
                            color = MaterialTheme.colorScheme.surface,
                            shape = RoundedCornerShape(18.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(18.dp))
                        ) {
                            Column(
                                modifier = Modifier.padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = video.title,
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Text(
                                            text = "${video.nicheName} • ${video.scheduledSlot} • ${video.bestPostTime}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    Surface(
                                        color = if (video.status == "PUBLISHED") MintLive.copy(alpha = 0.2f)
                                        else MaterialTheme.colorScheme.primaryContainer,
                                        shape = CircleShape
                                    ) {
                                        Text(
                                            text = video.status,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = if (video.status == "PUBLISHED") MintLive else CoralFlare,
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                        )
                                    }
                                }

                                if (video.status != "PUBLISHED") {
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        OutlinedButton(
                                            onClick = { onUpdateStatus(video, "SCHEDULED") },
                                            modifier = Modifier
                                                .weight(1f)
                                                .testTag("schedule_video_${video.id}")
                                        ) {
                                            Text("Mark Scheduled")
                                        }
                                        Button(
                                            onClick = { onUpdateStatus(video, "PUBLISHED") },
                                            colors = ButtonDefaults.buttonColors(
                                                containerColor = MintLive,
                                                contentColor = MaterialTheme.colorScheme.onTertiary
                                            ),
                                            modifier = Modifier
                                                .weight(1f)
                                                .testTag("publish_video_${video.id}")
                                        ) {
                                            Icon(Icons.Filled.CheckCircle, contentDescription = null, modifier = Modifier.size(16.dp))
                                            Spacer(Modifier.width(6.dp))
                                            Text("Mark Posted")
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                2 -> {
                    item {
                        CodeBlueprintCard(
                            title = "1. Free GitHub Actions Autopilot YAML",
                            subtitle = "Runs automatically every day for $0 and uploads finished 9:16 MP4s for review before posting.",
                            code = workflowYaml,
                            copyTag = "copy_yaml_button",
                            onCopy = {
                                clipboard.setText(AnnotatedString(workflowYaml))
                                onCopyMessage("Copied GitHub Actions workflow YAML!")
                            }
                        )
                    }
                    item {
                        CodeBlueprintCard(
                            title = "2. Free Unlimited Server Worker (Python + Edge-TTS + FFmpeg)",
                            subtitle = "Deploy on Oracle Cloud Always Free ARM VM (4 vCPU / 24GB RAM) for unlimited watermark-free renders.",
                            code = pythonWorker,
                            copyTag = "copy_python_button",
                            onCopy = {
                                clipboard.setText(AnnotatedString(pythonWorker))
                                onCopyMessage("Copied Python Edge-TTS + FFmpeg worker!")
                            }
                        )
                    }
                }
            }

            item { Spacer(modifier = Modifier.height(16.dp)) }
        }
    }
}

@Composable
private fun CodeBlueprintCard(
    title: String,
    subtitle: String,
    code: String,
    copyTag: String,
    onCopy: () -> Unit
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
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Filled.Code, contentDescription = null, tint = CoralFlare, modifier = Modifier.size(20.dp))
                Spacer(Modifier.width(8.dp))
                Text(text = title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
            }
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Surface(
                color = MaterialTheme.colorScheme.background,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
            ) {
                Text(
                    text = code,
                    fontFamily = FontFamily.Monospace,
                    style = MaterialTheme.typography.bodySmall,
                    color = MintLive,
                    modifier = Modifier.padding(12.dp)
                )
            }
            Button(
                onClick = onCopy,
                colors = ButtonDefaults.buttonColors(containerColor = CoralFlare),
                modifier = Modifier.testTag(copyTag)
            ) {
                Icon(Icons.Filled.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(8.dp))
                Text("Copy Free Automation Blueprint")
            }
        }
    }
}
