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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Alarm
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Memory
import androidx.compose.material.icons.filled.NoteAdd
import androidx.compose.material.icons.filled.RadioButtonUnchecked
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.local.MemoryEntity
import com.example.data.local.NoteEntity
import com.example.data.local.TaskEntity
import com.example.ui.theme.ArcCyan
import com.example.ui.theme.CriticalCrimson
import com.example.ui.theme.CyanBorder
import com.example.ui.theme.HoloBlue
import com.example.ui.theme.HoloSurfaceElevated
import com.example.ui.theme.IceWhite
import com.example.ui.theme.MutedSteel
import com.example.ui.theme.NeonEmerald
import com.example.ui.theme.ObsidianVoid
import com.example.ui.theme.SoftIce
import com.example.ui.theme.TacticalAmber
import com.example.ui.theme.TelemetrySurface

import com.example.ai.MindStats
import com.example.data.local.MindConceptEntity
import com.example.data.local.MindEvolutionLogEntity
import com.example.viewmodel.CloudBackendState

@Composable
fun VaultScreen(
    mindStats: MindStats,
    cloudState: CloudBackendState,
    mindConcepts: List<MindConceptEntity>,
    evolutionLogs: List<MindEvolutionLogEntity>,
    tasks: List<TaskEntity>,
    notes: List<NoteEntity>,
    memories: List<MemoryEntity>,
    onTeachMaim: (topic: String, triggers: String, knowledge: String, actionTag: String?) -> Unit,
    onEvolveNow: () -> Unit,
    onDeleteConcept: (String) -> Unit,
    onAddTask: (title: String, priority: String, reminderMinutes: Int?) -> Unit,
    onToggleTask: (TaskEntity) -> Unit,
    onDeleteTask: (TaskEntity) -> Unit,
    onAddNote: (title: String, body: String) -> Unit,
    onDeleteNote: (NoteEntity) -> Unit,
    onRequestSaveMemory: (key: String, value: String) -> Unit,
    onDeleteMemory: (Long) -> Unit
) {
    var selectedTab by remember { mutableIntStateOf(0) }
    val tabs = listOf(
        "Mind (${mindConcepts.size})",
        "Tasks (${tasks.count { !it.isCompleted }})",
        "Notes (${notes.size})",
        "Memory (${memories.size})"
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 14.dp, vertical = 10.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 720.dp)
                .fillMaxSize()
        ) {
            Text(
                text = "MAIM BUILT-IN MIND & VAULT",
                style = MaterialTheme.typography.titleLarge,
                color = ArcCyan
            )
            Text(
                text = "Self-evolving neural memory • 100% Standalone inside app",
                style = MaterialTheme.typography.labelMedium,
                color = SoftIce
            )

            Spacer(modifier = Modifier.height(12.dp))

            SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                tabs.forEachIndexed { index, label ->
                    SegmentedButton(
                        selected = selectedTab == index,
                        onClick = { selectedTab = index },
                        shape = SegmentedButtonDefaults.itemShape(index = index, count = tabs.size),
                        colors = SegmentedButtonDefaults.colors(
                            activeContainerColor = HoloBlue,
                            activeContentColor = IceWhite,
                            inactiveContainerColor = TelemetrySurface,
                            inactiveContentColor = SoftIce
                        ),
                        modifier = Modifier.testTag("vault_tab_$index")
                    ) {
                        Text(text = label, style = MaterialTheme.typography.labelSmall, maxLines = 1)
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            when (selectedTab) {
                0 -> MindEvolutionTab(
                    mindStats = mindStats,
                    cloudState = cloudState,
                    concepts = mindConcepts,
                    evolutionLogs = evolutionLogs,
                    onTeachMaim = onTeachMaim,
                    onEvolveNow = onEvolveNow,
                    onDeleteConcept = onDeleteConcept
                )
                1 -> TasksVaultTab(
                    tasks = tasks,
                    onAddTask = onAddTask,
                    onToggleTask = onToggleTask,
                    onDeleteTask = onDeleteTask
                )
                2 -> NotesVaultTab(
                    notes = notes,
                    onAddNote = onAddNote,
                    onDeleteNote = onDeleteNote
                )
                else -> MemoriesVaultTab(
                    memories = memories,
                    onRequestSaveMemory = onRequestSaveMemory,
                    onDeleteMemory = onDeleteMemory
                )
            }
        }
    }
}

