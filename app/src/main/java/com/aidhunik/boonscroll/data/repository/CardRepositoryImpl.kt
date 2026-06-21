package com.aidhunik.boonscroll.data.repository

import androidx.paging.ExperimentalPagingApi
import androidx.paging.Pager
import androidx.paging.PagingConfig
import androidx.paging.PagingData
import androidx.paging.map
import com.aidhunik.boonscroll.data.local.BoonScrollDatabase
import com.aidhunik.boonscroll.data.local.dao.CardDao
import com.aidhunik.boonscroll.data.local.dao.UserCardStatusDao
import com.aidhunik.boonscroll.data.local.entity.CardEntity
import com.aidhunik.boonscroll.data.local.entity.UserCardStatusEntity
import com.aidhunik.boonscroll.data.remote.BoonScrollApiService
import com.aidhunik.boonscroll.domain.model.CardType
import com.aidhunik.boonscroll.domain.model.ExamCard
import com.aidhunik.boonscroll.domain.model.Topic
import com.aidhunik.boonscroll.domain.repository.CardRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject

@OptIn(ExperimentalPagingApi::class)
class CardRepositoryImpl @Inject constructor(
    private val apiService: BoonScrollApiService,
    private val cardDao: CardDao,
    private val userCardStatusDao: UserCardStatusDao,
    private val database: BoonScrollDatabase
) : CardRepository {

    override fun getTopics(exam: String): Flow<List<Topic>> = flow {
        if (exam.lowercase() == "upsc") emit(Topic.UPSC_TOPICS)
        runCatching {
            val remote = apiService.getTopics(exam)
            emit(remote.map { dto -> Topic(id = dto.id, name = dto.name, exam = dto.exam, cardCount = dto.cardCount) })
        }
    }

    override fun getFeedPaged(
        exam: String,
        topic: String,
        cardType: CardType
    ): Flow<PagingData<ExamCard>> {
        val typeString = if (cardType == CardType.RANDOM) "RANDOM" else cardType.name
        return Pager(
            config = PagingConfig(pageSize = 20, enablePlaceholders = false, prefetchDistance = 5),
            remoteMediator = CardRemoteMediator(
                exam = exam, topic = topic, cardType = typeString,
                apiService = apiService, cardDao = cardDao
            ),
            pagingSourceFactory = {
                if (cardType == CardType.RANDOM) cardDao.pagingSourceAllTypes(exam, topic)
                else cardDao.pagingSource(exam, topic, typeString)
            }
        ).flow.map { pagingData -> pagingData.map { it.toDomain() } }
    }

    override suspend fun refreshCards(exam: String, topic: String): Result<Unit> =
        runCatching {
            val response = apiService.getFeed(exam = exam, topic = topic, type = "RANDOM", page = 0)
            val cachedAt = System.currentTimeMillis()
            cardDao.insertAll(response.cards.map { CardEntity.fromDomain(it.toDomain(), cachedAt) })
        }

    override suspend fun setSaved(cardId: Long, saved: Boolean) {
        val existing = userCardStatusDao.get(cardId)
        if (existing == null) {
            userCardStatusDao.upsert(UserCardStatusEntity(cardId = cardId, isSaved = saved))
        } else {
            userCardStatusDao.setSaved(cardId, saved)
        }
    }

    override suspend fun setKnown(cardId: Long, known: Boolean) {
        val existing = userCardStatusDao.get(cardId)
        if (existing == null) {
            userCardStatusDao.upsert(UserCardStatusEntity(cardId = cardId, isKnown = known))
        } else {
            userCardStatusDao.setKnown(cardId, known)
        }
    }

    override fun observeCardStatus(cardId: Long): Flow<Pair<Boolean, Boolean>> =
        userCardStatusDao.observe(cardId).map { entity ->
            Pair(entity?.isSaved ?: false, entity?.isKnown ?: false)
        }
}
