package com.example.ui.screens

import android.app.Activity
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.AttachFile
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.MicOff
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.StopCircle
import androidx.compose.material3.AssistChip
import androidx.compose.material3.AssistChipDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ai.CoreState
import com.example.ai.DeviceTelemetry
import com.example.ai.MaimSkill
import com.example.ai.MindMode
import com.example.ai.MindStats
import com.example.accessibility.ScreenAssistSnapshot
import com.example.data.local.ChatMessageEntity
import com.example.ui.components.ArcReactorCore
import com.example.ui.components.TelemetryHeader
import com.example.ui.components.VoiceWaveform
import com.example.ui.theme.ArcCyan
import com.example.ui.theme.CriticalCrimson
import com.example.ui.theme.CyanBorder
import com.example.ui.theme.HoloBlue
import com.example.ui.theme.HoloSurfaceElevated
import com.example.ui.theme.HoloSurfaceHighlight
import com.example.ui.theme.IceWhite
import com.example.ui.theme.MutedSteel
import com.example.ui.theme.ObsidianVoid
import com.example.ui.theme.SoftIce
import com.example.ui.theme.TacticalAmber
import com.example.ui.theme.TelemetrySurface

@Composable
fun HudCoreScreen(
    clockText: String,
    dateText: String,
    telemetry: DeviceTelemetry,
    mindStats: MindStats,
    mindMode: MindMode,
    coreState: CoreState,
    rmsLevel: Float,
    partialTranscript: String,
    streamingReply: String,
    messages: List<ChatMessageEntity>,
    isListening: Boolean,
    isWakeArmed: Boolean,
    wakeWordEnabled: Boolean,
    liveVoiceMode: Boolean,
    activeSkill: MaimSkill?,
    errorBanner: String?,
    statusBanner: String?,
    hasAudioPermission: Boolean,
    activeVoiceProfile: String,
    screenAssistSnapshot: ScreenAssistSnapshot?,
    onExplainVisibleScreen: (ScreenAssistSnapshot) -> Unit,
    onLearnVisiblePage: (ScreenAssistSnapshot) -> Unit,
    onDismissScreenAssist: () -> Unit,
    needsVoiceInstaller: Boolean,
    onInstallMissingVoice: () -> Unit,
    onRequestAudioPermission: () -> Unit,
    onCoreTap: () -> Unit,
    onToggleLiveVoiceMode: () -> Unit,
    onInterruptAndListen: () -> Unit,
    onSendCommand: (String) -> Unit,
    onActivateSkill: (MaimSkill) -> Unit,
    onClearSkill: () -> Unit,
    onRetryLast: () -> Unit,
    onShareText: (String) -> Unit,
    onAnalyzeImage: (Uri) -> Unit,
    onSummarizeDocument: (Uri) -> Unit,
    onDismissBanners: () -> Unit,
    onLockClicked: () -> Unit
) {
    val context = LocalContext.current
    val activity = context as? Activity
    var commandText by remember { mutableStateOf("") }
    val listState = rememberLazyListState()

    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        uri?.let { onAnalyzeImage(it) }
    }

    val documentPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        uri?.let { onSummarizeDocument(it) }
    }

    LaunchedEffect(messages.size, streamingReply) {
        val total = messages.size + if (streamingReply.isNotEmpty()) 1 else 0
        if (total > 0) {
            listState.animateScrollToItem(total - 1)
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 14.dp, vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 720.dp)
                .fillMaxSize()
        ) {
            TelemetryHeader(
                clockText = clockText,
                dateText = dateText,
                telemetry = telemetry,
                isWakeArmed = isWakeArmed,
                isListening = isListening,
                onLockClicked = onLockClicked
            )

            AnimatedVisibility(visible = !errorBanner.isNullOrBlank() || !statusBanner.isNullOrBlank()) {
                val isErr = !errorBanner.isNullOrBlank()
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 8.dp),
                    color = if (isErr) CriticalCrimson.copy(alpha = 0.14f) else HoloSurfaceElevated,
                    shape = MaterialTheme.shapes.small,
                    border = BorderStroke(
                        1.dp,
                        if (isErr) CriticalCrimson.copy(alpha = 0.6f) else CyanBorder
                    )
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = errorBanner ?: statusBanner.orEmpty(),
                            style = MaterialTheme.typography.labelMedium,
                            color = if (isErr) CriticalCrimson else ArcCyan,
                            modifier = Modifier.weight(1f),
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (isErr) {
                            TextButton(onClick = onRetryLast) {
                                Text("RETRY", color = TacticalAmber)
                            }
                        }
                        TextButton(onClick = onDismissBanners) {
                            Text("OK", color = IceWhite)
                        }
                    }
                }
            }

            screenAssistSnapshot?.let { snapshot ->
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 8.dp),
                    color = TelemetrySurface,
                    shape = MaterialTheme.shapes.medium,
                    border = BorderStroke(1.dp, ArcCyan)
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Text(
                            text = "SCREEN FROM ${snapshot.appName.uppercase()}",
                            style = MaterialTheme.typography.labelLarge,
                            color = ArcCyan
                        )
                        Text(
                            text = snapshot.visibleText.take(420),
                            style = MaterialTheme.typography.bodySmall,
                            color = IceWhite,
                            maxLines = 3,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "Screen text stays on device unless you ask Claude to explain it. ElevenLabs may receive the spoken reply. Learning saves a short summary; connected mind sync may upload that summary.",
                            style = MaterialTheme.typography.labelSmall,
                            color = TacticalAmber
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            TextButton(onClick = { onExplainVisibleScreen(snapshot) }) {
                                Text("EXPLAIN SCREEN", color = ArcCyan)
                            }
                            if (!snapshot.researchTopic.isNullOrBlank()) {
                                TextButton(onClick = { onLearnVisiblePage(snapshot) }) {
                                    Text("LEARN PAGE", color = ArcCyan)
                                }
                            }
                            TextButton(onClick = onDismissScreenAssist) {
                                Text("DISMISS", color = SoftIce)
                            }
                        }
                    }
                }
            }

            AnimatedVisibility(visible = needsVoiceInstaller) {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 6.dp),
                    color = TacticalAmber.copy(alpha = 0.14f),
                    shape = MaterialTheme.shapes.small,
                    border = BorderStroke(1.dp, TacticalAmber.copy(alpha = 0.7f))
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "Hindi/English voice data missing on device",
                            style = MaterialTheme.typography.labelMedium,
                            color = IceWhite,
                            modifier = Modifier.weight(1f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        TextButton(onClick = onInstallMissingVoice) {
                            Text("INSTALL NOW", color = TacticalAmber)
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Arc Reactor + Live Waveform HUD Panel
            Surface(
                modifier = Modifier.fillMaxWidth(),
                color = TelemetrySurface.copy(alpha = 0.85f),
                shape = MaterialTheme.shapes.large,
                border = BorderStroke(1.dp, CyanBorder)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = "${mindMode.badge} • ${mindStats.stage.title.uppercase()} (${mindStats.neuralXp} XP)",
                        style = MaterialTheme.typography.labelSmall,
                        color = ArcCyan
                    )
                    Text(
                        text = activeVoiceProfile,
                        style = MaterialTheme.typography.labelSmall,
                        color = SoftIce
                    )

                    Spacer(modifier = Modifier.height(6.dp))

                    ArcReactorCore(
                        coreState = coreState,
                        rmsLevel = rmsLevel,
                        onClick = onCoreTap,
                        coreSize = 148.dp
                    )

                    Spacer(modifier = Modifier.height(8.dp))

                    VoiceWaveform(
                        coreState = coreState,
                        rmsLevel = rmsLevel
                    )

                    Spacer(modifier = Modifier.height(6.dp))

                    val subtitle = when {
                        partialTranscript.isNotBlank() -> "\"$partialTranscript\""
                        coreState == CoreState.LISTENING && liveVoiceMode -> "Listening — talk naturally like a phone call…"
                        coreState == CoreState.LISTENING -> "Listening in English / Hindi / Hinglish…"
                        coreState == CoreState.THINKING -> "Thinking…"
                        coreState == CoreState.SPEAKING -> "MAIM speaking — tap Interrupt to talk now"
                        liveVoiceMode && hasAudioPermission -> "Hands-free live voice active — tap core anytime"
                        wakeWordEnabled && hasAudioPermission -> stringResource(R.string.wake_phrase_hint)
                        !hasAudioPermission -> "Tap Live Voice or Core to enable hands-free talk"
                        else -> "Tap Arc Core to talk"
                    }

                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.labelMedium,
                        color = if (partialTranscript.isNotBlank()) ArcCyan else SoftIce,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )

                    Spacer(modifier = Modifier.height(8.dp))

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            onClick = onToggleLiveVoiceMode,
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("live_voice_toggle_button"),
                            color = if (liveVoiceMode && hasAudioPermission) {
                                ArcCyan.copy(alpha = 0.16f)
                            } else {
                                HoloSurfaceElevated
                            },
                            shape = MaterialTheme.shapes.small,
                            border = BorderStroke(
                                1.dp,
                                if (liveVoiceMode && hasAudioPermission) ArcCyan else CyanBorder
                            )
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = if (liveVoiceMode && hasAudioPermission) Icons.Filled.Mic else Icons.Filled.MicOff,
                                    contentDescription = null,
                                    tint = if (liveVoiceMode && hasAudioPermission) ArcCyan else SoftIce,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = if (liveVoiceMode && hasAudioPermission) {
                                        "LIVE VOICE: ON"
                                    } else {
                                        "START LIVE VOICE"
                                    },
                                    style = MaterialTheme.typography.labelMedium,
                                    color = if (liveVoiceMode && hasAudioPermission) ArcCyan else IceWhite
                                )
                            }
                        }

                        if (coreState == CoreState.SPEAKING) {
                            Surface(
                                onClick = onInterruptAndListen,
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .testTag("interrupt_speech_button"),
                                color = TacticalAmber.copy(alpha = 0.16f),
                                shape = MaterialTheme.shapes.small,
                                border = BorderStroke(1.dp, TacticalAmber)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.StopCircle,
                                        contentDescription = stringResource(R.string.cd_interrupt_button),
                                        tint = TacticalAmber,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = "INTERRUPT",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = TacticalAmber
                                    )
                                }
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            // Trending AI Skills Launcher Row
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                contentPadding = PaddingValues(horizontal = 2.dp)
            ) {
                items(MaimSkill.entries) { skill ->
                    val selected = activeSkill == skill
                    FilterChip(
                        selected = selected,
                        onClick = {
                            if (selected) onClearSkill() else onActivateSkill(skill)
                        },
                        label = {
                            Text(
                                text = "${if (mindMode == MindMode.CLAUDE && skill == MaimSkill.CODE_COPILOT) "Claude Code Copilot" else skill.title} • ${skill.badge}",
                                style = MaterialTheme.typography.labelSmall
                            )
                        },
                        leadingIcon = {
                            Icon(
                                imageVector = if (selected) Icons.Filled.Close else Icons.Filled.AutoAwesome,
                                contentDescription = null,
                                modifier = Modifier.size(14.dp)
                            )
                        },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = HoloBlue,
                            selectedLabelColor = IceWhite,
                            selectedLeadingIconColor = ArcCyan,
                            containerColor = HoloSurfaceElevated,
                            labelColor = SoftIce,
                            iconColor = ArcCyan
                        ),
                        border = FilterChipDefaults.filterChipBorder(
                            enabled = true,
                            selected = selected,
                            borderColor = CyanBorder,
                            selectedBorderColor = ArcCyan
                        )
                    )
                }
            }

            Spacer(modifier = Modifier.height(6.dp))

            // Quick tactical command chips
            val quickPrompts = listOf(
                "Daily Briefing" to "Give me my daily briefing",
                "Weather" to "Aaj New Delhi ka mausam kaisa hai?",
                "News" to "Aaj ki top trending news sunao",
                "Set Alarm 7 AM" to "Set an alarm for 7:00 AM"
            )
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                contentPadding = PaddingValues(horizontal = 2.dp)
            ) {
                items(quickPrompts) { (label, prompt) ->
                    AssistChip(
                        onClick = { onSendCommand(prompt) },
                        label = {
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelMedium,
                                color = IceWhite
                            )
                        },
                        colors = AssistChipDefaults.assistChipColors(
                            containerColor = TelemetrySurface
                        ),
                        border = BorderStroke(1.dp, CyanBorder)
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            // Conversation & Command History
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
            ) {
                if (messages.isEmpty() && streamingReply.isBlank()) {
                    Surface(
                        modifier = Modifier.fillMaxSize(),
                        color = TelemetrySurface.copy(alpha = 0.55f),
                        shape = MaterialTheme.shapes.medium,
                        border = BorderStroke(1.dp, CyanBorder.copy(alpha = 0.35f))
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(24.dp),
                            verticalArrangement = Arrangement.Center,
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                text = "MAIM NEURAL INTERFACE READY",
                                style = MaterialTheme.typography.labelLarge,
                                color = ArcCyan
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = "Talk directly in English, Hindi, or Hinglish, or tap a trending skill above (Live News, Weather, Translator, Interview Coach, Code Copilot, Message Drafter).",
                                style = MaterialTheme.typography.bodyMedium,
                                color = SoftIce
                            )
                        }
                    }
                } else {
                    LazyColumn(
                        state = listState,
                        modifier = Modifier.fillMaxSize(),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        contentPadding = PaddingValues(vertical = 4.dp)
                    ) {
                        items(messages, key = { it.id }) { msg ->
                            ChatBubble(
                                role = msg.role,
                                text = msg.text,
                                attachmentLabel = msg.attachmentLabel,
                                onShare = { onShareText(msg.text) },
                                onRetry = onRetryLast
                            )
                        }
                        if (streamingReply.isNotEmpty()) {
                            item(key = "streaming_bubble") {
                                ChatBubble(
                                    role = "maim",
                                    text = "$streamingReply ▍",
                                    attachmentLabel = null,
                                    onShare = {},
                                    onRetry = {}
                                )
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            // Bottom Command Dock
            Surface(
                color = TelemetrySurface,
                shape = MaterialTheme.shapes.large,
                border = BorderStroke(1.dp, CyanBorder)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(
                        onClick = {
                            photoPicker.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                            )
                        },
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("attach_image_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Image,
                            contentDescription = stringResource(R.string.cd_attach_image),
                            tint = ArcCyan
                        )
                    }

                    IconButton(
                        onClick = {
                            documentPicker.launch(arrayOf("text/*", "application/json", "*/*"))
                        },
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("attach_doc_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.AttachFile,
                            contentDescription = stringResource(R.string.cd_attach_document),
                            tint = SoftIce
                        )
                    }

                    OutlinedTextField(
                        value = commandText,
                        onValueChange = { commandText = it },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("command_input"),
                        placeholder = {
                            Text(
                                text = stringResource(R.string.command_input_hint),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MutedSteel,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                        keyboardActions = KeyboardActions(
                            onSend = {
                                if (commandText.isNotBlank()) {
                                    onSendCommand(commandText)
                                    commandText = ""
                                }
                            }
                        ),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = ArcCyan,
                            unfocusedBorderColor = CyanBorder,
                            focusedTextColor = IceWhite,
                            unfocusedTextColor = IceWhite,
                            cursorColor = ArcCyan
                        )
                    )

                    Spacer(modifier = Modifier.width(6.dp))

                    IconButton(
                        onClick = {
                            if (!hasAudioPermission) {
                                onRequestAudioPermission()
                            } else {
                                onCoreTap()
                            }
                        },
                        modifier = Modifier
                            .size(48.dp)
                            .background(
                                color = if (isListening) ArcCyan else HoloSurfaceElevated,
                                shape = CircleShape
                            )
                            .testTag("mic_toggle_button")
                    ) {
                        Icon(
                            imageVector = if (isListening) Icons.Filled.Mic else Icons.Filled.MicOff,
                            contentDescription = stringResource(R.string.cd_mic_button),
                            tint = if (isListening) ObsidianVoid else ArcCyan
                        )
                    }

                    Spacer(modifier = Modifier.width(4.dp))

                    IconButton(
                        onClick = {
                            if (commandText.isNotBlank()) {
                                onSendCommand(commandText)
                                commandText = ""
                            }
                        },
                        modifier = Modifier
                            .size(48.dp)
                            .background(color = HoloBlue, shape = CircleShape)
                            .testTag("send_command_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.Send,
                            contentDescription = stringResource(R.string.cd_send_command),
                            tint = IceWhite
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ChatBubble(
    role: String,
    text: String,
    attachmentLabel: String?,
    onShare: () -> Unit,
    onRetry: () -> Unit
) {
    val isUser = role == "user"
    val isSystem = role == "system"
    val alignment = if (isUser) Alignment.End else Alignment.Start
    val container = when {
        isUser -> HoloSurfaceHighlight
        isSystem -> CriticalCrimson.copy(alpha = 0.14f)
        else -> TelemetrySurface
    }
    val border = when {
        isUser -> HoloBlue.copy(alpha = 0.7f)
        isSystem -> CriticalCrimson.copy(alpha = 0.6f)
        else -> CyanBorder
    }

    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = alignment
    ) {
        Surface(
            modifier = Modifier.widthIn(max = 520.dp),
            color = container,
            shape = MaterialTheme.shapes.medium,
            border = BorderStroke(1.dp, border)
        ) {
            Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = when (role) {
                            "user" -> "YOU"
                            "system" -> "SYSTEM"
                            else -> "MAIM"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = when (role) {
                            "user" -> HoloBlue
                            "system" -> CriticalCrimson
                            else -> ArcCyan
                        }
                    )
                    if (role == "maim" && !text.endsWith("▍")) {
                        IconButton(
                            onClick = onShare,
                            modifier = Modifier.minimumInteractiveComponentSize()
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Share,
                                contentDescription = "Share response",
                                tint = SoftIce,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    } else if (isSystem) {
                        IconButton(
                            onClick = onRetry,
                            modifier = Modifier.minimumInteractiveComponentSize()
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Refresh,
                                contentDescription = "Retry last command",
                                tint = TacticalAmber,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
                if (!attachmentLabel.isNullOrBlank()) {
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "Attachment: $attachmentLabel",
                        style = MaterialTheme.typography.labelSmall,
                        color = TacticalAmber
                    )
                }
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = text,
                    style = MaterialTheme.typography.bodyMedium,
                    color = IceWhite
                )
            }
        }
    }
}
