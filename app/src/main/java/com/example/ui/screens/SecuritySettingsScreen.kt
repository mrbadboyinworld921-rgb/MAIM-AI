package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.provider.Settings
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.core.content.ContextCompat
import com.example.BuildConfig
import com.example.ai.LanguageMode
import com.example.ai.MindMode
import com.example.data.local.AssistantPreferences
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
import kotlinx.coroutines.launch

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SecuritySettingsScreen(
    preferences: AssistantPreferences,
    isCloudSignedIn: Boolean,
    missingVoiceData: Boolean,
    missingSpeechService: Boolean,
    activeVoiceProfile: String,
    onSetLanguageMode: (LanguageMode) -> Unit,
    onSetFlirtyModeEnabled: (Boolean) -> Unit,
    onSetElevenLabsVoiceEnabled: (Boolean) -> Unit,
    onSetMindMode: (MindMode) -> Unit,
    onSetAutoEvolve: (Boolean) -> Unit,
    onSetWakeWord: (Boolean) -> Unit,
    onSetContinuous: (Boolean) -> Unit,
    onSetAutoSpeak: (Boolean) -> Unit,
    onSetSpeechRate: (Float) -> Unit,
    onSetTtsPitch: (Float) -> Unit,
    onTestFemaleVoice: () -> Unit,
    onSetHonorific: (String) -> Unit,
    onSetBiometricEnabled: (Boolean) -> Unit,
    onChangePin: suspend (String, String) -> Result<Unit>,
    onRequestClearHistory: () -> Unit,
    onLockVault: () -> Unit,
    onRevokeAdminAuthority: () -> Unit,
    onCloudSignOut: () -> Unit,
    onRequestAllPermissions: () -> Unit,
    onInstallTtsVoicePack: () -> Unit,
    onInstallSpeechService: () -> Unit,
    onRequestSystemBrightness: () -> Unit,
    onOpenScreenAssistSettings: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var honorificDraft by remember(preferences.userHonorific) {
        mutableStateOf(preferences.userHonorific)
    }
    var showChangePinDialog by remember { mutableStateOf(false) }

    val micGranted = ContextCompat.checkSelfPermission(
        context, Manifest.permission.RECORD_AUDIO
    ) == PackageManager.PERMISSION_GRANTED

    val notifGranted = Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
        ContextCompat.checkSelfPermission(
            context, Manifest.permission.POST_NOTIFICATIONS
        ) == PackageManager.PERMISSION_GRANTED

    val writeSettingsGranted = Settings.System.canWrite(context)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 14.dp, vertical = 10.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 720.dp)
                .fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = "SECURITY & FEMALE VOICE CALIBRATION",
                style = MaterialTheme.typography.titleLarge,
                color = ArcCyan
            )

            // Persona & Language
            Surface(
                color = TelemetrySurface,
                shape = MaterialTheme.shapes.large,
                border = BorderStroke(1.dp, CyanBorder)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text("PERSONA & LANGUAGE", style = MaterialTheme.typography.labelLarge, color = ArcCyan)
                    Spacer(Modifier.height(10.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OutlinedTextField(
                            value = honorificDraft,
                            onValueChange = { honorificDraft = it },
                            label = { Text("How MAIM addresses you", color = SoftIce) },
                            singleLine = true,
                            modifier = Modifier.weight(1f),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = ArcCyan,
                                unfocusedBorderColor = CyanBorder,
                                focusedTextColor = IceWhite,
                                unfocusedTextColor = IceWhite
                            )
                        )
                        Button(
                            onClick = { onSetHonorific(honorificDraft) },
                            modifier = Modifier.minimumInteractiveComponentSize(),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = ArcCyan,
                                contentColor = ObsidianVoid
                            )
                        ) {
                            Text("Save")
                        }
                    }

                    Spacer(Modifier.height(12.dp))
                    Text("Language Mode", style = MaterialTheme.typography.labelMedium, color = SoftIce)
                    Spacer(Modifier.height(6.dp))
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        LanguageMode.entries.forEach { mode ->
                            FilterChip(
                                selected = preferences.languageMode == mode,
                                onClick = { onSetLanguageMode(mode) },
                                label = { Text(mode.label) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = HoloBlue,
                                    selectedLabelColor = IceWhite,
                                    containerColor = HoloSurfaceElevated,
                                    labelColor = SoftIce
                                )
                            )
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                    ToggleRow(
                        title = "Playful Flirting",
                        subtitle = "Use light, respectful flirting in casual chats; serious topics stay focused",
                        checked = preferences.flirtyModeEnabled,
                        onCheckedChange = onSetFlirtyModeEnabled
                    )
                }
            }

            // MAIM Built-in Mind & Optional Backup
            Surface(
                color = TelemetrySurface,
                shape = MaterialTheme.shapes.large,
                border = BorderStroke(1.dp, CyanBorder)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text("AI MIND PROVIDER", style = MaterialTheme.typography.labelLarge, color = ArcCyan)
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = if (preferences.mindMode == MindMode.CLAUDE)
                            "Claude via secure Firebase backend • Anthropic key stays server-side"
                        else
                            "100% Standalone Inside App • Zero External AI Connections",
                        style = MaterialTheme.typography.bodySmall,
                        color = NeonEmerald
                    )

                    Spacer(Modifier.height(10.dp))
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        MindMode.entries.forEach { mode ->
                            FilterChip(
                                selected = preferences.mindMode == mode,
                                onClick = { onSetMindMode(mode) },
                                label = { Text(mode.label) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = HoloBlue,
                                    selectedLabelColor = IceWhite,
                                    containerColor = HoloSurfaceElevated,
                                    labelColor = SoftIce
                                )
                            )
                        }
                    }

                    Spacer(Modifier.height(8.dp))
                    ToggleRow(
                        title = "Autonomous Self-Evolution",
                        subtitle = "Automatically evolve MAIM's built-in neural mind from your talks, habits, and teaching",
                        checked = preferences.autoEvolveEnabled,
                        onCheckedChange = onSetAutoEvolve
                    )

                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = if (preferences.adminAuthorityActive) {
                            "Owner: ${BuildConfig.OWNER_NAME} • ADMIN AUTHORITY ACTIVE"
                        } else {
                            "Owner: ${BuildConfig.OWNER_NAME} • Standard Mode (OTP Required)"
                        },
                        style = MaterialTheme.typography.labelMedium,
                        color = if (preferences.adminAuthorityActive) NeonEmerald else TacticalAmber
                    )
                    if (preferences.adminAuthorityActive) {
                        Spacer(Modifier.height(6.dp))
                        OutlinedButton(
                            onClick = onRevokeAdminAuthority,
                            modifier = Modifier
                                .fillMaxWidth()
                                .minimumInteractiveComponentSize()
                                .testTag("revoke_admin_button"),
                            border = BorderStroke(1.dp, TacticalAmber)
                        ) {
                            Text("Lock Admin Authority", color = TacticalAmber)
                        }
                    }

                    Spacer(Modifier.height(8.dp))
                    if (isCloudSignedIn) {
                        Text(
                            text = "Owner phone verified • Cloud backup active for ${BuildConfig.OWNER_NAME}",
                            style = MaterialTheme.typography.bodySmall,
                            color = NeonEmerald
                        )
                        Spacer(Modifier.height(8.dp))
                        OutlinedButton(
                            onClick = onCloudSignOut,
                            modifier = Modifier
                                .fillMaxWidth()
                                .minimumInteractiveComponentSize()
                                .testTag("cloud_sign_out_button"),
                            border = BorderStroke(1.dp, TacticalAmber)
                        ) {
                            Text("Sign out and lock app", color = TacticalAmber)
                        }
                    } else {
                        Text(
                            text = "Verify the owner phone with SMS before connecting cloud backup.",
                            style = MaterialTheme.typography.bodySmall,
                            color = SoftIce
                        )
                    }
                }
            }

            // Female Voice Calibration
            Surface(
                color = TelemetrySurface,
                shape = MaterialTheme.shapes.large,
                border = BorderStroke(1.dp, CyanBorder)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text("FEMALE VOICE & WAKE ENGINE", style = MaterialTheme.typography.labelLarge, color = ArcCyan)
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = "Active Profile: $activeVoiceProfile",
                        style = MaterialTheme.typography.labelMedium,
                        color = NeonEmerald
                    )
                    Spacer(Modifier.height(8.dp))

                    ToggleRow(
                        title = "\"Hey Jarvis\" Wake Phrase",
                        subtitle = "Listen for wake phrase when microphone permission is active",
                        checked = preferences.wakeWordEnabled,
                        onCheckedChange = onSetWakeWord
                    )
                    ToggleRow(
                        title = "Continuous Conversation",
                        subtitle = "Keep MAIM listening after replies; an ongoing notification stays visible while listening is enabled",
                        checked = preferences.continuousConversation,
                        onCheckedChange = onSetContinuous
                    )
                    Text(
                        text = "Android's speech-recognition provider may process microphone audio online; its privacy behavior depends on your device and recognition settings. Turn off both listening options to stop background listening.",
                        style = MaterialTheme.typography.bodySmall,
                        color = TacticalAmber
                    )
                    ToggleRow(
                        title = "Auto-Speak Responses",
                        subtitle = "Vocalize MAIM replies in female Hindi/English neural voice",
                        checked = preferences.autoSpeakResponses,
                        onCheckedChange = onSetAutoSpeak
                    )
                    ToggleRow(
                        title = "ElevenLabs Online Voice",
                        subtitle = "Use selected voice online; spoken text goes to ElevenLabs. Device voice is used if unavailable.",
                        checked = preferences.elevenLabsVoiceEnabled,
                        onCheckedChange = onSetElevenLabsVoiceEnabled
                    )

                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = "Female Voice Pitch: ${String.format("%.2f", preferences.ttsPitch)}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = IceWhite
                    )
                    Slider(
                        value = preferences.ttsPitch,
                        onValueChange = onSetTtsPitch,
                        valueRange = 0.95f..1.35f,
                        colors = SliderDefaults.colors(
                            thumbColor = ArcCyan,
                            activeTrackColor = ArcCyan,
                            inactiveTrackColor = HoloSurfaceElevated
                        )
                    )

                    Text(
                        text = "Voice Cadence: ${String.format("%.2fx", preferences.ttsSpeechRate)}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = IceWhite
                    )
                    Slider(
                        value = preferences.ttsSpeechRate,
                        onValueChange = onSetSpeechRate,
                        valueRange = 0.7f..1.4f,
                        colors = SliderDefaults.colors(
                            thumbColor = ArcCyan,
                            activeTrackColor = ArcCyan,
                            inactiveTrackColor = HoloSurfaceElevated
                        )
                    )

                    OutlinedButton(
                        onClick = onTestFemaleVoice,
                        modifier = Modifier
                            .fillMaxWidth()
                            .minimumInteractiveComponentSize()
                            .testTag("test_female_voice_button"),
                        border = BorderStroke(1.dp, ArcCyan)
                    ) {
                        Text("Test Female Voice", color = ArcCyan)
                    }
                }
            }

            // Vault Security
            Surface(
                color = TelemetrySurface,
                shape = MaterialTheme.shapes.large,
                border = BorderStroke(1.dp, CyanBorder)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text("VAULT ACCESS & DATA PRIVACY", style = MaterialTheme.typography.labelLarge, color = ArcCyan)
                    Spacer(Modifier.height(8.dp))

                    ToggleRow(
                        title = "Biometric Unlock",
                        subtitle = "Allow fingerprint or face unlock alongside your 4-digit PIN",
                        checked = preferences.biometricEnabled,
                        onCheckedChange = onSetBiometricEnabled
                    )

                    Spacer(Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedButton(
                            onClick = { showChangePinDialog = true },
                            modifier = Modifier
                                .weight(1f)
                                .minimumInteractiveComponentSize(),
                            border = BorderStroke(1.dp, ArcCyan)
                        ) {
                            Text("Change PIN", color = IceWhite)
                        }

                        Button(
                            onClick = onLockVault,
                            modifier = Modifier
                                .weight(1f)
                                .minimumInteractiveComponentSize()
                                .testTag("settings_lock_now_button"),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = HoloBlue,
                                contentColor = IceWhite
                            )
                        ) {
                            Icon(Icons.Filled.Lock, contentDescription = null)
                            Spacer(Modifier.width(6.dp))
                            Text("Lock Now")
                        }
                    }

                    Spacer(Modifier.height(10.dp))
                    OutlinedButton(
                        onClick = onRequestClearHistory,
                        modifier = Modifier
                            .fillMaxWidth()
                            .minimumInteractiveComponentSize(),
                        border = BorderStroke(1.dp, CriticalCrimson)
                    ) {
                        Icon(Icons.Filled.DeleteSweep, contentDescription = null, tint = CriticalCrimson)
                        Spacer(Modifier.width(8.dp))
                        Text("Clear Conversation History", color = CriticalCrimson)
                    }
                }
            }

            // Permissions & Missing Component Auto-Installer
            Surface(
                color = TelemetrySurface,
                shape = MaterialTheme.shapes.large,
                border = BorderStroke(1.dp, CyanBorder)
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("PERMISSIONS & AUTO-INSTALL DIAGNOSTICS", style = MaterialTheme.typography.labelLarge, color = ArcCyan)

                    Text(
                        "CROSS-APP SCREEN HELPER",
                        style = MaterialTheme.typography.labelMedium,
                        color = ArcCyan
                    )
                    Text(
                        "Enable MAIM in Android Accessibility settings. A small bubble appears over other apps; MAIM reads visible text only after you tap it and never taps or types. Review the preview before asking. If Claude is selected, the screen text may be sent to that provider.",
                        style = MaterialTheme.typography.bodySmall,
                        color = SoftIce
                    )
                    OutlinedButton(
                        onClick = onOpenScreenAssistSettings,
                        modifier = Modifier
                            .fillMaxWidth()
                            .minimumInteractiveComponentSize(),
                        border = BorderStroke(1.dp, ArcCyan)
                    ) {
                        Text("Set Up Cross-App Screen Helper", color = ArcCyan)
                    }

                    PermissionRow("Microphone (Voice & Wake)", micGranted, onRequestAllPermissions)
                    PermissionRow("Notifications (Reminders)", notifGranted, onRequestAllPermissions)
                    PermissionRow("System Brightness Write", writeSettingsGranted, onRequestSystemBrightness)
                    PermissionRow("Female Hindi/English TTS Pack", !missingVoiceData, onInstallTtsVoicePack)
                    PermissionRow("Speech Recognition Engine", !missingSpeechService, onInstallSpeechService)

                    if (!micGranted || !notifGranted) {
                        Button(
                            onClick = onRequestAllPermissions,
                            modifier = Modifier
                                .fillMaxWidth()
                                .minimumInteractiveComponentSize(),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = ArcCyan,
                                contentColor = ObsidianVoid
                            )
                        ) {
                            Text("Grant All Permissions Once")
                        }
                    }

                    if (missingVoiceData) {
                        OutlinedButton(
                            onClick = onInstallTtsVoicePack,
                            modifier = Modifier
                                .fillMaxWidth()
                                .minimumInteractiveComponentSize(),
                            border = BorderStroke(1.dp, TacticalAmber)
                        ) {
                            Text("Install Female Hindi / English Voice Pack", color = TacticalAmber)
                        }
                    }

                    if (missingSpeechService) {
                        OutlinedButton(
                            onClick = onInstallSpeechService,
                            modifier = Modifier
                                .fillMaxWidth()
                                .minimumInteractiveComponentSize(),
                            border = BorderStroke(1.dp, TacticalAmber)
                        ) {
                            Text("Install Google Speech Engine", color = TacticalAmber)
                        }
                    }
                }
            }
        }
    }

    if (showChangePinDialog) {
        ChangePinDialog(
            onDismiss = { showChangePinDialog = false },
            onSubmit = { oldPin, newPin, onResult ->
                scope.launch {
                    val res = onChangePin(oldPin, newPin)
                    onResult(res)
                    if (res.isSuccess) showChangePinDialog = false
                }
            }
        )
    }
}

