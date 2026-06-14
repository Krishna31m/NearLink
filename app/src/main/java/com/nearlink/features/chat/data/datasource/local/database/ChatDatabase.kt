package com.nearlink.features.chat.data.datasource.local.database

import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import com.nearlink.features.chat.data.datasource.local.dao.ChatDao
import com.nearlink.features.chat.data.datasource.local.dao.MessageDao
import com.nearlink.features.chat.data.datasource.local.dao.PendingMessageDao
import com.nearlink.features.chat.data.datasource.local.entity.ChatEntity
import com.nearlink.features.chat.data.datasource.local.entity.Converters
import com.nearlink.features.chat.data.datasource.local.entity.MessageEntity
import com.nearlink.features.chat.data.datasource.local.entity.PendingMessageEntity

@Database(
    entities = [MessageEntity::class, ChatEntity::class, PendingMessageEntity::class],
    version = 1,
    exportSchema = false
)
@TypeConverters(Converters::class)
abstract class ChatDatabase : RoomDatabase() {
    abstract fun messageDao(): MessageDao
    abstract fun chatDao(): ChatDao
    abstract fun pendingMessageDao(): PendingMessageDao
}
