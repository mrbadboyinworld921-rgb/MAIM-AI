package com.example.ui.screens

import android.app.Activity
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.material.icons.filled.Alarm
import androidx.compose.material.icons.filled.Apps
import androidx.compose.material.icons.filled.BrightnessHigh
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.DeleteForever
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Summarize
import androidx.compose.material.icons.filled.VolumeUp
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
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.compose.material.icons.filled.Code
import com.example.ai.CodingLanguagePack
import com.example.ai.DeviceTelemetry
import com.example.data.local.ConnectedAppEntity
import com.example.data.local.ConnectedWebEntity
import com.example.data.local.SecurityEventEntity
import com.example.data.local.SelfHealLogEntity
import com.example.device.InstalledPhoneApp
import com.example.ui.theme.ArcCyan
import com.example.ui.theme.CriticalCrimson
import com.example.ui.theme.CyanBorder
import com.example.ui.theme.HoloBlue
import com.example.ui.theme.HoloSurfaceElevated
import com.example.ui.theme.IceWhite
import com.example.ui.theme.ObsidianVoid
import com.example.ui.theme.SoftIce
import com.example.ui.theme.TacticalAmber
import com.example.ui.theme.TelemetrySurface

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun BriefingToolsScreen(
    telemetry: DeviceTelemetry,
    pendingTaskCount: Int,
    lastPickedDocName: String?,
    installedPhoneApps: List<InstalledPhoneApp>,
    connectedApps: List<ConnectedAppEntity>,
    connectedWebs: List<ConnectedWebEntity>,
    securityEvents: List<SecurityEventEntity>,
    selfHealLogs: List<SelfHealLogEntity>,
    strictFirewallEnabled: Boolean,
    autoSelfHealEnabled: Boolean,
    isAdminAuthorityActive: Boolean,
    onGenerateDailyBriefing: () -> Unit,
    onVolumeChanged: (Int) -> Unit,
    onBrightnessChanged: (Activity?, Int) -> Unit,
    onRequestSystemBrightness: () -> Unit,
    onOpenQuickApp: (String) -> Unit,
    onSetQuickAlarm: () -> Unit,
    onCreateCalendarEvent: () -> Unit,
    onSearchGoogle: (String) -> Unit,
    onLearnWithGoogle: (String) -> Unit,
    onSummarizeUrl: (String) -> Unit,
    onSummarizeDocument: (Uri) -> Unit,
    onRequestDeleteLastDocument: () -> Unit,
    onRefreshInstalledApps: () -> Unit,
    onAddConnectedApp: (String, String, String) -> Unit,
    onDeleteConnectedApp: (Long) -> Unit,
    onAddConnectedWeb: (String, String, String, String) -> Unit,
    onDeleteConnectedWeb: (Long) -> Unit,
    onRunConnectedWeb: (ConnectedWebEntity, String) -> Unit,
    onToggleStrictFirewall: (Boolean) -> Unit,
    onToggleAutoSelfHeal: (Boolean) -> Unit,
    onRunSelfHealNow: () -> Unit,
    onClearSecurityLogs: () -> Unit,
    onRevokeAdminAuthority: () -> Unit,
    onAskCodingLanguage: (String) -> Unit,
    onOpenCodespaces: (String?) -> Unit
) {
    val context = LocalContext.current
    val activity = context as? Activity

    var volumeSlider by remember(telemetry.mediaVolumePercent) {
        mutableFloatStateOf(telemetry.mediaVolumePercent.toFloat())
    }
    var brightnessSlider by remember(telemetry.appBrightnessPercent) {
        mutableFloatStateOf(telemetry.appBrightnessPercent.toFloat())
    }
    var urlInput by remember { mutableStateOf("") }
    var searchInput by remember { mutableStateOf("") }
    var githubRepositoryInput by remember { mutableStateOf("") }
    val githubRepository = parseGithubRepository(githubRepositoryInput)

    val documentLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        uri?.let { onSummarizeDocument(it) }
    }

    var selectedTab by remember { mutableIntStateOf(0) }
    val tabItems = listOf(
        Triple(0, "Controls", "tools_tab_controls"),
        Triple(1, "Apps & Web Hub", "tools_tab_hub"),
        Triple(2, "Shield & Heal", "tools_tab_shield")
    )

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
                text = "BRIEFING, APPS HUB & CYBER SHIELD",
                style = MaterialTheme.typography.titleLarge,
                color = ArcCyan
            )

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                tabItems.forEach { (idx, label, tag) ->
                    FilterChip(
                        selected = selectedTab == idx,
                        onClick = { selectedTab = idx },
                        label = { Text(label) },
                        modifier = Modifier.testTag(tag),
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = HoloBlue,
                            selectedLabelColor = IceWhite,
                            containerColor = HoloSurfaceElevated,
                            labelColor = SoftIce
                        )
                    )
                }
            }

            if (selectedTab == 1) {
                AppsWebHubTab(
                    installedPhoneApps = installedPhoneApps,
                    connectedApps = connectedApps,
                    connectedWebs = connectedWebs,
                    onRefreshInstalledApps = onRefreshInstalledApps,
                    onAddConnectedApp = onAddConnectedApp,
                    onDeleteConnectedApp = onDeleteConnectedApp,
                    onLaunchConnectedApp = onOpenQuickApp,
                    onAddConnectedWeb = onAddConnectedWeb,
                    onDeleteConnectedWeb = onDeleteConnectedWeb,
                    onRunConnectedWeb = onRunConnectedWeb
                )
            } else if (selectedTab == 2) {
                ShieldHealTab(
                    strictFirewallEnabled = strictFirewallEnabled,
                    autoSelfHealEnabled = autoSelfHealEnabled,
                    isAdminAuthorityActive = isAdminAuthorityActive,
                    securityEvents = securityEvents,
                    selfHealLogs = selfHealLogs,
                    onToggleStrictFirewall = onToggleStrictFirewall,
                    onToggleAutoSelfHeal = onToggleAutoSelfHeal,
                    onRunSelfHealNow = onRunSelfHealNow,
                    onClearSecurityLogs = onClearSecurityLogs,
                    onRevokeAdminAuthority = onRevokeAdminAuthority
                )
            } else {

            // 1. Daily Briefing Card
            Surface(
                color = TelemetrySurface,
                shape = MaterialTheme.shapes.large,
                border = BorderStroke(1.dp, CyanBorder)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        text = "EXECUTIVE DAILY BRIEFING",
                        style = MaterialTheme.typography.labelLarge,
                        color = ArcCyan
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "Battery ${telemetry.batteryPercent}% • ${telemetry.networkLabel} • $pendingTaskCount pending task(s).",
                        style = MaterialTheme.typography.bodyMedium,
                        color = SoftIce
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    Button(
                        onClick = onGenerateDailyBriefing,
                        modifier = Modifier
                            .fillMaxWidth()
                            .minimumInteractiveComponentSize()
                            .testTag("generate_briefing_button"),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = ArcCyan,
                            contentColor = ObsidianVoid
                        )
                    ) {
                        Icon(Icons.Filled.Summarize, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text("Run Briefing on HUD")
                    }
                }
            }

            // 2. Volume & Brightness Controls
            Surface(
                color = TelemetrySurface,
                shape = MaterialTheme.shapes.large,
                border = BorderStroke(1.dp, CyanBorder)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        text = "HARDWARE TELEMETRY CONTROLS",
                        style = MaterialTheme.typography.labelLarge,
                        color = ArcCyan
                    )
                    Spacer(modifier = Modifier.height(10.dp))

                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Filled.VolumeUp, contentDescription = null, tint = ArcCyan)
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = "Media Volume: ${volumeSlider.toInt()}%",
                            style = MaterialTheme.typography.bodyMedium,
                            color = IceWhite
                        )
                    }
                    Slider(
                        value = volumeSlider,
                        onValueChange = { volumeSlider = it },
                        onValueChangeFinished = { onVolumeChanged(volumeSlider.toInt()) },
                        valueRange = 0f..100f,
                        colors = SliderDefaults.colors(
                            thumbColor = ArcCyan,
                            activeTrackColor = ArcCyan,
                            inactiveTrackColor = HoloSurfaceElevated
                        )
                    )

                    Spacer(modifier = Modifier.height(8.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Filled.BrightnessHigh, contentDescription = null, tint = TacticalAmber)
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = "Brightness: ${brightnessSlider.toInt()}%",
                                style = MaterialTheme.typography.bodyMedium,
                                color = IceWhite
                            )
                        }
                        OutlinedButton(
                            onClick = onRequestSystemBrightness,
                            border = BorderStroke(1.dp, CyanBorder),
                            modifier = Modifier.minimumInteractiveComponentSize()
                        ) {
                            Text("System Perm", style = MaterialTheme.typography.labelSmall, color = ArcCyan)
                        }
                    }
                    Slider(
                        value = brightnessSlider,
                        onValueChange = { brightnessSlider = it },
                        onValueChangeFinished = { onBrightnessChanged(activity, brightnessSlider.toInt()) },
                        valueRange = 10f..100f,
                        colors = SliderDefaults.colors(
                            thumbColor = TacticalAmber,
                            activeTrackColor = TacticalAmber,
                            inactiveTrackColor = HoloSurfaceElevated
                        )
                    )
                }
            }

            // 3. App & OS Intents Launcher
            Surface(
                color = TelemetrySurface,
                shape = MaterialTheme.shapes.large,
                border = BorderStroke(1.dp, CyanBorder)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        text = "QUICK DEVICE & APP ACTIONS",
                        style = MaterialTheme.typography.labelLarge,
                        color = ArcCyan
                    )
                    Spacer(modifier = Modifier.height(10.dp))

                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        QuickActionButton("Set Alarm", Icons.Filled.Alarm, onSetQuickAlarm)
                        QuickActionButton("New Event", Icons.Filled.CalendarMonth, onCreateCalendarEvent)
                        QuickActionButton("YouTube", Icons.Filled.Apps) { onOpenQuickApp("YouTube") }
                        QuickActionButton("Chrome", Icons.Filled.Language) { onOpenQuickApp("Chrome") }
                        QuickActionButton("Maps", Icons.Filled.Apps) { onOpenQuickApp("Maps") }
                        QuickActionButton("Settings", Icons.Filled.Apps) { onOpenQuickApp("Settings") }
                    }
                }
            }

            // 4. Web & Document Intelligence
            Surface(
                color = TelemetrySurface,
                shape = MaterialTheme.shapes.large,
                border = BorderStroke(1.dp, CyanBorder)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        text = "WEB & FILE INTELLIGENCE",
                        style = MaterialTheme.typography.labelLarge,
                        color = ArcCyan
                    )
                    Spacer(modifier = Modifier.height(10.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OutlinedTextField(
                            value = searchInput,
                            onValueChange = { searchInput = it },
                            label = { Text("Search Google", color = SoftIce) },
                            singleLine = true,
                            modifier = Modifier.weight(1f),
                            colors = toolFieldColors()
                        )
                        Button(
                            onClick = {
                                if (searchInput.isNotBlank()) {
                                    onSearchGoogle(searchInput)
                                    searchInput = ""
                                }
                            },
                            modifier = Modifier.minimumInteractiveComponentSize(),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = HoloBlue,
                                contentColor = IceWhite
                            )
                        ) {
                            Icon(Icons.Filled.Search, contentDescription = "Search Google")
                        }
                    }

                    OutlinedButton(
                        onClick = {
                            if (searchInput.isNotBlank()) {
                                onLearnWithGoogle(searchInput.trim())
                                searchInput = ""
                            }
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .minimumInteractiveComponentSize(),
                        border = BorderStroke(1.dp, ArcCyan)
                    ) {
                        Text("Learn this topic with Google", color = ArcCyan)
                    }
                    Text(
                        "Google opens visibly. Choose a page, tap the MAIM bubble, review its text, then choose whether to learn it.",
                        style = MaterialTheme.typography.bodySmall,
                        color = SoftIce
                    )

                    Spacer(modifier = Modifier.height(10.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OutlinedTextField(
                            value = urlInput,
                            onValueChange = { urlInput = it },
                            label = { Text("Website URL to Summarize", color = SoftIce) },
                            singleLine = true,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("url_summary_input"),
                            colors = toolFieldColors()
                        )
                        Button(
                            onClick = {
                                if (urlInput.isNotBlank()) {
                                    onSummarizeUrl(urlInput)
                                    urlInput = ""
                                }
                            },
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("summarize_url_button"),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = ArcCyan,
                                contentColor = ObsidianVoid
                            )
                        ) {
                            Text("Read")
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = { documentLauncher.launch(arrayOf("text/*", "application/json", "*/*")) },
                            modifier = Modifier
                                .weight(1f)
                                .minimumInteractiveComponentSize(),
                            border = BorderStroke(1.dp, ArcCyan)
                        ) {
                            Icon(Icons.Filled.Description, contentDescription = null, tint = ArcCyan)
                            Spacer(Modifier.width(6.dp))
                            Text("Summarize File", color = IceWhite)
                        }

                        if (!lastPickedDocName.isNullOrBlank()) {
                            OutlinedButton(
                                onClick = onRequestDeleteLastDocument,
                                modifier = Modifier.minimumInteractiveComponentSize(),
                                border = BorderStroke(1.dp, CriticalCrimson)
                            ) {
                                Icon(Icons.Filled.DeleteForever, contentDescription = null, tint = CriticalCrimson)
                                Spacer(Modifier.width(4.dp))
                                Text("Delete", color = CriticalCrimson)
                            }
                        }
                    }
                }
            }

            Surface(
                color = TelemetrySurface,
                shape = MaterialTheme.shapes.large,
                border = BorderStroke(1.dp, CyanBorder)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Filled.Code, contentDescription = null, tint = ArcCyan)
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = "GITHUB CODESPACES APP WORKSPACE",
                            style = MaterialTheme.typography.labelLarge,
                            color = ArcCyan
                        )
                    }
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = "Open a cloud coding workspace in your browser. GitHub provides its terminal, preview, and build tools; MAIM cannot run or inspect that terminal. You control every command and install step. Codespaces usage may be billed by GitHub.",
                        style = MaterialTheme.typography.bodySmall,
                        color = SoftIce
                    )
                    Spacer(Modifier.height(10.dp))
                    OutlinedTextField(
                        value = githubRepositoryInput,
                        onValueChange = { githubRepositoryInput = it },
                        label = { Text("GitHub repository URL") },
                        placeholder = { Text("https://github.com/owner/repository") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = ArcCyan,
                            unfocusedBorderColor = CyanBorder,
                            focusedTextColor = IceWhite,
                            unfocusedTextColor = IceWhite
                        )
                    )
                    Spacer(Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            onClick = { onOpenCodespaces(githubRepository) },
                            enabled = githubRepository != null,
                            modifier = Modifier.weight(1f).minimumInteractiveComponentSize(),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = ArcCyan,
                                contentColor = ObsidianVoid
                            )
                        ) {
                            Text("Open Repo Workspace")
                        }
                        OutlinedButton(
                            onClick = { onOpenCodespaces(null) },
                            modifier = Modifier.weight(1f).minimumInteractiveComponentSize(),
                            border = BorderStroke(1.dp, ArcCyan)
                        ) {
                            Text("Browse Templates", color = IceWhite)
                        }
                    }
                }
            }

            // 5. Built-in Popular Coding Languages (32)
            Surface(
                color = TelemetrySurface,
                shape = MaterialTheme.shapes.large,
                border = BorderStroke(1.dp, CyanBorder)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Filled.Code, contentDescription = null, tint = ArcCyan)
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = "POPULAR CODING LANGUAGES (${CodingLanguagePack.languages.size})",
                            style = MaterialTheme.typography.labelLarge,
                            color = ArcCyan
                        )
                    }
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = "Tap any language to get built-in explanation, syntax example & pro tips on HUD.",
                        style = MaterialTheme.typography.bodySmall,
                        color = SoftIce
                    )
                    Spacer(Modifier.height(10.dp))
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        CodingLanguagePack.languages.forEach { lang ->
                            FilterChip(
                                selected = false,
                                onClick = { onAskCodingLanguage("${lang.name} syntax example and guide") },
                                label = { Text(lang.name) },
                                colors = FilterChipDefaults.filterChipColors(
                                    containerColor = HoloSurfaceElevated,
                                    labelColor = IceWhite
                                )
                            )
                        }
                    }
                }
            }
            }
        }
    }
}