@Composable
private fun ToggleRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
            Text(text = title, style = MaterialTheme.typography.titleMedium, color = IceWhite)
            Text(text = subtitle, style = MaterialTheme.typography.bodyMedium, color = SoftIce)
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = ObsidianVoid,
                checkedTrackColor = ArcCyan,
                uncheckedThumbColor = SoftIce,
                uncheckedTrackColor = HoloSurfaceElevated
            )
        )
    }
}

@Composable
private fun PermissionRow(
    label: String,
    granted: Boolean,
    onGrant: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
            Icon(
                imageVector = if (granted) Icons.Filled.CheckCircle else Icons.Filled.Warning,
                contentDescription = null,
                tint = if (granted) NeonEmerald else TacticalAmber
            )
            Spacer(Modifier.width(8.dp))
            Text(label, style = MaterialTheme.typography.bodyMedium, color = IceWhite)
        }
        if (!granted) {
            OutlinedButton(
                onClick = onGrant,
                border = BorderStroke(1.dp, TacticalAmber),
                modifier = Modifier.minimumInteractiveComponentSize()
            ) {
                Text("Grant", color = TacticalAmber)
            }
        } else {
            Text("ACTIVE", style = MaterialTheme.typography.labelSmall, color = NeonEmerald)
        }
    }
}

