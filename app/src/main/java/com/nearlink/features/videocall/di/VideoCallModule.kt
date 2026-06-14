package com.nearlink.features.videocall.di

import android.content.Context
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.storage.FirebaseStorage
import com.nearlink.features.videocall.data.datasource.AgoraRtcEngine
import com.nearlink.features.videocall.data.repository.VideoCallRepositoryImpl
import com.nearlink.features.videocall.domain.repository.VideoCallRepository
import com.nearlink.features.videocall.domain.usecase.*
import com.nearlink.features.videocall.utils.CallNotificationManager
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object VideoCallModule {

    @Provides @Singleton
    fun provideAgoraEngine(@ApplicationContext ctx: Context): AgoraRtcEngine =
        AgoraRtcEngine(ctx)

    @Provides @Singleton
    fun provideVideoCallRepository(
        firestore: FirebaseFirestore,
        storage: FirebaseStorage,
    ): VideoCallRepository = VideoCallRepositoryImpl(firestore, storage)

    @Provides @Singleton
    fun provideCallNotificationManager(@ApplicationContext ctx: Context) =
        CallNotificationManager(ctx)

    // ── Use cases ─────────────────────────────────────────────────────────
    @Provides fun provideInitiateCallUseCase(r: VideoCallRepository) = InitiateCallUseCase(r)
    @Provides fun provideAcceptCallUseCase(r: VideoCallRepository) = AcceptCallUseCase(r)
    @Provides fun provideRejectCallUseCase(r: VideoCallRepository) = RejectCallUseCase(r)
    @Provides fun provideEndCallUseCase(r: VideoCallRepository) = EndCallUseCase(r)
    @Provides fun provideObserveIncomingCallsUseCase(r: VideoCallRepository) = ObserveIncomingCallsUseCase(r)
    @Provides fun provideObserveCallStatusUseCase(r: VideoCallRepository) = ObserveCallStatusUseCase(r)
    @Provides fun provideSaveCallLogUseCase(r: VideoCallRepository) = SaveCallLogUseCase(r)
    @Provides fun provideObserveCallLogsUseCase(r: VideoCallRepository) = ObserveCallLogsUseCase(r)
    @Provides fun provideStartRecordingUseCase(r: VideoCallRepository) = StartRecordingUseCase(r)
    @Provides fun provideStopRecordingUseCase(r: VideoCallRepository) = StopRecordingUseCase(r)
}
