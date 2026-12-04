package pl.raillog.app.domain.plan

import java.io.ByteArrayOutputStream
import java.io.IOException
import java.net.ConnectException
import java.net.HttpURLConnection
import java.net.SocketTimeoutException
import java.net.URI
import java.net.URL
import java.net.UnknownHostException
import javax.net.ssl.HttpsURLConnection

class PlanDownloadException(message: String, cause: Throwable? = null) : IOException(message, cause)
class PlanHttpException(val statusCode: Int) : IOException("HTTP $statusCode")
class PlanContentException : IOException("Invalid calendar content")

object PlanDownloadClient {
    const val MAX_BYTES = 2 * 1024 * 1024
    private const val TIMEOUT_MS = 15_000
    private const val MAX_REDIRECTS = 5

    fun download(rawUrl: String): String {
        var current = try { PlanUrl.normalizeAndValidate(rawUrl) }
        catch (e: IllegalArgumentException) { throw PlanDownloadException(e.message ?: "Nieprawidłowy adres URL.", e) }
        repeat(MAX_REDIRECTS + 1) { redirectCount ->
            val connection = try {
                (URL(current).openConnection() as HttpsURLConnection).apply {
                    instanceFollowRedirects = false
                    connectTimeout = TIMEOUT_MS
                    readTimeout = TIMEOUT_MS
                    requestMethod = "GET"
                    setRequestProperty("Accept", "text/calendar, text/plain, */*;q=0.1")
                }
            } catch (e: Exception) {
                throw mapConnectionException(e)
            }
            try {
                val status = connection.responseCode
                if (status in REDIRECT_CODES) {
                    if (redirectCount == MAX_REDIRECTS) throw PlanDownloadException("Serwer przekierował zbyt wiele razy.")
                    val location = connection.getHeaderField("Location")
                        ?: throw PlanDownloadException("Serwer przekierował pod nieprawidłowy adres.")
                    current = try { normalizeRedirect(current, location) }
                    catch (_: Exception) { throw PlanDownloadException("Przekierowanie musi prowadzić do adresu HTTPS.") }
                    return@repeat
                }
                if (status !in 200..299) throw PlanHttpException(status)
                if (connection.contentLengthLong > MAX_BYTES) throw PlanDownloadException("Plik kalendarza przekracza limit 2 MB.")
                val bytes = connection.inputStream.use(::readLimited)
                val text = String(bytes, Charsets.UTF_8).removePrefix("\uFEFF")
                if (!PlanImporter.isCalendarText(text)) throw PlanContentException()
                return text
            } catch (e: PlanDownloadException) {
                throw e
            } catch (e: PlanHttpException) {
                throw e
            } catch (e: PlanContentException) {
                throw e
            } catch (e: Exception) {
                throw mapConnectionException(e)
            } finally {
                connection.disconnect()
            }
        }
        throw PlanDownloadException("Nie udało się pobrać planu.")
    }

    private fun readLimited(input: java.io.InputStream): ByteArray {
        val output = ByteArrayOutputStream()
        val buffer = ByteArray(DEFAULT_BUFFER_SIZE)
        var total = 0
        while (true) {
            val count = input.read(buffer)
            if (count < 0) break
            total += count
            if (total > MAX_BYTES) throw PlanDownloadException("Plik kalendarza przekracza limit 2 MB.")
            output.write(buffer, 0, count)
        }
        return output.toByteArray()
    }

    private fun mapConnectionException(error: Exception): PlanDownloadException = when (error) {
        is UnknownHostException, is ConnectException, is SocketTimeoutException -> PlanDownloadException("Brak połączenia z internetem lub serwer nie odpowiada.", error)
        is IllegalArgumentException -> PlanDownloadException("Nieprawidłowy adres URL.", error)
        else -> PlanDownloadException("Nie udało się pobrać planu.", error)
    }

    private fun normalizeRedirect(currentUrl: String, location: String): String {
        val resolved = URI(currentUrl).resolve(location)
        if (!resolved.scheme.equals("https", ignoreCase = true)) {
            throw IllegalArgumentException("Redirect must use HTTPS")
        }
        return PlanUrl.normalizeAndValidate(resolved.toString())
    }

    private val REDIRECT_CODES = setOf(HttpURLConnection.HTTP_MOVED_PERM, HttpURLConnection.HTTP_MOVED_TEMP, 303, 307, 308)
}
