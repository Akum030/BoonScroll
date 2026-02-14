# Google Authentication with Firebase - Complete Integration Guide

## 📋 Table of Contents
1. [Prerequisites](#prerequisites)
2. [Firebase Project Setup](#firebase-project-setup)
3. [Android App Configuration](#android-app-configuration)
4. [Getting SHA Certificates](#getting-sha-certificates)
5. [Firebase Console Configuration](#firebase-console-configuration)
6. [Code Implementation](#code-implementation)
7. [Common Issues & Solutions](#common-issues--solutions)
8. [Testing](#testing)

---

## 🎯 Prerequisites

### Required Tools
- Android Studio (latest version)
- JDK 8 or higher
- Firebase account with Google email
- Active Google account for testing

### Required Dependencies (build.gradle.kts)
```kotlin
plugins {
    id("com.google.gms.google-services") version "4.4.0"
}

dependencies {
    // Firebase BOM
    implementation(platform("com.google.firebase:firebase-bom:32.7.0"))
    
    // Firebase Auth
    implementation("com.google.firebase:firebase-auth-ktx")
    
    // Google Sign-In
    implementation("com.google.android.gms:play-services-auth:20.7.0")
}
```

---

## 🔥 Firebase Project Setup

### Step 1: Create Firebase Project

1. **Go to Firebase Console**
   - Visit: https://console.firebase.google.com
   - Sign in with your **official Google account** (the one you'll use for production)
   
2. **Create New Project**
   - Click "Add project"
   - Enter project name (e.g., "MyApp-Production")
   - Enable/Disable Google Analytics (optional)
   - Click "Create project"

### Step 2: Register Android App

1. **Add Android App to Firebase**
   - In Firebase Console, click "Add app" → Select Android icon
   
2. **Enter Package Name**
   - **CRITICAL**: Use exact package name from your `build.gradle.kts`
   - Example: `com.mycompany.myapp`
   - **DO NOT** use placeholder or test names
   
3. **App Nickname** (Optional)
   - Give it a friendly name: "MyApp Android"
   
4. **Click "Register app"**

---

## 🔐 Getting SHA Certificates

### For Debug Build (Development)

**Windows:**
```powershell
keytool -list -v -keystore "%USERPROFILE%\.android\debug.keystore" -alias androiddebugkey -storepass android -keypass android
```

**Mac/Linux:**
```bash
keytool -list -v -keystore ~/.android/debug.keystore -alias androiddebugkey -storepass android -keypass android
```

### For Release Build (Production)

Replace with your actual keystore details:

**Windows:**
```powershell
keytool -list -v -keystore "C:\path\to\your\keystore.jks" -alias your-alias -storepass your-store-password
```

**Mac/Linux:**
```bash
keytool -list -v -keystore /path/to/your/keystore.jks -alias your-alias -storepass your-store-password
```

### Output Example:
```
Certificate fingerprints:
    SHA1: C0:C9:FD:DE:02:EC:42:55:CF:04:3D:79:70:58:9B:EC:52:2E:17:A3
    SHA256: 15:D6:86:B9:C0:28:8D:6F:6E:87:41:1E:27:E0:6E:60:2D:F7:DD:22:DE:1D:7D:58:8C:3B:6E:B3:D5:90:4E:BC
```

**⚠️ IMPORTANT**: Copy both SHA-1 and SHA-256 - You'll need ALL FOUR (debug + release for both SHA-1 and SHA-256)

---

## ⚙️ Firebase Console Configuration

### Step 1: Add SHA Fingerprints

1. **Go to Project Settings**
   - Firebase Console → Your Project → ⚙️ Settings → Project settings
   
2. **Scroll to "Your apps"**
   - Find your Android app
   
3. **Add SHA Certificate Fingerprints**
   - Click "Add fingerprint"
   - Add **DEBUG SHA-1** (from debug keystore)
   - Click "Add fingerprint" again
   - Add **DEBUG SHA-256**
   - Repeat for **RELEASE SHA-1** and **RELEASE SHA-256**
   
4. **Total: 4 fingerprints added** ✅

### Step 2: Enable Google Sign-In

1. **Go to Authentication**
   - Firebase Console → Build → Authentication
   
2. **Click "Get Started"** (if first time)

3. **Sign-in method tab**
   - Click "Add new provider"
   - Select "Google"
   
4. **Enable Google Sign-In**
   - Toggle "Enable" to ON
   - Enter **Project support email** (your Google account email)
   - Click "Save"

### Step 3: Download google-services.json

1. **In Project Settings → Your apps**
   - Find your Android app
   - Click "Download google-services.json"
   
2. **Place the file**
   - Copy to: `app/google-services.json` (NOT in `src/`)
   - Replace existing file if any

---

## 💻 Code Implementation

### 1. Project-level build.gradle.kts
```kotlin
plugins {
    id("com.android.application") version "8.2.0" apply false
    id("org.jetbrains.kotlin.android") version "1.9.0" apply false
    id("com.google.gms.google-services") version "4.4.0" apply false
}
```

### 2. App-level build.gradle.kts
```kotlin
plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("com.google.gms.google-services") // MUST be last
}

android {
    namespace = "com.mycompany.myapp"
    compileSdk = 34

    defaultConfig {
        applicationId = "com.mycompany.myapp" // MUST match Firebase
        minSdk = 26
        targetSdk = 34
        versionCode = 1
        versionName = "1.0"
    }
}

dependencies {
    implementation(platform("com.google.firebase:firebase-bom:32.7.0"))
    implementation("com.google.firebase:firebase-auth-ktx")
    implementation("com.google.android.gms:play-services-auth:20.7.0")
}
```

### 3. AndroidManifest.xml
```xml
<manifest xmlns:android="http://schemas.android.com/apk/res/android">
    
    <uses-permission android:name="android.permission.INTERNET" />
    
    <application
        android:name=".MyApplication"
        ...>
        <!-- Activities here -->
    </application>
</manifest>
```

### 4. Initialize Firebase (Application class)
```kotlin
package com.mycompany.myapp

import android.app.Application
import com.google.firebase.FirebaseApp

class MyApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        
        // Initialize Firebase
        try {
            FirebaseApp.initializeApp(this)
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }
}
```

### 5. Authentication Activity
```kotlin
package com.mycompany.myapp

import android.content.Intent
import android.os.Bundle
import android.util.Log
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.google.android.gms.auth.api.signin.GoogleSignIn
import com.google.android.gms.auth.api.signin.GoogleSignInOptions
import com.google.android.gms.common.api.ApiException
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.GoogleAuthProvider

class AuthActivity : ComponentActivity() {

    private lateinit var auth: FirebaseAuth
    
    private val googleSignInLauncher = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        val task = GoogleSignIn.getSignedInAccountFromIntent(result.data)
        try {
            val account = task.getResult(ApiException::class.java)
            account?.let { firebaseAuthWithGoogle(it.idToken!!) }
        } catch (e: ApiException) {
            Log.e("AuthActivity", "Google sign in failed", e)
            Toast.makeText(this, "Sign in failed: ${e.statusCode}", Toast.LENGTH_LONG).show()
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        
        auth = FirebaseAuth.getInstance()
        
        setContent {
            MaterialTheme {
                Surface(modifier = Modifier.fillMaxSize()) {
                    GoogleSignInButton(
                        onSignInClick = { signInWithGoogle() }
                    )
                }
            }
        }
    }

    private fun signInWithGoogle() {
        val gso = GoogleSignInOptions.Builder(GoogleSignInOptions.DEFAULT_SIGN_IN)
            .requestIdToken(getString(R.string.default_web_client_id))
            .requestEmail()
            .build()

        val googleSignInClient = GoogleSignIn.getClient(this, gso)
        googleSignInClient.signOut().addOnCompleteListener {
            googleSignInLauncher.launch(googleSignInClient.signInIntent)
        }
    }

    private fun firebaseAuthWithGoogle(idToken: String) {
        val credential = GoogleAuthProvider.getCredential(idToken, null)
        auth.signInWithCredential(credential)
            .addOnCompleteListener(this) { task ->
                if (task.isSuccessful) {
                    val user = auth.currentUser
                    Toast.makeText(this, "Welcome ${user?.displayName}", Toast.LENGTH_SHORT).show()
                    // Navigate to main app
                    startActivity(Intent(this, MainActivity::class.java))
                    finish()
                } else {
                    Toast.makeText(this, "Authentication failed", Toast.LENGTH_SHORT).show()
                }
            }
    }
}

@Composable
fun GoogleSignInButton(onSignInClick: () -> Unit) {
    Column(
        modifier = Modifier.fillMaxSize(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Button(
            onClick = onSignInClick,
            modifier = Modifier.fillMaxWidth(0.8f)
        ) {
            Text("Sign in with Google")
        }
    }
}
```

### 6. values/strings.xml
**Auto-generated by google-services.json plugin**
```xml
<resources>
    <!-- Other strings -->
    <!-- This will be auto-generated, DO NOT manually add -->
</resources>
```

---

## 🚨 Common Issues & Solutions

### Issue 1: Error Code 12500

**Symptoms:**
- Google Sign-In fails immediately
- Error code: 12500 (DEVELOPER_ERROR)

**Causes:**
1. SHA-1/SHA-256 not added to Firebase
2. Wrong package name in Firebase
3. SHA certificates from wrong Firebase account
4. `google-services.json` from wrong project

**Solutions:**
```bash
# Step 1: Verify SHA certificates
keytool -list -v -keystore "%USERPROFILE%\.android\debug.keystore" -alias androiddebugkey -storepass android -keypass android

# Step 2: Check package name matches
# In build.gradle.kts: applicationId
# In Firebase Console: Package name
# In google-services.json: "package_name"

# Step 3: Ensure all 4 SHA fingerprints added to Firebase:
- Debug SHA-1
- Debug SHA-256
- Release SHA-1
- Release SHA-256

# Step 4: Download fresh google-services.json from Firebase Console

# Step 5: Clean and rebuild
./gradlew clean build
./gradlew installDebug
```

### Issue 2: "Another project contains an OAuth 2.0 client"

**Symptoms:**
- Firebase shows warning about duplicate OAuth client
- Can't enable Google Sign-In

**Cause:**
- Package name + SHA-1 combination already exists in another Firebase project

**Solutions:**

**Option A: Remove from Old Project**
1. Access the old Firebase project
2. Go to Project Settings → Your apps
3. Delete the Android app with same package name
4. Return to new project and enable Google Sign-In

**Option B: Change Package Name**
1. In `build.gradle.kts`, change `applicationId` to something unique
   ```kotlin
   applicationId = "com.mycompany.myapp.v2"
   ```
2. Delete app from Firebase Console
3. Re-register with new package name
4. Download new `google-services.json`

**Option C: Use Existing Project**
- If you have access to the old project, just keep using it
- Add collaborators if needed

### Issue 3: ClassNotFoundException after package name change

**Symptoms:**
- App crashes on launch
- `ClassNotFoundException: Didn't find class "com.newpackage.MyApplication"`

**Cause:**
- Changed package name in `build.gradle.kts` but not in AndroidManifest.xml

**Solution:**
Update AndroidManifest.xml with full class names:
```xml
<manifest xmlns:android="http://schemas.android.com/apk/res/android">
    <application
        android:name="com.oldpackage.MyApplication"
        ...>
        
        <activity
            android:name="com.oldpackage.MainActivity"
            .../>
            
        <activity
            android:name="com.oldpackage.AuthActivity"
            .../>
    </application>
</manifest>
```

### Issue 4: default_web_client_id not found

**Symptoms:**
- Build error: `Unresolved reference: default_web_client_id`
- Or runtime: Resource not found

**Cause:**
- `google-services.json` not properly processed
- google-services plugin not applied

**Solution:**
```kotlin
// In app/build.gradle.kts
plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("com.google.gms.google-services") // MUST be LAST
}
```

Then clean and rebuild:
```bash
./gradlew clean
./gradlew build
```

### Issue 5: Sign-in works in debug but fails in release

**Cause:**
- Release SHA-1/SHA-256 not added to Firebase

**Solution:**
```bash
# Get release SHA certificates
keytool -list -v -keystore /path/to/release.jks -alias your-alias -storepass your-password

# Add release SHA-1 and SHA-256 to Firebase Console
# Under: Project Settings → Your apps → SHA certificate fingerprints
```

---

## ✅ Testing

### Pre-Launch Checklist

- [ ] Firebase project created with correct Google account
- [ ] Android app registered with exact package name
- [ ] All 4 SHA fingerprints added (debug & release, SHA-1 & SHA-256)
- [ ] Google Sign-In enabled in Firebase Authentication
- [ ] `google-services.json` downloaded and placed in `app/` folder
- [ ] Dependencies added to `build.gradle.kts`
- [ ] `google-services` plugin applied (last in plugins block)
- [ ] Clean build successful: `./gradlew clean build`
- [ ] App installed: `./gradlew installDebug`

### Testing Steps

1. **Launch App**
   - Open app on physical device or emulator
   - Navigate to authentication screen

2. **Initiate Google Sign-In**
   - Tap "Sign in with Google" button
   - Google account picker should appear

3. **Select Account**
   - Choose Google account
   - Grant permissions

4. **Verify Success**
   - User should be authenticated
   - Display name and email should be available
   - Navigate to main app screen

5. **Test Persistence**
   - Close app completely
   - Reopen app
   - User should remain signed in

### Debug Logs

Enable verbose logging:
```kotlin
FirebaseAuth.getInstance().addAuthStateListener { auth ->
    val user = auth.currentUser
    if (user != null) {
        Log.d("Auth", "User signed in: ${user.email}")
    } else {
        Log.d("Auth", "User signed out")
    }
}
```

---

## 📝 Quick Reference

### Essential Commands

```bash
# Get Debug SHA
keytool -list -v -keystore "%USERPROFILE%\.android\debug.keystore" -alias androiddebugkey -storepass android -keypass android

# Get Release SHA
keytool -list -v -keystore "path/to/keystore.jks" -alias your-alias -storepass your-password

# Clean build
./gradlew clean

# Install debug
./gradlew installDebug

# Uninstall all variants
./gradlew uninstallAll
```

### Key Files

| File | Location | Purpose |
|------|----------|---------|
| `google-services.json` | `app/google-services.json` | Firebase configuration |
| `build.gradle.kts` (project) | Root directory | Project-level config |
| `build.gradle.kts` (app) | `app/` | App-level config |
| `AndroidManifest.xml` | `app/src/main/` | App manifest |

### Firebase Console Links

- **Console Home**: https://console.firebase.google.com
- **Project Settings**: Console → ⚙️ → Project settings
- **Authentication**: Console → Build → Authentication
- **App Registration**: Project settings → Your apps → Add app

---

## 🎯 Success Criteria

Your Google Authentication is correctly integrated when:

✅ User can tap "Sign in with Google"  
✅ Google account picker appears  
✅ User selects account and grants permissions  
✅ User is authenticated in Firebase  
✅ Display name and email are available  
✅ User remains signed in after app restart  
✅ No error code 12500  
✅ Works in both debug and release builds  

---

## 🔄 Migration from Old Project

If migrating from an existing Firebase project:

1. **Export data** (if any) from old project
2. **Create new Firebase project** with official account
3. **Change package name** if old one causes conflicts
4. **Update all references** in code
5. **Get new SHA certificates**
6. **Download new google-services.json**
7. **Test thoroughly** before deploying

---

## 📚 Additional Resources

- [Firebase Auth Documentation](https://firebase.google.com/docs/auth)
- [Google Sign-In for Android](https://developers.google.com/identity/sign-in/android)
- [Firebase Console](https://console.firebase.google.com)
- [Stack Overflow - firebase-authentication tag](https://stackoverflow.com/questions/tagged/firebase-authentication)

---

**Last Updated**: January 2026  
**Version**: 1.0  
**Tested On**: Android Studio Hedgehog | 2023.1.1, Firebase BOM 32.7.0
