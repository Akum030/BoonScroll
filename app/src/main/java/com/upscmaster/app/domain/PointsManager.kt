package com.upscmaster.app.domain

import com.upscmaster.app.data.local.SessionManager
import com.upscmaster.app.data.repository.UserRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class PointsManager @Inject constructor(
    private val sessionManager: SessionManager,
    private val userRepository: UserRepository
) {
    companion object {
        const val POINTS_PER_SWIPE = 10
        const val POINTS_PER_ANSWER_REVEAL = 5
        const val BONUS_STREAK_5 = 25
        const val BONUS_STREAK_10 = 50
        const val BONUS_STREAK_25 = 100
        const val BONUS_NEW_TOPIC = 20
        
        // Achievement milestones
        val ACHIEVEMENT_MILESTONES = listOf(50, 100, 250, 500, 1000, 2500, 5000)
    }

    fun awardPointsForSwipe(): Int {
        var basePoints = POINTS_PER_SWIPE
        var bonusPoints = 0
        
        // Check for streak bonuses
        val currentSwipes = sessionManager.getTotalSwipes()
        val streakBonus = when {
            currentSwipes > 0 && currentSwipes % 25 == 0 -> BONUS_STREAK_25
            currentSwipes > 0 && currentSwipes % 10 == 0 -> BONUS_STREAK_10
            currentSwipes > 0 && currentSwipes % 5 == 0 -> BONUS_STREAK_5
            else -> 0
        }
        bonusPoints += streakBonus
        
        val totalPoints = basePoints + bonusPoints
        
        // Always save locally FIRST (reliable)
        sessionManager.addPoints(totalPoints)
        sessionManager.incrementTotalSwipes()
        
        // Then try to sync to Firebase (fire and forget)
        val userId = sessionManager.getUserId()
        if (!userId.isNullOrEmpty() && !sessionManager.isGuest()) {
            CoroutineScope(Dispatchers.IO).launch {
                try {
                    userRepository.addPoints(userId, totalPoints)
                    userRepository.incrementSwipe(userId)
                } catch (e: Exception) {
                    // Firebase failed - local storage has the data
                }
            }
        }
        
        return totalPoints
    }

    fun awardPointsForAnswerReveal() {
        // Always save locally FIRST (reliable)
        sessionManager.addPoints(POINTS_PER_ANSWER_REVEAL)
        sessionManager.incrementAnswersRevealed()
        
        // Then try to sync to Firebase (fire and forget)
        val userId = sessionManager.getUserId()
        if (!userId.isNullOrEmpty() && !sessionManager.isGuest()) {
            CoroutineScope(Dispatchers.IO).launch {
                try {
                    userRepository.addPoints(userId, POINTS_PER_ANSWER_REVEAL)
                    userRepository.incrementAnswerRevealed(userId)
                } catch (e: Exception) {
                    // Firebase failed - local storage has the data
                }
            }
        }
    }

    fun trackQuestionViewed(topic: String) {
        // Always save locally FIRST (reliable)
        sessionManager.incrementQuestionsViewed()
        
        // Then try to sync to Firebase (fire and forget)
        val userId = sessionManager.getUserId()
        if (!userId.isNullOrEmpty() && !sessionManager.isGuest()) {
            CoroutineScope(Dispatchers.IO).launch {
                try {
                    userRepository.incrementQuestionViewed(userId)
                    userRepository.addTopicExplored(userId, topic)
                } catch (e: Exception) {
                    // Firebase failed - local storage has the data
                }
            }
        }
    }
    
    // Get local points (reliable source)
    fun getLocalPoints(): Int = sessionManager.getUserPoints()
    
    fun getLocalQuestionsViewed(): Int = sessionManager.getQuestionsViewed()
    
    fun getLocalAnswersRevealed(): Int = sessionManager.getAnswersRevealed()
    
    fun getLocalTotalSwipes(): Int = sessionManager.getTotalSwipes()
    
    fun checkAchievements(): List<String> {
        val currentPoints = sessionManager.getUserPoints()
        val achievements = mutableListOf<String>()
        
        // Check for milestone achievements
        for (milestone in ACHIEVEMENT_MILESTONES) {
            if (currentPoints >= milestone) {
                val prevPoints = currentPoints - (currentPoints % milestone)
                if (prevPoints < milestone) {
                    achievements.add("🏆 ${milestone} Points Achievement!")
                }
            }
        }
        
        // Check for streak achievements
        val totalSwipes = sessionManager.getTotalSwipes()
        when {
            totalSwipes == 25 -> achievements.add("🔥 25 Swipe Streak!")
            totalSwipes == 50 -> achievements.add("⚡ 50 Swipe Streak!")
            totalSwipes == 100 -> achievements.add("💯 Century Completed!")
        }
        
        // Check question viewing achievements
        val questionsViewed = sessionManager.getQuestionsViewed()
        when {
            questionsViewed == 10 -> achievements.add("📚 First 10 Questions!")
            questionsViewed == 50 -> achievements.add("🎯 50 Questions Mastered!")
            questionsViewed == 100 -> achievements.add("🧠 Knowledge Seeker!")
        }
        
        return achievements
    }
}