@Composable
private fun ChangePinDialog(
    onDismiss: () -> Unit,
    onSubmit: (String, String, (Result<Unit>) -> Unit) -> Unit
) {
    var currentPin by remember { mutableStateOf("") }
    var newPin by remember { mutableStateOf("") }
    var err by remember { mutableStateOf<String?>(null) }

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            color = TelemetrySurface,
            shape = MaterialTheme.shapes.large,
            border = BorderStroke(1.dp, ArcCyan)
        ) {
            Column(modifier = Modifier.padding(20.dp)) {
                Text("UPDATE 4-DIGIT PIN", style = MaterialTheme.typography.titleLarge, color = ArcCyan)
                Spacer(Modifier.height(12.dp))
                OutlinedTextField(
                    value = currentPin,
                    onValueChange = { if (it.length <= 4 && it.all(Char::isDigit)) currentPin = it },
                    label = { Text("Current PIN", color = SoftIce) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = newPin,
                    onValueChange = { if (it.length <= 4 && it.all(Char::isDigit)) newPin = it },
                    label = { Text("New 4-Digit PIN", color = SoftIce) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                if (err != null) {
                    Spacer(Modifier.height(8.dp))
                    Text(err.orEmpty(), style = MaterialTheme.typography.labelMedium, color = CriticalCrimson)
                }
                Spacer(Modifier.height(16.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    OutlinedButton(onClick = onDismiss, modifier = Modifier.weight(1f)) {
                        Text("Cancel", color = IceWhite)
                    }
                    Button(
                        onClick = {
                            onSubmit(currentPin, newPin) { res ->
                                res.onFailure { err = it.localizedMessage }
                            }
                        },
                        modifier = Modifier.weight(1f),
                        colors = ButtonDefaults.buttonColors(containerColor = ArcCyan, contentColor = ObsidianVoid)
                    ) {
                        Text("Update")
                    }
                }
            }
        }
    }
}
