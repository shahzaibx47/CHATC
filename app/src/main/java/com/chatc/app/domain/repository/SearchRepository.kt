package com.chatc.app.domain.repository

import com.chatc.app.domain.model.SearchResults
import kotlinx.coroutines.flow.Flow

interface SearchRepository {
    fun search(query: String): Flow<SearchResults>
}
