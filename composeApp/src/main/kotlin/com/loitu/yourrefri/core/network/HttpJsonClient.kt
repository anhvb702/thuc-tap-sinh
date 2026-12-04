package com.loitu.yourrefri.core.network

import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.IOException
import java.io.InputStream
import java.net.HttpURLConnection
import java.net.URL
import kotlin.coroutines.cancellation.CancellationException

/** Máy chủ trả HTTP 429; [retryAfterSeconds] lấy từ header Retry-After nếu có. */
class HttpRateLimitedException(val retryAfterSeconds: Int? = null) : IOException("HTTP 429 Too Many Requests")

interface HttpJsonClient {
    suspend fun get(url: String, headers: Map<String, String> = emptyMap()): String

    suspend fun postJson(url: String, jsonBody: String, headers: Map<String, String> = emptyMap()): String
}

class DefaultHttpJsonClient(
    private val connectTimeoutMs: Int = 5_000,
    private val readTimeoutMs: Int = 8_000,
    private val maxResponseChars: Int = 65_536,
    private val userAgent: String = "YourRefri/1.0",
    private val appCheckTokenProvider: (suspend () -> String?)? = null,
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO,
) : HttpJsonClient {
    override suspend fun get(url: String, headers: Map<String, String>): String =
        execute(url, method = "GET", body = null, headers = headers)

    override suspend fun postJson(url: String, jsonBody: String, headers: Map<String, String>): String =
        execute(url, method = "POST", body = jsonBody, headers = headers)

    private suspend fun execute(url: String, method: String, body: String?, headers: Map<String, String>): String {
        val appCheckToken = appCheckTokenProvider?.let { provider ->
            try {
                provider.invoke()?.takeIf { it.isNotBlank() }
            } catch (e: CancellationException) {
                throw e
            } catch (_: Throwable) {
                null
            }
        }
        return withContext(ioDispatcher) {
            val connection = URL(url).openConnection() as HttpURLConnection
            try {
                connection.requestMethod = method
                connection.connectTimeout = connectTimeoutMs
                connection.readTimeout = readTimeoutMs
                connection.instanceFollowRedirects = false
                connection.setRequestProperty("User-Agent", userAgent)
                headers.forEach { (name, value) -> connection.setRequestProperty(name, value) }
                if (appCheckToken != null) connection.setRequestProperty("X-Firebase-AppCheck", appCheckToken)
                if (body != null) {
                    connection.setRequestProperty("Content-Type", "application/json; charset=utf-8")
                    connection.doOutput = true
                    connection.outputStream.use { it.write(body.toByteArray(Charsets.UTF_8)) }
                }
                val status = connection.responseCode
                if (status == 429) {
                    throw HttpRateLimitedException(connection.getHeaderField("Retry-After")?.trim()?.toIntOrNull())
                }
                if (status !in 200..299) throw IOException("HTTP $status")
                connection.inputStream.use { readCappedBody(it) }
            } finally {
                connection.disconnect()
            }
        }
    }

    /** Đọc tối đa [maxResponseChars] ký tự; vượt quá thì báo lỗi thay vì cắt im lặng. */
    private fun readCappedBody(stream: InputStream): String {
        val reader = stream.bufferedReader(Charsets.UTF_8)
        val buffer = CharArray(maxResponseChars + 1)
        var total = 0
        while (total < buffer.size) {
            val read = reader.read(buffer, total, buffer.size - total)
            if (read == -1) break
            total += read
        }
        if (total > maxResponseChars) throw IOException("Response too large")
        return String(buffer, 0, total)
    }
}
