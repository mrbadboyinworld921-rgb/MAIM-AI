package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoFixHigh
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Psychology
import androidx.compose.material.icons.filled.School
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ai.MindStats
import com.example.data.local.MindConceptEntity
import com.example.data.local.MindEvolutionLogEntity
import com.example.ui.theme.ArcCyan
import com.example.ui.theme.CriticalCrimson
import com.example.ui.theme.CyanBorder
import com.example.ui.theme.HoloBlue
import com.example.ui.theme.HoloSurfaceElevated
import com.example.ui.theme.IceWhite
import com.example.ui.theme.NeonEmerald
import com.example.ui.theme.ObsidianVoid
import com.example.ui.theme.SoftIce
import com.example.ui.theme.TacticalAmber
import com.example.ui.theme.TelemetrySurface
import com.example.viewmodel.CloudBackendState

@Composable
fun MindEvolutionTab(
    mindStats: MindStats,
    cloudState: CloudBackendState,
    concepts: List<MindConceptEntity>,
    evolutionLogs: List<MindEvolutionLogEntity>,
    onTeachMaim: (topic: String, triggers: String, knowledge: String, actionTag: String?) -> Unit,
    onEvolveNow: () -> Unit,
    onDeleteConcept: (String) -> Unit
) {
    var topicInput by remember { mutableStateOf("") }
    var knowledgeInput by remember { mutableStateOf("") }
    var appMacroInput by remember { mutableStateOf("") }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(10.dp),
        contentPadding = PaddingValues(bottom = 20.dp)
    ) {
        item {
            val prevXp = mindStats.stage.minXp.toFloat()
            val span = (mindStats.nextStageXp - prevXp).coerceAtLeast(1f)
            val progress = ((mindStats.neuralXp - prevXp) / span).coerceIn(0f, 1f)

            Surface(
                color = TelemetrySurface,
                shape = MaterialTheme.shapes.large,
                border = BorderStroke(1.dp, ArcCyan.copy(alpha = 0.7f))
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Filled.Psychology, contentDescription = null, tint = ArcCyan)
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = mindStats.stage.title.uppercase(),
                                style = MaterialTheme.typography.titleMedium,
                                color = ArcCyan
                            )
                        }
                        Text(
                            text = "${mindStats.neuralXp} XP",
                            style = MaterialTheme.typography.labelLarge,
                            color = TacticalAmber
                        )
                    }

                    Spacer(Modifier.height(8.dp))
                    LinearProgressIndicator(
                        progress = { progress },
                        modifier = Modifier.fillMaxWidth().height(7.dp),
                        color = ArcCyan,
                        trackColor = HoloSurfaceElevated
                    )
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = "${mindStats.totalConcepts} learned nodes • ${mindStats.totalSynapses} reinforcements • ${mindStats.totalInteractions} talks",
                        style = MaterialTheme.typography.labelMedium,
                        color = SoftIce
                    )

                    Spacer(Modifier.height(6.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Filled.CloudDone,
                            contentDescription = null,
                            tint = when (cloudState) {
                                is CloudBackendState.Connected -> NeonEmerald
                                is CloudBackendState.LocalOnly -> ArcCyan
                                is CloudBackendState.Error -> CriticalCrimson
                                CloudBackendState.Syncing -> TacticalAmber
                            }
                        )
                        Spacer(Modifier.width(6.dp))
                        val cloudLabel = when (cloudState) {
                            is CloudBackendState.Connected -> "Cloud Backup Connected • ${cloudState.conceptsSynced} synced"
                            is CloudBackendState.LocalOnly -> "100% Standalone On-Device Mind (No External AI)"
                            is CloudBackendState.Error -> "Cloud Backup Paused: ${cloudState.message}"
                            CloudBackendState.Syncing -> "Syncing neural graph to backup..."
                        }
                        Text(text = cloudLabel, style = MaterialTheme.typography.labelSmall, color = IceWhite)
                    }

                    Spacer(Modifier.height(10.dp))
                    OutlinedButton(
                        onClick = onEvolveNow,
                        modifier = Modifier
                            .fillMaxWidth()
                            .minimumInteractiveComponentSize()
                            .testTag("evolve_mind_now_button"),
                        border = BorderStroke(1.dp, ArcCyan)
                    ) {
                        Icon(Icons.Filled.AutoFixHigh, contentDescription = null, tint = ArcCyan)
                        Spacer(Modifier.width(8.dp))
                        Text("Evolve & Consolidate Mind Now", color = IceWhite)
                    }
                }
            }
        }

        item {
            Surface(
                color = TelemetrySurface,
                shape = MaterialTheme.shapes.medium,
                border = BorderStroke(1.dp, CyanBorder)
            ) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Filled.School, contentDescription = null, tint = TacticalAmber)
                        Spacer(Modifier.width(8.dp))
                        Text("TEACH MAIM NEW SKILL OR FACT", style = MaterialTheme.typography.labelLarge, color = ArcCyan)
                    }
                    OutlinedTextField(
                        value = topicInput,
                        onValueChange = { topicInput = it },
                        label = { Text("Trigger / Topic (e.g. Workout Mode)", color = SoftIce) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("teach_topic_input"),
                        colors = mindFieldColors()
                    )
                    OutlinedTextField(
                        value = knowledgeInput,
                        onValueChange = { knowledgeInput = it },
                        label = { Text("What MAIM should know or reply", color = SoftIce) },
                        minLines = 2,
                        maxLines = 3,
                        modifier = Modifier.fillMaxWidth().testTag("teach_knowledge_input"),
                        colors = mindFieldColors()
                    )
                    OutlinedTextField(
                        value = appMacroInput,
                        onValueChange = { appMacroInput = it },
                        label = { Text("Optional App to Open (e.g. Spotify)", color = SoftIce) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                        colors = mindFieldColors()
                    )
                    Button(
                        onClick = {
                            if (topicInput.isNotBlank() && knowledgeInput.isNotBlank()) {
                                val macro = appMacroInput.trim().takeIf { it.isNotEmpty() }?.let { "OPEN_APP:$it" }
                                onTeachMaim(topicInput, topicInput.lowercase(), knowledgeInput, macro)
                                topicInput = ""
                                knowledgeInput = ""
                                appMacroInput = ""
                            }
                        },
                        modifier = Modifier
                            .align(Alignment.End)
                            .minimumInteractiveComponentSize()
                            .testTag("teach_submit_button"),
                        colors = ButtonDefaults.buttonColors(containerColor = ArcCyan, contentColor = ObsidianVoid)
                    ) {
                        Text("Teach MAIM")
                    }
                }
            }
        }

        item {
            Text(
                text = "LEARNED NEURAL NODES (${concepts.size})",
                style = MaterialTheme.typography.labelLarge,
                color = ArcCyan,
                modifier = Modifier.padding(top = 4.dp)
            )
        }

        items(concepts, key = { it.conceptId }) { node ->
            Surface(
                color = TelemetrySurface,
                shape = MaterialTheme.shapes.medium,
                border = BorderStroke(1.dp, CyanBorder)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.Top
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(text = node.topic, style = MaterialTheme.typography.titleMedium, color = ArcCyan)
                            Surface(
                                color = HoloBlue.copy(alpha = 0.25f),
                                shape = MaterialTheme.shapes.extraSmall
                            ) {
                                Text(
                                    text = node.source,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = SoftIce,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                )
                            }
                        }
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = node.responseKnowledge,
                            style = MaterialTheme.typography.bodyMedium,
                            color = IceWhite
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = "Synaptic weight ${String.format("%.1f", node.synapticWeight)} • Recalled ${node.reinforcementCount}x",
                            style = MaterialTheme.typography.labelSmall,
                            color = TacticalAmber
                        )
                    }
                    if (node.source != "SEED_CORE") {
                        IconButton(
                            onClick = { onDeleteConcept(node.conceptId) },
                            modifier = Modifier.minimumInteractiveComponentSize()
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Delete,
                                contentDescription = stringResource(R.string.cd_delete_item),
                                tint = CriticalCrimson
                            )
                        }
                    }
                }
            }
        }

        if (evolutionLogs.isNotEmpty()) {
            item {
                Text(
                    text = "RECENT EVOLUTION MILESTONES",
                    style = MaterialTheme.typography.labelLarge,
                    color = ArcCyan,
                    modifier = Modifier.padding(top = 6.dp)
                )
            }
            items(evolutionLogs.take(8), key = { it.id }) { log ->
                Surface(
                    color = HoloSurfaceElevated,
                    shape = MaterialTheme.shapes.small,
                    border = BorderStroke(1.dp, CyanBorder.copy(alpha = 0.4f))
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = log.eventTitle,
                            style = MaterialTheme.typography.bodySmall,
                            color = IceWhite,
                            modifier = Modifier.weight(1f)
                        )
                        Text(
                            text = "+${log.deltaXp} XP",
                            style = MaterialTheme.typography.labelMedium,
                            color = NeonEmerald
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun mindFieldColors() = OutlinedTextFieldDefaults.colors(
    focusedBorderColor = ArcCyan,
    unfocusedBorderColor = CyanBorder,
    focusedTextColor = IceWhite,
    unfocusedTextColor = IceWhite,
    cursorColor = ArcCyan
)
