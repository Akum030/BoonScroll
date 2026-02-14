package com.upscmaster.app.data.model

data class User(
    val userId: String = "",
    val name: String = "",
    val email: String = "",
    val points: Int = 0,
    val isGuest: Boolean = false,
    val createdAt: Long = System.currentTimeMillis(),
    val lastActive: Long = System.currentTimeMillis()
)

data class UserStats(
    val totalQuestionsViewed: Int = 0,
    val totalAnswersRevealed: Int = 0,
    val totalSwipes: Int = 0,
    val topicsExplored: List<String> = emptyList()
)
