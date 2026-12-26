package xyz.mek030399.tokenflow.data

import android.content.Context
import java.io.File
import java.io.IOException
import java.net.ConnectException
import java.net.NoRouteToHostException
import java.net.UnknownHostException
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter
import java.time.format.DateTimeParseException
import java.util.Base64
import java.util.concurrent.TimeUnit
import kotlin.coroutines.resumeWithException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.delay
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.put
import kotlinx.serialization.json.putJsonArray
import kotlinx.serialization.json.putJsonObject
import okhttp3.Call
import okhttp3.Callback
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody
import okhttp3.RequestBody.Companion.toRequestBody
import okhttp3.Response
import okio.BufferedSink

data class TtsAudio(val file: File, val fromCache: Boolean, val durationMs: Long = 0L)

class NoSpeechTextException : IllegalArgumentException("There is no text to synthesize")
class SpeechReplanRequiredException : IOException("Cached speech is no longer available")

interface SpeechSource {
    val segments: List<String>
    val voice: String
    suspend fun load(index: Int, force: Boolean = false): TtsAudio
    suspend fun cachedDurations(): Map<Int, Long> = emptyMap()
    fun protect(indices: Set<Int>)
    fun close()
}

class MimoTtsClient(
    context: Context,
    private val secrets: SecretStore,
    private val json: Json = DirectApiTransport.defaultJson,
    client: OkHttpClient = OkHttpClient.Builder()
        .readTimeout(60, TimeUnit.SECONDS)
        .callTimeout(90, TimeUnit.SECONDS)
        .build(),
    private val endpoint: String = ENDPOINT,
) {
    private val cache = SpeechCache(File(context.applicationContext.cacheDir, "mimo_tts"))
    private val client = client.newBuilder()
        .retryOnConnectionFailure(false)
        .followRedirects(false)
        .build()

    fun configured(): Boolean = !secrets.read(SecretStore.MIMO_TTS_KEY).isNullOrBlank()

    fun saveKey(value: String) {
        if (value.isBlank()) secrets.remove(SecretStore.MIMO_TTS_KEY)
        else secrets.write(SecretStore.MIMO_TTS_KEY, value.trim())
    }

    suspend fun speechCacheBytes(): Long = withContext(Dispatchers.IO) { cache.sizeBytes() }

    suspend fun clearSpeechCache(): Long = withContext(Dispatchers.IO) { cache.clear() }

    suspend fun prepareSpeech(messageId: String, markdown: String, voice: String): SpeechSource =
        withContext(Dispatchers.IO) {
            require(voice in VOICES) { "Unsupported MiMo voice" }
            val key = secrets.read(SecretStore.MIMO_TTS_KEY)
                ?.takeIf(String::isNotBlank) ?: throw ConfigurationException("MiMo TTS API key is not configured")
            prepareMimoSource(cache, messageId, markdown, voice) { text ->
                requestMimoAudio(client, endpoint, key, voice, text, json)
            }
        }

    companion object {
        const val ENDPOINT = "https://api.xiaomimimo.com/v1/chat/completions"
        const val MODEL = "mimo-v2.5-tts"
        val VOICES = listOf("mimo_default", "冰糖", "茉莉", "苏打", "白桦", "Mia", "Chloe", "Milo", "Dean")
    }
}

internal suspend fun prepareMimoSource(
    cache: SpeechCache,
    messageId: String,
    markdown: String,
    voice: String,
    generate: suspend (String) -> ByteArray,
): SpeechSource {
    val text = SpeechTextFormatter.format(markdown)
    if (text.isBlank()) throw NoSpeechTextException()
    val parts = SpeechSegmenter.split(text)
    if (parts.isEmpty()) throw NoSpeechTextException()
    // Legacy audio represents an entire reply. Never reuse a recording of different spoken text.
    val legacy = cache.legacyFile(messageId, voice, text)
        .takeIf { it.isFile && markdownToSpeech(markdown) == text && cache.peekDuration(it) != null }
    val planned = if (legacy == null) parts else listOf(text)
    val files = planned.map { cache.segmentFile(messageId, voice, it) }
    return object : SpeechSource {
        private val owner = Any()
        @Volatile private var generator: (suspend (String) -> ByteArray)? = generate
        override val voice = voice
        override val segments = planned

        override suspend fun cachedDurations(): Map<Int, Long> = withContext(Dispatchers.IO) {
            if (generator == null) return@withContext emptyMap()
            if (legacy != null) cache.peekDuration(legacy)?.let { return@withContext mapOf(0 to it) }
            cache.cachedDurations(files)
        }

        override suspend fun load(index: Int, force: Boolean): TtsAudio = withContext(Dispatchers.IO) {
            val synthesize = generator ?: throw CancellationException()
            val file = files[index]
            if (legacy != null) {
                if (!force) cache.find(legacy)?.let { return@withContext it }
                if (force) cache.discardLegacy(legacy)
                if (parts.size > 1) throw SpeechReplanRequiredException()
            }
            cache.load(file, force) {
                val bytes = synthesize(segments[index])
                if (generator == null) throw CancellationException()
                bytes
            }
        }

        @Synchronized
        override fun protect(indices: Set<Int>) {
            if (generator == null) return
            val window = indices.mapNotNullTo(mutableSetOf(), files::getOrNull)
            if (0 in indices && legacy != null) window += legacy
            cache.protect(owner, window)
        }

        @Synchronized
        override fun close() {
            generator = null
            cache.protect(owner, emptySet())
        }
    }
}

