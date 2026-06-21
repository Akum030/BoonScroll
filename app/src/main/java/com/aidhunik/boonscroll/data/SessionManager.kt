package com.aidhunik.boonscroll.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import javax.inject.Inject
import javax.inject.Singleton

private val Context.sessionDataStore: DataStore<Preferences> by preferencesDataStore(name = "boonscroll_session")

@Singleton
class SessionManager @Inject constructor(
    @ApplicationContext private val context: Context
) {
    companion object {
        const val FREE_SWIPE_LIMIT = 10
        private val KEY_SWIPE_DATE = stringPreferencesKey("swipe_date")
        private val KEY_SWIPE_COUNT = intPreferencesKey("swipe_count")
        private val KEY_USER_ID = stringPreferencesKey("user_id")
        private val KEY_USER_PHONE = stringPreferencesKey("user_phone")
        private val KEY_USER_NAME = stringPreferencesKey("user_name")
        private val KEY_STREAK_LAST_DATE = stringPreferencesKey("streak_last_date")
        private val KEY_STREAK_COUNT = intPreferencesKey("streak_count")
        private val KEY_TOTAL_CARDS_SEEN = longPreferencesKey("total_cards_seen")
        private val fmt = DateTimeFormatter.ISO_LOCAL_DATE
    }

    val userId: Flow<String?> = context.sessionDataStore.data.map { prefs ->
        prefs[KEY_USER_ID]?.takeIf { it.isNotBlank() }
    }

    val userName: Flow<String?> = context.sessionDataStore.data.map { prefs ->
        prefs[KEY_USER_NAME]?.takeIf { it.isNotBlank() }
    }

    val isLoggedIn: Flow<Boolean> = context.sessionDataStore.data.map { prefs ->
        !prefs[KEY_USER_ID].isNullOrBlank()
    }

    val swipesToday: Flow<Int> = context.sessionDataStore.data.map { prefs ->
        val storedDate = prefs[KEY_SWIPE_DATE] ?: ""
        val today = LocalDate.now().format(fmt)
        if (storedDate == today) prefs[KEY_SWIPE_COUNT] ?: 0 else 0
    }

    val showLoginGate: Flow<Boolean> = context.sessionDataStore.data.map { prefs ->
        if (!prefs[KEY_USER_ID].isNullOrBlank()) return@map false
        val today = LocalDate.now().format(fmt)
        val count = if (prefs[KEY_SWIPE_DATE] == today) prefs[KEY_SWIPE_COUNT] ?: 0 else 0
        count >= FREE_SWIPE_LIMIT
    }

    val streakDays: Flow<Int> = context.sessionDataStore.data.map { prefs ->
        prefs[KEY_STREAK_COUNT] ?: 0
    }

    val totalCardsSeen: Flow<Long> = context.sessionDataStore.data.map { prefs ->
        prefs[KEY_TOTAL_CARDS_SEEN] ?: 0L
    }

    suspend fun recordSwipe() {
        val today = LocalDate.now().format(fmt)
        context.sessionDataStore.edit { prefs ->
            val storedDate = prefs[KEY_SWIPE_DATE] ?: ""
            if (storedDate != today) {
                prefs[KEY_SWIPE_DATE] = today
                prefs[KEY_SWIPE_COUNT] = 1
                // Update streak
                val lastStreakDate = prefs[KEY_STREAK_LAST_DATE]
                val yesterday = LocalDate.now().minusDays(1).format(fmt)
                prefs[KEY_STREAK_LAST_DATE] = today
                prefs[KEY_STREAK_COUNT] = if (lastStreakDate == yesterday)
                    (prefs[KEY_STREAK_COUNT] ?: 0) + 1 else 1
            } else {
                prefs[KEY_SWIPE_COUNT] = (prefs[KEY_SWIPE_COUNT] ?: 0) + 1
            }
            prefs[KEY_TOTAL_CARDS_SEEN] = (prefs[KEY_TOTAL_CARDS_SEEN] ?: 0L) + 1L
        }
    }

    suspend fun saveUser(uid: String, phone: String = "", name: String = "") {
        context.sessionDataStore.edit { prefs ->
            prefs[KEY_USER_ID] = uid
            prefs[KEY_USER_PHONE] = phone
            prefs[KEY_USER_NAME] = name
        }
    }

    suspend fun clearUser() {
        context.sessionDataStore.edit { prefs ->
            prefs.remove(KEY_USER_ID)
            prefs.remove(KEY_USER_PHONE)
            prefs.remove(KEY_USER_NAME)
        }
    }
}
