package pl.raillog.app.core.drive

import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.decodeFromString
import kotlinx.serialization.json.Json
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder

@Serializable data class DriveFile(val id: String, val name: String, val createdTime: String = "", val size: String? = null)
@Serializable private data class DriveFileList(val files: List<DriveFile> = emptyList(), val nextPageToken: String? = null)
@Serializable private data class DriveUploadMetadata(val name: String, val mimeType: String = "application/json", val parents: List<String> = listOf("appDataFolder"))

/** Small Drive v3 REST client. Callers provide a fresh bearer token for each request. */
class DriveClient(
    private val tokenProvider: suspend (String?) -> String,
    private val beforeRequest: suspend () -> Unit = {}
) {
    private val json = Json { ignoreUnknownKeys = true; encodeDefaults = true }

    companion object {
        fun parseFileListResponse(jsonText: String): Pair<List<DriveFile>, String?> {
            val response = Json { ignoreUnknownKeys = true }.decodeFromString<DriveFileList>(jsonText)
            return response.files to response.nextPageToken
        }
    }

    suspend fun upload(name: String, content: String): DriveFile = withRetry { token ->
        val boundary = "raillog-${System.nanoTime()}"
        val metadata = json.encodeToString(DriveUploadMetadata(name))
        val body = buildString {
            append("--$boundary\r\nContent-Type: application/json; charset=UTF-8\r\n\r\n$metadata\r\n")
            append("--$boundary\r\nContent-Type: application/json; charset=UTF-8\r\n\r\n$content\r\n--$boundary--")
        }
        request("https://www.googleapis.com/upload/drive/v3/files?uploadType=multipart&fields=id,name,createdTime,size", "POST", token, "multipart/related; boundary=$boundary", body)
            .let { json.decodeFromString<DriveFile>(it) }
    }

    suspend fun list(): List<DriveFile> = withRetry { token ->
        val result = mutableListOf<DriveFile>()
        var page: String? = null
        do {
            val query = buildString {
                append("spaces=appDataFolder&fields=nextPageToken,files(id,name,createdTime,size)&orderBy=createdTime%20desc&pageSize=1000")
                page?.let { append("&pageToken=").append(enc(it)) }
            }
            val response = json.decodeFromString<DriveFileList>(request("https://www.googleapis.com/drive/v3/files?$query", "GET", token))
            result += response.files
            page = response.nextPageToken
        } while (page != null)
        result
    }

    suspend fun download(id: String): String = withRetry { token ->
        request("https://www.googleapis.com/drive/v3/files/${enc(id)}?alt=media", "GET", token)
    }

    suspend fun delete(id: String) { withRetry { token -> request("https://www.googleapis.com/drive/v3/files/${enc(id)}", "DELETE", token); Unit } }

    private suspend fun <T> withRetry(block: suspend (String) -> T): T {
        val token = tokenProvider(null)
        return try { block(token) } catch (e: HttpFailure) {
            if (e.code != 401) throw e
            block(tokenProvider(token))
        }
    }

    private suspend fun request(url: String, method: String, token: String, contentType: String? = null, body: String? = null): String {
        beforeRequest()
        val connection = URL(url).openConnection() as HttpURLConnection
        try {
            connection.requestMethod = method
            connection.instanceFollowRedirects = false
            connection.connectTimeout = 20_000
            connection.readTimeout = 20_000
            connection.setRequestProperty("Authorization", "Bearer $token")
            if (contentType != null) connection.setRequestProperty("Content-Type", contentType)
            if (body != null) { connection.doOutput = true; connection.outputStream.use { it.write(body.toByteArray(Charsets.UTF_8)) } }
            val code = connection.responseCode
            val stream = if (code in 200..299) connection.inputStream else connection.errorStream
            val response = stream?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }.orEmpty()
            if (code !in 200..299) throw HttpFailure(code, response)
            return response
        } catch (e: HttpFailure) { throw e } catch (e: Exception) { throw IOException("Błąd połączenia z Dyskiem Google", e) }
        finally { connection.disconnect() }
    }
    private fun enc(value: String) = URLEncoder.encode(value, Charsets.UTF_8.name())
    private class HttpFailure(val code: Int, message: String) : IOException("Drive HTTP $code: $message")
}
