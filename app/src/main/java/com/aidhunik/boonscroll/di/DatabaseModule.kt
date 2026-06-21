package com.aidhunik.boonscroll.di

import android.content.Context
import androidx.room.Room
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import com.aidhunik.boonscroll.data.local.BoonScrollDatabase
import com.aidhunik.boonscroll.data.local.dao.CardDao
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
        ).build()

    @Provides
    @Singleton
    fun provideCardDao(database: BoonScrollDatabase): CardDao = database.cardDao()
}
