package com.aidhunik.boonscroll.data.local

import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.aidhunik.boonscroll.data.local.dao.CardDao
import com.aidhunik.boonscroll.data.local.dao.UserCardStatusDao
import com.aidhunik.boonscroll.data.local.entity.CardEntity
import com.aidhunik.boonscroll.data.local.entity.UserCardStatusEntity

@Database(
    entities = [CardEntity::class, UserCardStatusEntity::class],
    version = 2,
    exportSchema = true
)
abstract class BoonScrollDatabase : RoomDatabase() {
    abstract fun cardDao(): CardDao
    abstract fun userCardStatusDao(): UserCardStatusDao

    companion object {
        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS user_card_status (
                        cardId INTEGER NOT NULL PRIMARY KEY,
                        is_saved INTEGER NOT NULL DEFAULT 0,
                        is_known INTEGER NOT NULL DEFAULT 0,
                        updated_at INTEGER NOT NULL DEFAULT 0
                    )
                    """.trimIndent()
                )
            }
        }
    }
}