private const val MAX_RETRIES = 2
private const val MAX_RETRY_DELAY_MS = 30_000L
private const val MAX_RESPONSE_BYTES = 32L * 1024 * 1024

internal suspend fun requestMimoAudio(
    client: OkHttpClient,
    endpoint: String,
    key: String,
    voice: String,
    text: String,
    json: Json = DirectApiTransport.defaultJson,
    pause: suspend (Long) -> Unit = { delay(it) },
): ByteArray {
    val body = buildJsonObject {
        put("model", MimoTtsClient.MODEL)
        put("stream", false)
        putJsonArray("modalities") { add(JsonPrimitive("text")); add(JsonPrimitive("audio")) }
        putJsonArray("messages") { add(buildJsonObject { put("role", "assistant"); put("content", text) }) }
        putJsonObject("audio") { put("voice", voice); put("format", "wav") }
    }
    val encoded = json.encodeToString(body).toRequestBody("application/json; charset=utf-8".toMediaType())
    val request = Request.Builder()
        .url(endpoint)
        .header("Authorization", "Bearer $key")
        .post(object : RequestBody() {
            override fun contentType() = encoded.contentType()
            override fun contentLength() = encoded.contentLength()
            override fun writeTo(sink: BufferedSink) = encoded.writeTo(sink)
            // Only the explicit loop may replay this billable POST, including on HTTP 503.
            override fun isOneShot() = true
        })
        .build()
    var retries = 0
    var raw: String
    while (true) {
        currentCoroutineContext().ensureActive()
        var retryAfter: String? = null
        try {
            raw = executeMimoRequest(client, request, json) { retryAfter = it }
            break
        } catch (error: IOException) {
            currentCoroutineContext().ensureActive()
            if (retries >= MAX_RETRIES) throw error
            when (error) {
                is ApiException -> if (!error.retryable) throw error
                is ConnectException, is NoRouteToHostException, is UnknownHostException -> Unit
                else -> throw error // Timeouts and broken response bodies may already have been billed.
            }
            retries++
            val wait = retryAfterMillis(retryAfter) ?: (600L * retries)
            if (wait > MAX_RETRY_DELAY_MS) throw error
            pause(wait)
        }
    }

    val payload = runCatching { json.parseToJsonElement(raw).jsonObject }
        .getOrElse { throw IOException("MiMo returned invalid JSON") }
    val audio = runCatching {
        payload["choices"]!!.jsonArray[0].jsonObject["message"]!!.jsonObject["audio"]!!.jsonObject["data"]!!
            .jsonPrimitive.content
    }.getOrElse { throw IOException("MiMo response did not contain WAV audio") }
    return try {
        Base64.getDecoder().decode(audio)
    } catch (_: IllegalArgumentException) {
        throw IOException("MiMo returned invalid audio data")
    }
}

internal fun retryAfterMillis(value: String?, now: Long = System.currentTimeMillis()): Long? {
    val trimmed = value?.trim()?.takeIf(String::isNotEmpty) ?: return null
    if (trimmed.all { it in '0'..'9' }) {
        val seconds = trimmed.toLongOrNull() ?: return Long.MAX_VALUE
        return TimeUnit.SECONDS.toMillis(seconds)
    }
    return try {
        (ZonedDateTime.parse(trimmed, DateTimeFormatter.RFC_1123_DATE_TIME).toInstant().toEpochMilli() - now)
            .coerceAtLeast(0L)
    } catch (_: DateTimeParseException) {
        null
    }
}

internal suspend fun executeMimoRequest(
    client: OkHttpClient,
    request: Request,
    json: Json = DirectApiTransport.defaultJson,
    onRetryAfter: (String?) -> Unit = {},
): String = suspendCancellableCoroutine { continuation ->
    val call = client.newCall(request)
    continuation.invokeOnCancellation { call.cancel() }
    call.enqueue(object : Callback {
        override fun onFailure(call: Call, error: IOException) {
            if (continuation.isActive) continuation.resumeWithException(error)
        }

        override fun onResponse(call: Call, response: Response) {
            val result = runCatching {
                response.use {
                    val body = it.body
                    if (body.contentLength() > MAX_RESPONSE_BYTES || body.source().request(MAX_RESPONSE_BYTES + 1)) {
                        throw IOException("MiMo response exceeds the per-segment limit")
                    }
                    val raw = body.string()
                    if (!it.isSuccessful) {
                        onRetryAfter(it.header("Retry-After"))
                        val message = runCatching {
                            json.parseToJsonElement(raw).jsonObject["error"]?.jsonObject?.get("message")?.jsonPrimitive?.content
                        }.getOrNull().orEmpty().ifBlank { "MiMo TTS request failed (${it.code})" }
                        throw ApiException(it.code, message = message)
                    }
                    raw
                }
            }
            if (continuation.isActive) continuation.resumeWith(result)
        }
    })
}

// Only for matching an existing cache entry from the previous whole-message implementation.
internal fun markdownToSpeech(value: String): String = value
    .replace(Regex("```[\\s\\S]*?```"), " code block ")
    .replace(Regex("`([^`]+)`"), "$1")
    .replace(Regex("!\\[[^]]*]\\([^)]*\\)"), "")
    .replace(Regex("\\[([^]]+)]\\([^)]*\\)"), "$1")
    .replace(Regex("<[^>]+>"), " ")
    .replace(Regex("(?m)^#{1,6}\\s*"), "")
    .replace(Regex("[*_~>|]"), "")
    .replace(Regex("\\s+"), " ")
    .trim()
