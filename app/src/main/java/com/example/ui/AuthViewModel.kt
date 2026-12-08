package com.example.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.prefs.SettingsRepository
import com.example.domain.AccessCodeDefaults
import com.example.domain.AppSession
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

sealed interface AuthUiState {
    data object Checking : AuthUiState
    data object SignedOut : AuthUiState
    data object SigningIn : AuthUiState
    data object Guest : AuthUiState
    data class SignedIn(val session: AppSession) : AuthUiState
    data class Error(val messageAr: String, val messageEn: String) : AuthUiState
}

class AuthViewModel(
    private val settingsRepo: SettingsRepository,
) : ViewModel() {

    private val _uiState = MutableStateFlow<AuthUiState>(AuthUiState.Checking)
    val uiState: StateFlow<AuthUiState> = _uiState.asStateFlow()

    private var restoredOnce = false

    fun enterGuestMode() {
        _uiState.value = AuthUiState.Guest
    }

    fun exitGuestToLogin() {
        _uiState.value = AuthUiState.SignedOut
    }

    fun clearError() {
        if (_uiState.value is AuthUiState.Error) {
            _uiState.value = AuthUiState.SignedOut
        }
    }

    fun restoreSavedSession() {
        if (restoredOnce) return
        restoredOnce = true
        viewModelScope.launch {
            try {
                val prefs = settingsRepo.currentPreferences()
                val saved = prefs.activeSession
                if (saved != null) {
                    val matched = AccessCodeDefaults.findMatch(saved.accessCode, prefs.accessCodes)
                    if (matched != null && matched.active) {
                        val refreshed = AccessCodeDefaults.toSession(matched, saved.displayName)
                        _uiState.value = AuthUiState.SignedIn(refreshed)
                        return@launch
                    }
                    settingsRepo.saveActiveSession(null)
                }
                if (_uiState.value !is AuthUiState.Guest && _uiState.value !is AuthUiState.SignedIn) {
                    _uiState.value = AuthUiState.SignedOut
                }
            } catch (t: Throwable) {
                if (t is CancellationException) throw t
                _uiState.value = AuthUiState.SignedOut
            }
        }
    }

    fun signInWithAccessCode(
        rawCode: String,
        optionalDisplayName: String = "",
    ) {
        val normalized = AccessCodeDefaults.normalizeCode(rawCode)
        if (normalized.isEmpty()) {
            _uiState.value = AuthUiState.Error(
                "من فضلك أدخل كود الدخول أولاً.",
                "Please enter an access code first.",
            )
            return
        }
        viewModelScope.launch {
            _uiState.value = AuthUiState.SigningIn
            try {
                val prefs = settingsRepo.currentPreferences()
                val match = AccessCodeDefaults.findMatch(normalized, prefs.accessCodes)
                when {
                    match == null -> {
                        _uiState.value = AuthUiState.Error(
                            "كود الدخول غير صحيح. تأكد من الكود أو تواصل مع مدير النظام.",
                            "Invalid access code. Verify the code or contact System Admin.",
                        )
                    }
                    !match.active -> {
                        _uiState.value = AuthUiState.Error(
                            "هذا الكود موقوف حالياً من مدير النظام.",
                            "This access code is currently disabled by Admin.",
                        )
                    }
                    else -> {
                        val session = AccessCodeDefaults.toSession(match, optionalDisplayName)
                        settingsRepo.saveActiveSession(session)
                        _uiState.value = AuthUiState.SignedIn(session)
                    }
                }
            } catch (t: Throwable) {
                if (t is CancellationException) throw t
                _uiState.value = AuthUiState.Error(
                    "تعذر التحقق من الكود: ${t.localizedMessage ?: "حاول مرة أخرى"}",
                    "Failed to verify code: ${t.localizedMessage ?: "Please try again"}",
                )
            }
        }
    }

    fun signOut() {
        viewModelScope.launch {
            runCatching { settingsRepo.saveActiveSession(null) }
            _uiState.value = AuthUiState.SignedOut
        }
    }
}
