package com.chatc.app.core.database

import androidx.paging.PagingSource
import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Upsert
import kotlinx.coroutines.flow.Flow

@Dao
interface UserDao {
    @Query("SELECT * FROM users WHERE id = :id")
    fun observeUser(id: String): Flow<UserEntity?>

    @Query("SELECT * FROM users WHERE id = :id")
    suspend fun getUser(id: String): UserEntity?

    @Query("SELECT * FROM users WHERE id IN (:ids)")
    suspend fun getUsers(ids: List<String>): List<UserEntity>

    @Query("SELECT * FROM users WHERE id != :excludeId ORDER BY fullName LIMIT 200")
    suspend fun getAllExcept(excludeId: String): List<UserEntity>

    @Query("SELECT * FROM users")
    fun observeAll(): Flow<List<UserEntity>>

    @Upsert
    suspend fun upsert(user: UserEntity)

    @Upsert
    suspend fun upsertAll(users: List<UserEntity>)

    @Query("SELECT * FROM users WHERE username = :username LIMIT 1")
    suspend fun findByUsername(username: String): UserEntity?

    @Query(
        "SELECT * FROM users WHERE lower(username) LIKE '%' || lower(:query) || '%' " +
            "OR lower(fullName) LIKE '%' || lower(:query) || '%' " +
            "OR email = :query LIMIT 50"
    )
    suspend fun search(query: String): List<UserEntity>

    @Query(
        "SELECT * FROM users WHERE id != :excludeId AND (lower(username) LIKE '%' || lower(:query) || '%' " +
            "OR lower(fullName) LIKE '%' || lower(:query) || '%') LIMIT 50"
    )
    suspend fun searchExcluding(query: String, excludeId: String): List<UserEntity>

    @Query("SELECT * FROM users WHERE id = :id")
    suspend fun getById(id: String): UserEntity?

    @Query("DELETE FROM users WHERE id = :id")
    suspend fun delete(id: String)
}

@Dao
interface ChatDao {
    @Query("SELECT * FROM chats WHERE isArchived = 0 ORDER BY isPinned DESC, lastMessageAt DESC")
    fun observeActive(): Flow<List<ChatEntity>>

    @Query("SELECT * FROM chats WHERE isArchived = 1 ORDER BY lastMessageAt DESC")
    fun observeArchived(): Flow<List<ChatEntity>>

    @Query("SELECT * FROM chats WHERE id = :id")
    fun observeChat(id: String): Flow<ChatEntity?>

    @Query("SELECT * FROM chats WHERE id = :id")
    suspend fun getChat(id: String): ChatEntity?

    @Query("SELECT * FROM chats WHERE directKey = :directKey LIMIT 1")
    suspend fun findDirect(directKey: String): ChatEntity?

    @Query("SELECT * FROM chats WHERE type = 'GROUP' AND lower(title) LIKE '%' || lower(:query) || '%' LIMIT 30")
    suspend fun searchGroups(query: String): List<ChatEntity>

    @Query(
        "SELECT * FROM chats WHERE lower(COALESCE(title, '')) LIKE '%' || lower(:query) || '%' " +
            "OR lower(COALESCE(lastMessagePreview, '')) LIKE '%' || lower(:query) || '%' LIMIT 30"
    )
    suspend fun searchChats(query: String): List<ChatEntity>

    @Query("SELECT * FROM chats WHERE inviteCode = :code LIMIT 1")
    suspend fun findByInviteCode(code: String): ChatEntity?

    @Query("SELECT * FROM chats WHERE type = 'GROUP'")
    suspend fun getAllGroups(): List<ChatEntity>

    @Query("SELECT * FROM chats WHERE id IN (:ids)")
    suspend fun getChats(ids: List<String>): List<ChatEntity>

    @Upsert
    suspend fun upsert(chat: ChatEntity)

    @Upsert
    suspend fun upsertAll(chats: List<ChatEntity>)

    @Query("DELETE FROM chats WHERE id = :id")
    suspend fun delete(id: String)

    @Query("UPDATE chats SET unreadCount = 0 WHERE id = :id")
    suspend fun clearUnread(id: String)

    @Query("UPDATE chats SET unreadCount = unreadCount + 1 WHERE id = :id")
    suspend fun incrementUnread(id: String)

    @Query("UPDATE chats SET isPinned = :pinned WHERE id = :id")
    suspend fun setPinned(id: String, pinned: Boolean)

    @Query("UPDATE chats SET isArchived = :archived WHERE id = :id")
    suspend fun setArchived(id: String, archived: Boolean)

    @Query("UPDATE chats SET isMuted = :muted WHERE id = :id")
    suspend fun setMuted(id: String, muted: Boolean)

