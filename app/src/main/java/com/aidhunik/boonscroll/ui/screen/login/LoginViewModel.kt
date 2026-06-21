package com.aidhunik.boonscroll.ui.screen.login

import android.app.Activity
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.aidhunik.boonscroll.BuildConfig
import com.aidhunik.boonscroll.data.SessionManager
import com.google.android.libraries.identity.googleid.GetGoogleIdOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.GoogleAuthProvider
import com.google.firebase.auth.PhoneAuthCredential
import com.google.firebase.auth.PhoneAuthOptions
import com.google.firebase.auth.PhoneAuthProvider
import androidx.credentials.CredentialManager
import androidx.credentials.GetCredentialRequest
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import java.util.concurrent.TimeUnit
import javax.inject.Inject

sealed interface LoginState {
    object Idle : LoginState
    object Loading : LoginState
    // Phone flow
    data class OtpSent(val verificationId: String) : LoginState
    object Success : LoginState
    data class Error(val message: String) : LoginState
}

@HiltViewModel
class LoginViewModel @Inject constructor(
    private val auth: FirebaseAuth,
    private val sessionManager: SessionManager
) : ViewModel() {

    private val _state = MutableStateFlow<LoginState>(LoginState.Idle)
    val state: StateFlow<LoginState> = _state.asStateFlow()

    // ── Phone Auth ────────────────────────────────────────────────────────────

    fun sendOtp(phone: String, activity: Activity) {
        val e164 = if (phone.startsWith("+")) phone else "+91$phone"
        _state.value = LoginState.Loading

        val callbacks = object : PhoneAuthProvider.OnVerificationStateChangedCallbacks() {
            override fun onVerificationCompleted(credential: PhoneAuthCredential) {
                signInWithCredential(credential)
            }
            override fun onVerificationFailed(e: com.google.firebase.FirebaseException) {
                _state.value = LoginState.Error(e.message ?: "OTP failed")
            }
            override fun onCodeSent(verificationId: String, token: PhoneAuthProvider.ForceResendingToken) {
                _state.value = LoginState.OtpSent(verificationId)
            }
        }

        PhoneAuthProvider.verifyPhoneNumber(
            PhoneAuthOptions.newBuilder(auth)
                .setPhoneNumber(e164)
                .setTimeout(60L, TimeUnit.SECONDS)
                .setActivity(activity)
                .setCallbacks(callbacks)
                .build()
        )
    }

    fun verifyOtp(verificationId: String, otp: String) {
        _state.value = LoginState.Loading
        val credential = PhoneAuthProvider.getCredential(verificationId, otp)
        signInWithCredential(credential)
    }

    private fun signInWithCredential(credential: PhoneAuthCredential) {
        viewModelScope.launch {
            runCatching {
                val result = auth.signInWithCredential(credential).await()
                val user = result.user!!
                sessionManager.saveUser(
                    uid = user.uid,
                    phone = user.phoneNumber ?: "",
                    name = user.displayName ?: ""
                )
            }.onSuccess { _state.value = LoginState.Success }
             .onFailure { _state.value = LoginState.Error(it.message ?: "Sign-in failed") }
        }
    }

    // ── Google Sign-In via Credential Manager ────────────────────────────────

    fun signInWithGoogle(activity: Activity) {
        viewModelScope.launch {
            _state.value = LoginState.Loading
            runCatching {
                val googleIdOption = GetGoogleIdOption.Builder()
                    .setFilterByAuthorizedAccounts(false)
                    .setServerClientId(BuildConfig.GOOGLE_WEB_CLIENT_ID)
                    .build()

                val request = GetCredentialRequest.Builder()
                    .addCredentialOption(googleIdOption)
                    .build()

                val credentialManager = CredentialManager.create(activity)
                val result = credentialManager.getCredential(activity, request)
                val googleCred = GoogleIdTokenCredential.createFrom(result.credential.data)
                val firebaseCred = GoogleAuthProvider.getCredential(googleCred.idToken, null)
                val authResult = auth.signInWithCredential(firebaseCred).await()
                val user = authResult.user!!
                sessionManager.saveUser(
                    uid = user.uid,
                    phone = user.phoneNumber ?: "",
                    name = user.displayName ?: ""
                )
            }.onSuccess { _state.value = LoginState.Success }
             .onFailure { _state.value = LoginState.Error(it.message ?: "Google sign-in failed") }
        }
    }

    fun resetState() { _state.value = LoginState.Idle }
}
