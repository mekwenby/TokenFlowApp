package xyz.mek030399.tokenflow.data

import java.io.IOException
import java.net.ConnectException
import java.net.SocketTimeoutException
import java.util.Base64
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicReference
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.async
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import okhttp3.Call
import okhttp3.EventListener
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import okhttp3.mockwebserver.SocketPolicy
import org.junit.After
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

class MimoTtsClientTest {
    private lateinit var server: MockWebServer
    private lateinit var client: OkHttpClient
    private val call = AtomicReference<Call>()

    @Before
    fun setUp() {
        server = MockWebServer()
        server.start()
        client = OkHttpClient.Builder().eventListener(object : EventListener() {
            override fun callStart(startedCall: Call) { call.set(startedCall) }
        }).build()
    }

    @After
    fun tearDown() {
        client.dispatcher.cancelAll()
        server.shutdown()
        client.connectionPool.evictAll()
        client.dispatcher.executorService.shutdownNow()
    }

    @Test(timeout = 10_000)
    fun returnsSuccessfulResponseBody() = runBlocking {
        val body = "{\"choices\":[]}"
        server.enqueue(MockResponse().setBody(body))

        assertEquals(body, withTimeout(2_000) { executeMimoRequest(client, request()) })
    }

    @Test(timeout = 10_000)
    fun truncatedResponseFailsInsteadOfLeavingSynthesisSuspended() = runBlocking {
        server.enqueue(MockResponse().setBody("x".repeat(10_000))
            .setSocketPolicy(SocketPolicy.DISCONNECT_DURING_RESPONSE_BODY))

        val error = runCatching { withTimeout(2_000) { executeMimoRequest(client, request()) } }.exceptionOrNull()

        assertTrue("Expected an I/O error, got $error", error is IOException)
    }

    @Test(timeout = 10_000)
    fun responseBodyReadTimeoutResumesWithFailure() = runBlocking {
        client = client.newBuilder().readTimeout(200, TimeUnit.MILLISECONDS).build()
        server.enqueue(MockResponse().setBody("response").setBodyDelay(3, TimeUnit.SECONDS))

        val error = runCatching { withTimeout(2_000) { executeMimoRequest(client, request()) } }.exceptionOrNull()

        assertTrue("Expected the socket timeout, got $error", error is SocketTimeoutException)
    }

    @Test(timeout = 10_000)
    fun preservesProviderErrorStatusAndMessage() = runBlocking {
        server.enqueue(MockResponse().setResponseCode(429).setBody("{\"error\":{\"message\":\"Rate limited\"}}"))

        val error = runCatching { withTimeout(2_000) { executeMimoRequest(client, request()) } }.exceptionOrNull()

        assertTrue(error is ApiException)
        assertEquals(429, (error as ApiException).status)
        assertEquals("Rate limited", error.message)
    }

    @Test(timeout = 10_000)
    fun invalidErrorJsonUsesHttpStatusFallback() = runBlocking {
        server.enqueue(MockResponse().setResponseCode(503).setBody("unavailable"))

        val error = runCatching { withTimeout(2_000) { executeMimoRequest(client, request()) } }.exceptionOrNull()

        assertTrue(error is ApiException)
        assertEquals("MiMo TTS request failed (503)", error?.message)
    }

    @Test(timeout = 10_000)
    fun cancellationClosesTheHttpCall() = runBlocking {
        server.enqueue(MockResponse().setSocketPolicy(SocketPolicy.NO_RESPONSE))
        val operation = async { executeMimoRequest(client, request()) }
        try {
            withTimeout(2_000) {
                while (call.get() == null) kotlinx.coroutines.yield()
            }
            assertNotNull(server.takeRequest(3, TimeUnit.SECONDS))
            operation.cancel()
            withTimeout(2_000) { operation.join() }

            assertTrue(call.get().isCanceled())
            assertTrue(runCatching { operation.await() }.exceptionOrNull() is CancellationException)
        } finally {
            operation.cancel()
            client.dispatcher.cancelAll()
        }
    }

