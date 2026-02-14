# Session Management Guide - 30+ Days Persistent Sessions

## 📋 Table of Contents
1. [Overview](#overview)
2. [Architecture](#architecture)
3. [Implementation](#implementation)
4. [Code Examples](#code-examples)
5. [Best Practices](#best-practices)
6. [Testing](#testing)
7. [Troubleshooting](#troubleshooting)

---

## 🎯 Overview

This guide shows how to implement persistent user sessions that last **30 days or longer** in Android applications, ensuring users remain logged in across app restarts, device reboots, and extended periods of inactivity.

### Key Features
- ✅ Sessions persist for 30+ days
- ✅ Automatic session refresh on app launch
- ✅ Secure storage using SharedPreferences
- ✅ Firebase Auth integration
- ✅ Guest mode support
- ✅ Session expiry management
- ✅ Logout functionality

---

## 🏗️ Architecture

### Session Storage Strategy

```
┌─────────────────────────────────────┐
│      Android SharedPreferences      │
│  (Encrypted with EncryptedSharedPref)│
│                                     │
│  ┌───────────────────────────────┐ │
│  │ user_id                        │ │
│  │ user_name                      │ │
│  │ user_email                     │ │
│  │ firebase_uid                   │ │
│  │ is_guest                       │ │
│  │ session_expiry (timestamp)     │ │
│  │ last_login (timestamp)         │ │
│  └───────────────────────────────┘ │
└─────────────────────────────────────┘
           ↕
┌─────────────────────────────────────┐
│        Firebase Auth State          │
│                                     │
│  ┌───────────────────────────────┐ │
│  │ currentUser                    │ │
│  │ UID                            │ │
│  │ displayName                    │ │
│  │ email                          │ │
│  └───────────────────────────────┘ │
└─────────────────────────────────────┘
```

### Session Flow

```
App Launch
    ↓
Check SharedPreferences
    ↓
Is Session Valid? ────No───→ Show Login Screen
    ↓ Yes
    │
    ├─→ Check Firebase Auth State
    │   ↓
    │   Is Firebase User Signed In?
    │   ├─ Yes → Sync to SharedPreferences
    │   └─ No  → Continue with local session
    │
    ↓
Refresh Session Expiry (+30 days)
    ↓
Load Main App
```

---

## 💻 Implementation

### Step 1: Add Dependencies

```kotlin
// app/build.gradle.kts
dependencies {
    // SharedPreferences
    implementation("androidx.security:security-crypto:1.1.0-alpha06")
    
    // Firebase Auth (optional, for cloud sync)
    implementation(platform("com.google.firebase:firebase-bom:32.7.0"))
    implementation("com.google.firebase:firebase-auth-ktx")
    
    // Dependency Injection (Hilt)
    implementation("com.google.dagger:hilt-android:2.48")
    kapt("com.google.dagger:hilt-compiler:2.48")
}
```

### Step 2: Create SessionManager Class

```kotlin
// SessionManager.kt
package com.myapp.data.local

import android.content.Context
import android.content.SharedPreferences
import androidx.security.crypto.EncryptedSharedPreferences
import androidx.security.crypto.MasterKey
import java.util.concurrent.TimeUnit

class SessionManager(context: Context) {
    
    companion object {
        private const val PREF_NAME = "user_session"
        private const val KEY_USER_ID = "user_id"
        private const val KEY_USER_NAME = "user_name"
        private const val KEY_USER_EMAIL = "user_email"
        private const val KEY_FIREBASE_UID = "firebase_uid"
        private const val KEY_IS_GUEST = "is_guest"
        private const val KEY_SESSION_EXPIRY = "session_expiry"
        private const val KEY_LAST_LOGIN = "last_login"
        
        // Session duration: 30 days in milliseconds
        private const val SESSION_DURATION_DAYS = 30L
        private val SESSION_DURATION_MS = TimeUnit.DAYS.toMillis(SESSION_DURATION_DAYS)
    }

    private val prefs: SharedPreferences = try {
        // Use EncryptedSharedPreferences for security
        val masterKey = MasterKey.Builder(context)
            .setKeyScheme(MasterKey.KeyScheme.AES256_GCM)
            .build()

        EncryptedSharedPreferences.create(
            context,
            PREF_NAME,
            masterKey,
            EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
            EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM
        )
    } catch (e: Exception) {
        // Fallback to regular SharedPreferences if encryption fails
        context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
    }

    /**
     * Save user session with 30-day expiry
     */
    fun saveUserSession(
        userId: String,
        userName: String,
        userEmail: String,
        firebaseUid: String? = null
    ) {
        val currentTime = System.currentTimeMillis()
        val expiryTime = currentTime + SESSION_DURATION_MS

        prefs.edit().apply {
            putString(KEY_USER_ID, userId)
            putString(KEY_USER_NAME, userName)
            putString(KEY_USER_EMAIL, userEmail)
            putString(KEY_FIREBASE_UID, firebaseUid ?: userId)
            putBoolean(KEY_IS_GUEST, false)
            putLong(KEY_SESSION_EXPIRY, expiryTime)
            putLong(KEY_LAST_LOGIN, currentTime)
            apply() // Use apply() instead of commit() for async save
        }
    }

    /**
     * Check if session is valid (not expired)
     */
    fun isSessionValid(): Boolean {
        val expiryTime = prefs.getLong(KEY_SESSION_EXPIRY, 0L)
        val currentTime = System.currentTimeMillis()
        return expiryTime > currentTime
    }

    /**
     * Get user ID from session
     */
    fun getUserId(): String? = prefs.getString(KEY_USER_ID, null)

    /**
     * Get user name from session
     */
    fun getUserName(): String? = prefs.getString(KEY_USER_NAME, null)

    /**
     * Get user email from session
     */
    fun getUserEmail(): String? = prefs.getString(KEY_USER_EMAIL, null)

    /**
     * Get Firebase UID from session
     */
    fun getFirebaseUid(): String? = prefs.getString(KEY_FIREBASE_UID, null)

    /**
     * Check if user is in guest mode
     */
    fun isGuest(): Boolean = prefs.getBoolean(KEY_IS_GUEST, false)

    /**
     * Set guest mode
     */
    fun setGuestMode(isGuest: Boolean) {
        prefs.edit().putBoolean(KEY_IS_GUEST, isGuest).apply()
    }

    /**
     * Refresh session expiry (extends by 30 days from now)
     * Call this on app launch or user activity
     */
    fun refreshSessionExpiry() {
        if (!isSessionValid()) return
        
        val newExpiryTime = System.currentTimeMillis() + SESSION_DURATION_MS
        prefs.edit().putLong(KEY_SESSION_EXPIRY, newExpiryTime).apply()
    }

    /**
     * Get remaining session time in days
     */
    fun getRemainingSessionDays(): Long {
        val expiryTime = prefs.getLong(KEY_SESSION_EXPIRY, 0L)
        val currentTime = System.currentTimeMillis()
        val remainingMs = expiryTime - currentTime
        return if (remainingMs > 0) {
            TimeUnit.MILLISECONDS.toDays(remainingMs)
        } else {
            0L
        }
    }

    /**
     * Clear all session data (logout)
     */
    fun clearSession() {
        prefs.edit().clear().apply()
    }

    /**
     * Check if user is logged in (has valid session)
     */
    fun isLoggedIn(): Boolean {
        return getUserId() != null && isSessionValid()
    }
}
```

### Step 3: Integrate with Application Class

```kotlin
// MyApplication.kt
package com.myapp

import android.app.Application
import com.google.firebase.FirebaseApp
import com.google.firebase.auth.FirebaseAuth
import com.myapp.data.local.SessionManager
import dagger.hilt.android.HiltAndroidApp

@HiltAndroidApp
class MyApplication : Application() {

    lateinit var sessionManager: SessionManager

    override fun onCreate() {
        super.onCreate()
        
        // Initialize Firebase
        FirebaseApp.initializeApp(this)
        
        // Initialize SessionManager
        sessionManager = SessionManager(this)
        
        // Sync Firebase auth state with local session
        syncFirebaseSession()
    }

    private fun syncFirebaseSession() {
        try {
            FirebaseAuth.getInstance().currentUser?.let { user ->
                if (sessionManager.isSessionValid()) {
                    // Refresh existing session
                    sessionManager.refreshSessionExpiry()
                } else {
                    // Create new session from Firebase user
                    val name = user.displayName ?: user.email?.substringBefore('@') ?: "User"
                    val email = user.email ?: ""
                    sessionManager.saveUserSession(
                        userId = user.uid,
                        userName = name,
                        userEmail = email,
                        firebaseUid = user.uid
                    )
                }
            }
        } catch (e: Exception) {
            // Handle Firebase errors gracefully
            e.printStackTrace()
        }
    }
}
```

### Step 4: Implement Splash Screen with Session Check

```kotlin
// SplashActivity.kt
package com.myapp.ui.splash

import android.content.Intent
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import androidx.activity.ComponentActivity
import com.google.firebase.auth.FirebaseAuth
import com.myapp.MainActivity
import com.myapp.data.local.SessionManager
import com.myapp.ui.auth.AuthActivity

class SplashActivity : ComponentActivity() {

    private lateinit var sessionManager: SessionManager

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        
        sessionManager = SessionManager(this)
        
        // Show splash screen for 2 seconds, then check session
        Handler(Looper.getMainLooper()).postDelayed({
            checkSessionAndNavigate()
        }, 2000)
    }

    private fun checkSessionAndNavigate() {
        when {
            // Case 1: Valid local session exists
            sessionManager.isLoggedIn() -> {
                // Refresh session expiry
                sessionManager.refreshSessionExpiry()
                
                // Sync with Firebase if available
                syncWithFirebase()
                
                // Navigate to main app
                navigateToMain()
            }
            
            // Case 2: Firebase user exists but no local session
            FirebaseAuth.getInstance().currentUser != null -> {
                val user = FirebaseAuth.getInstance().currentUser!!
                
                // Create local session from Firebase
                sessionManager.saveUserSession(
                    userId = user.uid,
                    userName = user.displayName ?: "User",
                    userEmail = user.email ?: "",
                    firebaseUid = user.uid
                )
                
                // Navigate to main app
                navigateToMain()
            }
            
            // Case 3: No session, show login
            else -> {
                navigateToAuth()
            }
        }
    }

    private fun syncWithFirebase() {
        try {
            FirebaseAuth.getInstance().currentUser?.let { user ->
                // Update local session with latest Firebase data
                sessionManager.saveUserSession(
                    userId = sessionManager.getUserId() ?: user.uid,
                    userName = user.displayName ?: sessionManager.getUserName() ?: "User",
                    userEmail = user.email ?: sessionManager.getUserEmail() ?: "",
                    firebaseUid = user.uid
                )
            }
        } catch (e: Exception) {
            // Continue with local session if Firebase sync fails
            e.printStackTrace()
        }
    }

    private fun navigateToMain() {
        startActivity(Intent(this, MainActivity::class.java))
        finish()
    }

    private fun navigateToAuth() {
        startActivity(Intent(this, AuthActivity::class.java))
        finish()
    }
}
```

### Step 5: Update MainActivity

```kotlin
// MainActivity.kt
package com.myapp

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import com.google.firebase.auth.FirebaseAuth
import com.myapp.data.local.SessionManager
import com.myapp.ui.auth.AuthActivity
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class MainActivity : ComponentActivity() {

    private lateinit var sessionManager: SessionManager

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        
        sessionManager = SessionManager(this)
        
        // Verify session is still valid
        if (!sessionManager.isLoggedIn()) {
            // Session expired, go to login
            navigateToAuth()
            return
        }
        
        // Refresh session on app launch
        sessionManager.refreshSessionExpiry()
        
        // Sync with Firebase
        syncFirebaseSession()
        
        setContent {
            // Your app UI
        }
    }

    private fun syncFirebaseSession() {
        try {
            FirebaseAuth.getInstance().currentUser?.let { user ->
                sessionManager.saveUserSession(
                    userId = sessionManager.getUserId() ?: user.uid,
                    userName = user.displayName ?: sessionManager.getUserName() ?: "User",
                    userEmail = user.email ?: sessionManager.getUserEmail() ?: "",
                    firebaseUid = user.uid
                )
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    private fun navigateToAuth() {
        startActivity(Intent(this, AuthActivity::class.java))
        finish()
    }

    fun logout() {
        // Clear local session
        sessionManager.clearSession()
        
        // Sign out from Firebase
        try {
            FirebaseAuth.getInstance().signOut()
        } catch (e: Exception) {
            e.printStackTrace()
        }
        
        // Navigate to auth screen
        navigateToAuth()
    }
}
```

### Step 6: Update AuthActivity

```kotlin
// AuthActivity.kt
package com.myapp.ui.auth

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import com.google.firebase.auth.FirebaseAuth
import com.myapp.MainActivity
import com.myapp.data.local.SessionManager

class AuthActivity : ComponentActivity() {

    private lateinit var sessionManager: SessionManager
    private lateinit var auth: FirebaseAuth

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        
        sessionManager = SessionManager(this)
        auth = FirebaseAuth.getInstance()
        
        // Check if already logged in
        if (sessionManager.isLoggedIn()) {
            navigateToMain()
            return
        }
        
        setContent {
            // Auth UI
        }
    }

    fun onSuccessfulLogin(userId: String, userName: String, userEmail: String) {
        // Save session with 30-day expiry
        sessionManager.saveUserSession(
            userId = userId,
            userName = userName,
            userEmail = userEmail,
            firebaseUid = auth.currentUser?.uid
        )
        
        // Navigate to main app
        navigateToMain()
    }

    private fun navigateToMain() {
        startActivity(Intent(this, MainActivity::class.java))
        finish()
    }
}
```

---

## 📝 Best Practices

### 1. Session Refresh Strategy

**Refresh on:**
- ✅ App launch (onCreate)
- ✅ App returns from background (onResume)
- ✅ User performs significant action
- ✅ User views profile

**Don't refresh on:**
- ❌ Every screen navigation
- ❌ Every button click
- ❌ Background services

### 2. Security Considerations

```kotlin
// Use EncryptedSharedPreferences
val masterKey = MasterKey.Builder(context)
    .setKeyScheme(MasterKey.KeyScheme.AES256_GCM)
    .build()

val prefs = EncryptedSharedPreferences.create(
    context,
    "secure_prefs",
    masterKey,
    EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
    EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM
)
```

### 3. Firebase Sync Best Practices

```kotlin
// Always wrap Firebase calls in try-catch
fun syncWithFirebase() {
    try {
        FirebaseAuth.getInstance().currentUser?.let { user ->
            // Sync logic
        }
    } catch (e: Exception) {
        // App continues with local session
        Log.e("Session", "Firebase sync failed", e)
    }
}
```

### 4. Handle Session Expiry Gracefully

```kotlin
fun checkAndHandleExpiredSession() {
    if (!sessionManager.isSessionValid()) {
        // Show friendly message
        Toast.makeText(this, "Your session has expired. Please login again.", Toast.LENGTH_LONG).show()
        
        // Clear session
        sessionManager.clearSession()
        
        // Navigate to login
        startActivity(Intent(this, AuthActivity::class.java))
        finish()
    }
}
```

### 5. Guest Mode Support

```kotlin
fun enableGuestMode() {
    sessionManager.saveUserSession(
        userId = "guest_${System.currentTimeMillis()}",
        userName = "Guest User",
        userEmail = "",
        firebaseUid = null
    )
    sessionManager.setGuestMode(true)
}

fun isGuestUser(): Boolean {
    return sessionManager.isGuest()
}
```

---

## ✅ Testing

### Test Cases

#### 1. Fresh Install
```
1. Install app
2. Open app
3. Expected: Login screen shown
```

#### 2. Successful Login
```
1. Login with credentials
2. Close app
3. Reopen app
4. Expected: User remains logged in
```

#### 3. Session Persistence
```
1. Login
2. Wait 15 days
3. Open app
4. Expected: User still logged in, session refreshed to 30 days
```

#### 4. Session Expiry
```
1. Login
2. Manually set expiry to past date
3. Open app
4. Expected: Login screen shown
```

#### 5. Logout
```
1. Login
2. Navigate to profile
3. Tap logout
4. Expected: Return to login screen
5. Reopen app
6. Expected: Login screen shown
```

#### 6. Device Reboot
```
1. Login
2. Reboot device
3. Open app
4. Expected: User remains logged in
```

### Debug Logging

```kotlin
fun logSessionState() {
    Log.d("Session", """
        Session State:
        - User ID: ${sessionManager.getUserId()}
        - User Name: ${sessionManager.getUserName()}
        - Is Valid: ${sessionManager.isSessionValid()}
        - Is Guest: ${sessionManager.isGuest()}
        - Days Remaining: ${sessionManager.getRemainingSessionDays()}
    """.trimIndent())
}
```

---

## 🚨 Troubleshooting

### Issue 1: Session Not Persisting

**Symptoms:**
- User logged out after app restart

**Causes:**
- SharedPreferences not saving
- Session expiry set incorrectly

**Solutions:**
```kotlin
// Use apply() instead of commit()
prefs.edit().apply {
    putString(KEY_USER_ID, userId)
    apply() // Async save
}

// Verify expiry calculation
val expiryTime = System.currentTimeMillis() + TimeUnit.DAYS.toMillis(30)
Log.d("Session", "Expiry set to: ${Date(expiryTime)}")
```

### Issue 2: EncryptedSharedPreferences Crash

**Symptoms:**
- App crashes on first launch
- `GeneralSecurityException`

**Solution:**
```kotlin
private val prefs: SharedPreferences = try {
    // Try encrypted
    EncryptedSharedPreferences.create(...)
} catch (e: Exception) {
    // Fallback to regular
    context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
}
```

### Issue 3: Firebase and Local Session Out of Sync

**Symptoms:**
- Firebase shows user logged in but local session expired

**Solution:**
```kotlin
// Always check both and sync
fun isUserLoggedIn(): Boolean {
    val hasLocalSession = sessionManager.isLoggedIn()
    val hasFirebaseUser = FirebaseAuth.getInstance().currentUser != null
    
    return when {
        hasLocalSession && hasFirebaseUser -> true
        !hasLocalSession && hasFirebaseUser -> {
            // Restore from Firebase
            syncFromFirebase()
            true
        }
        hasLocalSession && !hasFirebaseUser -> {
            // Keep local session (offline mode)
            true
        }
        else -> false
    }
}
```

---

## 📊 Session Duration Customization

### Different Duration Configurations

```kotlin
// 7 days
private val SESSION_DURATION_MS = TimeUnit.DAYS.toMillis(7)

// 30 days (default)
private val SESSION_DURATION_MS = TimeUnit.DAYS.toMillis(30)

// 90 days
private val SESSION_DURATION_MS = TimeUnit.DAYS.toMillis(90)

// 1 year
private val SESSION_DURATION_MS = TimeUnit.DAYS.toMillis(365)

// Forever (use with caution)
private val SESSION_DURATION_MS = Long.MAX_VALUE
```

### Dynamic Duration Based on User Preference

```kotlin
fun setSessionDuration(days: Long) {
    val duration = TimeUnit.DAYS.toMillis(days)
    val expiryTime = System.currentTimeMillis() + duration
    prefs.edit().putLong(KEY_SESSION_EXPIRY, expiryTime).apply()
}

// Usage
sessionManager.setSessionDuration(7)  // 7 days
sessionManager.setSessionDuration(30) // 30 days
```

---

## 🎯 Complete Implementation Checklist

- [ ] Add EncryptedSharedPreferences dependency
- [ ] Create SessionManager class with all methods
- [ ] Initialize SessionManager in Application class
- [ ] Update SplashActivity to check session
- [ ] Update MainActivity to refresh session
- [ ] Update AuthActivity to save session on login
- [ ] Implement logout functionality
- [ ] Add guest mode support (optional)
- [ ] Test session persistence across app restarts
- [ ] Test session persistence across device reboots
- [ ] Test session expiry after 30+ days
- [ ] Test logout clears session completely
- [ ] Add debug logging for troubleshooting

---

**Last Updated**: January 2026  
**Version**: 1.0  
**Session Duration**: 30 days (configurable)
