package com.aidhunik.boonscroll.data.repository

import androidx.paging.ExperimentalPagingApi
import androidx.paging.LoadType
import androidx.paging.PagingState
import androidx.paging.RemoteMediator
import com.aidhunik.boonscroll.data.local.dao.CardDao
import com.aidhunik.boonscroll.data.local.entity.CardEntity
import com.aidhunik.boonscroll.data.remote.BoonScrollApiService

@OptIn(ExperimentalPagingApi::class)
class CardRemoteMediator(
    private val exam: String,
    private val topic: String,
    private val cardType: String,
    private val apiService: BoonScrollApiService,
    private val cardDao: CardDao
) : RemoteMediator<Int, CardEntity>() {

    private var currentPage = 0

    override suspend fun initialize(): InitializeAction {
        val count = if (cardType == "RANDOM") {
            cardDao.countCards(exam, topic, "FACT") +
            cardDao.countCards(exam, topic, "NUMBER") +
            cardDao.countCards(exam, topic, "MNEMONIC")
        } else {
            cardDao.countCards(exam, topic, cardType)
        }
        return if (count > 0) InitializeAction.SKIP_INITIAL_REFRESH
        else InitializeAction.LAUNCH_INITIAL_REFRESH
    }

    override suspend fun load(
        loadType: LoadType,
        state: PagingState<Int, CardEntity>
    ): MediatorResult {
        val page = when (loadType) {
            LoadType.REFRESH -> { currentPage = 0; 0 }
            LoadType.PREPEND -> return MediatorResult.Success(endOfPaginationReached = true)
            LoadType.APPEND -> {
                val lastItem = state.lastItemOrNull()
                    ?: return MediatorResult.Success(endOfPaginationReached = false)
                currentPage + 1
            }
        }

        return try {
            val response = apiService.getFeed(
                exam = exam,
                topic = topic,
                type = cardType,
                page = page,
                size = state.config.pageSize
            )

            val cachedAt = System.currentTimeMillis()
            val entities = response.cards.map { dto ->
                CardEntity.fromDomain(dto.toDomain(), cachedAt)
            }

            if (loadType == LoadType.REFRESH) {
                cardDao.deleteByTopicAndType(exam, topic, cardType)
            }

            cardDao.insertAll(entities)
            currentPage = page
            MediatorResult.Success(endOfPaginationReached = !response.hasMore)

        } catch (e: Exception) {
            // Backend not available — seed from bundled sample data
            val sampleCards = SampleUPSCData.getCards(exam, topic, cardType)
            if (sampleCards.isNotEmpty() && loadType == LoadType.REFRESH) {
                cardDao.insertAll(sampleCards)
                MediatorResult.Success(endOfPaginationReached = true)
            } else if (loadType == LoadType.REFRESH) {
                // No sample data for this combination — show empty state gracefully
                MediatorResult.Success(endOfPaginationReached = true)
            } else {
                MediatorResult.Success(endOfPaginationReached = true)
            }
        }
    }
}
