package com.example.ui.components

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
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.example.ai.PendingAction
import com.example.ui.theme.AmberBorder
import com.example.ui.theme.ArcCyan
import com.example.ui.theme.CriticalCrimson
import com.example.ui.theme.HoloSurfaceElevated
import com.example.ui.theme.IceWhite
import com.example.ui.theme.ObsidianVoid
import com.example.ui.theme.SoftIce
import com.example.ui.theme.TacticalAmber
import com.example.ui.theme.TelemetrySurface

@Composable
fun ConfirmationHudDialog(
    action: PendingAction,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    val accent = when (action) {
        is PendingAction.SaveMemory, is PendingAction.GrantSystemBrightness -> ArcCyan
        is PendingAction.DeleteDocument, is PendingAction.ClearChatHistory -> CriticalCrimson
        else -> TacticalAmber
    }

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            modifier = Modifier.fillMaxWidth(),
            color = TelemetrySurface,
            shape = MaterialTheme.shapes.large,
            border = BorderStroke(1.5.dp, if (accent == TacticalAmber) AmberBorder else accent.copy(alpha = 0.65f))
        ) {
            Column(modifier = Modifier.padding(20.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Filled.Shield,
                        contentDescription = null,
                        tint = accent
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Surface(
                        color = HoloSurfaceElevated,
                        shape = MaterialTheme.shapes.small,
                        border = BorderStroke(1.dp, accent.copy(alpha = 0.5f))
                    ) {
                        Text(
                            text = action.riskLabel,
                            style = MaterialTheme.typography.labelSmall,
                            color = accent,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                Text(
                    text = action.title,
                    style = MaterialTheme.typography.titleLarge,
                    color = IceWhite
                )

                Spacer(modifier = Modifier.height(8.dp))

                Text(
                    text = action.description,
                    style = MaterialTheme.typography.bodyMedium,
                    color = SoftIce
                )

                Spacer(modifier = Modifier.height(20.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    OutlinedButton(
                        onClick = onDismiss,
                        modifier = Modifier
                            .weight(1f)
                            .minimumInteractiveComponentSize()
                            .testTag("cancel_action_button"),
                        border = BorderStroke(1.dp, SoftIce.copy(alpha = 0.4f))
                    ) {
                        Text(text = "Cancel", color = IceWhite)
                    }

                    Button(
                        onClick = onConfirm,
                        modifier = Modifier
                            .weight(1f)
                            .minimumInteractiveComponentSize()
                            .testTag("confirm_action_button"),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = accent,
                            contentColor = ObsidianVoid
                        )
                    ) {
                        Text(text = "Confirm")
                    }
                }
            }
        }
    }
}
