package com.upscmaster.app

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Surface
import androidx.compose.ui.Modifier
import android.widget.TextView
import com.upscmaster.app.data.local.SessionManager
import com.upscmaster.app.ui.auth.AuthActivity
import com.upscmaster.app.ui.UPSCMasterApp
import com.upscmaster.app.ui.theme.UPSCMasterTheme
import com.google.firebase.auth.FirebaseAuth
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject

@AndroidEntryPoint
class MainActivity : ComponentActivity() {

    @Inject
    lateinit var sessionManager: SessionManager
    
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Sync Firebase user to session if available
        try {
            FirebaseAuth.getInstance().currentUser?.let { user ->
                val name = user.displayName ?: user.phoneNumber ?: "User"
                val email = user.email ?: ""
                sessionManager.saveUserSession(user.uid, name, email, user.uid)
                sessionManager.setGuestMode(false)
                sessionManager.refreshSessionExpiry()
            }
        } catch (_: Exception) {
            // Ignore Firebase errors to prevent crash
        }
        
        // MainActivity should only be launched after auth, so trust that we're authenticated
        // The navigation logic is handled by SplashActivity
        
        enableEdgeToEdge()
        
        try {
            setContent {
                UPSCMasterTheme {
                    Surface(
                        modifier = Modifier.fillMaxSize()
                    ) {
                        UPSCMasterApp()
                    }
                }
            }
        } catch (e: Exception) {
            val tv = TextView(this)
            tv.text = "Zenith failed to launch. Please reinstall the APK."
            setContentView(tv)
        }
    }
}
