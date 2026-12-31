package com.chatc.app.data.repository

import com.chatc.app.core.database.ChatDao
import com.chatc.app.core.database.CommunityDao
import com.chatc.app.core.database.MessageDao
import com.chatc.app.data.mapper.toDomain
import com.chatc.app.domain.model.SearchResults
import com.chatc.app.domain.repository.SearchRepository
import com.chatc.app.domain.repository.UserRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import javax.inject.Inject
import javax.inject.Singleton

/** Searches local Room data + remote user lookup. */
@Singleton
class DefaultSearchRepository @Inject constructor(
    private val chatDao: ChatDao,
    private val messageDao: MessageDao,
    private val communityDao: CommunityDao,
    private val userRepository: UserRepository,
) : SearchRepository {

    override fun search(query: String): Flow<SearchResults> = flow {
        val q = query.trim()
        if (q.length < 2) {
            emit(SearchResults())
            return@flow
        }
        val users = runCatching { userRepository.searchUsers(q) }.getOrDefault(emptyList())
        val chats = chatDao.searchChats(q).map { it.toDomain() }
        val groups = chatDao.searchGroups(q).map { it.toDomain() }
        val chatIds = chatDao.getChats(
            (chats.map { it.id } + groups.map { it.id }).distinct(),
        ).map { it.id }
        val messages = messageDao.searchAll(q).map { it.toDomain() }
            .let { list -> if (chatIds.isEmpty()) list else list.sortedByDescending { it.timestamp } }
        val communities = communityDao.search(q).map { it.toDomain() }
        emit(
            SearchResults(
                chats = chats,
                messages = messages,
                users = users,
                groups = groups,
                communities = communities,
            ),
        )
    }.flowOn(Dispatchers.IO)
}
