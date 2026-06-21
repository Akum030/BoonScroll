package com.aidhunik.boonscroll.domain.model

import androidx.compose.runtime.Stable

@Stable
data class Exam(
    val id: String,
    val name: String,
    val isAvailable: Boolean,
    val emoji: String,
    val isStarred: Boolean = false,
    val description: String = ""
) {
    companion object {
        val ALL_EXAMS = listOf(
            Exam(
                id = "upsc",
                name = "UPSC",
                isAvailable = true,
                emoji = "🏛️",
                isStarred = true,
                description = "Civil Services Examination"
            ),
            Exam(
                id = "ssc",
                name = "SSC",
                isAvailable = false,
                emoji = "📋",
                isStarred = false,
                description = "Staff Selection Commission"
            ),
            Exam(
                id = "neet",
                name = "NEET",
                isAvailable = false,
                emoji = "🩺",
                isStarred = false,
                description = "National Eligibility cum Entrance Test"
            ),
            Exam(
                id = "gate",
                name = "GATE",
                isAvailable = false,
                emoji = "⚙️",
                isStarred = false,
                description = "Graduate Aptitude Test in Engineering"
            ),
            Exam(
                id = "cat",
                name = "CAT",
                isAvailable = false,
                emoji = "📊",
                isStarred = false,
                description = "Common Admission Test"
            )
        )
    }
}
