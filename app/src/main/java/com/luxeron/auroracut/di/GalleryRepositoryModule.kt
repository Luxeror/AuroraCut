package com.luxeron.auroracut.di

import com.luxeron.auroracut.data.media.MediaStoreGalleryRepository
import com.luxeron.auroracut.domain.media.GalleryRepository
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
abstract class GalleryRepositoryModule {
    @Binds
    @Singleton
    abstract fun bindGalleryRepository(
        implementation: MediaStoreGalleryRepository
    ): GalleryRepository
}