private fun parseGithubRepository(value: String): String? {
    val uri = Uri.parse(value.trim())
    if (uri.scheme != "https" || uri.host?.lowercase() !in setOf("github.com", "www.github.com")) {
        return null
    }
    if (uri.encodedUserInfo != null || uri.port != -1 ||
        !uri.query.isNullOrEmpty() || !uri.fragment.isNullOrEmpty()
    ) {
        return null
    }
    val segments = uri.pathSegments
    if (segments.size != 2) return null
    val owner = segments[0]
    val repository = segments[1].removeSuffix(".git")
    val validSegment = Regex("[A-Za-z0-9_.-]+")
    if (!validSegment.matches(owner) || !validSegment.matches(repository)) return null
    return "$owner/$repository"
}

@Composable
private fun QuickActionButton(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    onClick: () -> Unit
) {
    OutlinedButton(
        onClick = onClick,
        modifier = Modifier.minimumInteractiveComponentSize(),
        border = BorderStroke(1.dp, CyanBorder)
    ) {
        Icon(icon, contentDescription = null, tint = ArcCyan)
        Spacer(Modifier.width(6.dp))
        Text(label, color = IceWhite)
    }
}

@Composable
private fun toolFieldColors() = OutlinedTextFieldDefaults.colors(
    focusedBorderColor = ArcCyan,
    unfocusedBorderColor = CyanBorder,
    focusedTextColor = IceWhite,
    unfocusedTextColor = IceWhite,
    cursorColor = ArcCyan
)
