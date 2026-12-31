package com.chatc.app.core.database

import androidx.room.Database
import androidx.room.RoomDatabase

@Database(
    entities = [
        UserEntity::class,
        ChatEntity::class,
        MessageEntity::class,
        CallLogEntity::class,
        CommunityEntity::class,
        UpdateEntity::class,
        ContactEntity::class,
        BlockedUserEntity::class,
    ],
    version = 2,
    exportSchema = false,
)
abstract class ChatcDatabase : RoomDatabase() {
    abstract fun userDao(): UserDao
    abstract fun chatDao(): ChatDao
    abstract fun messageDao(): MessageDao
    abstract fun callDao(): CallDao
    abstract fun communityDao(): CommunityDao
    abstract fun updateDao(): UpdateDao
    abstract fun contactDao(): ContactDao
    abstract fun blockedUserDao(): BlockedUserDao

    companion object {
        const val NAME = "chatc.db"
    }
}