@Composable
private fun TasksVaultTab(
    tasks: List<TaskEntity>,
    onAddTask: (String, String, Int?) -> Unit,
    onToggleTask: (TaskEntity) -> Unit,
    onDeleteTask: (TaskEntity) -> Unit
) {
    var title by remember { mutableStateOf("") }
    var reminderMins by remember { mutableStateOf("") }
    var priority by remember { mutableStateOf("NORMAL") }

    Column(modifier = Modifier.fillMaxSize()) {
        Surface(
            color = TelemetrySurface,
            shape = MaterialTheme.shapes.medium,
            border = BorderStroke(1.dp, CyanBorder)
        ) {
            Column(modifier = Modifier.padding(12.dp)) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("New Daily Task", color = SoftIce) },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("new_task_input"),
                    colors = hudFieldColors()
                )
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedTextField(
                        value = reminderMins,
                        onValueChange = { reminderMins = it.filter { ch -> ch.isDigit() } },
                        label = { Text("Remind (min)", color = SoftIce) },
                        singleLine = true,
                        modifier = Modifier.weight(1f),
                        colors = hudFieldColors()
                    )

                    Surface(
                        onClick = {
                            priority = when (priority) {
                                "NORMAL" -> "HIGH"
                                "HIGH" -> "LOW"
                                else -> "NORMAL"
                            }
                        },
                        modifier = Modifier.minimumInteractiveComponentSize(),
                        color = HoloSurfaceElevated,
                        shape = MaterialTheme.shapes.small,
                        border = BorderStroke(1.dp, if (priority == "HIGH") TacticalAmber else CyanBorder)
                    ) {
                        Text(
                            text = priority,
                            style = MaterialTheme.typography.labelMedium,
                            color = if (priority == "HIGH") TacticalAmber else ArcCyan,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 12.dp)
                        )
                    }

                    Button(
                        onClick = {
                            if (title.isNotBlank()) {
                                onAddTask(title, priority, reminderMins.toIntOrNull())
                                title = ""
                                reminderMins = ""
                            }
                        },
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("add_task_button"),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = ArcCyan,
                            contentColor = ObsidianVoid
                        )
                    ) {
                        Icon(Icons.Filled.Add, contentDescription = null)
                        Spacer(Modifier.width(4.dp))
                        Text("Add")
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        if (tasks.isEmpty()) {
            EmptyVaultCard("No tasks queued yet. Speak or type a task above.")
        } else {
            LazyColumn(
                verticalArrangement = Arrangement.spacedBy(8.dp),
                contentPadding = PaddingValues(bottom = 16.dp)
            ) {
                items(tasks, key = { it.id }) { task ->
                    Surface(
                        color = TelemetrySurface,
                        shape = MaterialTheme.shapes.medium,
                        border = BorderStroke(
                            1.dp,
                            if (task.isCompleted) NeonEmerald.copy(alpha = 0.35f) else CyanBorder
                        )
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 10.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            IconButton(
                                onClick = { onToggleTask(task) },
                                modifier = Modifier.minimumInteractiveComponentSize()
                            ) {
                                Icon(
                                    imageVector = if (task.isCompleted) {
                                        Icons.Filled.CheckCircle
                                    } else {
                                        Icons.Filled.RadioButtonUnchecked
                                    },
                                    contentDescription = "Toggle task completion",
                                    tint = if (task.isCompleted) NeonEmerald else ArcCyan
                                )
                            }

                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = task.title,
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = if (task.isCompleted) MutedSteel else IceWhite,
                                    textDecoration = if (task.isCompleted) TextDecoration.LineThrough else null
                                )
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Text(
                                        text = task.priority,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (task.priority == "HIGH") TacticalAmber else SoftIce
                                    )
                                    if (task.reminderTimeMillis != null) {
                                        Icon(
                                            imageVector = Icons.Filled.Alarm,
                                            contentDescription = null,
                                            tint = ArcCyan
                                        )
                                    }
                                }
                            }

                            IconButton(
                                onClick = { onDeleteTask(task) },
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
        }
    }
}