    @Test(timeout = 10_000)
    fun sendsOneNonStreamingWavRequestForTheExactSegment() = runBlocking {
        server.enqueue(successfulAudio())
        assertArrayEquals(testSpeechWav(), audio())
        val recorded = server.takeRequest()
        val payload = Json.parseToJsonElement(recorded.body.readUtf8()).jsonObject
        assertEquals("POST", recorded.method)
        assertEquals("Bearer test-key", recorded.getHeader("Authorization"))
        assertEquals(MimoTtsClient.MODEL, payload.getValue("model").jsonPrimitive.content)
        assertEquals("false", payload.getValue("stream").jsonPrimitive.content)
        assertEquals(listOf("text", "audio"), payload.getValue("modalities").jsonArray.map { it.jsonPrimitive.content })
        val message = payload.getValue("messages").jsonArray.single().jsonObject
        assertEquals("assistant", message.getValue("role").jsonPrimitive.content)
        assertEquals("仅发送这一段。", message.getValue("content").jsonPrimitive.content)
        val options = payload.getValue("audio").jsonObject
        assertEquals("冰糖", options.getValue("voice").jsonPrimitive.content)
        assertEquals("wav", options.getValue("format").jsonPrimitive.content)
    }

    @Test(timeout = 10_000)
    fun transientHttpFailuresRetryTwiceHonoringRetryAfter() = runBlocking {
        server.enqueue(MockResponse().setResponseCode(429).setHeader("Retry-After", "3"))
        server.enqueue(MockResponse().setResponseCode(503))
        server.enqueue(successfulAudio())
        val pauses = mutableListOf<Long>()
        assertArrayEquals(testSpeechWav(), audio { pauses += it })
        assertEquals(listOf(3_000L, 1_200L), pauses)
        assertEquals(3, server.requestCount)
        assertEquals(4_000L, retryAfterMillis("Thu, 01 Jan 1970 00:00:05 GMT", now = 1_000L))
        assertNull(retryAfterMillis("later"))
    }

    @Test(timeout = 10_000)
    fun avoidsImplicitOkHttpReplaysAndNeverExceedsThreeAttempts() = runBlocking {
        repeat(3) { server.enqueue(MockResponse().setResponseCode(503).setHeader("Retry-After", "0")) }
        server.enqueue(successfulAudio())
        val failure = runCatching { audio() }.exceptionOrNull()
        assertTrue(failure is ApiException && failure.status == 503)
        assertEquals(3, server.requestCount)
    }

    @Test(timeout = 10_000)
    fun noEarlyRetryForLongWaitAuthenticationOrInvalidResponse() = runBlocking {
        server.enqueue(MockResponse().setResponseCode(429).setHeader("Retry-After", "120"))
        server.enqueue(MockResponse().setResponseCode(401))
        server.enqueue(MockResponse().setBody("{\"choices\":[]}"))
        server.enqueue(MockResponse().setBody("not valid JSON"))
        repeat(4) {
            val failure = runCatching { audio { error("Must not retry") } }.exceptionOrNull()
            assertTrue(failure is IOException)
        }
        assertEquals(4, server.requestCount)
    }

    @Test(timeout = 10_000)
    fun canRetryBeforeConnectionButNotAfterBodyTimeout() = runBlocking {
        var attempts = 0
        client = client.newBuilder().readTimeout(250, TimeUnit.MILLISECONDS).addInterceptor { chain ->
            if (++attempts == 1) throw ConnectException("Not connected")
            chain.proceed(chain.request())
        }.build()
        server.enqueue(successfulAudio())
        assertArrayEquals(testSpeechWav(), audio())
        assertEquals(2, attempts)
        server.enqueue(successfulAudio().setBodyDelay(3, TimeUnit.SECONDS))
        val failure = runCatching { audio { error("Possible duplicate charge") } }.exceptionOrNull()
        assertTrue(failure is SocketTimeoutException)
        assertEquals(3, attempts)
        assertEquals(2, server.requestCount)
    }

    @Test(timeout = 10_000)
    fun cancellationDuringBackoffDoesNotStartAnotherCall() = runBlocking {
        server.enqueue(MockResponse().setResponseCode(500))
        val result = runCatching { audio { throw CancellationException() } }
        assertTrue(result.exceptionOrNull() is CancellationException)
        assertEquals(1, server.requestCount)
    }

    private suspend fun audio(pause: suspend (Long) -> Unit = {}) = requestMimoAudio(
        client, server.url("/tts").toString(), "test-key", "冰糖", "仅发送这一段。", pause = pause,
    )

    private fun successfulAudio(): MockResponse {
        val encoded = Base64.getEncoder().encodeToString(testSpeechWav())
        return MockResponse().setBody("""{"choices":[{"message":{"audio":{"data":"$encoded"}}}]}""")
    }

    private fun request() = Request.Builder().url(server.url("/tts")).build()
}
