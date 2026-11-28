package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BuildCircle
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.HealthAndSafety
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.BuildConfig
import com.example.data.local.SecurityEventEntity
import com.example.data.local.SelfHealLogEntity
import com.example.ui.theme.ArcCyan
import com.example.ui.theme.CriticalCrimson
import com.example.ui.theme.CyanBorder
import com.example.ui.theme.HoloSurfaceElevated
import com.example.ui.theme.IceWhite
import com.example.ui.theme.NeonEmerald
import com.example.ui.theme.ObsidianVoid
import com.example.ui.theme.SoftIce
import com.example.ui.theme.TacticalAmber
import com.example.ui.theme.TelemetrySurface

@Composable
fun ShieldHealTab(
    strictFirewallEnabled: Boolean,
    autoSelfHealEnabled: Boolean,
    isAdminAuthorityActive: Boolean,
    securityEvents: List<SecurityEventEntity>,
    selfHealLogs: List<SelfHealLogEntity>,
    onToggleStrictFirewall: (Boolean) -> Unit,
    onToggleAutoSelfHeal: (Boolean) -> Unit,
    onRunSelfHealNow: () -> Unit,
    onClearSecurityLogs: () -> Unit,
    onRevokeAdminAuthority: () -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        // 0. Owner & Admin Authority Card (Email strictly hidden)
        Surface(
            color = TelemetrySurface,
            shape = MaterialTheme.shapes.large,
            border = BorderStroke(1.dp, if (isAdminAuthorityActive) NeonEmerald else CyanBorder)
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = "OWNER: ${BuildConfig.OWNER_NAME.uppercase()}",
                    style = MaterialTheme.typography.labelLarge,
                    color = ArcCyan
                )
                Text(
                    text = if (isAdminAuthorityActive) {
                        "Admin Authority: VERIFIED & ACTIVE (Owner Email Private)"
                    } else {
                        "Admin Authority: STANDARD MODE — Sign in with owner account or verify secret owner email in chat to unlock Admin Authority."
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = if (isAdminAuthorityActive) NeonEmerald else TacticalAmber
                )
                if (isAdminAuthorityActive) {
                    OutlinedButton(
                        onClick = onRevokeAdminAuthority,
                        modifier = Modifier.minimumInteractiveComponentSize(),
                        border = BorderStroke(1.dp, TacticalAmber)
                    ) {
                        Text("Lock Admin Authority", color = TacticalAmber)
                    }
                }
            }
        }

        // 1. Defensive Cyber Shield
        Surface(
            color = TelemetrySurface,
            shape = MaterialTheme.shapes.large,
            border = BorderStroke(1.dp, if (strictFirewallEnabled) NeonEmerald.copy(alpha = 0.65f) else TacticalAmber)
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Filled.Shield,
                            contentDescription = null,
                            tint = if (strictFirewallEnabled) NeonEmerald else TacticalAmber
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = "DEFENSIVE CYBER SHIELD",
                            style = MaterialTheme.typography.labelLarge,
                            color = ArcCyan
                        )
                    }
                    Text(
                        text = if (strictFirewallEnabled) "ACTIVE GUARD" else "RELAXED",
                        style = MaterialTheme.typography.labelSmall,
                        color = if (strictFirewallEnabled) NeonEmerald else TacticalAmber
                    )
                }

                Text(
                    text = "Owner-only defense: Locks vault after 3 wrong PINs, blocks SQL/XSS/shell injections, and prevents internal/SSRF web leaks (offensive counter-attacks are strictly disabled).",
                    style = MaterialTheme.typography.bodySmall,
                    color = SoftIce
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f).padding(end = 10.dp)) {
                        Text("Strict Injection & URL Firewall", style = MaterialTheme.typography.titleMedium, color = IceWhite)
                        Text("Inspect commands & custom web links before execution", style = MaterialTheme.typography.bodySmall, color = SoftIce)
                    }
                    Switch(
                        checked = strictFirewallEnabled,
                        onCheckedChange = onToggleStrictFirewall,
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = ObsidianVoid,
                            checkedTrackColor = NeonEmerald,
                            uncheckedThumbColor = SoftIce,
                            uncheckedTrackColor = HoloSurfaceElevated
                        )
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "SECURITY EVENTS (${securityEvents.size})",
                        style = MaterialTheme.typography.labelMedium,
                        color = ArcCyan
                    )
                    if (securityEvents.isNotEmpty()) {
                        OutlinedButton(
                            onClick = onClearSecurityLogs,
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("clear_security_logs_button"),
                            border = BorderStroke(1.dp, CriticalCrimson)
                        ) {
                            Icon(Icons.Filled.DeleteSweep, contentDescription = null, tint = CriticalCrimson)
                            Spacer(Modifier.width(4.dp))
                            Text("Clear", color = CriticalCrimson)
                        }
                    }
                }

                if (securityEvents.isEmpty()) {
                    Text(
                        text = "Zero intrusions detected. Defensive perimeter is clean.",
                        style = MaterialTheme.typography.bodySmall,
                        color = NeonEmerald
                    )
                } else {
                    securityEvents.take(8).forEach { ev ->
                        Surface(
                            color = HoloSurfaceElevated,
                            shape = MaterialTheme.shapes.small,
                            border = BorderStroke(1.dp, CriticalCrimson.copy(alpha = 0.45f))
                        ) {
                            Column(modifier = Modifier.fillMaxWidth().padding(10.dp)) {
                                Text(ev.threatType, style = MaterialTheme.typography.labelMedium, color = CriticalCrimson)
                                Text(ev.summary, style = MaterialTheme.typography.bodySmall, color = IceWhite)
                                Text(ev.actionTaken, style = MaterialTheme.typography.labelSmall, color = TacticalAmber)
                            }
                        }
                    }
                }
            }
        }

        // 2. Self-Healing & Auto Bug Repair
        Surface(
            color = TelemetrySurface,
            shape = MaterialTheme.shapes.large,
            border = BorderStroke(1.dp, CyanBorder)
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Filled.HealthAndSafety, contentDescription = null, tint = ArcCyan)
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = "SELF-HEALING DIAGNOSTICS",
                        style = MaterialTheme.typography.labelLarge,
                        color = ArcCyan
                    )
                }

                Text(
                    text = "Automatically checks & repairs corrupted mind weights, malformed web links, preference bounds, and stalled TTS voice engines.",
                    style = MaterialTheme.typography.bodySmall,
                    color = SoftIce
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f).padding(end = 10.dp)) {
                        Text("Auto Self-Heal on Startup & Errors", style = MaterialTheme.typography.titleMedium, color = IceWhite)
                        Text("Recover automatically if any module stalls", style = MaterialTheme.typography.bodySmall, color = SoftIce)
                    }
                    Switch(
                        checked = autoSelfHealEnabled,
                        onCheckedChange = onToggleAutoSelfHeal,
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = ObsidianVoid,
                            checkedTrackColor = ArcCyan,
                            uncheckedThumbColor = SoftIce,
                            uncheckedTrackColor = HoloSurfaceElevated
                        )
                    )
                }

                Spacer(Modifier.height(2.dp))
                Button(
                    onClick = onRunSelfHealNow,
                    modifier = Modifier
                        .fillMaxWidth()
                        .minimumInteractiveComponentSize()
                        .testTag("run_self_heal_button"),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = ArcCyan,
                        contentColor = ObsidianVoid
                    )
                ) {
                    Icon(Icons.Filled.BuildCircle, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text("Run Self-Heal & Fix Bugs Now")
                }

                Text(
                    text = "AUTO-REPAIR HISTORY (${selfHealLogs.size})",
                    style = MaterialTheme.typography.labelMedium,
                    color = ArcCyan
                )
                if (selfHealLogs.isEmpty()) {
                    Text(
                        text = "No repairs needed yet — all internal systems running smoothly.",
                        style = MaterialTheme.typography.bodySmall,
                        color = SoftIce
                    )
                } else {
                    selfHealLogs.take(8).forEach { log ->
                        Surface(
                            color = HoloSurfaceElevated,
                            shape = MaterialTheme.shapes.small,
                            border = BorderStroke(1.dp, CyanBorder.copy(alpha = 0.4f))
                        ) {
                            Column(modifier = Modifier.fillMaxWidth().padding(10.dp)) {
                                Text(log.component, style = MaterialTheme.typography.labelMedium, color = ArcCyan)
                                Text("Issue: ${log.issueDetected}", style = MaterialTheme.typography.bodySmall, color = SoftIce)
                                Text("Fixed: ${log.repairApplied}", style = MaterialTheme.typography.labelSmall, color = NeonEmerald)
                            }
                        }
                    }
                }
            }
        }
    }
}
