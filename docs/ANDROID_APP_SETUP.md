# 📱 Android App Configuration Guide

## Overview

The BoonScroll Android app (UPSCMaster) is a Kotlin/Jetpack Compose app that provides an infinite scroll experience for UPSC Q&A cards.

## Project Structure

```
app/src/main/java/com/upscmaster/app/
├── MainActivity.kt              # Entry point
├── UPSCMasterApp.kt            # Main app composable
├── data/
│   ├── api/
│   │   └── BoonScrollApiService.kt    # Retrofit API interface
│   ├── model/
│   │   ├── Question.kt                # Question data model
│   │   ├── QuestionResponse.kt        # API response models
│   │   └── FeedTopicsResponse.kt
│   └── repository/
│       └── QuestionRepository.kt      # Data layer
├── di/
│   └── NetworkModule.kt               # Hilt DI for network
└── ui/
    ├── UPSCMasterApp.kt              # Main screens
    ├── auth/                          # Authentication screens
    ├── components/                    # Reusable UI components
    └── ...
```

## Configuration Steps

### 1. Update API Base URL

Open [app/src/main/java/com/upscmaster/app/di/NetworkModule.kt](app/src/main/java/com/upscmaster/app/di/NetworkModule.kt#L22)

Update the `BOONSCROLL_BASE_URL` constant:

```kotlin
private const val BOONSCROLL_BASE_URL = "http://10.0.2.2:3000/"
```

**Options:**

| Environment | URL | Use Case |
|------------|-----|----------|
| Emulator (Local) | `http://10.0.2.2:3000/` | Testing on Android Emulator with backend on localhost |
| Physical Device (Same WiFi) | `http://192.168.1.X:3000/` | Testing on real device with backend on development machine |
| Production | `https://api.boonscroll.in/` | Production deployment |

**To find your local IP (Windows):**
```powershell
ipconfig
# Look for IPv4 Address under your active WiFi/Ethernet adapter
```

### 2. Build & Run

#### Using Android Studio:
1. Open the project in Android Studio
2. Wait for Gradle sync to complete
3. Select a device/emulator
4. Click Run (Shift+F10)

#### Using Command Line:
```powershell
# Build debug APK
.\gradlew assembleDebug

# Install on connected device
.\gradlew installDebug

# Build and run
.\gradlew installDebug && adb shell am start -n com.upscmaster.app/.MainActivity
```

### 3. Testing the Connection

1. Launch the app
2. You should see the topic list load automatically
3. Click on any topic to see questions
4. Try the search feature
5. Scroll through questions (infinite scroll)

## API Endpoints Used

The app communicates with these endpoints:

| Endpoint | Method | Purpose |
|----------|--------|---------|
| `/api/v1/feed/topics` | GET | Get ordered list of all topics |
| `/api/v1/feed/{topic}` | GET | Get paginated questions for a topic |
| `/api/v1/search` | GET | Search questions with fuzzy matching |
| `/api/v1/search/suggest` | GET | Get autocomplete suggestions |
| `/api/v1/questions/{id}/view` | POST | Track question views (analytics) |

## Key Features

### 1. Infinite Scroll
- Questions load in pages of 20
- Automatic prefetching as user scrolls
- Smooth animations using Jetpack Compose

### 2. Fuzzy Search
- Typo-tolerant search
- Partial matching
- Synonym expansion (e.g., "FR" → "Fundamental Rights")

### 3. Deterministic Feed
- All users see the same questions in the same order
- Questions ordered by `questionOrder` field
- Topics ordered by `topicOrder` field

### 4. Offline Caching (Planned)
- Room database for offline access
- Sync with backend when online

## Troubleshooting

### Issue: "Unable to connect to API"

**Solution:**
```kotlin
// In NetworkModule.kt
private const val BOONSCROLL_BASE_URL = "http://10.0.2.2:3000/"  // Change this!
```

Check:
- [ ] Backend API is running (`npm run dev`)
- [ ] Correct IP address for your environment
- [ ] Firewall allows connections on port 3000
- [ ] Android manifest has INTERNET permission

### Issue: "Network Security Exception"

For Android 9+ (API 28+), clear text traffic is blocked by default.

**Solution:** The project already has `android:usesCleartextTraffic="true"` in AndroidManifest.xml

OR create `res/xml/network_security_config.xml`:
```xml
<?xml version="1.0" encoding="utf-8"?>
<network-security-config>
    <base-config cleartextTrafficPermitted="true">
        <trust-anchors>
            <certificates src="system" />
        </trust-anchors>
    </base-config>
</network-security-config>
```

### Issue: "SSL Certificate Error" (Production)

Ensure your production API has a valid SSL certificate from Let's Encrypt or similar.

### Issue: "Questions not loading"

1. Check Logcat for API errors:
   ```
   View → Tool Windows → Logcat
   Filter: "BoonScroll" or "OkHttp"
   ```

2. Verify API response:
   ```bash
   curl http://10.0.2.2:3000/api/v1/feed/topics
   ```

3. Check Retrofit logs in Logcat

## Development Tips

### Enable Detailed Logging

In [NetworkModule.kt](app/src/main/java/com/upscmaster/app/di/NetworkModule.kt#L37):
```kotlin
val loggingInterceptor = HttpLoggingInterceptor().apply {
    level = HttpLoggingInterceptor.Level.BODY  // Already enabled!
}
```

### Test API Calls Directly

Use Android Studio's "Network Inspector":
1. View → Tool Windows → App Inspection
2. Select "Network Inspector"
3. Use the app and see all API calls in real-time

### Mock Data for UI Testing

Create a fake API service in your test folder for UI testing without backend.

## Performance Optimization

### Current Setup:
- Connection timeout: 15 seconds
- Read timeout: 15 seconds
- Retry on failure: Enabled
- Logging: Full body (development only)

### For Production:
```kotlin
val loggingInterceptor = HttpLoggingInterceptor().apply {
    level = if (BuildConfig.DEBUG) {
        HttpLoggingInterceptor.Level.BODY
    } else {
        HttpLoggingInterceptor.Level.NONE  // Disable in production
    }
}
```

## Next Steps

1. ✅ Configure API URL
2. ✅ Build and run the app
3. ✅ Test basic features (topics, questions, search)
4. 🚧 Implement offline caching (Room)
5. 🚧 Add user authentication (Firebase/Google)
6. 🚧 Implement points/gamification
7. 🚧 Add progress tracking
8. 🚧 Deploy to Play Store

## Build for Release

```powershell
# Generate signed APK
.\gradlew assembleRelease

# Generate signed AAB (for Play Store)
.\gradlew bundleRelease
```

APK location: `app/build/outputs/apk/release/app-release.apk`

## Resources

- [Retrofit Documentation](https://square.github.io/retrofit/)
- [Jetpack Compose](https://developer.android.com/jetpack/compose)
- [Hilt Dependency Injection](https://developer.android.com/training/dependency-injection/hilt-android)
- [OkHttp](https://square.github.io/okhttp/)
