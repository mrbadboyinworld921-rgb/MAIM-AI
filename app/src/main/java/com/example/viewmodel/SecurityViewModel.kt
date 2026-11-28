package com.example.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.local.AssistantPreferences
import com.example.data.local.MaimDatabase
import com.example.data.local.SecurityEventEntity
import com.example.data.local.SecurityPreferencesRepository
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class SecurityViewModel(application: Application) : AndroidViewModel(application) {

    private val prefsRepo = SecurityPreferencesRepository(application)
    private val securityEventDao = MaimDatabase.getInstance(application).securityEventDao()

    val preferences: StateFlow<AssistantPreferences> = prefsRepo.preferencesFlow
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.Eagerly,
            initialValue = AssistantPreferences()
        )

    private val _isUnlocked = MutableStateFlow(false)
    val isUnlocked: StateFlow<Boolean> = _isUnlocked.asStateFlow()

    private val _pinError = MutableStateFlow<String?>(null)
    val pinError: StateFlow<String?> = _pinError.asStateFlow()

    private var failedPinAttempts = 0
    private var lockedUntilMillis = 0L

    fun createInitialPin(pin: String) {
        if (pin.length != 4 || !pin.all { it.isDigit() }) {
            _pinError.value = "PIN must be exactly 4 digits."
            return
        }
        viewModelScope.launch {
            prefsRepo.savePin(pin)
            _pinError.value = null
            _isUnlocked.value = true
        }
    }

    fun submitUnlockPin(pin: String) {
        val now = System.currentTimeMillis()
        if (now < lockedUntilMillis) {
            val secs = ((lockedUntilMillis - now) / 1000L).coerceAtLeast(1L)
            _pinError.value = "Cyber Shield lockout active. Wait ${secs}s."
            return
        }

        viewModelScope.launch {
            val valid = prefsRepo.verifyPin(pin)
            if (valid) {
                failedPinAttempts = 0
                lockedUntilMillis = 0L
                _pinError.value = null
                _isUnlocked.value = true
            } else {
                failedPinAttempts++
                if (failedPinAttempts >= 3) {
                    val penaltySec = (30L * (failedPinAttempts - 2)).coerceAtMost(120L)
                    lockedUntilMillis = System.currentTimeMillis() + penaltySec * 1000L
                    _pinError.value = "Intrusion guard locked access for ${penaltySec}s after $failedPinAttempts failed PINs."
                    securityEventDao.insertEvent(
                        SecurityEventEntity(
                            threatType = "PIN_BRUTE_FORCE",
                            summary = "$failedPinAttempts failed PIN unlock attempts blocked",
                            actionTaken = "Auto-locked vault for ${penaltySec}s",
                            severity = "CRITICAL"
                        )
                    )
                    launchCooldownTicker(penaltySec)
                } else {
                    _pinError.value = "Incorrect PIN (${3 - failedPinAttempts} attempt(s) left before lockout)."
                }
            }
        }
    }

    private fun launchCooldownTicker(totalSeconds: Long) {
        viewModelScope.launch {
            var remaining = totalSeconds
            while (remaining > 0 && !_isUnlocked.value && System.currentTimeMillis() < lockedUntilMillis) {
                delay(1_000L)
                remaining = ((lockedUntilMillis - System.currentTimeMillis()) / 1000L).coerceAtLeast(0L)
                if (remaining == 0L) {
                    _pinError.value = null
                }
            }
        }
    }

    fun unlockViaBiometric() {
        failedPinAttempts = 0
        lockedUntilMillis = 0L
        _pinError.value = null
        _isUnlocked.value = true
    }

    fun lockVault() {
        _isUnlocked.value = false
    }

    fun clearError() {
        _pinError.value = null
    }

    suspend fun changePin(currentPin: String, newPin: String): Result<Unit> {
        if (newPin.length != 4 || !newPin.all { it.isDigit() }) {
            return Result.failure(IllegalArgumentException("New PIN must be 4 digits."))
        }
        val ok = prefsRepo.verifyPin(currentPin)
        if (!ok) {
            return Result.failure(IllegalArgumentException("Current PIN is incorrect."))
        }
        prefsRepo.savePin(newPin)
        return Result.success(Unit)
    }

    fun setBiometricEnabled(enabled: Boolean) {
        viewModelScope.launch { prefsRepo.setBiometricEnabled(enabled) }
    }
}
