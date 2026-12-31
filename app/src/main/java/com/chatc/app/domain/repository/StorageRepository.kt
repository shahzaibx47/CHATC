package com.chatc.app.domain.repository

interface StorageRepository {
    /** Uploads a local file and returns a permanent URL. */
    suspend fun upload(path: String, localUri: String, onProgress: (Int) -> Unit = {}): Result<String>

    suspend fun delete(path: String): Result<Unit>

    /** Copies a content:// URI into app private storage so it survives permission expiry. Returns file:// URI. */
    suspend fun persistLocalFile(localUri: String, fileName: String): Result<String>
}