@Composable
private fun NotesVaultTab(
    notes: List<NoteEntity>,
    onAddNote: (String, String) -> Unit,
    onDeleteNote: (NoteEntity) -> Unit
) {
    var title by remember { mutableStateOf("") }
    var body by remember { mutableStateOf("") }

    Column(modifier = Modifier.fillMaxSize()) {
        Surface(
            color = TelemetrySurface,
            shape = MaterialTheme.shapes.medium,
            border = BorderStroke(1.dp, CyanBorder)
        ) {
            Column(modifier = Modifier.padding(12.dp)) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Note Title", color = SoftIce) },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("new_note_title"),
                    colors = hudFieldColors()
                )
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedTextField(
                    value = body,
                    onValueChange = { body = it },
                    label = { Text("Note Details", color = SoftIce) },
                    minLines = 2,
                    maxLines = 4,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("new_note_body"),
                    colors = hudFieldColors()
                )
                Spacer(modifier = Modifier.height(8.dp))
                Button(
                    onClick = {
                        if (body.isNotBlank()) {
                            onAddNote(title, body)
                            title = ""
                            body = ""
                        }
                    },
                    modifier = Modifier
                        .align(Alignment.End)
                        .minimumInteractiveComponentSize()
                        .testTag("add_note_button"),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = ArcCyan,
                        contentColor = ObsidianVoid
                    )
                ) {
                    Icon(Icons.Filled.NoteAdd, contentDescription = null)
                    Spacer(Modifier.width(6.dp))
                    Text("Save Note")
                }
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        if (notes.isEmpty()) {
            EmptyVaultCard("No notes saved yet.")
        } else {
            LazyColumn(
                verticalArrangement = Arrangement.spacedBy(8.dp),
                contentPadding = PaddingValues(bottom = 16.dp)
            ) {
                items(notes, key = { it.id }) { note ->
                    Surface(
                        color = TelemetrySurface,
                        shape = MaterialTheme.shapes.medium,
                        border = BorderStroke(1.dp, CyanBorder)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            verticalAlignment = Alignment.Top
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = note.title,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = ArcCyan
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = note.body,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = IceWhite
                                )
                            }
                            IconButton(
                                onClick = { onDeleteNote(note) },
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
        }
    }
}

@Composable
private fun MemoriesVaultTab(
    memories: List<MemoryEntity>,
    onRequestSaveMemory: (String, String) -> Unit,
    onDeleteMemory: (Long) -> Unit
) {
    var key by remember { mutableStateOf("") }
    var value by remember { mutableStateOf("") }

    Column(modifier = Modifier.fillMaxSize()) {
        Surface(
            color = TelemetrySurface,
            shape = MaterialTheme.shapes.medium,
            border = BorderStroke(1.dp, CyanBorder)
        ) {
            Column(modifier = Modifier.padding(12.dp)) {
                Text(
                    text = "MAIM remembers user preferences only with explicit permission.",
                    style = MaterialTheme.typography.labelMedium,
                    color = SoftIce
                )
                Spacer(modifier = Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = key,
                        onValueChange = { key = it },
                        label = { Text("Preference", color = SoftIce) },
                        singleLine = true,
                        modifier = Modifier.weight(1f),
                        colors = hudFieldColors()
                    )
                    OutlinedTextField(
                        value = value,
                        onValueChange = { value = it },
                        label = { Text("Value", color = SoftIce) },
                        singleLine = true,
                        modifier = Modifier.weight(1f),
                        colors = hudFieldColors()
                    )
                }
                Spacer(modifier = Modifier.height(8.dp))
                Button(
                    onClick = {
                        if (key.isNotBlank() && value.isNotBlank()) {
                            onRequestSaveMemory(key, value)
                            key = ""
                            value = ""
                        }
                    },
                    modifier = Modifier
                        .align(Alignment.End)
                        .minimumInteractiveComponentSize(),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = ArcCyan,
                        contentColor = ObsidianVoid
                    )
                ) {
                    Icon(Icons.Filled.Memory, contentDescription = null)
                    Spacer(Modifier.width(6.dp))
                    Text("Request Save")
                }
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        if (memories.isEmpty()) {
            EmptyVaultCard("No preferences stored yet. Tell MAIM what to remember with your permission.")
        } else {
            LazyColumn(
                verticalArrangement = Arrangement.spacedBy(8.dp),
                contentPadding = PaddingValues(bottom = 16.dp)
            ) {
                items(memories, key = { it.id }) { mem ->
                    Surface(
                        color = TelemetrySurface,
                        shape = MaterialTheme.shapes.medium,
                        border = BorderStroke(1.dp, CyanBorder)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = mem.memoryKey,
                                    style = MaterialTheme.typography.labelLarge,
                                    color = ArcCyan
                                )
                                Text(
                                    text = mem.memoryValue,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = IceWhite
                                )
                            }
                            IconButton(
                                onClick = { onDeleteMemory(mem.id) },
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
        }
    }
}

@Composable
private fun EmptyVaultCard(message: String) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        color = TelemetrySurface.copy(alpha = 0.65f),
        shape = MaterialTheme.shapes.medium,
        border = BorderStroke(1.dp, CyanBorder.copy(alpha = 0.35f))
    ) {
        Text(
            text = message,
            style = MaterialTheme.typography.bodyMedium,
            color = SoftIce,
            modifier = Modifier.padding(20.dp)
        )
    }
}

@Composable
private fun hudFieldColors() = OutlinedTextFieldDefaults.colors(
    focusedBorderColor = ArcCyan,
    unfocusedBorderColor = CyanBorder,
    focusedTextColor = IceWhite,
    unfocusedTextColor = IceWhite,
    cursorColor = ArcCyan
)
