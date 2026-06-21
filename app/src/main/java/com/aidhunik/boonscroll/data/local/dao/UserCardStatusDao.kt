package com.aidhunik.boonscroll.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.aidhunik.boonscroll.data.local.entity.UserCardStatusEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface UserCardStatusDao {

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(status: UserCardStatusEntity)

    @Query("SELECT * FROM user_card_status WHERE cardId = :cardId")
    fun observe(cardId: Long): Flow<UserCardStatusEntity?>

    @Query("SELECT * FROM user_card_status WHERE cardId = :cardId")
    suspend fun get(cardId: Long): UserCardStatusEntity?

    @Query("SELECT * FROM user_card_status WHERE is_saved = 1 ORDER BY updated_at DESC")
    fun savedCards(): Flow<List<UserCardStatusEntity>>

    @Query("SELECT * FROM user_card_status WHERE is_known = 1 ORDER BY updated_at DESC")
    fun knownCards(): Flow<List<UserCardStatusEntity>>

    @Query("UPDATE user_card_status SET is_saved = :saved, updated_at = :ts WHERE cardId = :cardId")
    suspend fun setSaved(cardId: Long, saved: Boolean, ts: Long = System.currentTimeMillis())

    @Query("UPDATE user_card_status SET is_known = :known, updated_at = :ts WHERE cardId = :cardId")
    suspend fun setKnown(cardId: Long, known: Boolean, ts: Long = System.currentTimeMillis())
}
