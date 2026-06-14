package com.nearlink.features.profile.di

import android.content.Context
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.storage.FirebaseStorage
import com.nearlink.core.data.datasource.FirebaseStorageDataSource
import com.nearlink.features.profile.data.datasource.ProfileRemoteDataSource
import com.nearlink.features.profile.data.repository.ProfileRepositoryImpl
import com.nearlink.features.profile.domain.repository.ProfileRepository
import com.nearlink.core.utils.OnlineStatusManager
import com.nearlink.features.profile.utils.ProfileCache
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object ProfileDataModule {

    @Provides
    @Singleton
    fun provideProfileCache(): ProfileCache = ProfileCache()

    @Provides
    @Singleton
    fun provideProfileRemoteDataSource(
        firestore: FirebaseFirestore
    ): ProfileRemoteDataSource = ProfileRemoteDataSource(firestore)

    @Provides
    @Singleton
    fun provideProfileRepository(
        remoteDataSource: ProfileRemoteDataSource,
        storageDataSource: FirebaseStorageDataSource,
        cache: ProfileCache
    ): ProfileRepository = ProfileRepositoryImpl(remoteDataSource, storageDataSource, cache)

    @Provides
    @Singleton
    fun provideOnlineStatusManager(
        profileRepository: ProfileRepository,
        auth: FirebaseAuth
    ): OnlineStatusManager = OnlineStatusManager(profileRepository, auth)
}
