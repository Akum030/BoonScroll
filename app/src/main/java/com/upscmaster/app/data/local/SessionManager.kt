package com.upscmaster.app.data.local

import android.content.Context
import android.content.SharedPreferences
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class SessionManager @Inject constructor(
    @ApplicationContext private val context: Context
) {
    // Use regular SharedPreferences - more reliable across devices
    private val prefs: SharedPreferences = context.getSharedPreferences(
        "zenith_user_prefs",
        Context.MODE_PRIVATE
    )

    companion object {
        private const val KEY_USER_ID = "user_id"
        private const val KEY_USER_NAME = "user_name"
        private const val KEY_USER_EMAIL = "user_email"
        private const val KEY_SESSION_TOKEN = "session_token"
        private const val KEY_IS_LOGGED_IN = "is_logged_in"
        private const val KEY_IS_GUEST = "is_guest"
        private const val KEY_GUEST_QUESTION_COUNT = "guest_question_count"
        private const val KEY_SESSION_EXPIRY = "session_expiry"
        private const val KEY_USER_POINTS = "user_points"
        private const val KEY_QUESTIONS_VIEWED = "questions_viewed"
        private const val KEY_ANSWERS_REVEALED = "answers_revealed"
        private const val KEY_TOTAL_SWIPES = "total_swipes"
        private const val KEY_TUTORIAL_SHOWN = "tutorial_shown"
    }

    fun saveUserSession(userId: String, name: String, email: String, token: String) {
        val editor = prefs.edit()
        editor.putString(KEY_USER_ID, userId)
        editor.putString(KEY_USER_NAME, name)
        editor.putString(KEY_USER_EMAIL, email)
        editor.putString(KEY_SESSION_TOKEN, token)
        editor.putBoolean(KEY_IS_LOGGED_IN, true)
        editor.putBoolean(KEY_IS_GUEST, false)
        // 30 days expiry
        editor.putLong(KEY_SESSION_EXPIRY, System.currentTimeMillis() + (30L * 24 * 60 * 60 * 1000))
        editor.commit() // Use commit() for guaranteed persistence
    }

    fun setGuestMode(isGuest: Boolean) {
        val editor = prefs.edit()
        editor.putBoolean(KEY_IS_LOGGED_IN, false)
        editor.putBoolean(KEY_IS_GUEST, isGuest)
        if (isGuest) {
            editor.putInt(KEY_GUEST_QUESTION_COUNT, 0)
        }
        editor.commit()
    }

    fun isGuest(): Boolean = prefs.getBoolean(KEY_IS_GUEST, false)

    fun isLoggedIn(): Boolean {
        val isLoggedIn = prefs.getBoolean(KEY_IS_LOGGED_IN, false)
        val expiry = prefs.getLong(KEY_SESSION_EXPIRY, 0)
        val userId = prefs.getString(KEY_USER_ID, null)
        return isLoggedIn && !userId.isNullOrEmpty() && System.currentTimeMillis() < expiry
    }

    fun refreshSessionExpiry() {
        if (prefs.getBoolean(KEY_IS_LOGGED_IN, false)) {
            prefs.edit()
                .putLong(KEY_SESSION_EXPIRY, System.currentTimeMillis() + (30L * 24 * 60 * 60 * 1000))
                .commit()
        }
    }

    fun getUserId(): String? = prefs.getString(KEY_USER_ID, null)
    
    fun getUserName(): String = prefs.getString(KEY_USER_NAME, "User") ?: "User"
    
    fun getUserEmail(): String = prefs.getString(KEY_USER_EMAIL, "") ?: ""

    fun getGuestQuestionCount(): Int = prefs.getInt(KEY_GUEST_QUESTION_COUNT, 0)

    fun incrementGuestQuestionCount() {
        val current = getGuestQuestionCount()
        prefs.edit().putInt(KEY_GUEST_QUESTION_COUNT, current + 1).commit()
    }

    fun resetGuestQuestionCount() {
        prefs.edit().putInt(KEY_GUEST_QUESTION_COUNT, 0).commit()
    }

    // Local points management
    fun getUserPoints(): Int = prefs.getInt(KEY_USER_POINTS, 0)
    
    fun addPoints(points: Int) {
        val current = getUserPoints()
        prefs.edit().putInt(KEY_USER_POINTS, current + points).commit()
    }
    
    fun getQuestionsViewed(): Int = prefs.getInt(KEY_QUESTIONS_VIEWED, 0)
    
    fun incrementQuestionsViewed() {
        val current = getQuestionsViewed()
        prefs.edit().putInt(KEY_QUESTIONS_VIEWED, current + 1).commit()
    }
    
    fun getAnswersRevealed(): Int = prefs.getInt(KEY_ANSWERS_REVEALED, 0)
    
    fun incrementAnswersRevealed() {
        val current = getAnswersRevealed()
        prefs.edit().putInt(KEY_ANSWERS_REVEALED, current + 1).commit()
    }
    
    fun getTotalSwipes(): Int = prefs.getInt(KEY_TOTAL_SWIPES, 0)
    
    fun incrementTotalSwipes() {
        val current = getTotalSwipes()
        prefs.edit().putInt(KEY_TOTAL_SWIPES, current + 1).commit()
    }

    fun clearSession() {
        prefs.edit().clear().commit()
    }
    
    fun hasTutorialBeenShown(): Boolean = prefs.getBoolean(KEY_TUTORIAL_SHOWN, false)
    
    fun setTutorialShown() {
        prefs.edit().putBoolean(KEY_TUTORIAL_SHOWN, true).commit()
    }
}