    @Query(
        "UPDATE chats SET lastMessageId = :messageId, lastMessagePreview = :preview, lastMessageAt = :timestamp, " +
            "lastMessageSenderId = :senderId, lastMessageType = :type WHERE id = :chatId"
    )
    suspend fun updateLastMessage(
        chatId: String,
        messageId: String,
        preview: String,
        timestamp: Long,
        senderId: String,
        type: String,
    )

    @Query("UPDATE chats SET typingUserIdsJson = :json, typingUpdatedAt = :now WHERE id = :chatId")
    suspend fun updateTyping(chatId: String, json: String, now: Long)

    @Query("UPDATE chats SET title = :title, description = :description, photoUrl = :photoUrl WHERE id = :chatId")
    suspend fun updateGroupInfo(chatId: String, title: String, description: String?, photoUrl: String?)

    @Query("UPDATE chats SET announcement = :announcement WHERE id = :chatId")
    suspend fun updateAnnouncement(chatId: String, announcement: String)

    @Query("UPDATE chats SET participantIdsJson = :participantsJson, adminIdsJson = :adminsJson WHERE id = :chatId")
    suspend fun updateParticipants(chatId: String, participantsJson: String, adminsJson: String)

    @Query("UPDATE chats SET inviteCode = :code WHERE id = :chatId")
    suspend fun updateInviteCode(chatId: String, code: String)
}

@Dao
interface MessageDao {
    @Query("SELECT * FROM messages WHERE chatId = :chatId AND isDeletedForMe = 0 ORDER BY timestamp DESC, id DESC")
    fun paged(chatId: String): PagingSource<Int, MessageEntity>

    @Query("SELECT * FROM messages WHERE id = :id")
    fun observe(id: String): Flow<MessageEntity?>

    @Query("SELECT * FROM messages WHERE id = :id")
    suspend fun get(id: String): MessageEntity?

    @Upsert
    suspend fun upsert(message: MessageEntity)

    @Upsert
    suspend fun upsertAll(messages: List<MessageEntity>)

    @Query("UPDATE messages SET status = :status WHERE id = :id")
    suspend fun setStatus(id: String, status: String)

    @Query("UPDATE messages SET status = :status, uploadProgress = :progress, mediaUrl = :mediaUrl WHERE id = :id")
    suspend fun setUploadState(id: String, status: String, progress: Int, mediaUrl: String?)

    @Query("UPDATE messages SET text = :text, isEdited = 1, editedAt = :editedAt WHERE id = :id")
    suspend fun edit(id: String, text: String, editedAt: Long)

    @Query("UPDATE messages SET isDeletedForMe = 1 WHERE id = :id")
    suspend fun deleteForMe(id: String)

    @Query(
        "UPDATE messages SET isDeletedForEveryone = 1, text = '', mediaUrl = NULL, localUri = NULL, " +
            "reactionsJson = '{}', replyPreview = NULL WHERE id = :id"
    )
    suspend fun deleteForEveryone(id: String)

    @Query("UPDATE messages SET reactionsJson = :json WHERE id = :id")
    suspend fun updateReactions(id: String, json: String)

    @Query("UPDATE messages SET isPinned = :pinned WHERE id = :id")
    suspend fun setPinned(id: String, pinned: Boolean)

    @Query("UPDATE messages SET isStarred = :starred WHERE id = :id")
    suspend fun setStarred(id: String, starred: Boolean)

    @Query("UPDATE messages SET readByJson = :json, status = :status WHERE id = :id")
    suspend fun updateReadState(id: String, json: String, status: String)

    @Query("UPDATE messages SET status = :status WHERE chatId = :chatId AND senderId = :senderId AND status != 'READ'")
    suspend fun updateStatusForSender(chatId: String, senderId: String, status: String)

    @Query("UPDATE messages SET status = 'READ' WHERE chatId = :chatId AND status != 'READ'")
    suspend fun markAllAsReadInChat(chatId: String)

    @Query("DELETE FROM messages WHERE chatId = :chatId")
    suspend fun clearChat(chatId: String)

    @Query("DELETE FROM messages WHERE id = :id")
    suspend fun delete(id: String)

    @Query("SELECT * FROM messages WHERE status IN ('PENDING', 'UPLOADING') AND chatId = :chatId ORDER BY timestamp ASC")
    suspend fun getPendingInChat(chatId: String): List<MessageEntity>

    @Query("SELECT * FROM messages WHERE status IN ('PENDING', 'UPLOADING') ORDER BY timestamp ASC")
    suspend fun getPendingAll(): List<MessageEntity>

    @Query("SELECT * FROM messages WHERE chatId = :chatId AND isDeletedForMe = 0 ORDER BY timestamp DESC LIMIT 1")
    suspend fun getLast(chatId: String): MessageEntity?

    @Query("SELECT * FROM messages WHERE chatId = :chatId AND senderId != :myId AND isDeletedForMe = 0 AND readByJson NOT LIKE '%\"' || :myId || '\"%'")
    suspend fun getUnreadIncoming(chatId: String, myId: String): List<MessageEntity>

