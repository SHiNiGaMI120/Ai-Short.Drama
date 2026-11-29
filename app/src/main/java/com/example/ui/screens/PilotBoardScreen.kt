package com.example.ui.screens

import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.model.Niche
import com.example.model.VideoProject
import com.example.ui.theme.CoralFlare
import com.example.ui.theme.MintLive
import com.example.ui.theme.TangerineGlow

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PilotBoardScreen(
    niches: List<Niche>,
    videos: List<VideoProject>,
    isGenerating: Boolean,
    onEditNiche: (String, String, String, String, String, String) -> Unit,
    onGenerateForNiche: (Niche, Int) -> Unit,
    onOpenVideoPreview: (String) -> Unit,
    onDeleteVideo: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    var editingNiche by remember { mutableStateOf<Niche?>(null) }
    val pilotCount = videos.size.coerceAtMost(10)
    val pilotProgress = (pilotCount / 10f).coerceIn(0f, 1f)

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
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "10-VIDEO PILOT BOARD",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = TangerineGlow
                                )
                                Text(
                                    text = "5 Niches × 2 Videos Each",
                                    style = MaterialTheme.typography.headlineSmall,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                            Surface(
                                color = MintLive.copy(alpha = 0.16f),
                                shape = CircleShape
                            ) {
                                Text(
                                    text = "$pilotCount / 10 Ready",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MintLive,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                                )
                            }
                        }

                        LinearProgressIndicator(
                            progress = { pilotProgress },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(8.dp)
                                .clip(CircleShape),
                            color = CoralFlare,
                            trackColor = MaterialTheme.colorScheme.surfaceVariant
                        )

                        Text(
                            text = "Niche 1 is pre-configured with Fruit & Veggie Drama and a finished sample video. Tap Edit on Niches 2–5 to customize your own niches anytime.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            items(niches, key = { it.id }) { niche ->
                val nicheVideos = videos.filter { it.nicheId == niche.id }
                NichePilotCard(
                    niche = niche,
                    videos = nicheVideos,
                    isGenerating = isGenerating,
                    onEdit = { editingNiche = niche },
                    onGenerateNext = { onGenerateForNiche(niche, nicheVideos.size) },
                    onOpenVideo = onOpenVideoPreview,
                    onDeleteVideo = onDeleteVideo
                )
            }

            item { Spacer(modifier = Modifier.height(16.dp)) }
        }
    }

    editingNiche?.let { target ->
        EditNicheDialog(
            niche = target,
            onDismiss = { editingNiche = null },
            onSave = { name, premise, tone, audience, lang ->
                onEditNiche(target.id, name, premise, tone, audience, lang)
                editingNiche = null
            }
        )
    }
}

@Composable
private fun NichePilotCard(
    niche: Niche,
    videos: List<VideoProject>,
    isGenerating: Boolean,
    onEdit: () -> Unit,
    onGenerateNext: () -> Unit,
    onOpenVideo: (String) -> Unit,
    onDeleteVideo: (String) -> Unit
) {
    Surface(
        color = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(20.dp),
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(20.dp))
            .testTag("niche_card_${niche.slotIndex}")
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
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
                    Surface(
                        color = MaterialTheme.colorScheme.primaryContainer,
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Text(
                            text = "N${niche.slotIndex}",
                            style = MaterialTheme.typography.labelLarge,
                            color = CoralFlare,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(10.dp))
                    Column {
                        Text(
                            text = niche.name,
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "${videos.size} / 2 Pilot Videos  •  ${if (niche.languageCode == "ar") "العربية" else "English"}",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (videos.size >= 2) MintLive else TangerineGlow
                        )
                    }
                }

                IconButton(
                    onClick = onEdit,
                    modifier = Modifier.testTag("edit_niche_button_${niche.slotIndex}")
                ) {
                    Icon(
                        imageVector = Icons.Filled.Edit,
                        contentDescription = "Edit ${niche.name}",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Text(
                text = niche.premise,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            if (videos.isNotEmpty()) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    videos.forEach { video ->
                        Surface(
                            onClick = { onOpenVideo(video.id) },
                            color = MaterialTheme.colorScheme.surfaceVariant,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("pilot_video_row_${video.id}")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.PlayArrow,
                                    contentDescription = "Preview video",
                                    tint = CoralFlare,
                                    modifier = Modifier.size(20.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "Ep ${video.episodeNumber}: ${video.title}",
                                        style = MaterialTheme.typography.titleSmall,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = "${video.status} · ${video.durationSeconds}s · ${video.scheduledSlot}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                if (video.status != "SAMPLE") {
                                    IconButton(
                                        onClick = { onDeleteVideo(video.id) },
                                        modifier = Modifier.testTag("delete_video_${video.id}")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.DeleteOutline,
                                            contentDescription = "Delete episode",
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            OutlinedButton(
                onClick = onGenerateNext,
                enabled = !isGenerating,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("generate_niche_video_${niche.slotIndex}")
            ) {
                Icon(
                    imageVector = if (videos.isEmpty()) Icons.Filled.AutoAwesome else Icons.Filled.Add,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text("Generate Episode #${videos.size + 1} with AI")
            }
        }
    }
}

@Composable
private fun EditNicheDialog(
    niche: Niche,
    onDismiss: () -> Unit,
    onSave: (String, String, String, String, String) -> Unit
) {
    var name by remember { mutableStateOf(niche.name) }
    var premise by remember { mutableStateOf(niche.premise) }
    var tone by remember { mutableStateOf(niche.toneStyle) }
    var audience by remember { mutableStateOf(niche.targetAudience) }
    var languageCode by remember { mutableStateOf(niche.languageCode) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Customize Niche #${niche.slotIndex}") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { if (it.length <= 80) name = it },
                    label = { Text("Niche Name") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("edit_niche_name_input")
                )
                OutlinedTextField(
                    value = premise,
                    onValueChange = { if (it.length <= 400) premise = it },
                    label = { Text("Story Premise & Angle") },
                    minLines = 3,
                    maxLines = 4,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("edit_niche_premise_input")
                )
                OutlinedTextField(
                    value = tone,
                    onValueChange = { if (it.length <= 120) tone = it },
                    label = { Text("Tone & Style") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = audience,
                    onValueChange = { if (it.length <= 120) audience = it },
                    label = { Text("Target Audience") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = languageCode == "en",
                        onClick = { languageCode = "en" },
                        label = { Text("English Scripts") }
                    )
                    FilterChip(
                        selected = languageCode == "ar",
                        onClick = { languageCode = "ar" },
                        label = { Text("العربية (Arabic)") }
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (name.isNotBlank() && premise.isNotBlank()) {
                        onSave(name, premise, tone, audience, languageCode)
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = CoralFlare),
                modifier = Modifier.testTag("save_niche_dialog_button")
            ) {
                Text("Save Niche")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}
