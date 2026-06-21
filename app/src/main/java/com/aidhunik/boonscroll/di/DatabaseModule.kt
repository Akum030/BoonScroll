package com.aidhunik.boonscroll.di

import android.content.Context
import androidx.room.Room
import com.aidhunik.boonscroll.data.local.BoonScrollDatabase
import com.aidhunik.boonscroll.data.local.dao.CardDao
import com.aidhunik.boonscroll.data.local.dao.UserCardStatusDao
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object DatabaseModule {

    @Provides
    @Singleton
    fun provideBoonScrollDatabase(
        @ApplicationContext context: Context
    ): BoonScrollDatabase =
        Room.databaseBuilder(
            context,
            BoonScrollDatabase::class.java,
            "boonscroll.db"
        )
            .addMigrations(BoonScrollDatabase.MIGRATION_1_2)
            .build()

    @Provides
    @Singleton
    fun provideCardDao(database: BoonScrollDatabase): CardDao = database.cardDao()

    @Provides
    @Singleton
    fun provideUserCardStatusDao(database: BoonScrollDatabase): UserCardStatusDao =
        database.userCardStatusDao()
}
