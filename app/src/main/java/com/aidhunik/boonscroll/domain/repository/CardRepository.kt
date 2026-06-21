package com.aidhunik.boonscroll.domain.repository

import androidx.paging.PagingData
import com.aidhunik.boonscroll.domain.model.CardType
import com.aidhunik.boonscroll.domain.model.ExamCard
import com.aidhunik.boonscroll.domain.model.Topic
import kotlinx.coroutines.flow.Flow

interface CardRepository {
    fun getTopics(exam: String): Flow<List<Topic>>
    fun getFeedPaged(exam: String, topic: String, cardType: CardType): Flow<PagingData<ExamCard>>
    suspend fun refreshCards(exam: String, topic: String): Result<Unit>
    suspend fun setSaved(cardId: Long, saved: Boolean)
    suspend fun setKnown(cardId: Long, known: Boolean)
    fun observeCardStatus(cardId: Long): Flow<Pair<Boolean, Boolean>> // saved, known
}
