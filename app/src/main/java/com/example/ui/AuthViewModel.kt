package com.example.ui

import android.content.Context
import android.util.Log
import androidx.credentials.ClearCredentialStateRequest
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialCancellationException
import androidx.credentials.exceptions.GetCredentialException
import androidx.credentials.exceptions.NoCredentialException
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.R
import com.example.data.remote.FirestoreRepository
import com.google.android.libraries.identity.googleid.GetGoogleIdOption
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.GoogleAuthProvider
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext

sealed interface AuthUiState {
    data object Checking : AuthUiState
    data object SignedOut : AuthUiState
    data object SigningIn : AuthUiState
    data object Guest : AuthUiState
    data class SignedIn(val user: FirebaseUser) : AuthUiState
    data class Error(val messageAr: String, val messageEn: String) : AuthUiState
}

class AuthViewModel(
    private val firestoreRepository: FirestoreRepository,
) : ViewModel() {

    private val auth: FirebaseAuth = firestoreRepository.auth

    private val _uiState = MutableStateFlow<AuthUiState>(
        auth.currentUser?.let { AuthUiState.SignedIn(it) } ?: AuthUiState.Checking,
    )
    val uiState: StateFlow<AuthUiState> = _uiState.asStateFlow()

    private var attemptedSilent = false

    fun enterGuestMode() {
        // Strictly offline & ephemeral: zero Firebase/Firestore/network calls
        _uiState.value = AuthUiState.Guest
    }

    fun exitGuestToLogin() {
        _uiState.value = AuthUiState.SignedOut
    }

    fun attemptAutoSignIn(context: Context) {
        val current = auth.currentUser
        if (current != null) {
            _uiState.value = AuthUiState.SignedIn(current)
            viewModelScope.launch { firestoreRepository.ensureUserProfile(current) }
            return
        }
        if (attemptedSilent) {
            if (_uiState.value !is AuthUiState.Guest) {
                _uiState.value = AuthUiState.SignedOut
            }
            return
        }
        attemptedSilent = true
        viewModelScope.launch {
            try {
                val cm = CredentialManager.create(context)
                val option = GetGoogleIdOption.Builder()
                    .setFilterByAuthorizedAccounts(true)
                    .setServerClientId(context.getString(R.string.default_web_client_id))
                    .setAutoSelectEnabled(true)
                    .build()
                val req = GetCredentialRequest.Builder().addCredentialOption(option).build()
                val res = cm.getCredential(context, req)
                val cred = res.credential
                if (cred is CustomCredential &&
                    cred.type == GoogleIdTokenCredential.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL
                ) {
                    val googleCred = GoogleIdTokenCredential.createFrom(cred.data)
                    val firebaseCred = GoogleAuthProvider.getCredential(googleCred.idToken, null)
                    val authResult = auth.signInWithCredential(firebaseCred).await()
                    val user = authResult.user
                    if (user != null) {
                        firestoreRepository.ensureUserProfile(user)
                        _uiState.value = AuthUiState.SignedIn(user)
                        return@launch
                    }
                }
                if (_uiState.value !is AuthUiState.Guest) {
                    _uiState.value = AuthUiState.SignedOut
                }
            } catch (_: GetCredentialCancellationException) {
                if (_uiState.value !is AuthUiState.Guest) _uiState.value = AuthUiState.SignedOut
            } catch (_: NoCredentialException) {
                if (_uiState.value !is AuthUiState.Guest) _uiState.value = AuthUiState.SignedOut
            } catch (e: Exception) {
                if (e is CancellationException) throw e
                Log.w("AuthViewModel", "Silent sign-in skipped: ${e.message}")
                if (_uiState.value !is AuthUiState.Guest) _uiState.value = AuthUiState.SignedOut
            }
        }
    }

    fun signInWithGoogle(context: Context) {
        viewModelScope.launch {
            _uiState.value = AuthUiState.SigningIn
            try {
                val cm = CredentialManager.create(context)
                val option = GetSignInWithGoogleOption.Builder(
                    context.getString(R.string.default_web_client_id),
                ).build()
                val req = GetCredentialRequest.Builder().addCredentialOption(option).build()
                val res = cm.getCredential(context, req)
                val cred = res.credential
                if (cred is CustomCredential &&
                    cred.type == GoogleIdTokenCredential.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL
                ) {
                    val googleCred = GoogleIdTokenCredential.createFrom(cred.data)
                    val firebaseCred = GoogleAuthProvider.getCredential(googleCred.idToken, null)
                    val authResult = auth.signInWithCredential(firebaseCred).await()
                    val user = authResult.user
                    if (user != null) {
                        firestoreRepository.ensureUserProfile(user)
                        _uiState.value = AuthUiState.SignedIn(user)
                    } else {
                        _uiState.value = AuthUiState.Error(
                            "تعذر إتمام تسجيل الدخول بحساب جوجل.",
                            "Unable to complete Google sign-in.",
                        )
                    }
                } else {
                    _uiState.value = AuthUiState.Error(
                        "بيانات اعتماد غير متوافقة.",
                        "Unsupported credential response.",
                    )
                }
            } catch (_: GetCredentialCancellationException) {
                _uiState.value = AuthUiState.SignedOut
            } catch (e: GetCredentialException) {
                Log.e("AuthViewModel", "Credential error", e)
                _uiState.value = AuthUiState.Error(
                    "تعذر تسجيل الدخول: ${e.localizedMessage ?: "خطأ في خدمات جوجل"}",
                    "Sign-in failed: ${e.localizedMessage ?: "Google Play Services error"}",
                )
            } catch (e: Exception) {
                if (e is CancellationException) throw e
                Log.e("AuthViewModel", "Unexpected sign-in error", e)
                _uiState.value = AuthUiState.Error(
                    "خطأ أثناء تسجيل الدخول: ${e.localizedMessage ?: "حاول مجدداً"}",
                    "Sign-in error: ${e.localizedMessage ?: "Please try again"}",
                )
            }
        }
    }

    fun signOut(context: Context) {
        viewModelScope.launch {
            withContext(NonCancellable) {
                try {
                    auth.signOut()
                    CredentialManager.create(context).clearCredentialState(
                        ClearCredentialStateRequest(),
                    )
                } catch (e: Exception) {
                    Log.w("AuthViewModel", "Error clearing credentials on sign out", e)
                }
            }
            _uiState.value = AuthUiState.SignedOut
        }
    }
}
