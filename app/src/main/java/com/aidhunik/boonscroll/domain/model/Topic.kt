package com.aidhunik.boonscroll.domain.model

import androidx.compose.runtime.Stable

@Stable
data class Topic(
    val id: String,
    val name: String,
    val exam: String,
    val cardCount: Int
) {
    companion object {
        val UPSC_TOPICS = listOf(
            Topic(id = "history", name = "History", exam = "upsc", cardCount = 0),
            Topic(id = "polity", name = "Polity", exam = "upsc", cardCount = 0),
            Topic(id = "geography", name = "Geography", exam = "upsc", cardCount = 0),
            Topic(id = "economy", name = "Economy", exam = "upsc", cardCount = 0),
            Topic(id = "art", name = "Art & Culture", exam = "upsc", cardCount = 0),
            Topic(id = "environment", name = "Environment", exam = "upsc", cardCount = 0),
            Topic(id = "science", name = "Science & Tech", exam = "upsc", cardCount = 0)
        )
    }
}
