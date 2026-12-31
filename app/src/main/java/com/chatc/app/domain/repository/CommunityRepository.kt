package com.chatc.app.domain.repository

import com.chatc.app.domain.model.Community
import kotlinx.coroutines.flow.Flow

interface CommunityRepository {
    fun observeCommunities(): Flow<List<Community>>
    fun observeCommunity(id: String): Flow<Community?>
    suspend fun getCommunity(id: String): Community?
    suspend fun searchCommunities(query: String): List<Community>

    suspend fun createCommunity(name: String, description: String, photoUri: String?): Result<String>
    suspend fun addGroup(communityId: String, chatId: String): Result<Unit>
    suspend fun removeGroup(communityId: String, chatId: String): Result<Unit>
    suspend fun createAnnouncementGroup(communityId: String): Result<String>
    suspend fun addMembers(communityId: String, userIds: List<String>): Result<Unit>
    suspend fun removeMember(communityId: String, userId: String): Result<Unit>
    suspend fun setAdmin(communityId: String, userId: String, isAdmin: Boolean): Result<Unit>
    suspend fun leaveCommunity(communityId: String): Result<Unit>
    suspend fun createInviteCode(communityId: String): Result<String>
}
