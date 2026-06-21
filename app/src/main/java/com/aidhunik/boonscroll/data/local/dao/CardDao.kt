package com.aidhunik.boonscroll.data.local.dao

import androidx.paging.PagingSource
import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.aidhunik.boonscroll.data.local.entity.CardEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface CardDao {

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(cards: List<CardEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(card: CardEntity)

    @Query(
        """
        SELECT * FROM cards
        WHERE exam = :exam AND topic = :topic AND card_type = :cardType
        ORDER BY id ASC
        """
    )
    fun getCards(exam: String, topic: String, cardType: String): Flow<List<CardEntity>>

    @Query(
        """
        SELECT * FROM cards
        WHERE exam = :exam AND topic = :topic AND card_type = :cardType
        ORDER BY id ASC
        """
    )
    fun pagingSource(exam: String, topic: String, cardType: String): PagingSource<Int, CardEntity>

    @Query(
        """
        SELECT * FROM cards
        WHERE exam = :exam AND topic = :topic
        ORDER BY id ASC
        """
    )
    fun pagingSourceAllTypes(exam: String, topic: String): PagingSource<Int, CardEntity>

    @Query("DELETE FROM cards WHERE cached_at < :before")
    suspend fun deleteOldCards(before: Long)

    @Query("DELETE FROM cards WHERE exam = :exam AND topic = :topic AND card_type = :cardType")
    suspend fun deleteByTopicAndType(exam: String, topic: String, cardType: String)

    @Query("SELECT COUNT(*) FROM cards WHERE exam = :exam AND topic = :topic AND card_type = :cardType")
    suspend fun countCards(exam: String, topic: String, cardType: String): Int
}
