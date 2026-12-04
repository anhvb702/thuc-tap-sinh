package com.loitu.yourrefri.core.network

import kotlinx.coroutines.runBlocking
import java.io.BufferedReader
import java.io.IOException
import java.io.InputStreamReader
import java.net.InetAddress
import java.net.ServerSocket
import kotlin.concurrent.thread
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

class HttpJsonClientTest {
    private data class RecordedRequest(val headers: Map<String, String>, val body: String)

    private fun withServer(
        status: Int,
        responseBody: String,
        responseHeaders: Map<String, String> = emptyMap(),
        onRequest: (RecordedRequest) -> Unit = {},
        block: (String) -> Unit,
    ) {
        val server = ServerSocket(0, 1, InetAddress.getByName("127.0.0.1"))
        val worker = thread(isDaemon = true) {
            runCatching {
                server.accept().use { socket ->
                    val reader = BufferedReader(InputStreamReader(socket.getInputStream(), Charsets.UTF_8))
                    reader.readLine() // request line
                    val headers = mutableMapOf<String, String>()
                    var contentLength = 0
                    while (true) {
                        val line = reader.readLine() ?: break
                        if (line.isEmpty()) break
                        val idx = line.indexOf(':')
                        if (idx > 0) {
                            val key = line.substring(0, idx).trim()
                            val value = line.substring(idx + 1).trim()
                            headers[key.lowercase()] = value
                            if (key.equals("Content-Length", ignoreCase = true)) {
                                contentLength = value.toIntOrNull() ?: 0
                            }
                        }
                    }
                    val bodyChars = CharArray(contentLength)
                    var read = 0
                    while (read < contentLength) {
                        val n = reader.read(bodyChars, read, contentLength - read)
                        if (n == -1) break
                        read += n
                    }
                    onRequest(RecordedRequest(headers, String(bodyChars, 0, read)))
                    val payload = responseBody.toByteArray(Charsets.UTF_8)
                    val out = socket.getOutputStream()
                    val headerLines = buildString {
                        append("HTTP/1.1 $status OK\r\n")
                        append("Content-Length: ${payload.size}\r\n")
                        append("Connection: close\r\n")
                        responseHeaders.forEach { (k, v) -> append("$k: $v\r\n") }
                        append("\r\n")
                    }
                    out.write(headerLines.toByteArray(Charsets.US_ASCII))
                    out.write(payload)
                    out.flush()
                }
            }
        }
        try {
            block("http://127.0.0.1:${server.localPort}/")
        } finally {
            server.close()
            worker.join(1000)
        }
    }

    @Test
    fun postJsonReturnsBodyAndSendsHeaders() {
        var recorded: RecordedRequest? = null
        withServer(
            status = 200,
            responseBody = """{"ok":true}""",
            onRequest = { recorded = it },
        ) { url ->
            val client = DefaultHttpJsonClient(appCheckTokenProvider = { "token-123" })
            val result = runBlocking { client.postJson(url, """{"a":1}""") }
            assertEquals("""{"ok":true}""", result)
            assertEquals("""{"a":1}""", recorded?.body)
            assertEquals("application/json; charset=utf-8", recorded?.headers?.get("content-type"))
            assertEquals("YourRefri/1.0", recorded?.headers?.get("user-agent"))
            assertEquals("token-123", recorded?.headers?.get("x-firebase-appcheck"))
        }
    }

    @Test
    fun rateLimitedThrowsWithRetryAfter() {
        withServer(status = 429, responseBody = "slow", responseHeaders = mapOf("Retry-After" to "60")) { url ->
            val client = DefaultHttpJsonClient()
            val error = assertFailsWith<HttpRateLimitedException> {
                runBlocking { client.postJson(url, "{}") }
            }
            assertEquals(60, error.retryAfterSeconds)
        }
    }

    @Test
    fun oversizedResponseThrowsIoException() {
        withServer(status = 200, responseBody = "x".repeat(200)) { url ->
            val client = DefaultHttpJsonClient(maxResponseChars = 100)
            assertFailsWith<IOException> { runBlocking { client.get(url) } }
        }
    }

    @Test
    fun getReturnsBody() {
        withServer(status = 200, responseBody = "hello") { url ->
            val client = DefaultHttpJsonClient()
            assertEquals("hello", runBlocking { client.get(url) })
        }
    }
}
