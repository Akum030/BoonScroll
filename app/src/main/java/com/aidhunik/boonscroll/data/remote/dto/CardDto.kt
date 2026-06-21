package com.aidhunik.boonscroll.data.remote.dto

import com.google.gson.annotations.SerializedName
import com.aidhunik.boonscroll.domain.model.CardType
import com.aidhunik.boonscroll.domain.model.ExamCard

data class CardDto(
    @SerializedName("id") val id: Long,
    @SerializedName("exam") val exam: String,
    @SerializedName("topic") val topic: String,
    @SerializedName("card_type") val cardType: String,
    @SerializedName("front") val front: String,
    @SerializedName("back") val back: String,
    @SerializedName("difficulty") val difficulty: Int,
    @SerializedName("source") val source: String
) {
    fun toDomain(): ExamCard = ExamCard(
        id = id,
        exam = exam,
        topic = topic,
        cardType = runCatching { CardType.valueOf(cardType.uppercase()) }.getOrDefault(CardType.FACT),
        front = front,
        back = back,
        difficulty = difficulty.coerceIn(1, 3),
        source = source
    )
}

data class TopicDto(
    @SerializedName("id") val id: String,
    @SerializedName("name") val name: String,
    @SerializedName("exam") val exam: String,
    @SerializedName("card_count") val cardCount: Int
)

data class FeedResponse(
    @SerializedName("cards") val cards: List<CardDto>,
    @SerializedName("has_more") val hasMore: Boolean,
    @SerializedName("next_page") val nextPage: Int? = null
)
