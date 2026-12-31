
package com.chatc.app.domain.repository

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import dagger.hilt.android.qualifiers.ApplicationContext
import com.chatc.app.core.network.ChatcApi
import kotlinx.coroutines.CancellationException
import okhttp3.MediaType.Companion.toMediaTypeOrNull
import okhttp3.MultipartBody
import okhttp3.RequestBody.Companion.toRequestBody
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class StorageRepositoryImpl @Inject constructor(
    @ApplicationContext private val context: Context,
    private val api: ChatcApi
) : StorageRepository {

    companion object {
        private const val MAX_FILE_SIZE = 5 * 1024 * 1024L
    }

    /**
     * Uploads a local image through CHATC backend.
     * Backend uploads it to ImageKit and returns its permanent URL.
     */
    override suspend fun upload(
        path: String,
        localUri: String,
        onProgress: (Int) -> Unit
    ): Result<String> {

        return try {
            onProgress(0)

            val uri = Uri.parse(localUri)

            val mimeType = context.contentResolver
                .getType(uri) ?: "image/jpeg"

            val allowedTypes = listOf(
                "image/jpeg",
                "image/png",
                "image/webp"
            )

            require(mimeType in allowedTypes) {
                "Only JPG, PNG and WEBP images are supported."
            }

            val fileName = getFileName(uri)
                ?: "profile_${System.currentTimeMillis()}.jpg"

            val inputStream = try {
                context.contentResolver.openInputStream(uri)
            } catch (e: Exception) {
                throw IllegalArgumentException("Unable to read selected image: ${e.message}", e)
            } ?: throw IllegalArgumentException("Unable to read selected image.")

            val imageBytes = inputStream.use {
                it.readBytes()
            }

            require(imageBytes.isNotEmpty()) {
                "Selected image is empty."
            }

            require(imageBytes.size <= MAX_FILE_SIZE) {
                "Image size must not exceed 5 MB."
            }

            onProgress(40)

            val requestBody = imageBytes.toRequestBody(
                mimeType.toMediaTypeOrNull()
            )

            val imagePart = MultipartBody.Part.createFormData(
                name = "image",
                filename = fileName,
                body = requestBody
            )

            val response = api.uploadProfilePhoto(imagePart)

            onProgress(100)

            val photoUrl = response.user.photoUrl

            require(!photoUrl.isNullOrBlank()) {
                "Backend did not return a profile photo URL."
            }

            Result.success(photoUrl)

        } catch (exception: CancellationException) {
            throw exception
        } catch (exception: Exception) {
            Result.failure(exception)
        }
    }

    /**
     * Deletes an uploaded file.
     * Backend delete endpoint is not implemented yet.
     */
    override suspend fun delete(
        path: String
    ): Result<Unit> {
        return Result.failure(
            UnsupportedOperationException(
                "Profile photo deletion API is not implemented yet."
            )
        )
    }

    /**
     * Copies a content URI into app-private storage.
     */
    override suspend fun persistLocalFile(
        localUri: String,
        fileName: String
    ): Result<String> {

        return try {
            val uri = Uri.parse(localUri)

            val inputStream = context.contentResolver
                .openInputStream(uri)
                ?: throw IllegalArgumentException(
                    "Unable to read selected file."
                )

            val directory = context.filesDir.resolve("chatc_uploads")

            if (!directory.exists()) {
                directory.mkdirs()
            }

            val safeFileName = fileName
                .substringAfterLast("/")
                .ifBlank { "file_${System.currentTimeMillis()}" }

            val destination = directory.resolve(safeFileName)

            inputStream.use { input ->
                destination.outputStream().use { output ->
                    input.copyTo(output)
                }
            }

            Result.success(destination.absolutePath)

        } catch (exception: CancellationException) {
            throw exception
        } catch (exception: Exception) {
            Result.failure(exception)
        }
    }

    private fun getFileName(uri: Uri): String? {
        return runCatching {
            context.contentResolver.query(
                uri,
                arrayOf(OpenableColumns.DISPLAY_NAME),
                null,
                null,
                null
            )?.use { cursor ->
                val nameIndex = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                if (cursor.moveToFirst() && nameIndex >= 0) {
                    cursor.getString(nameIndex)
                } else {
                    null
                }
            }
        }.getOrNull()
    }
}
