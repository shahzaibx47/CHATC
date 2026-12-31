package com.chatc.app.data.remote.api

import com.chatc.app.core.database.CommunityDao
import com.chatc.app.core.network.AddCommunityGroupRequest
import com.chatc.app.core.network.AddCommunityMembersRequest
import com.chatc.app.core.network.ChatcApi
import com.chatc.app.core.network.CreateCommunityRequest
import com.chatc.app.core.network.SetAdminRequest
import com.chatc.app.data.mapper.toDomain
import com.chatc.app.data.mapper.toEntity
import com.chatc.app.domain.model.Community
import com.chatc.app.domain.repository.CommunityRepository
import com.chatc.app.domain.repository.StorageRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class ApiCommunityRepository @Inject constructor(
    private val api: ChatcApi,
    private val communityDao: CommunityDao,
    private val storageRepository: StorageRepository,
) : CommunityRepository {

    override fun observeCommunities(): Flow<List<Community>> =
        communityDao.observeAll().map { entities -> entities.map { it.toDomain() } }

    override fun observeCommunity(id: String): Flow<Community?> =
        communityDao.observe(id).map { it?.toDomain() }

    override suspend fun getCommunity(id: String): Community? {
        val local = communityDao.get(id)?.toDomain()
        return runCatching {
            val remote = api.getCommunity(id).toDomain()
            communityDao.upsert(remote.toEntity())
            remote
        }.getOrDefault(local)
    }

    override suspend fun searchCommunities(query: String): List<Community> {
        val clean = query.trim()
        if (clean.isBlank()) return emptyList()
        return runCatching {
            val remote = api.searchCommunities(clean).map { it.toDomain() }
            communityDao.upsertAll(remote.map { it.toEntity() })
            remote
        }.getOrElse {
            communityDao.search(clean).map { it.toDomain() }
        }
    }

    override suspend fun createCommunity(
        name: String,
        description: String,
        photoUri: String?,
    ): Result<String> = runCatching {
        var photoUrl: String? = null
        if (photoUri != null) {
            photoUrl = storageRepository.upload(
                path = "communities/${System.currentTimeMillis()}.jpg",
                localUri = photoUri,
            ).getOrNull()
        }
        val request = CreateCommunityRequest(name = name, description = description, photoUrl = photoUrl)
        val community = api.createCommunity(request).toDomain()
        communityDao.upsert(community.toEntity())
        community.id
    }

    override suspend fun addGroup(communityId: String, chatId: String): Result<Unit> = runCatching {
        val updated = api.addCommunityGroup(communityId, AddCommunityGroupRequest(chatId)).toDomain()
        communityDao.upsert(updated.toEntity())
    }

    override suspend fun removeGroup(communityId: String, chatId: String): Result<Unit> = runCatching {
        val updated = api.removeCommunityGroup(communityId, chatId).toDomain()
        communityDao.upsert(updated.toEntity())
    }

    override suspend fun createAnnouncementGroup(communityId: String): Result<String> = runCatching {
        val updated = api.createCommunityAnnouncementGroup(communityId).toDomain()
        communityDao.upsert(updated.toEntity())
        updated.announcementGroupId ?: error("Failed to create announcement group")
    }

    override suspend fun addMembers(communityId: String, userIds: List<String>): Result<Unit> = runCatching {
        val updated = api.addCommunityMembers(communityId, AddCommunityMembersRequest(userIds)).toDomain()
        communityDao.upsert(updated.toEntity())
    }

    override suspend fun removeMember(communityId: String, userId: String): Result<Unit> = runCatching {
        val updated = api.removeCommunityMember(communityId, userId).toDomain()
        communityDao.upsert(updated.toEntity())
    }

    override suspend fun setAdmin(communityId: String, userId: String, isAdmin: Boolean): Result<Unit> = runCatching {
        val updated = api.setCommunityAdmin(communityId, SetAdminRequest(userId, isAdmin)).toDomain()
        communityDao.upsert(updated.toEntity())
    }

    override suspend fun leaveCommunity(communityId: String): Result<Unit> = runCatching {
        api.leaveCommunity(communityId)
        communityDao.delete(communityId)
    }

    override suspend fun createInviteCode(communityId: String): Result<String> = runCatching {
        api.createCommunityInviteCode(communityId).inviteCode
    }
}
