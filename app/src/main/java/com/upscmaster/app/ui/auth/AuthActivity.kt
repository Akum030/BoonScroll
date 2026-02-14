package com.upscmaster.app.ui.auth

import android.content.Intent
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.google.android.gms.auth.api.signin.GoogleSignIn
import com.google.android.gms.auth.api.signin.GoogleSignInOptions
import com.google.android.gms.common.api.ApiException
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.FirebaseApp
import com.google.firebase.auth.GoogleAuthProvider
import com.upscmaster.app.ui.auth.EnhancedAuthScreen
import com.upscmaster.app.MainActivity
import com.upscmaster.app.v2.R
import com.upscmaster.app.data.local.SessionManager
import com.upscmaster.app.data.model.User
import com.upscmaster.app.data.repository.UserRepository
import com.upscmaster.app.ui.theme.UPSCMasterTheme
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import javax.inject.Inject

@AndroidEntryPoint
class AuthActivity : ComponentActivity() {

    @Inject
    lateinit var sessionManager: SessionManager

    @Inject
    lateinit var userRepository: UserRepository

    private val auth: FirebaseAuth by lazy { FirebaseAuth.getInstance() }

    private lateinit var onAuthResult: (success: Boolean, message: String?) -> Unit

    private val googleLauncher = registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
        val task = GoogleSignIn.getSignedInAccountFromIntent(result.data)
        try {
            val account = task.getResult(ApiException::class.java)
            val credential = GoogleAuthProvider.getCredential(account.idToken, null)
            auth.signInWithCredential(credential)
                .addOnCompleteListener { signInTask ->
                    if (signInTask.isSuccessful) {
                        auth.currentUser?.let { user ->
                            val displayName = user.displayName ?: user.email?.substringBefore("@") ?: "User"
                            saveSessionAndProceed(user.uid, displayName, user.email ?: "")
                        }
                    } else {
                        onAuthResult(false, "Google sign-in failed. Try again.")
                    }
                }
                .addOnFailureListener { e ->
                    onAuthResult(false, e.localizedMessage ?: "Google sign-in failed. Try again.")
                }
        } catch (e: Exception) {
            onAuthResult(false, e.localizedMessage ?: "Google sign-in failed. Try again.")
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        try {
            auth.currentUser?.let { user ->
                saveSessionAndProceed(user.uid, user.displayName ?: "User", user.email ?: "")
                return
            }
        } catch (_: Exception) {
            // Ignore
        }

        setContent {
            UPSCMasterTheme {
                var authMessage by remember { mutableStateOf<String?>(null) }
                var isWorking by remember { mutableStateOf(false) }
                val firebaseReady = remember {
                    try {
                        FirebaseApp.getApps(this).isNotEmpty()
                    } catch (_: Exception) {
                        false
                    }
                }
                val googleEnabled = firebaseReady && getString(R.string.default_web_client_id).isNotBlank()
                val handler = remember { Handler(Looper.getMainLooper()) }

                // Set up callback for auth results
                onAuthResult = { success, message ->
                    runOnUiThread {
                        isWorking = false
                        authMessage = message
                    }
                }

                fun stopWorkingWithMessage(msg: String?) {
                    isWorking = false
                    authMessage = msg
                }

                EnhancedAuthScreen(
                    googleEnabled = googleEnabled,
                    message = authMessage,
                    isWorking = isWorking,
                    firebaseReady = firebaseReady,
                    onSkip = {
                        sessionManager.setGuestMode(true)
                        navigateToMain()
                    },
                    onEmailLogin = { email, password, name, isSignUp ->
                        if (!firebaseReady) {
                            authMessage = "Firebase not ready. Please reinstall APK with updated config."
                            return@EnhancedAuthScreen
                        }
                        authMessage = null
                        if (isWorking) return@EnhancedAuthScreen
                        isWorking = true
                        handler.postDelayed({
                            if (isWorking) {
                                stopWorkingWithMessage("Taking too long. Please try again.")
                            }
                        }, 60000)
                        if (email.isBlank() || password.isBlank()) {
                            authMessage = "Please enter email and password"
                            isWorking = false
                            return@EnhancedAuthScreen
                        }
                        if (isSignUp) {
                            try {
                                auth.createUserWithEmailAndPassword(email, password)
                                    .addOnCompleteListener { task ->
                                        if (task.isSuccessful) {
                                            val user = auth.currentUser
                                            if (user != null) {
                                                try {
                                                    saveSessionAndProceed(user.uid, if (name.isBlank()) "User" else name, email)
                                                } catch (e: Exception) {
                                                    stopWorkingWithMessage(e.localizedMessage ?: "Signup failed")
                                                }
                                            } else {
                                                stopWorkingWithMessage("Signup failed. Please try again.")
                                            }
                                        } else {
                                            stopWorkingWithMessage(
                                                task.exception?.localizedMessage
                                                    ?: "Sign up failed. Enable Email/Password in Firebase Auth."
                                            )
                                        }
                                    }
                                    .addOnFailureListener { e ->
                                        stopWorkingWithMessage(e.localizedMessage ?: "Sign up failed")
                                    }
                            } catch (e: Exception) {
                                stopWorkingWithMessage(e.localizedMessage ?: "Sign up failed")
                            }
                        } else {
                            try {
                                auth.signInWithEmailAndPassword(email, password)
                                    .addOnCompleteListener { task ->
                                        if (task.isSuccessful) {
                                            val user = auth.currentUser
                                            if (user != null) {
                                                try {
                                                    saveSessionAndProceed(user.uid, user.displayName ?: "User", email)
                                                } catch (e: Exception) {
                                                    stopWorkingWithMessage(e.localizedMessage ?: "Sign in failed")
                                                }
                                            } else {
                                                stopWorkingWithMessage("Sign in failed. Please try again.")
                                            }
                                        } else {
                                            stopWorkingWithMessage(
                                                task.exception?.localizedMessage
                                                    ?: "Sign in failed. Check credentials or enable Email/Password."
                                            )
                                        }
                                    }
                                    .addOnFailureListener { e ->
                                        stopWorkingWithMessage(e.localizedMessage ?: "Sign in failed")
                                    }
                            } catch (e: Exception) {
                                stopWorkingWithMessage(e.localizedMessage ?: "Sign in failed")
                            }
                        }
                    },
                    onGoogleLogin = {
                        if (!firebaseReady) {
                            authMessage = "Firebase not ready. Please reinstall APK with updated config."
                            return@EnhancedAuthScreen
                        }
                        try {
                            val clientId = getString(R.string.default_web_client_id)
                            if (clientId.isBlank()) {
                                authMessage = "Google login not configured"
                                return@EnhancedAuthScreen
                            }
                            if (isWorking) return@EnhancedAuthScreen
                            isWorking = true
                            authMessage = null
                            val timeoutRunnable = Runnable {
                                if (isWorking) {
                                    isWorking = false
                                    authMessage = "Google login timed out. Try again."
                                }
                            }
                            handler.postDelayed(timeoutRunnable, 90000)
                            val gso = GoogleSignInOptions.Builder(GoogleSignInOptions.DEFAULT_SIGN_IN)
                                .requestIdToken(clientId)
                                .requestEmail()
                                .build()
                            val client = GoogleSignIn.getClient(this, gso)
                            // Remove timeout callback when activity starts
                            handler.removeCallbacks(timeoutRunnable)
                            googleLauncher.launch(client.signInIntent)
                        } catch (_: Exception) {
                            authMessage = "Google login not configured"
                            isWorking = false
                        }
                    },
                    onForgotPassword = { email ->
                        if (!firebaseReady) {
                            authMessage = "Firebase not ready. Please reinstall APK with updated config."
                            return@EnhancedAuthScreen
                        }
                        if (email.isBlank()) {
                            authMessage = "Please enter your email address"
                            return@EnhancedAuthScreen
                        }
                        try {
                            auth.sendPasswordResetEmail(email)
                                .addOnCompleteListener { task ->
                                    if (task.isSuccessful) {
                                        authMessage = "Password reset email sent to $email"
                                    } else {
                                        authMessage = task.exception?.localizedMessage ?: "Failed to send password reset email"
                                    }
                                }
                        } catch (e: Exception) {
                            authMessage = e.localizedMessage ?: "Failed to send password reset email"
                        }
                    }
                )
            }
        }
    }

