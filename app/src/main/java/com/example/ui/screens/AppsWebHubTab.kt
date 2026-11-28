package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddLink
import androidx.compose.material.icons.filled.Apps
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Launch
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.example.data.local.ConnectedAppEntity
import com.example.data.local.ConnectedWebEntity
import com.example.device.InstalledPhoneApp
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

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AppsWebHubTab(
    installedPhoneApps: List<InstalledPhoneApp>,
    connectedApps: List<ConnectedAppEntity>,
    connectedWebs: List<ConnectedWebEntity>,
    onRefreshInstalledApps: () -> Unit,
    onAddConnectedApp: (aliasName: String, packageName: String, note: String) -> Unit,
    onDeleteConnectedApp: (Long) -> Unit,
    onLaunchConnectedApp: (String) -> Unit,
    onAddConnectedWeb: (siteName: String, baseUrl: String, taskMode: String, instructions: String) -> Unit,
    onDeleteConnectedWeb: (Long) -> Unit,
    onRunConnectedWeb: (ConnectedWebEntity, String) -> Unit
) {
    var appAlias by remember { mutableStateOf("") }
    var appPackage by remember { mutableStateOf("") }
    var showAppPickerDialog by remember { mutableStateOf(false) }

    var siteName by remember { mutableStateOf("") }
    var siteUrl by remember { mutableStateOf("") }
    var siteInstructions by remember { mutableStateOf("") }
    var selectedTaskMode by remember { mutableStateOf("AUTO_READ_AND_SAVE") }
    var quickQueryMap by remember { mutableStateOf<Map<Long, String>>(emptyMap()) }

    val taskModeOptions = listOf(
        "AUTO_READ_AND_SAVE" to "Auto Note",
        "CREATE_TASK" to "Auto Task",
        "CREATE_NOTE" to "Note Only",
        "OPEN_BROWSER" to "Open Site"
    )

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        // 1. Phone App Connector
        Surface(
            color = TelemetrySurface,
            shape = MaterialTheme.shapes.large,
            border = BorderStroke(1.dp, CyanBorder)
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "PHONE APPS CONNECTOR",
                            style = MaterialTheme.typography.labelLarge,
                            color = ArcCyan
                        )
                        Text(
                            text = "Add any installed app and open it anytime by voice or tap.",
                            style = MaterialTheme.typography.bodySmall,
                            color = SoftIce
                        )
                    }
                    OutlinedButton(
                        onClick = {
                            onRefreshInstalledApps()
                            showAppPickerDialog = true
                        },
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("scan_phone_apps_button"),
                        border = BorderStroke(1.dp, ArcCyan)
                    ) {
                        Icon(Icons.Filled.Apps, contentDescription = null, tint = ArcCyan)
                        Spacer(Modifier.width(4.dp))
                        Text("Pick App", color = ArcCyan)
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = appAlias,
                        onValueChange = { appAlias = it },
                        label = { Text("App Name", color = SoftIce) },
                        singleLine = true,
                        modifier = Modifier.weight(1f),
                        colors = hubFieldColors()
                    )
                    OutlinedTextField(
                        value = appPackage,
                        onValueChange = { appPackage = it },
                        label = { Text("Package ID", color = SoftIce) },
                        singleLine = true,
                        modifier = Modifier.weight(1.2f),
                        colors = hubFieldColors()
                    )
                }

                Button(
                    onClick = {
                        if (appAlias.isNotBlank() && appPackage.isNotBlank()) {
                            onAddConnectedApp(appAlias, appPackage, "")
                            appAlias = ""
                            appPackage = ""
                        }
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .minimumInteractiveComponentSize()
                        .testTag("add_connected_app_button"),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = ArcCyan,
                        contentColor = ObsidianVoid
                    )
                ) {
                    Icon(Icons.Filled.AddLink, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text("Connect Phone App")
                }

                if (connectedApps.isEmpty()) {
                    Text(
                        text = "No custom phone apps connected yet. Tap 'Pick App' to scan your phone.",
                        style = MaterialTheme.typography.bodySmall,
                        color = SoftIce
                    )
                } else {
                    connectedApps.forEach { app ->
                        Surface(
                            color = HoloSurfaceElevated,
                            shape = MaterialTheme.shapes.medium,
                            border = BorderStroke(1.dp, CyanBorder.copy(alpha = 0.5f))
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(app.aliasName, style = MaterialTheme.typography.titleMedium, color = IceWhite)
                                    Text(
                                        app.packageName,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = SoftIce,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    IconButton(
                                        onClick = { onLaunchConnectedApp(app.aliasName) },
                                        modifier = Modifier.minimumInteractiveComponentSize()
                                    ) {
                                        Icon(Icons.Filled.Launch, contentDescription = "Launch ${app.aliasName}", tint = NeonEmerald)
                                    }
                                    IconButton(
                                        onClick = { onDeleteConnectedApp(app.id) },
                                        modifier = Modifier.minimumInteractiveComponentSize()
                                    ) {
                                        Icon(Icons.Filled.DeleteOutline, contentDescription = "Remove ${app.aliasName}", tint = CriticalCrimson)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // 2. Website & Auto-Task Builder
        Surface(
            color = TelemetrySurface,
            shape = MaterialTheme.shapes.large,
            border = BorderStroke(1.dp, CyanBorder)
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "WEBSITES & AUTO-TASK BUILDER",
                    style = MaterialTheme.typography.labelLarge,
                    color = ArcCyan
                )
                Text(
                    text = "Add any site (supports {query}). Say '<site> se note banao' or '<site> task' to fetch & create items automatically.",
                    style = MaterialTheme.typography.bodySmall,
                    color = SoftIce
                )

                OutlinedTextField(
                    value = siteName,
                    onValueChange = { siteName = it },
                    label = { Text("Website Name (e.g. Wikipedia, NewsPortal)", color = SoftIce) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                    colors = hubFieldColors()
                )
                OutlinedTextField(
                    value = siteUrl,
                    onValueChange = { siteUrl = it },
                    label = { Text("URL (e.g. https://en.wikipedia.org/wiki/{query})", color = SoftIce) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                    colors = hubFieldColors()
                )
                OutlinedTextField(
                    value = siteInstructions,
                    onValueChange = { siteInstructions = it },
                    label = { Text("Default Task / Summary Instructions (Optional)", color = SoftIce) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                    colors = hubFieldColors()
                )

                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    taskModeOptions.forEach { (modeKey, modeLabel) ->
                        FilterChip(
                            selected = selectedTaskMode == modeKey,
                            onClick = { selectedTaskMode = modeKey },
                            label = { Text(modeLabel) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = HoloBlue,
                                selectedLabelColor = IceWhite,
                                containerColor = HoloSurfaceElevated,
                                labelColor = SoftIce
                            )
                        )
                    }
                }

                Button(
                    onClick = {
                        if (siteName.isNotBlank() && siteUrl.isNotBlank()) {
                            onAddConnectedWeb(siteName, siteUrl, selectedTaskMode, siteInstructions)
                            siteName = ""
                            siteUrl = ""
                            siteInstructions = ""
                        }
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .minimumInteractiveComponentSize()
                        .testTag("add_connected_web_button"),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = ArcCyan,
                        contentColor = ObsidianVoid
                    )
                ) {
                    Icon(Icons.Filled.Public, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text("Connect Website & Automation")
                }

                if (connectedWebs.isEmpty()) {
                    Text(
                        text = "No custom websites added yet. Add your favorite knowledge, news, or work portals above.",
                        style = MaterialTheme.typography.bodySmall,
                        color = SoftIce
                    )
                } else {
                    connectedWebs.forEach { web ->
                        val queryVal = quickQueryMap[web.id].orEmpty()
                        Surface(
                            color = HoloSurfaceElevated,
                            shape = MaterialTheme.shapes.medium,
                            border = BorderStroke(1.dp, CyanBorder.copy(alpha = 0.5f))
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(web.siteName, style = MaterialTheme.typography.titleMedium, color = IceWhite)
                                        Text(
                                            web.baseUrl,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = SoftIce,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            "Mode: ${web.taskMode}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = TacticalAmber
                                        )
                                    }
                                    IconButton(
                                        onClick = { onDeleteConnectedWeb(web.id) },
                                        modifier = Modifier.minimumInteractiveComponentSize()
                                    ) {
                                        Icon(Icons.Filled.DeleteOutline, contentDescription = "Remove ${web.siteName}", tint = CriticalCrimson)
                                    }
                                }

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    OutlinedTextField(
                                        value = queryVal,
                                        onValueChange = { updated ->
                                            quickQueryMap = quickQueryMap + (web.id to updated)
                                        },
                                        label = { Text("Topic / Query (optional)", color = SoftIce) },
                                        singleLine = true,
                                        modifier = Modifier.weight(1f),
                                        colors = hubFieldColors()
                                    )
                                    Button(
                                        onClick = { onRunConnectedWeb(web, queryVal) },
                                        modifier = Modifier.minimumInteractiveComponentSize(),
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = NeonEmerald,
                                            contentColor = ObsidianVoid
                                        )
                                    ) {
                                        Icon(Icons.Filled.PlayArrow, contentDescription = "Run ${web.siteName}")
                                        Spacer(Modifier.width(4.dp))
                                        Text("Run")
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showAppPickerDialog) {
        Dialog(onDismissRequest = { showAppPickerDialog = false }) {
            Surface(
                color = TelemetrySurface,
                shape = MaterialTheme.shapes.large,
                border = BorderStroke(1.dp, ArcCyan)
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
                        Text(
                            text = "INSTALLED PHONE APPS (${installedPhoneApps.size})",
                            style = MaterialTheme.typography.labelLarge,
                            color = ArcCyan
                        )
                        IconButton(onClick = onRefreshInstalledApps) {
                            Icon(Icons.Filled.Refresh, contentDescription = "Rescan apps", tint = ArcCyan)
                        }
                    }

                    if (installedPhoneApps.isEmpty()) {
                        Text(
                            text = "Scanning launchable apps on this device...",
                            style = MaterialTheme.typography.bodyMedium,
                            color = SoftIce
                        )
                    } else {
                        LazyColumn(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(max = 360.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            items(installedPhoneApps, key = { it.packageName }) { item ->
                                Surface(
                                    color = HoloSurfaceElevated,
                                    shape = MaterialTheme.shapes.small,
                                    border = BorderStroke(1.dp, CyanBorder.copy(alpha = 0.4f)),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable {
                                            onAddConnectedApp(item.label, item.packageName, "Scanned from device")
                                            showAppPickerDialog = false
                                        }
                                ) {
                                    Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)) {
                                        Text(item.label, style = MaterialTheme.typography.bodyMedium, color = IceWhite)
                                        Text(
                                            item.packageName,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = SoftIce,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }
                        }
                    }

                    OutlinedButton(
                        onClick = { showAppPickerDialog = false },
                        modifier = Modifier
                            .fillMaxWidth()
                            .minimumInteractiveComponentSize(),
                        border = BorderStroke(1.dp, CyanBorder)
                    ) {
                        Text("Close", color = IceWhite)
                    }
                }
            }
        }
    }
}

@Composable
private fun hubFieldColors() = OutlinedTextFieldDefaults.colors(
    focusedBorderColor = ArcCyan,
    unfocusedBorderColor = CyanBorder,
    focusedTextColor = IceWhite,
    unfocusedTextColor = IceWhite,
    cursorColor = ArcCyan
)
