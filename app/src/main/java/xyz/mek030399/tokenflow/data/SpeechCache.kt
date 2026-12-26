package xyz.mek030399.tokenflow.data

import java.io.File
import java.io.IOException
import java.io.RandomAccessFile
import java.nio.file.Files
import java.nio.file.StandardCopyOption.ATOMIC_MOVE
import java.nio.file.StandardCopyOption.REPLACE_EXISTING
import java.security.MessageDigest
import java.util.concurrent.ConcurrentHashMap
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/** All disk work runs on the caller's IO dispatcher. Window changes never wait on disk or HTTP. */
internal class SpeechCache(
    private val directory: File,
    private val byteLimit: Long = 256L * 1024 * 1024,
) {
    private val segments = File(directory, "v2")
    private val windows = ConcurrentHashMap<Any, Set<File>>()
    private val disk = Mutex()
    private val rejectedLegacy = ConcurrentHashMap.newKeySet<File>()
    // Bound lock memory even when reading thousands of distinct segments.
    private val writers = Array(64) { Mutex() }

    fun segmentFile(messageId: String, voice: String, text: String): File =
        hashedFile(segments, "segment-v2\u0000${MimoTtsClient.MODEL}\u0000$messageId\u0000$voice\u0000$text")

    fun legacyFile(messageId: String, voice: String, text: String): File =
        hashedFile(directory, "$messageId\u0000$voice\u0000$text")

    private fun hashedFile(parent: File, key: String): File {
        val digest = MessageDigest.getInstance("SHA-256").digest(key.encodeToByteArray())
        val hash = buildString(64) {
            val hex = "0123456789abcdef"
            for (byte in digest) {
                append(hex[(byte.toInt() ushr 4) and 15])
                append(hex[byte.toInt() and 15])
            }
        }
        return File(parent, "$hash.wav")
    }

    fun protect(owner: Any, files: Set<File>) {
        if (files.isEmpty()) windows.remove(owner) else windows[owner] = files
    }

    fun peekDuration(file: File): Long? = if (file in rejectedLegacy) null else speechWavDurationMs(file)

    /** A best-effort snapshot. Atomic replacement lets readers inspect headers without the writer lock. */
    suspend fun cachedDurations(files: List<File>): Map<Int, Long> {
        val context = currentCoroutineContext()
        // For long replies list the directory once, avoiding a stat for every missing part.
        val present = if (files.size > 8) {
            segments.list { _, name -> name.endsWith(".wav") }?.toHashSet() ?: return emptyMap()
        } else null
        val measured = mutableMapOf<File, Long>()
        return buildMap {
            files.forEachIndexed { index, file ->
                context.ensureActive()
                if (present != null && file.name !in present) return@forEachIndexed
                val duration = measured.getOrPut(file) { peekDuration(file) ?: 0L }
                if (duration > 0L) put(index, duration)
            }
        }
    }

    suspend fun find(file: File): TtsAudio? = disk.withLock {
        val duration = peekDuration(file) ?: return@withLock null
        file.setLastModified(System.currentTimeMillis())
        TtsAudio(file, fromCache = true, durationMs = duration)
    }

    suspend fun discardLegacy(file: File) = disk.withLock {
        if (file.exists() && !file.delete()) rejectedLegacy += file
    }

    suspend fun load(file: File, force: Boolean, fetch: suspend () -> ByteArray): TtsAudio =
        writers[file.hashCode() and (writers.size - 1)].withLock {
            if (!force) find(file)?.let { return@withLock it }
            val bytes = fetch()
            disk.withLock {
                currentCoroutineContext().ensureActive()
                val parent = file.parentFile ?: throw IOException("Speech cache unavailable")
                if (!parent.isDirectory && !parent.mkdirs() && !parent.isDirectory) {
                    throw IOException("Speech cache unavailable")
                }
                val temporary = File.createTempFile("speech-", ".tmp", parent)
                try {
                    temporary.writeBytes(bytes)
                    val duration = speechWavDurationMs(temporary) ?: throw IOException("Invalid WAV audio")
                    currentCoroutineContext().ensureActive()
                    // Never unlink the previous valid copy before a replacement is ready.
                    Files.move(temporary.toPath(), file.toPath(), ATOMIC_MOVE, REPLACE_EXISTING)
                    trim(byteLimit, keep = file)
                    TtsAudio(file, fromCache = false, durationMs = duration)
                } finally {
                    temporary.delete()
                }
            }
        }

    suspend fun sizeBytes(): Long = disk.withLock { trim(byteLimit) }

    suspend fun clear(): Long = disk.withLock { trim(0) }

    private fun trim(limit: Long, keep: File? = null): Long {
        val files = buildList {
            for (parent in listOf(directory, segments)) {
                for (file in parent.listFiles().orEmpty()) {
                    if (!file.isFile) continue
                    when (file.extension) {
                        // No writer can have an open temporary file under the disk lock.
                        "tmp" -> file.delete()
                        "wav" -> add(file)
                    }
                }
            }
        }
        var total = files.sumOf { it.length() }
        if (total <= limit) return total
        for (file in files.sortedBy(File::lastModified)) {
            if (total <= limit) break
            if (file == keep || windows.values.any { file in it }) continue
            val size = file.length()
            if (file.delete()) total -= size
        }
        return total
    }
}

/** RIFF chunk offsets are unsigned little-endian. Audio may have metadata before or after data. */
internal fun speechWavDurationMs(file: File): Long? {
    if (!file.isFile) return null
    return try {
        RandomAccessFile(file, "r").use { wav ->
            fun tag() = ByteArray(4).also(wav::readFully).decodeToString()
            fun uint32() = Integer.reverseBytes(wav.readInt()).toLong() and 0xffffffffL
            fun uint16() = java.lang.Short.reverseBytes(wav.readShort()).toInt() and 0xffff

            val end = wav.length()
            if (end <= 44 || tag() != "RIFF" || uint32() + 8 != end || tag() != "WAVE") return null
            var byteRate = 0L
            var blockAlign = 0
            var dataBytes = 0L
            while (wav.filePointer < end) {
                if (end - wav.filePointer < 8) return null
                val id = tag()
                val size = uint32()
                val next = wav.filePointer + size
                if (next > end) return null
                when (id) {
                    "fmt " -> {
                        if (size < 16 || byteRate != 0L) return null
                        val format = uint16()
                        val channels = uint16()
                        val sampleRate = uint32()
                        byteRate = uint32()
                        blockAlign = uint16()
                        val bits = uint16()
                        if (format == 0 || channels == 0 || sampleRate == 0L ||
                            byteRate == 0L || blockAlign == 0 || bits == 0
                        ) return null
                        if (format == 1 || format == 3) {
                            if (byteRate != sampleRate * blockAlign || blockAlign != channels * ((bits + 7) / 8)) return null
                        }
                    }
                    "data" -> {
                        if (byteRate == 0L || dataBytes != 0L || size == 0L || size % blockAlign != 0L) return null
                        dataBytes = size
                    }
                }
                wav.seek(next + (size and 1L))
            }
            if (dataBytes == 0L) null else ((dataBytes * 1000L + byteRate / 2L) / byteRate).coerceAtLeast(1L)
        }
    } catch (_: IOException) {
        null
    }
}