    private fun saveSessionAndProceed(userId: String, name: String, email: String) {
        sessionManager.saveUserSession(userId, name, email, userId)
        sessionManager.setGuestMode(false)

        CoroutineScope(Dispatchers.IO).launch {
            try {
                userRepository.createOrUpdateUser(
                    User(
                        userId = userId,
                        name = name,
                        email = email,
                        points = 0,
                        isGuest = false,
                        createdAt = System.currentTimeMillis(),
                        lastActive = System.currentTimeMillis()
                    )
                )
            } catch (_: Exception) {
            }
        }

        navigateToMain()
    }

    private fun navigateToMain() {
        val intent = Intent(this, MainActivity::class.java)
        // Clear all previous activities to prevent navigation loops
        intent.flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
        startActivity(intent)
        finish()
    }
}

@Composable
fun AuthScreen(
    googleEnabled: Boolean,
    message: String?,
    isWorking: Boolean,
    firebaseReady: Boolean,
    onSkip: () -> Unit,
    onEmailLogin: (email: String, password: String, name: String, isSignUp: Boolean) -> Unit,
    onGoogleLogin: () -> Unit,
    onForgotPassword: (email: String) -> Unit
) {
    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var name by remember { mutableStateOf("") }
    var isSignUp by remember { mutableStateOf(true) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        Color(0xFF1A237E),
                        Color(0xFF0D47A1),
                        Color(0xFF01579B)
                    )
                )
            )
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 20.dp, vertical = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Spacer(modifier = Modifier.height(32.dp))

            Text(
                text = "Welcome to Zenith",
                fontSize = 28.sp,
                fontWeight = FontWeight.Bold,
                color = Color.White
            )

            Spacer(modifier = Modifier.height(8.dp))

            Text(
                text = "Login to track your progress & earn points",
                fontSize = 14.sp,
                color = Color.White.copy(alpha = 0.85f),
                textAlign = TextAlign.Center
            )

            Spacer(modifier = Modifier.height(16.dp))

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center
            ) {
                Text(
                    text = "from",
                    fontSize = 12.sp,
                    color = Color.White.copy(alpha = 0.6f)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = "Aidhunik",
                    fontSize = 20.sp,
                    color = Color(0xFFFFD700),
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = 1.sp
                )
            }

            Spacer(modifier = Modifier.height(24.dp))

            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = Color.White)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = if (isSignUp) "Create account" else "Sign in",
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Medium,
                        color = Color(0xFF1A237E)
                    )

                    Spacer(modifier = Modifier.height(12.dp))

                    if (isSignUp) {
                        OutlinedTextField(
                            value = name,
                            onValueChange = { name = it },
                            modifier = Modifier.fillMaxWidth(),
                            label = { Text("Name") },
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedTextColor = Color(0xFF1A237E),
                                unfocusedTextColor = Color(0xFF1A237E)
                            )
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                    }

                    OutlinedTextField(
                        value = email,
                        onValueChange = { email = it },
                        modifier = Modifier.fillMaxWidth(),
                        label = { Text("Email") },
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedTextColor = Color(0xFF1A237E),
                            unfocusedTextColor = Color(0xFF1A237E)
                        )
                    )

                    Spacer(modifier = Modifier.height(10.dp))

                    OutlinedTextField(
                        value = password,
                        onValueChange = { password = it },
                        modifier = Modifier.fillMaxWidth(),
                        label = { Text("Password") },
                        visualTransformation = PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions.Default,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedTextColor = Color(0xFF1A237E),
                            unfocusedTextColor = Color(0xFF1A237E)
                        )
                    )

                    Spacer(modifier = Modifier.height(12.dp))

                    Button(
                        onClick = { onEmailLogin(email.trim(), password, name.trim(), isSignUp) },
                        modifier = Modifier.fillMaxWidth(),
                        enabled = !isWorking && firebaseReady
                    ) {
                        Text(if (isSignUp) "Sign Up" else "Sign In")
                    }

                    if (isWorking) {
                        Spacer(modifier = Modifier.height(8.dp))
                        CircularProgressIndicator()
                    }

                    if (!message.isNullOrBlank()) {
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = message,
                            fontSize = 12.sp,
                            color = Color(0xFFB00020),
                            textAlign = TextAlign.Center
                        )
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    TextButton(onClick = { isSignUp = !isSignUp }) {
                        Text(if (isSignUp) "Already have an account? Sign in" else "New here? Create account")
                    }
                    
                    // Add forgot password option for sign in mode
                    if (!isSignUp && email.isNotBlank()) {
                        TextButton(
                            onClick = { onForgotPassword(email) },
                            enabled = !isWorking
                        ) {
                            Text(
                                text = "Forgot password?",
                                fontSize = 12.sp,
                                color = Color(0xFF1A237E)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    OutlinedButton(
                        onClick = onGoogleLogin,
                        modifier = Modifier.fillMaxWidth(),
                        enabled = googleEnabled && !isWorking
                    ) {
                        Text("Continue with Google")
                    }

                    if (!firebaseReady) {
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "Firebase not ready. Please reinstall APK with updated config.",
                            fontSize = 12.sp,
                            color = Color.Gray,
                            textAlign = TextAlign.Center
                        )
                    }

                    if (!googleEnabled) {
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "Google login not configured",
                            fontSize = 12.sp,
                            color = Color.Gray
                        )
                    }
                }
            }
        }

        TextButton(
            onClick = onSkip,
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(12.dp)
        ) {
            Text(
                text = "Skip",
                color = Color.White,
                fontWeight = FontWeight.Medium,
                fontSize = 16.sp
            )
        }
    }
}
