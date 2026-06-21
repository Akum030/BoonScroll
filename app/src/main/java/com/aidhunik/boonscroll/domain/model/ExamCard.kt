package com.aidhunik.boonscroll.domain.model

import androidx.compose.runtime.Stable

@Stable
data class ExamCard(
    val id: Long,
    val exam: String,
    val topic: String,
    val cardType: CardType,
    val front: String,
    val back: String,
    val difficulty: Int, // 1-3
    val source: String   // "google_doc" | "generated"
)
