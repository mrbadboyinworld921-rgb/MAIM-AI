package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BatteryChargingFull
import androidx.compose.material.icons.filled.BatteryStd
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Wifi
import androidx.compose.material.icons.filled.WifiOff
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ai.DeviceTelemetry
import com.example.ui.theme.ArcCyan
import com.example.ui.theme.CriticalCrimson
import com.example.ui.theme.CyanBorder
import com.example.ui.theme.HoloSurfaceElevated
import com.example.ui.theme.IceWhite
import com.example.ui.theme.NeonEmerald
import com.example.ui.theme.SoftIce
import com.example.ui.theme.TacticalAmber
import com.example.ui.theme.TelemetrySurface

@Composable
fun TelemetryHeader(
    clockText: String,
    dateText: String,
    telemetry: DeviceTelemetry,
    isWakeArmed: Boolean,
    isListening: Boolean,
    onLockClicked: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        color = TelemetrySurface.copy(alpha = 0.92f),
        shape = MaterialTheme.shapes.medium,
        border = BorderStroke(1.dp, CyanBorder)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = clockText.ifEmpty { "--:--:--" },
                    style = MaterialTheme.typography.titleLarge,
                    color = ArcCyan,
                    maxLines = 1
                )
                Text(
                    text = dateText.ifEmpty { "INITIALIZING TELEMETRY" },
                    style = MaterialTheme.typography.labelSmall,
                    color = SoftIce,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                // Network badge
                StatusPill(
                    icon = if (telemetry.isOnline) Icons.Filled.Wifi else Icons.Filled.WifiOff,
                    label = telemetry.networkLabel,
                    tint = if (telemetry.isOnline) NeonEmerald else CriticalCrimson
                )

                // Battery badge
                StatusPill(
                    icon = if (telemetry.isCharging) Icons.Filled.BatteryChargingFull else Icons.Filled.BatteryStd,
                    label = "${telemetry.batteryPercent}%",
                    tint = if (telemetry.batteryPercent <= 20) TacticalAmber else ArcCyan
                )

                // Mic / Wake indicator
                if (isListening || isWakeArmed) {
                    StatusPill(
                        icon = Icons.Filled.Mic,
                        label = if (isListening) "MIC ON" else "WAKE",
                        tint = if (isListening) ArcCyan else TacticalAmber
                    )
                }

                IconButton(
                    onClick = onLockClicked,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("lock_vault_button")
                ) {
                    Icon(
                        imageVector = Icons.Filled.Lock,
                        contentDescription = stringResource(R.string.cd_lock_app),
                        tint = IceWhite
                    )
                }
            }
        }
    }
}

@Composable
private fun StatusPill(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    tint: androidx.compose.ui.graphics.Color
) {
    Surface(
        color = HoloSurfaceElevated,
        shape = MaterialTheme.shapes.small,
        border = BorderStroke(1.dp, tint.copy(alpha = 0.4f))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 7.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = tint,
                modifier = Modifier.size(13.dp)
            )
            Spacer(modifier = Modifier.width(4.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = IceWhite
            )
        }
    }
}
