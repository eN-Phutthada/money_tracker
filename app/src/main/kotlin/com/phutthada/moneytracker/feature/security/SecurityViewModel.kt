package com.phutthada.moneytracker.feature.security

import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.phutthada.moneytracker.core.security.BiometricAuthManager
import com.phutthada.moneytracker.core.security.BiometricAvailability
import com.phutthada.moneytracker.core.security.BiometricOutcome
import com.phutthada.moneytracker.domain.model.SecurityState
import com.phutthada.moneytracker.domain.repository.SecurityRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

@HiltViewModel
class SecurityViewModel @Inject constructor(
    private val securityRepository: SecurityRepository,
    private val biometricAuthManager: BiometricAuthManager,
) : ViewModel() {

    val securityState: StateFlow<SecurityState> = securityRepository.observeSecurityState().stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = SecurityState(),
    )

    private val _pinInput = MutableStateFlow("")
    val pinInput: StateFlow<String> = _pinInput.asStateFlow()

    private val _pinError = MutableStateFlow(false)
    val pinError: StateFlow<Boolean> = _pinError.asStateFlow()

    val isBiometricAvailable: Boolean
        get() = biometricAuthManager.checkAvailability() == BiometricAvailability.AVAILABLE

    fun appendDigit(digit: String) {
        val curr = _pinInput.value
        if (curr.length >= 6) return
        val next = curr + digit
        _pinInput.value = next
        _pinError.value = false
        if (next.length == 6) {
            verifyCurrentPin(next)
        }
    }

    fun backspace() {
        val curr = _pinInput.value
        if (curr.isNotEmpty()) {
            _pinInput.value = curr.dropLast(1)
            _pinError.value = false
        }
    }

    private fun verifyCurrentPin(pin: String) {
        viewModelScope.launch {
            val ok = securityRepository.verifyPin(pin)
            if (ok) {
                _pinInput.value = ""
                _pinError.value = false
            } else {
                _pinInput.value = ""
                _pinError.value = true
            }
        }
    }

    fun triggerBiometricUnlock(
        activity: FragmentActivity,
        title: String,
        subtitle: String,
        negativeButtonText: String,
    ) {
        if (!isBiometricAvailable) return
        biometricAuthManager.authenticate(
            activity = activity,
            title = title,
            subtitle = subtitle,
            negativeButtonText = negativeButtonText,
        ) { outcome ->
            if (outcome is BiometricOutcome.Success) {
                _pinInput.value = ""
                _pinError.value = false
                securityRepository.unlock()
            }
        }
    }

    fun saveNewPin(pin: String, onDone: () -> Unit) {
        if (pin.length != 6) return
        viewModelScope.launch {
            securityRepository.setPin(pin)
            onDone()
        }
    }

    fun disablePin() {
        viewModelScope.launch {
            securityRepository.clearPin()
        }
    }

    fun setBiometricsEnabled(enabled: Boolean) {
        viewModelScope.launch {
            securityRepository.setBiometricsEnabled(enabled)
        }
    }
}
