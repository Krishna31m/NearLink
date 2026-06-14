package com.nearlink.core.data.local.database

import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import com.nearlink.core.data.local.dao.*
import com.nearlink.core.data.local.entity.*

@Database(
    entities = [
        UserEntity::class,
        ChatEntity::class,
        MessageEntity::class,
        NotificationEntity::class,
        CallHistoryEntity::class,
        PostEntity::class,
    ],
    version = 1,
    exportSchema = false,
)
@TypeConverters(RoomTypeConverters::class)
abstract class NearLinkDatabase : RoomDatabase() {
    abstract fun userDao(): UserDao
    abstract fun chatDao(): ChatDao
    abstract fun messageDao(): MessageDao
    abstract fun notificationDao(): NotificationDao
    abstract fun callHistoryDao(): CallHistoryDao
    abstract fun postDao(): PostDao
}
