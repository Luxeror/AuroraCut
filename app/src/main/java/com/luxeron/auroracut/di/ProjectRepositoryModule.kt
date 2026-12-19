package com.luxeron.auroracut.di

import com.luxeron.auroracut.data.project.ProjectRepositoryImpl
import com.luxeron.auroracut.domain.project.ProjectRepository
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
abstract class ProjectRepositoryModule {
    @Binds
    @Singleton
    abstract fun bindProjectRepository(
        implementation: ProjectRepositoryImpl
    ): ProjectRepository
}
