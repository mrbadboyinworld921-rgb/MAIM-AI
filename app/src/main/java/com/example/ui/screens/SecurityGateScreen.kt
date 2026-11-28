package com.example.ui.screens

import androidx.biometric.BiometricManager
import androidx.biometric.BiometricPrompt
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Backspace
import androidx.compose.material.icons.filled.Fingerprint
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.fragment.app.FragmentActivity
import com.example.R
import com.example.ui.theme.ArcCyan
import com.example.ui.theme.CriticalCrimson
import com.example.ui.theme.CyanBorder
import com.example.ui.theme.HoloSurfaceElevated
import com.example.ui.theme.IceWhite
import com.example.ui.theme.ObsidianVoid
import com.example.ui.theme.SoftIce
import com.example.ui.theme.TelemetrySurface

@Composable
fun SecurityGateScreen(
    hasPinConfigured: Boolean,
    biometricEnabled: Boolean,
    pinError: String?,
    onCreatePin: (String) -> Unit,
    onSubmitPin: (String) -> Unit,
    onBiometricAuthenticated: () -> Unit,
    onClearError: () -> Unit
) {
    val context = LocalContext.current
    val activity = context as? FragmentActivity

    var enteredPin by remember { mutableStateOf("") }
    var firstSetupPin by remember { mutableStateOf<String?>(null) }
    var localError by remember { mutableStateOf<String?>(null) }

    val canUseBiometrics = remember(context, biometricEnabled, hasPinConfigured) {
        if (!hasPinConfigured || !biometricEnabled) {
            false
        } else {
            val bm = BiometricManager.from(context)
            bm.canAuthenticate(BiometricManager.Authenticators.BIOMETRIC_WEAK) ==
                BiometricManager.BIOMETRIC_SUCCESS
        }
    }

    val launchBiometricPrompt = remember(activity) {
        {
            if (activity != null) {
                val executor = ContextCompat.getMainExecutor(activity)
                val prompt = BiometricPrompt(
                    activity,
                    executor,
                    object : BiometricPrompt.AuthenticationCallback() {
                        override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult) {
                            onBiometricAuthenticated()
                        }

                        override fun onAuthenticationError(errorCode: Int, errString: CharSequence) {
                            if (errorCode != BiometricPrompt.ERROR_USER_CANCELED &&
                                errorCode != BiometricPrompt.ERROR_NEGATIVE_BUTTON
                            ) {
                                localError = errString.toString()
                            }
                        }
                    }
                )
                val info = BiometricPrompt.PromptInfo.Builder()
                    .setTitle("MAIM Security Gate")
                    .setSubtitle("Authenticate to unlock your local assistant vault")
                    .setNegativeButtonText("Use PIN")
                    .build()
                prompt.authenticate(info)
            }
        }
    }

    LaunchedEffect(canUseBiometrics) {
        if (canUseBiometrics) {
            launchBiometricPrompt()
        }
    }

    fun handleDigit(digit: String) {
        localError = null
        onClearError()
        if (enteredPin.length < 4) {
            val next = enteredPin + digit
            enteredPin = next
            if (next.length == 4) {
                if (!hasPinConfigured) {
                    if (firstSetupPin == null) {
                        firstSetupPin = next
                        enteredPin = ""
                    } else if (firstSetupPin == next) {
                        onCreatePin(next)
                    } else {
                        localError = context.getString(R.string.pin_error_mismatch)
                        firstSetupPin = null
                        enteredPin = ""
                    }
                } else {
                    onSubmitPin(next)
                    enteredPin = ""
                }
            }
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(ObsidianVoid, TelemetrySurface, ObsidianVoid)
                )
            )
            .systemBarsPadding()
            .padding(24.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 420.dp)
                .fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Surface(
                color = HoloSurfaceElevated,
                shape = CircleShape,
                border = BorderStroke(1.5.dp, ArcCyan.copy(alpha = 0.7f)),
                modifier = Modifier.size(72.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Filled.Shield,
                        contentDescription = null,
                        tint = ArcCyan,
                        modifier = Modifier.size(34.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            Text(
                text = "OWNER: JITENDRA MAURYA",
                style = MaterialTheme.typography.labelMedium,
                color = IceWhite,
                textAlign = TextAlign.Center
            )

            Spacer(modifier = Modifier.height(8.dp))

            Text(
                text = if (hasPinConfigured) {
                    stringResource(R.string.pin_unlock_title)
                } else {
                    stringResource(R.string.pin_setup_title)
                },
                style = MaterialTheme.typography.titleLarge,
                color = ArcCyan,
                textAlign = TextAlign.Center
            )

            Spacer(modifier = Modifier.height(8.dp))

            Text(
                text = when {
                    !hasPinConfigured && firstSetupPin == null -> stringResource(R.string.pin_subtitle_create)
                    !hasPinConfigured -> stringResource(R.string.pin_subtitle_confirm)
                    else -> stringResource(R.string.pin_subtitle_unlock)
                },
                style = MaterialTheme.typography.bodyMedium,
                color = SoftIce,
                textAlign = TextAlign.Center
            )

            Spacer(modifier = Modifier.height(24.dp))

            // 4-dot PIN readout
            Row(horizontalArrangement = Arrangement.spacedBy(18.dp)) {
                repeat(4) { idx ->
                    val filled = idx < enteredPin.length
                    Surface(
                        modifier = Modifier.size(18.dp),
                        shape = CircleShape,
                        color = if (filled) ArcCyan else TelemetrySurface,
                        border = BorderStroke(1.5.dp, if (filled) ArcCyan else CyanBorder)
                    ) {}
                }
            }

            val displayError = localError ?: pinError
            Spacer(modifier = Modifier.height(16.dp))
            Text(
                text = displayError ?: "",
                style = MaterialTheme.typography.labelMedium,
                color = CriticalCrimson,
                textAlign = TextAlign.Center,
                modifier = Modifier.height(20.dp)
            )

            Spacer(modifier = Modifier.height(16.dp))

            val rows = listOf(
                listOf("1", "2", "3"),
                listOf("4", "5", "6"),
                listOf("7", "8", "9")
            )
            rows.forEach { row ->
                Row(
                    horizontalArrangement = Arrangement.spacedBy(20.dp),
                    modifier = Modifier.padding(vertical = 8.dp)
                ) {
                    row.forEach { digit ->
                        KeypadButton(
                            label = digit,
                            testTag = "pin_digit_$digit",
                            onClick = { handleDigit(digit) }
                        )
                    }
                }
            }

            Row(
                horizontalArrangement = Arrangement.spacedBy(20.dp),
                modifier = Modifier.padding(vertical = 8.dp)
            ) {
                if (canUseBiometrics) {
                    Surface(
                        onClick = launchBiometricPrompt,
                        modifier = Modifier
                            .size(72.dp)
                            .minimumInteractiveComponentSize()
                            .testTag("biometric_unlock_button"),
                        shape = CircleShape,
                        color = HoloSurfaceElevated,
                        border = BorderStroke(1.dp, ArcCyan.copy(alpha = 0.6f))
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Filled.Fingerprint,
                                contentDescription = stringResource(R.string.cd_biometric_unlock),
                                tint = ArcCyan,
                                modifier = Modifier.size(30.dp)
                            )
                        }
                    }
                } else {
                    Spacer(modifier = Modifier.size(72.dp))
                }

                KeypadButton(
                    label = "0",
                    testTag = "pin_digit_0",
                    onClick = { handleDigit("0") }
                )

                Surface(
                    onClick = {
                        if (enteredPin.isNotEmpty()) {
                            enteredPin = enteredPin.dropLast(1)
                        }
                    },
                    modifier = Modifier
                        .size(72.dp)
                        .minimumInteractiveComponentSize()
                        .testTag("pin_backspace_button"),
                    shape = CircleShape,
                    color = TelemetrySurface,
                    border = BorderStroke(1.dp, CyanBorder)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.Backspace,
                            contentDescription = "Backspace",
                            tint = SoftIce
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun KeypadButton(
    label: String,
    testTag: String,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        modifier = Modifier
            .size(72.dp)
            .minimumInteractiveComponentSize()
            .testTag(testTag),
        shape = CircleShape,
        color = HoloSurfaceElevated,
        border = BorderStroke(1.dp, CyanBorder)
    ) {
        Box(contentAlignment = Alignment.Center) {
            Text(
                text = label,
                style = MaterialTheme.typography.headlineMedium,
                color = IceWhite
            )
        }
    }
}