    @Query("SELECT * FROM messages WHERE isDeletedForMe = 0 AND text LIKE '%' || :query || '%' ORDER BY timestamp DESC LIMIT 50")
    suspend fun searchAll(query: String): List<MessageEntity>

    @Query("SELECT * FROM messages WHERE chatId = :chatId AND isDeletedForMe = 0 AND text LIKE '%' || :query || '%' ORDER BY timestamp DESC LIMIT 50")
    suspend fun searchInChat(chatId: String, query: String): List<MessageEntity>

    @Query("SELECT * FROM messages WHERE chatId = :chatId AND isDeletedForMe = 0 AND type IN ('IMAGE','VIDEO','DOCUMENT') ORDER BY timestamp DESC")
    suspend fun getMedia(chatId: String): List<MessageEntity>
}

@Dao
interface CallDao {
    @Query("SELECT * FROM call_logs ORDER BY timestamp DESC LIMIT 200")
    fun observeAll(): Flow<List<CallLogEntity>>

    @Upsert
    suspend fun upsert(log: CallLogEntity)

    @Upsert
    suspend fun upsertAll(logs: List<CallLogEntity>)

    @Query("DELETE FROM call_logs")
    suspend fun clear()
}

@Dao
interface CommunityDao {
    @Query("SELECT * FROM communities ORDER BY name")
    fun observeAll(): Flow<List<CommunityEntity>>

    @Query("SELECT * FROM communities WHERE id = :id")
    fun observe(id: String): Flow<CommunityEntity?>

    @Query("SELECT * FROM communities WHERE id = :id")
    suspend fun get(id: String): CommunityEntity?

    @Query("SELECT * FROM communities WHERE lower(name) LIKE '%' || lower(:query) || '%' LIMIT 30")
    suspend fun search(query: String): List<CommunityEntity>

    @Upsert
    suspend fun upsert(community: CommunityEntity)

    @Upsert
    suspend fun upsertAll(communities: List<CommunityEntity>)

    @Query("DELETE FROM communities WHERE id = :id")
    suspend fun delete(id: String)
}

@Dao
interface UpdateDao {
    @Query("SELECT * FROM updates ORDER BY createdAt DESC")
    fun observeAll(): Flow<List<UpdateEntity>>

    @Query("SELECT * FROM updates WHERE expiresAt > :now ORDER BY createdAt DESC")
    fun observeActive(now: Long): Flow<List<UpdateEntity>>

    @Query("SELECT * FROM updates WHERE authorId = :authorId AND expiresAt > :now ORDER BY createdAt DESC")
    fun observeByAuthor(authorId: String, now: Long): Flow<List<UpdateEntity>>

    @Query("SELECT * FROM updates WHERE id = :id")
    fun observe(id: String): Flow<UpdateEntity?>

    @Query("SELECT * FROM updates WHERE id = :id")
    suspend fun get(id: String): UpdateEntity?

    @Upsert
    suspend fun upsert(update: UpdateEntity)

    @Upsert
    suspend fun upsertAll(updates: List<UpdateEntity>)

    @Query("DELETE FROM updates WHERE id = :id")
    suspend fun delete(id: String)

    @Query("DELETE FROM updates WHERE expiresAt <= :now")
    suspend fun pruneExpired(now: Long)

    @Query("UPDATE updates SET viewerIdsJson = :json WHERE id = :id")
    suspend fun updateViewers(id: String, json: String)

    @Query("UPDATE updates SET reactionsJson = :json WHERE id = :id")
    suspend fun updateReactions(id: String, json: String)
}

@Dao
interface ContactDao {
    @Query("SELECT * FROM contacts ORDER BY lower(name)")
    fun observeAll(): Flow<List<ContactEntity>>

    @Query("SELECT * FROM contacts WHERE userId = :userId")
    suspend fun get(userId: String): ContactEntity?

    @Upsert
    suspend fun upsert(contact: ContactEntity)

    @Upsert
    suspend fun upsertAll(contacts: List<ContactEntity>)

    @Query("DELETE FROM contacts WHERE userId = :userId")
    suspend fun delete(userId: String)
}

@Dao
interface BlockedUserDao {
    @Query("SELECT * FROM blocked_users ORDER BY blockedAt DESC")
    fun observeAll(): Flow<List<BlockedUserEntity>>

    @Upsert
    suspend fun upsert(blocked: BlockedUserEntity)

    @Query("DELETE FROM blocked_users WHERE userId = :userId")
    suspend fun delete(userId: String)

    @Query("SELECT COUNT(*) FROM blocked_users WHERE userId = :userId")
    suspend fun isBlocked(userId: String): Int

    @Query("SELECT userId FROM blocked_users")
    suspend fun getAllIds(): List<String>
}
