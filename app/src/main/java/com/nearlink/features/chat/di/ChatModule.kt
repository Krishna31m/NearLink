package com.nearlink.features.chat.di

import android.content.Context
import androidx.room.Room
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.storage.FirebaseStorage
import com.nearlink.features.chat.data.datasource.local.ChatLocalDataSource
import com.nearlink.features.chat.data.datasource.local.dao.ChatDao
import com.nearlink.features.chat.data.datasource.local.dao.MessageDao
import com.nearlink.features.chat.data.datasource.local.dao.PendingMessageDao
import com.nearlink.features.chat.data.datasource.local.database.ChatDatabase
import com.nearlink.features.chat.data.datasource.remote.ChatRemoteDataSource
import com.nearlink.features.chat.data.repository.MessageRepositoryImpl
import com.nearlink.features.chat.domain.repository.MessageRepository
import dagger.Binds
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object ChatDatabaseModule {

    @Provides
    @Singleton
    fun provideChatDatabase(@ApplicationContext context: Context): ChatDatabase =
        Room.databaseBuilder(context, ChatDatabase::class.java, "nearlink_chat_db")
            .fallbackToDestructiveMigration()
            .build()

    @Provides
    fun provideMessageDao(db: ChatDatabase): MessageDao = db.messageDao()

    @Provides
    fun provideChatDao(db: ChatDatabase): ChatDao = db.chatDao()

    @Provides
    fun providePendingMessageDao(db: ChatDatabase): PendingMessageDao = db.pendingMessageDao()
}

@Module
@InstallIn(SingletonComponent::class)
object ChatDataSourceModule {

    @Provides
    @Singleton
    fun provideChatRemoteDataSource(
        firestore: FirebaseFirestore,
        storage: FirebaseStorage
    ): ChatRemoteDataSource = ChatRemoteDataSource(firestore, storage)

    @Provides
    @Singleton
    fun provideChatLocalDataSource(
        messageDao: MessageDao,
        chatDao: ChatDao,
        pendingMessageDao: PendingMessageDao
    ): ChatLocalDataSource = ChatLocalDataSource(messageDao, chatDao, pendingMessageDao)
}

@Module
@InstallIn(SingletonComponent::class)
abstract class ChatRepositoryModule {

    @Binds
    @Singleton
    abstract fun bindMessageRepository(impl: MessageRepositoryImpl): MessageRepository
}
