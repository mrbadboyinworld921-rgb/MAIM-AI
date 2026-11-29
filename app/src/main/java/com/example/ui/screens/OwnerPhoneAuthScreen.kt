package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.fragment.app.FragmentActivity
import com.example.ui.theme.ArcCyan
import com.example.ui.theme.CriticalCrimson
import com.example.ui.theme.CyanBorder
import com.example.ui.theme.ObsidianVoid
import com.example.ui.theme.SoftIce
import com.example.ui.theme.TelemetrySurface
import com.google.firebase.Firebase
import com.google.firebase.FirebaseException
import com.google.firebase.auth.PhoneAuthCredential
import com.google.firebase.auth.PhoneAuthOptions
import com.google.firebase.auth.PhoneAuthProvider
import com.google.firebase.auth.auth
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import java.util.concurrent.TimeUnit

@Composable
fun OwnerPhoneAuthScreen(
    errorMessage: String?,
    verificationInProgress: Boolean = false,
    onSignedIn: () -> Unit
) {
    val context = LocalContext.current
    val activity = context as? FragmentActivity
    val scope = rememberCoroutineScope()
    var phoneNumber by remember { mutableStateOf("") }
    var verificationId by remember { mutableStateOf<String?>(null) }
    var smsCode by remember { mutableStateOf("") }
    var isBusy by remember { mutableStateOf(false) }
    var localError by remember { mutableStateOf<String?>(null) }

    fun completeSignIn(credential: PhoneAuthCredential) {
        scope.launch {
            isBusy = true
            localError = null
            try {
                Firebase.auth.signInWithCredential(credential).await()
                onSignedIn()
            } catch (e: Exception) {
                localError = e.localizedMessage ?: "Phone verification failed. Please try again."
            } finally {
                isBusy = false
            }
        }
    }

    fun requestSmsCode() {
        val normalizedPhone = phoneNumber.trim()
        if (!Regex("^\\+[1-9]\\d{7,14}$").matches(normalizedPhone)) {
            localError = "Enter the phone number with country code, for example +1..."
            return
        }
        val hostActivity = activity
        if (hostActivity == null) {
            localError = "Phone verification needs an active app window."
            return
        }

        isBusy = true
        localError = null
        val callbacks = object : PhoneAuthProvider.OnVerificationStateChangedCallbacks() {
            override fun onVerificationCompleted(credential: PhoneAuthCredential) {
                completeSignIn(credential)
            }

            override fun onVerificationFailed(exception: FirebaseException) {
                isBusy = false
                localError = exception.localizedMessage ?: "Could not send the verification code."
            }

            override fun onCodeSent(
                newVerificationId: String,
                token: PhoneAuthProvider.ForceResendingToken
            ) {
                verificationId = newVerificationId
                isBusy = false
                localError = null
            }
        }
        val options = PhoneAuthOptions.newBuilder(Firebase.auth)
            .setPhoneNumber(normalizedPhone)
            .setTimeout(60L, TimeUnit.SECONDS)
            .setActivity(hostActivity)
            .setCallbacks(callbacks)
            .build()
        PhoneAuthProvider.verifyPhoneNumber(options)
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
        Surface(
            modifier = Modifier
                .widthIn(max = 440.dp)
                .fillMaxWidth(),
            color = TelemetrySurface,
            shape = MaterialTheme.shapes.large,
            border = BorderStroke(1.dp, CyanBorder)
        ) {
            Column(
                modifier = Modifier.padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Icon(
                    imageVector = Icons.Filled.Lock,
                    contentDescription = "Owner phone verification",
                    tint = ArcCyan
                )
                Text(
                    text = "OWNER PHONE VERIFICATION",
                    style = MaterialTheme.typography.titleLarge,
                    color = ArcCyan,
                    textAlign = TextAlign.Center
                )
                Text(
                    text = "Verify your phone with an SMS code to access MAIM.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = SoftIce,
                    textAlign = TextAlign.Center
                )
                if (verificationInProgress) {
                    CircularProgressIndicator()
                    Text(
                        text = "Checking owner authorization...",
                        style = MaterialTheme.typography.bodyMedium,
                        color = SoftIce,
                        textAlign = TextAlign.Center
                    )
                } else {
                    OutlinedTextField(
                        value = phoneNumber,
                        onValueChange = { phoneNumber = it },
                        label = { Text("Phone number with country code") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                        singleLine = true,
                        enabled = !isBusy && verificationId == null,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("owner_phone_number")
                    )

                    if (verificationId == null) {
                        Button(
                            onClick = { requestSmsCode() },
                            enabled = !isBusy,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            if (isBusy) {
                                CircularProgressIndicator()
                            } else {
                                Text("Send SMS code")
                            }
                        }
                    } else {
                        OutlinedTextField(
                            value = smsCode,
                            onValueChange = { smsCode = it.filter { char -> char.isDigit() }.take(6) },
                            label = { Text("SMS verification code") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                            singleLine = true,
                            enabled = !isBusy,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("owner_sms_code")
                        )
                        Button(
                            onClick = {
                                val id = verificationId
                                if (id == null || smsCode.length < 6) {
                                    localError = "Enter the six-digit SMS code."
                                } else {
                                    completeSignIn(PhoneAuthProvider.getCredential(id, smsCode))
                                }
                            },
                            enabled = !isBusy,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            if (isBusy) {
                                CircularProgressIndicator()
                            } else {
                                Text("Verify and continue")
                            }
                        }
                        TextButton(
                            onClick = {
                                verificationId = null
                                smsCode = ""
                                localError = null
                            },
                            enabled = !isBusy,
                            modifier = Modifier
                                .align(Alignment.Start)
                                .testTag("owner_phone_change")
                        ) {
                            Text("Change phone number", color = SoftIce)
                        }
                    }
                }

                val visibleError = localError ?: errorMessage
                if (!visibleError.isNullOrBlank()) {
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = visibleError,
                        style = MaterialTheme.typography.labelMedium,
                        color = CriticalCrimson,
                        textAlign = TextAlign.Center
                    )
                }
            }
        }
    }
}
