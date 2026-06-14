package com.nearlink.features.nearby.di

import android.content.Context
import com.google.android.gms.location.FusedLocationProviderClient
import com.google.android.gms.location.LocationServices
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.nearlink.features.nearby.data.datasource.LocationRemoteDataSource
import com.nearlink.features.nearby.data.datasource.NearbyFirestoreDataSource
import com.nearlink.features.nearby.data.repository.NearbyRepositoryImpl
import com.nearlink.features.nearby.domain.repository.NearbyRepository
import com.nearlink.features.nearby.domain.usecase.*
import dagger.Binds
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object LocationModule {

    @Provides
    @Singleton
    fun provideFusedLocationClient(
        @ApplicationContext context: Context
    ): FusedLocationProviderClient = LocationServices.getFusedLocationProviderClient(context)

    @Provides
    @Singleton
    fun provideLocationRemoteDataSource(
        @ApplicationContext context: Context,
        fusedLocationClient: FusedLocationProviderClient,
        firestore: FirebaseFirestore,
        auth: FirebaseAuth
    ): LocationRemoteDataSource = LocationRemoteDataSource(context, fusedLocationClient, firestore, auth)

    @Provides
    @Singleton
    fun provideNearbyFirestoreDataSource(
        firestore: FirebaseFirestore,
        auth: FirebaseAuth
    ): NearbyFirestoreDataSource = NearbyFirestoreDataSource(firestore, auth)

    @Provides
    @Singleton
    fun provideNearbyRepositoryImpl(
        locationDataSource: LocationRemoteDataSource,
        firestoreDataSource: NearbyFirestoreDataSource,
        auth: FirebaseAuth
    ): NearbyRepositoryImpl = NearbyRepositoryImpl(locationDataSource, firestoreDataSource, auth)
}

@Module
@InstallIn(SingletonComponent::class)
abstract class NearbyRepositoryModule {

    @Binds
    @Singleton
    abstract fun bindNearbyRepository(impl: NearbyRepositoryImpl): NearbyRepository
}

@Module
@InstallIn(SingletonComponent::class)
object NearbyUseCaseModule {

    @Provides
    fun provideUpdateLocationUseCase(repo: NearbyRepository) = UpdateLocationUseCase(repo)

    @Provides
    fun provideGetNearbyUsersUseCase(repo: NearbyRepository) = GetNearbyUsersUseCase(repo)

    @Provides
    fun provideToggleVisibilityUseCase(repo: NearbyRepository) = ToggleVisibilityUseCase(repo)

    @Provides
    fun provideRadiusFilterUseCase(repo: NearbyRepository) = RadiusFilterUseCase(repo)

    @Provides
    fun provideGeoHashUseCase() = GeoHashUseCase()

    @Provides
    fun provideDistanceCalculationUseCase() = DistanceCalculationUseCase()

    @Provides
    fun provideSendFriendRequestUseCase(repo: NearbyRepository) = SendFriendRequestUseCase(repo)

    @Provides
    fun provideBlockNearbyUserUseCase(repo: NearbyRepository) = BlockNearbyUserUseCase(repo)

    @Provides
    fun provideGetDiscoveryPreferencesUseCase(repo: NearbyRepository) = GetDiscoveryPreferencesUseCase(repo)

    @Provides
    fun provideUpdateDiscoveryPreferencesUseCase(repo: NearbyRepository) = UpdateDiscoveryPreferencesUseCase(repo)

    @Provides
    fun provideGetNearbyUserDetailUseCase(repo: NearbyRepository) = GetNearbyUserDetailUseCase(repo)

    @Provides
    fun provideObserveOnlinePresenceUseCase(repo: NearbyRepository) = ObserveOnlinePresenceUseCase(repo)
}
