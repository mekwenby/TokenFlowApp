package xyz.mek030399.tokenflow.data

import java.io.IOException
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.async
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class SpeechCacheTest {
    @get:Rule val folder = TemporaryFolder()

    @Test
    fun readsRiffChunksAndRejectsCorruptionWithoutAssumingA44ByteHeader() {
        val file = folder.newFile("sample.wav")
        val wav = testSpeechWav(extraChunk = true)
        file.writeBytes(wav)
        assertEquals(10L, speechWavDurationMs(file))
        for (offset in listOf(0, 4, 8, 12, 20, 24, 28, 32, 34, 46, 50)) {
            file.writeBytes(wav.copyOf().apply { this[offset] = (this[offset].toInt() xor 1).toByte() })
            assertNull("Malformed field at byte $offset", speechWavDurationMs(file))
        }
        file.writeBytes(wav.copyOf(wav.size - 1))
        assertNull(speechWavDurationMs(file))
        file.writeBytes(ByteArray(128))
        assertNull(speechWavDurationMs(file))
    }

    @Test
    fun keysAreOpaqueAndMatchOnlyIdenticalSpeechInputs() {
        val cache = SpeechCache(folder.root)
        val file = cache.segmentFile("reply", "voice", "spoken text")
        assertTrue(file.name.matches(Regex("[0-9a-f]{64}\\.wav")))
        assertEquals(file, cache.segmentFile("reply", "voice", "spoken text"))
        assertNotEquals(file, cache.segmentFile("other", "voice", "spoken text"))
        assertNotEquals(file, cache.segmentFile("reply", "voice 2", "spoken text"))
        assertNotEquals(file, cache.segmentFile("reply", "voice", "spoken text."))
        assertNotEquals(file, cache.legacyFile("reply", "voice", "spoken text"))
    }

    @Test(timeout = 10_000)
    fun requestsForSameFileCoalesceAndFailedRefreshRetainsGoodAudio() = runBlocking {
        val cache = SpeechCache(folder.root)
        val file = cache.segmentFile("reply", "voice", "one")
        val started = CompletableDeferred<Unit>()
        val release = CompletableDeferred<Unit>()
        val first = async {
            cache.load(file, false) {
                started.complete(Unit)
                release.await()
                testSpeechWav()
            }
        }
        started.await()
        val second = async { cache.load(file, false) { error("Duplicate synthesis") } }
        release.complete(Unit)
        assertFalse(first.await().fromCache)
        assertTrue(second.await().fromCache)
        val failed = runCatching { cache.load(file, true) { ByteArray(128) } }
        assertTrue(failed.exceptionOrNull() is IOException)
        assertEquals(10L, cache.find(file)?.durationMs)
        assertEquals(listOf(file), file.parentFile?.listFiles().orEmpty().toList())
        assertFalse(cache.load(file, true) { testSpeechWav(extraChunk = true) }.fromCache)
        assertTrue(file.readBytes().contentEquals(testSpeechWav(extraChunk = true)))
    }

    @Test
    fun freshCacheCreatesV2OnWriteAndUsesOneBudgetForBothGenerations() = runBlocking {
        val bytes = testSpeechWav()
        val root = folder.root.resolve("mimo_tts")
        val cache = SpeechCache(root, byteLimit = bytes.size * 2L)
        val legacy = cache.legacyFile("reply", "voice", "all")
        val first = cache.segmentFile("reply", "voice", "first")
        val second = cache.segmentFile("reply", "voice", "second")
        assertEquals(root, legacy.parentFile)
        assertEquals(root.resolve("v2"), first.parentFile)
        assertEquals(0L, cache.sizeBytes())
        assertEquals(0L, cache.clear())
        assertFalse(root.exists())
        cache.load(first, false) { bytes }
        legacy.writeBytes(bytes)
        assertTrue(legacy.setLastModified(1_000L))
        assertEquals(bytes.size * 2L, cache.sizeBytes())
        cache.load(second, false) { bytes }
        assertFalse(legacy.exists())
        assertTrue(first.isFile && second.isFile)

        legacy.writeBytes(bytes)
        val abandoned = root.resolve("v2/speech-interrupted.tmp").apply { writeBytes(bytes) }
        val owner = Any()
        cache.protect(owner, setOf(legacy))
        assertEquals(bytes.size.toLong(), cache.clear())
        assertTrue(legacy.exists())
        assertFalse(abandoned.exists() || first.exists() || second.exists())
        cache.protect(owner, emptySet())
        assertEquals(0L, cache.clear())
    }

    @Test(timeout = 10_000)
    fun durationProbeSkipsMissingAndInvalidFilesWithoutTouchingLruOrWaitingForFirstSegment() = runBlocking {
        val cache = SpeechCache(folder.root)
        val text = (1..300).joinToString("") { "第$it 段记录了沿海步行的所见所闻。" }
        val started = CompletableDeferred<Unit>()
        val release = CompletableDeferred<Unit>()
        var calls = 0
        val source = prepareMimoSource(cache, "reply", text, "冰糖") {
            calls++
            started.complete(Unit)
            release.await()
            testSpeechWav()
        }
        assertTrue(source.segments.size > 8)
        assertTrue(source.cachedDurations().isEmpty())
        fun file(index: Int) = cache.segmentFile("reply", source.voice, source.segments[index])
        val cached = file(2)
        cache.load(cached, false) { testSpeechWav(extraChunk = true) }
        assertTrue(cached.setLastModified(10_000L))
        file(1).writeBytes(ByteArray(100))
        val first = async { source.load(0) }
        started.await()
        try {
            val durations = withTimeout(3_000) { source.cachedDurations() }
            assertEquals(mapOf(2 to 10L), durations)
            assertEquals(10_000L, cached.lastModified())
            assertEquals(1, calls)
        } finally {
            release.complete(Unit)
        }
        first.await()
        assertEquals(mapOf(0 to 10L, 2 to 10L), source.cachedDurations())
        source.close()
        assertTrue(source.cachedDurations().isEmpty())
    }

    @Test
    fun evictionAndClearSkipEveryActiveWindow() = runBlocking {
        val bytes = testSpeechWav()
        val cache = SpeechCache(folder.root, byteLimit = bytes.size * 2L)
        val a = cache.segmentFile("reply", "voice", "one")
        val b = cache.segmentFile("reply", "voice", "two")
        val c = cache.segmentFile("reply", "voice", "three")
        cache.load(a, false) { bytes }
        cache.load(b, false) { bytes }
        assertTrue(a.setLastModified(1_000L))
        assertTrue(b.setLastModified(2_000L))
        // A successful cache hit moves the first file ahead of the second.
        assertTrue(cache.find(a)!!.fromCache)
        cache.load(c, false) { bytes }
        assertFalse(b.exists())
        assertTrue(a.exists())
        val owner1 = Any()
        val owner2 = Any()
        cache.protect(owner1, setOf(a))
        cache.protect(owner2, setOf(c))
        val abandoned = folder.newFile("speech-interrupted.tmp").apply { writeBytes(bytes) }
        assertEquals(bytes.size * 2L, cache.clear())
        assertFalse(abandoned.exists())
        cache.protect(owner1, emptySet())
        assertEquals(bytes.size.toLong(), cache.clear())
        assertTrue(c.exists())
        cache.protect(owner2, emptySet())
        assertEquals(0L, cache.clear())
    }

    @Test
    fun resumeReusesSuccessfulPartsAndRepairsOnlyMissingOrCorruptFiles() = runBlocking {
        val cache = SpeechCache(folder.root)
        val calls = mutableListOf<String>()
        val text = (1..125).joinToString("") { "第$it 段记录了这次沿海步行的所见所闻。" }
        val source = prepareMimoSource(cache, "reply", text, "冰糖") { part ->
            calls += part
            if (calls.size == 2) throw IOException("Connection lost")
            testSpeechWav()
        }
        assertTrue(source.segments.size >= 2)
        assertEquals("冰糖", source.voice)
        source.protect(setOf(0, 1))
        val first = source.load(0)
        assertTrue(runCatching { source.load(1) }.exceptionOrNull() is IOException)
        assertTrue(source.load(0).fromCache)
        val second = source.load(1)
        assertEquals(listOf(source.segments[0], source.segments[1], source.segments[1]), calls)
        first.file.writeBytes(ByteArray(48))
        assertFalse(source.load(0).fromCache)
        assertTrue(second.file.delete())
        assertFalse(source.load(1).fromCache)
        assertEquals(cache.sizeBytes(), cache.clear())
        source.close()
        assertEquals(0L, cache.clear())
        assertTrue(runCatching { source.load(0) }.exceptionOrNull() is CancellationException)
    }

    @Test
    fun legacyWholeReplyRequiresEquivalentTextAndReplansWhenMissingOrRejected() = runBlocking {
        val cache = SpeechCache(folder.root)
        val text = "周末沿着海边散步，傍晚坐在码头看日落。".repeat(150)
        val file = cache.legacyFile("reply", "冰糖", markdownToSpeech(text))
        suspend fun source() = prepareMimoSource(cache, "reply", text, "冰糖") { error("No full-text POST") }
        for (force in listOf(false, true)) {
            file.writeBytes(testSpeechWav())
            assertTrue(file.setLastModified(10_000L))
            val legacy = source()
            assertEquals(listOf(text), legacy.segments)
            assertEquals(mapOf(0 to 10L), legacy.cachedDurations())
            assertEquals(10_000L, file.lastModified())
            assertEquals(file, legacy.load(0).file)
            if (!force) assertTrue(file.delete())
            assertTrue(runCatching { legacy.load(0, force) }.exceptionOrNull() is SpeechReplanRequiredException)
            legacy.close()
            val planned = source()
            assertTrue(planned.segments.size > 1)
            planned.close()
        }
        val markdown = "正文 https://example.org/article"
        cache.legacyFile("other", "冰糖", markdownToSpeech(markdown)).writeBytes(testSpeechWav())
        val changed = prepareMimoSource(cache, "other", markdown, "冰糖") { testSpeechWav() }
        assertFalse(changed.load(0).fromCache)
        changed.close()
    }

    @Test
    fun nothingReadableMakesNoRequest() = runBlocking {
        val result = runCatching {
            prepareMimoSource(SpeechCache(folder.root), "reply", "   ", "冰糖") { error("Unexpected request") }
        }
        assertTrue(result.exceptionOrNull() is NoSpeechTextException)
    }
}

internal fun testSpeechWav(extraChunk: Boolean = false): ByteArray {
    val dataSize = 160
    val size = 44 + dataSize + if (extraChunk) 10 else 0
    return ByteBuffer.allocate(size).order(ByteOrder.LITTLE_ENDIAN).apply {
        put("RIFF".encodeToByteArray())
        putInt(size - 8)
        put("WAVEfmt ".encodeToByteArray())
        putInt(16)
        putShort(1)
        putShort(1)
        putInt(8_000)
        putInt(16_000)
        putShort(2)
        putShort(16)
        if (extraChunk) {
            put("JUNK".encodeToByteArray())
            putInt(1)
            putShort(0) // one metadata byte plus its alignment byte
        }
        put("data".encodeToByteArray())
        putInt(dataSize)
    }.array()
}
