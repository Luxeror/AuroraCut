package com.luxeron.auroracut.di

import android.content.Context
import androidx.room.Room
import com.luxeron.auroracut.data.local.AuroraDatabase
import com.luxeron.auroracut.data.local.ProjectDao
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object StorageModule {
    @Provides
    @Singleton
    fun provideAuroraDatabase(
        @ApplicationContext context: Context
    ): AuroraDatabase = Room.databaseBuilder(
        context,
        AuroraDatabase::class.java,
        "auroracut.db"
    ).build()

    @Provides
    fun provideProjectDao(database: AuroraDatabase): ProjectDao = database.projectDao()
}
