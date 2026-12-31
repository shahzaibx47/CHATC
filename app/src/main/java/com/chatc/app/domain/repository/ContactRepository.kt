package com.chatc.app.domain.repository

import com.chatc.app.domain.model.Contact
import com.chatc.app.domain.model.User
import kotlinx.coroutines.flow.Flow

interface ContactRepository {
    fun observeContacts(): Flow<List<Contact>>
    suspend fun addContact(userId: String, name: String? = null): Result<Unit>
    suspend fun removeContact(userId: String): Result<Unit>
    suspend fun isContact(userId: String): Boolean

    fun observeBlockedUsers(): Flow<List<User>>
    suspend fun blockUser(userId: String): Result<Unit>
    suspend fun unblockUser(userId: String): Result<Unit>
    suspend fun isBlocked(userId: String): Boolean
}
