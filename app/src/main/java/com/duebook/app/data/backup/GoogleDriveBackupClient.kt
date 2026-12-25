package com.duebook.app.data.backup

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder

data class DriveFileMetadata(
    val id: String,
    val name: String,
    val modifiedTime: String?
)

class DriveHttpException(
    val statusCode: Int,
    override val message: String
) : IOException(message)

/**
 * Lightweight Google Drive REST API v3 client using only Android's built-in HttpURLConnection.
 * Stores a single backup JSON inside the hidden, app-private `appDataFolder`.
 */
class GoogleDriveBackupClient {

    companion object {
        const val BACKUP_FILE_NAME = "duebook_backup_v1.json"
        private const val DRIVE_FILES_URL = "https://www.googleapis.com/drive/v3/files"
        private const val DRIVE_UPLOAD_URL = "https://www.googleapis.com/upload/drive/v3/files"
        private const val CONNECT_TIMEOUT_MS = 10_000
        private const val READ_TIMEOUT_MS = 20_000
    }

    suspend fun findBackupFile(accessToken: String): DriveFileMetadata? = withContext(Dispatchers.IO) {
        val query = URLEncoder.encode("name='$BACKUP_FILE_NAME' and trashed=false", "UTF-8")
        val fields = URLEncoder.encode("files(id,name,modifiedTime)", "UTF-8")
        val url = URL("$DRIVE_FILES_URL?spaces=appDataFolder&q=$query&fields=$fields&pageSize=1")

        val body = executeRequest(url = url, method = "GET", accessToken = accessToken)
        val files = JSONObject(body).optJSONArray("files") ?: return@withContext null
        if (files.length() == 0) return@withContext null
        val file = files.optJSONObject(0) ?: return@withContext null
        val id = file.optString("id").trim()
        if (id.isEmpty()) return@withContext null

        DriveFileMetadata(
            id = id,
            name = file.optString("name", BACKUP_FILE_NAME),
            modifiedTime = file.optString("modifiedTime").takeIf { it.isNotBlank() }
        )
    }

    suspend fun downloadBackup(accessToken: String, fileId: String): String = withContext(Dispatchers.IO) {
        val encodedId = URLEncoder.encode(fileId, "UTF-8")
        val url = URL("$DRIVE_FILES_URL/$encodedId?alt=media")
        executeRequest(url = url, method = "GET", accessToken = accessToken)
    }

    suspend fun uploadBackup(
        accessToken: String,
        jsonContent: String,
        existingFileId: String? = null
    ): DriveFileMetadata = withContext(Dispatchers.IO) {
        val responseBody = if (!existingFileId.isNullOrBlank()) {
            val encodedId = URLEncoder.encode(existingFileId, "UTF-8")
            val url = URL("$DRIVE_UPLOAD_URL/$encodedId?uploadType=media&fields=id,name,modifiedTime")
            executeRequest(
                url = url,
                method = "PATCH",
                accessToken = accessToken,
                contentType = "application/json; charset=UTF-8",
                bodyBytes = jsonContent.toByteArray(Charsets.UTF_8)
            )
        } else {
            val boundary = "duebook_${System.currentTimeMillis()}"
            val metadataJson = JSONObject().apply {
                put("name", BACKUP_FILE_NAME)
                put("parents", org.json.JSONArray().put("appDataFolder"))
            }.toString()

            val multipartBody = buildString {
                append("--").append(boundary).append("\r\n")
                append("Content-Type: application/json; charset=UTF-8\r\n\r\n")
                append(metadataJson).append("\r\n")
                append("--").append(boundary).append("\r\n")
                append("Content-Type: application/json; charset=UTF-8\r\n\r\n")
                append(jsonContent).append("\r\n")
                append("--").append(boundary).append("--\r\n")
            }

            val url = URL("$DRIVE_UPLOAD_URL?uploadType=multipart&fields=id,name,modifiedTime")
            executeRequest(
                url = url,
                method = "POST",
                accessToken = accessToken,
                contentType = "multipart/related; boundary=$boundary",
                bodyBytes = multipartBody.toByteArray(Charsets.UTF_8)
            )
        }

        val json = JSONObject(responseBody)
        DriveFileMetadata(
            id = json.getString("id"),
            name = json.optString("name", BACKUP_FILE_NAME),
            modifiedTime = json.optString("modifiedTime").takeIf { it.isNotBlank() }
        )
    }

    private fun executeRequest(
        url: URL,
        method: String,
        accessToken: String,
        contentType: String? = null,
        bodyBytes: ByteArray? = null
    ): String {
        var connection: HttpURLConnection? = null
        try {
            connection = (url.openConnection() as HttpURLConnection).apply {
                requestMethod = method
                connectTimeout = CONNECT_TIMEOUT_MS
                readTimeout = READ_TIMEOUT_MS
                useCaches = false
                setRequestProperty("Authorization", "Bearer $accessToken")
                setRequestProperty("Accept", "application/json")
                if (bodyBytes != null) {
                    doOutput = true
                    if (contentType != null) {
                        setRequestProperty("Content-Type", contentType)
                    }
                    setFixedLengthStreamingMode(bodyBytes.size)
                }
            }

            if (bodyBytes != null) {
                connection.outputStream.use { os ->
                    os.write(bodyBytes)
                    os.flush()
                }
            }

            val code = connection.responseCode
            val stream = if (code in 200..299) connection.inputStream else connection.errorStream
            val body = stream?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }.orEmpty()

            if (code !in 200..299) {
                val message = parseErrorMessage(body, code)
                throw DriveHttpException(code, message)
            }
            return body
        } finally {
            connection?.disconnect()
        }
    }

    private fun parseErrorMessage(rawBody: String, statusCode: Int): String {
        return try {
            val errObj = JSONObject(rawBody).optJSONObject("error")
            errObj?.optString("message")?.takeIf { it.isNotBlank() }
                ?: "Google Drive error ($statusCode)"
        } catch (_: Exception) {
            "Google Drive error ($statusCode)"
        }
    }
}
