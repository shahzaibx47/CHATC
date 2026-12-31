package com.chatc.app.data.remote.api

import android.content.Context
import android.net.Uri
import android.webkit.MimeTypeMap
import com.chatc.app.core.network.ChatcApi
import com.chatc.app.domain.repository.StorageRepository
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaTypeOrNull
import okhttp3.MultipartBody
import okhttp3.RequestBody.Companion.asRequestBody
import okhttp3.RequestBody.Companion.toRequestBody
import java.io.File
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class ApiStorageRepository @Inject constructor(
    @ApplicationContext private val context: Context,
    private val api: ChatcApi,
) : StorageRepository {

    private val mediaDir: File get() = File(context.filesDir, "media").apply { mkdirs() }

    override suspend fun upload(path: String, localUri: String, onProgress: (Int) -> Unit): Result<String> =
        withContext(Dispatchers.IO) {
            runCatching {
                val fileToUpload = prepareFileToUpload(localUri)
                onProgress(20)
                val mimeType = context.contentResolver.getType(Uri.parse(localUri)) ?: "application/octet-stream"
                val fileReqBody = fileToUpload.asRequestBody(mimeType.toMediaTypeOrNull())
                val part = MultipartBody.Part.createFormData("file", fileToUpload.name, fileReqBody)
                val pathReqBody = path.toRequestBody("text/plain".toMediaTypeOrNull())

                onProgress(50)
                val response = api.uploadFile(part, pathReqBody)
                onProgress(100)
                response.url
            }
        }

    override suspend fun delete(path: String): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            api.deleteFile(path)
            Unit
        }
    }

    override suspend fun persistLocalFile(localUri: String, fileName: String): Result<String> =
        withContext(Dispatchers.IO) {
            runCatching {
                val uri = Uri.parse(localUri)
                val ext = fileName.substringAfterLast('.', "").ifBlank {
                    when (uri.scheme) {
                        "content" -> context.contentResolver.getType(uri)?.let { mime ->
                            MimeTypeMap.getSingleton().getExtensionFromMimeType(mime)
                        } ?: ""
                        else -> ""
                    }
                }
                val target = File(mediaDir, UUID.randomUUID().toString() + if (ext.isNotBlank()) ".$ext" else "")
                when (uri.scheme) {
                    "file" -> File(uri.path ?: error("Invalid file URI")).copyTo(target, overwrite = true)
                    "content", "android.resource" -> {
                        val input = context.contentResolver.openInputStream(uri)
                            ?: error("Cannot open selected file")
                        input.use { src -> target.outputStream().use { dst -> src.copyTo(dst) } }
                    }
                    null, "" -> File(localUri).copyTo(target, overwrite = true)
                    else -> error("Unsupported URI scheme: ${uri.scheme}")
                }
                Uri.fromFile(target).toString()
            }
        }

    private fun prepareFileToUpload(localUri: String): File {
        val uri = Uri.parse(localUri)
        if (uri.scheme == "file" && uri.path != null) {
            return File(uri.path!!)
        }
        val tempFile = File(context.cacheDir, "upload_${UUID.randomUUID()}")
        try {
            context.contentResolver.openInputStream(uri)?.use { input ->
                tempFile.outputStream().use { output -> input.copyTo(output) }
            } ?: error("Failed to open local URI: $localUri")
        } catch (e: Exception) {
            throw IllegalArgumentException("Unable to read selected media file at $localUri: ${e.message}", e)
        }
        return tempFile
    }
}
