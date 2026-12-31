package com.chatc.app.data.remote.api

import com.chatc.app.core.database.BlockedUserDao
import com.chatc.app.core.database.BlockedUserEntity
import com.chatc.app.core.database.ContactDao
import com.chatc.app.core.database.UserDao
import com.chatc.app.core.network.AddContactRequest
import com.chatc.app.core.network.ChatcApi
import com.chatc.app.data.mapper.toDomain
import com.chatc.app.data.mapper.toEntity
import com.chatc.app.domain.model.Contact
import com.chatc.app.domain.model.User
import com.chatc.app.domain.repository.ContactRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class ApiContactRepository @Inject constructor(
    private val api: ChatcApi,
    private val contactDao: ContactDao,
    private val blockedUserDao: BlockedUserDao,
    private val userDao: UserDao,
) : ContactRepository {

    override fun observeContacts(): Flow<List<Contact>> =
        contactDao.observeAll().map { entities -> entities.map { it.toDomain() } }

    override suspend fun addContact(userId: String, name: String?): Result<Unit> = runCatching {
        val contactDto = api.addContact(AddContactRequest(userId = userId, name = name))
        contactDao.upsert(contactDto.toEntity())
    }

    override suspend fun removeContact(userId: String): Result<Unit> = runCatching {
        api.removeContact(userId)
        contactDao.delete(userId)
    }

    override suspend fun isContact(userId: String): Boolean = runCatching {
        val local = contactDao.get(userId) != null
        if (local) return true
        api.isContact(userId).isContact
    }.getOrDefault(false)

    override fun observeBlockedUsers(): Flow<List<User>> =
        blockedUserDao.observeAll().map { entities ->
            val ids = entities.map { it.userId }
            userDao.getUsers(ids).map { it.toDomain() }
        }

    override suspend fun blockUser(userId: String): Result<Unit> = runCatching {
        api.blockUser(userId)
        blockedUserDao.upsert(BlockedUserEntity(userId = userId, blockedAt = System.currentTimeMillis()))
    }

    override suspend fun unblockUser(userId: String): Result<Unit> = runCatching {
        api.unblockUser(userId)
        blockedUserDao.delete(userId)
    }

    override suspend fun isBlocked(userId: String): Boolean = runCatching {
        val local = blockedUserDao.isBlocked(userId) > 0
        if (local) return true
        api.isBlocked(userId).isBlocked
    }.getOrDefault(false)
}
