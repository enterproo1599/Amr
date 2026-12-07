package com.example.ui

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.util.Log
import androidx.credentials.ClearCredentialStateRequest
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import androidx.credentials.GetCredentialResponse
import androidx.credentials.exceptions.GetCredentialCancellationException
import androidx.credentials.exceptions.GetCredentialException
import androidx.credentials.exceptions.NoCredentialException
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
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

    private val auth: FirebaseAuth? = firestoreRepository.authOrNull

    private val _uiState = MutableStateFlow<AuthUiState>(
        auth?.currentUser?.let { AuthUiState.SignedIn(it) } ?: AuthUiState.Checking,
    )
    val uiState: StateFlow<AuthUiState> = _uiState.asStateFlow()

    private var attemptedSilent = false

    private tailrec fun Context.findActivity(): Activity? = when (this) {
        is Activity -> this
        is ContextWrapper -> baseContext.findActivity()
        else -> null
    }

    private fun resolveWebClientId(context: Context): String? {
        val resId = context.resources.getIdentifier(
            "default_web_client_id",
            "string",
            context.packageName,
        )
        return if (resId != 0) context.getString(resId).takeIf { it.isNotBlank() } else null
    }

    fun enterGuestMode() {
        _uiState.value = AuthUiState.Guest
    }

    fun exitGuestToLogin() {
        _uiState.value = AuthUiState.SignedOut
    }

    fun attemptAutoSignIn(context: Context) {
        val firebaseAuth = auth
        if (firebaseAuth == null) {
            if (_uiState.value !is AuthUiState.Guest) _uiState.value = AuthUiState.SignedOut
            return
        }
        val current = firebaseAuth.currentUser
        if (current != null) {
            _uiState.value = AuthUiState.SignedIn(current)
            viewModelScope.launch {
                runCatching { firestoreRepository.ensureUserProfile(current) }
            }
            return
        }
        if (attemptedSilent) {
            if (_uiState.value !is AuthUiState.Guest) {
                _uiState.value = AuthUiState.SignedOut
            }
            return
        }
        attemptedSilent = true
        val webClientId = resolveWebClientId(context)
        if (webClientId == null) {
            if (_uiState.value !is AuthUiState.Guest) {
                _uiState.value = AuthUiState.SignedOut
            }
            return
        }
        val hostContext = context.findActivity() ?: context
        viewModelScope.launch {
            try {
                val cm = CredentialManager.create(hostContext)
                val option = GetGoogleIdOption.Builder()
                    .setFilterByAuthorizedAccounts(true)
                    .setServerClientId(webClientId)
                    .setAutoSelectEnabled(true)
                    .build()
                val req = GetCredentialRequest.Builder().addCredentialOption(option).build()
                val res = cm.getCredential(hostContext, req)
                val cred = res.credential
                if (cred is CustomCredential &&
                    cred.type == GoogleIdTokenCredential.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL
                ) {
                    val googleCred = GoogleIdTokenCredential.createFrom(cred.data)
                    val firebaseCred = GoogleAuthProvider.getCredential(googleCred.idToken, null)
                    val authResult = firebaseAuth.signInWithCredential(firebaseCred).await()
                    val user = authResult.user
                    if (user != null) {
                        runCatching { firestoreRepository.ensureUserProfile(user) }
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
            } catch (t: Throwable) {
                if (t is CancellationException) throw t
                Log.w("AuthViewModel", "Silent sign-in skipped: ${t.message}")
                if (_uiState.value !is AuthUiState.Guest) _uiState.value = AuthUiState.SignedOut
            }
        }
    }

    fun signInWithGoogle(context: Context) {
        val firebaseAuth = auth
        if (firebaseAuth == null) {
            _uiState.value = AuthUiState.Error(
                "خدمة Firebase غير مهيأة في هذا الإصدار؛ يمكنك الدخول بوضع الضيف أو استخدام نسخة مرتبطة بالمشروع.",
                "Firebase is not initialized in this build; use Guest Mode or a configured build.",
            )
            return
        }
        val webClientId = resolveWebClientId(context)
        if (webClientId == null) {
            _uiState.value = AuthUiState.Error(
                "إعدادات تسجيل الدخول بجوجل (default_web_client_id) غير مضبوطة في هذه النسخة.",
                "Google Sign-In configuration is missing in this build.",
            )
            return
        }
        val hostContext = context.findActivity() ?: context
        viewModelScope.launch {
            _uiState.value = AuthUiState.SigningIn
            try {
                val cm = CredentialManager.create(hostContext)
                val res = requestGoogleCredentialWithFallback(cm, hostContext, webClientId)
                val cred = res.credential
                if (cred is CustomCredential &&
                    cred.type == GoogleIdTokenCredential.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL
                ) {
                    val googleCred = GoogleIdTokenCredential.createFrom(cred.data)
                    val firebaseCred = GoogleAuthProvider.getCredential(googleCred.idToken, null)
                    val authResult = firebaseAuth.signInWithCredential(firebaseCred).await()
                    val user = authResult.user
                    if (user != null) {
                        runCatching { firestoreRepository.ensureUserProfile(user) }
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
                    "تعذر فتح نافذة حساب جوجل: تأكد من إضافة حساب Google وتحديث خدمات Play.",
                    "Could not open Google sign-in: check Play Services and device Google account.",
                )
            } catch (t: Throwable) {
                if (t is CancellationException) throw t
                Log.e("AuthViewModel", "Unexpected sign-in failure", t)
                _uiState.value = AuthUiState.Error(
                    "خطأ أثناء تسجيل الدخول: ${t.localizedMessage ?: "يرجى المحاولة مجدداً أو الدخول كضيف"}",
                    "Sign-in error: ${t.localizedMessage ?: "Please try again or continue as Guest"}",
                )
            }
        }
    }

    private suspend fun requestGoogleCredentialWithFallback(
        cm: CredentialManager,
        hostContext: Context,
        webClientId: String,
    ): GetCredentialResponse {
        val signInOption = GetSignInWithGoogleOption.Builder(webClientId).build()
        val primaryReq = GetCredentialRequest.Builder().addCredentialOption(signInOption).build()
        return try {
            cm.getCredential(hostContext, primaryReq)
        } catch (primaryErr: Throwable) {
            if (primaryErr is CancellationException || primaryErr is GetCredentialCancellationException) {
                throw primaryErr
            }
            Log.w("AuthViewModel", "Primary GetSignInWithGoogleOption fallback triggered: ${primaryErr.message}")
            val fallbackOption = GetGoogleIdOption.Builder()
                .setFilterByAuthorizedAccounts(false)
                .setServerClientId(webClientId)
                .setAutoSelectEnabled(false)
                .build()
            val fallbackReq = GetCredentialRequest.Builder().addCredentialOption(fallbackOption).build()
            cm.getCredential(hostContext, fallbackReq)
        }
    }

    fun signOut(context: Context) {
        val hostContext = context.findActivity() ?: context
        viewModelScope.launch {
            withContext(NonCancellable) {
                runCatching { auth?.signOut() }
                runCatching {
                    CredentialManager.create(hostContext).clearCredentialState(
                        ClearCredentialStateRequest(),
                    )
                }.onFailure { e ->
                    Log.w("AuthViewModel", "Error clearing credentials on sign out", e)
                }
            }
            _uiState.value = AuthUiState.SignedOut
        }
    }
}
