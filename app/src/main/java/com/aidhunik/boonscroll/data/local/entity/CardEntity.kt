package com.aidhunik.boonscroll.data.local.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey
import com.aidhunik.boonscroll.domain.model.CardType
import com.aidhunik.boonscroll.domain.model.ExamCard

@Entity(tableName = "cards")
data class CardEntity(
    @PrimaryKey val id: Long,
    @ColumnInfo(name = "exam") val exam: String,
    @ColumnInfo(name = "topic") val topic: String,
    @ColumnInfo(name = "card_type") val cardType: String,
    @ColumnInfo(name = "front") val front: String,
    @ColumnInfo(name = "back") val back: String,
    @ColumnInfo(name = "difficulty") val difficulty: Int,
    @ColumnInfo(name = "source") val source: String,
    @ColumnInfo(name = "cached_at") val cachedAt: Long = System.currentTimeMillis()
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

    companion object {
        fun fromDomain(card: ExamCard, cachedAt: Long = System.currentTimeMillis()): CardEntity =
            CardEntity(
                id = card.id,
                exam = card.exam,
                topic = card.topic,
                cardType = card.cardType.name,
                front = card.front,
                back = card.back,
                difficulty = card.difficulty,
                source = card.source,
                cachedAt = cachedAt
            )
    }
}
