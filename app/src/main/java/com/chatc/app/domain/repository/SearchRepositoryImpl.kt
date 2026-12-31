
package com.chatc.app.domain.repository

import com.chatc.app.domain.model.SearchResults
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class SearchRepositoryImpl @Inject constructor(
    private val userRepository: UserRepository
) : SearchRepository {

    override fun search(query: String): Flow<SearchResults> = flow {
        val cleanQuery = query.trim()

        if (cleanQuery.length < 2) {
            emit(SearchResults())
            return@flow
        }

        val users = userRepository.searchUsers(cleanQuery)

        emit(
            SearchResults(
                users = users
            )
        )
    }
}
