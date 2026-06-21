package com.aidhunik.boonscroll.data.local

import androidx.room.Database
import androidx.room.RoomDatabase
import com.aidhunik.boonscroll.data.local.dao.CardDao
import com.aidhunik.boonscroll.data.local.entity.CardEntity

@Database(
    entities = [CardEntity::class],
    version = 1,
    exportSchema = true
)
abstract class BoonScrollDatabase : RoomDatabase() {
    abstract fun cardDao(): CardDao
}
