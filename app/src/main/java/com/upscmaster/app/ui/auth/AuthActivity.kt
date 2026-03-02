package com.upscmaster.app.ui.auth

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import com.upscmaster.app.MainActivity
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

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // If already logged in, skip to main
        if (sessionManager.isLoggedIn()) {
            navigateToMain()
            return
        }

        setContent {
            UPSCMasterTheme {
                DescopeAuthScreen(
                    onAuthSuccess = { userId, name, email ->
                        saveSessionAndProceed(userId, name, email)
                    },
                    onSkip = {
                        sessionManager.setGuestMode(true)
                        navigateToMain()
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
