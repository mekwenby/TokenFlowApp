package xyz.mek030399.tokenflow.ui

import android.os.SystemClock
import android.util.Log
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.test.platform.app.InstrumentationRegistry
import java.io.File
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.util.concurrent.LinkedBlockingQueue
import java.util.concurrent.TimeUnit
import kotlin.math.PI
import kotlin.math.sin
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test

class SpeechPlaybackControllerTest {
    private data class Sample(val event: SpeechPlayerEvent, val elapsedMs: Long)

    // Keep an Activity in the foreground so Android 15+ can grant media audio focus.
    @get:Rule val compose = createComposeRule()
    private val instrumentation = InstrumentationRegistry.getInstrumentation()
    private val events = LinkedBlockingQueue<Sample>()
    private lateinit var controller: SpeechPlaybackController
    private lateinit var wave: File

    @Before
    fun setUp() {
        val context = instrumentation.targetContext
        wave = File.createTempFile("speech-player-", ".wav", context.cacheDir)
        controller = SpeechPlaybackController(context) { events.offer(Sample(it, SystemClock.elapsedRealtime())) }
    }

    @After
    fun cleanUp() {
        instrumentation.runOnMainSync { controller.release() }
        wave.delete()
    }

    @Test
    fun validWaveReportsPositionAndSupportsPauseSeekAndResume() {
        wave.writeBytes(testWave(2_500))
        controller.setSpeed(.75f)
        controller.start(1L, 0, wave.absolutePath, 0L, true)
        val playing = await { it.phase == SpeechPlayerPhase.PLAYING && it.positionMs > 0 }
        assertTrue(playing.durationMs in 2_400L..2_600L)
        controller.pause()
        await { it.phase == SpeechPlayerPhase.PAUSED }
        controller.seek(1_200L)
        await { it.phase == SpeechPlayerPhase.PAUSED && it.positionMs in 1_100L..1_300L }
        controller.setSpeed(1.75f)
        controller.resume()
        await { it.phase == SpeechPlayerPhase.PLAYING && it.positionMs >= 1_100L }
    }

    @Test
    fun appendMaintainsPauseAndOnlyEndsAfterTheLastContiguousSegment() {
        wave.writeBytes(testWave(700))
        controller.start(3L, 4, wave.absolutePath, 0L, false)
        await { it.phase == SpeechPlayerPhase.PAUSED && it.durationMs > 0 }
        instrumentation.runOnMainSync {
            controller.append(6, wave.absolutePath)
            controller.append(5, wave.absolutePath)
            controller.append(5, wave.absolutePath)
        }
        assertTrue(events.none { it.event.phase == SpeechPlayerPhase.PLAYING })
        controller.resume()
        val first = awaitSample { it.index == 4 && it.phase == SpeechPlayerPhase.PLAYING && it.durationMs > 0 }
        val second = awaitSample {
            assertTrue("Stopped before next segment", it.phase != SpeechPlayerPhase.ENDED)
            it.index == 5 && it.phase == SpeechPlayerPhase.PLAYING
        }
        // Both samples are taken on the main looper at 1×, after resume, without further user actions.
        val firstEnd = first.elapsedMs + first.event.durationMs - first.event.positionMs
        val secondStart = second.elapsedMs - second.event.positionMs
        val waitMs = (secondStart - firstEnd).coerceAtLeast(0L)
        Log.i("TokenFlowTtsTest", "segment_transition_wait_ms=$waitMs")
        val ended = await { it.phase == SpeechPlayerPhase.ENDED }
        assertEquals(3L, ended.epoch)
        assertEquals(5, ended.index)
    }

    @Test
    fun replacingTheQueueAndStoppingCannotLeakOldCallbacks() {
        wave.writeBytes(testWave(1_500))
        controller.start(10L, 1, wave.absolutePath, 0L, true)
        await { it.phase == SpeechPlayerPhase.PLAYING }
        instrumentation.runOnMainSync {
            events.clear()
            controller.start(11L, 8, wave.absolutePath, 300L, false)
        }
        await {
            assertEquals(11L, it.epoch)
            assertEquals(8, it.index)
            it.phase == SpeechPlayerPhase.PAUSED && it.durationMs > 0
        }
        instrumentation.runOnMainSync {
            events.clear()
            controller.stop()
            controller.release()
            controller.resume()
        }
        instrumentation.waitForIdleSync()
        assertTrue(events.isEmpty())
    }

    @Test
    fun missingCacheEntryReportsTheAffectedSegment() {
        controller.start(12L, 7, wave.absolutePath + ".missing", 0L, true)
        val error = await { it.phase == SpeechPlayerPhase.ERROR }
        assertEquals(12L, error.epoch)
        assertEquals(7, error.index)
    }

    private fun await(predicate: (SpeechPlayerEvent) -> Boolean) = awaitSample(predicate).event

    private fun awaitSample(predicate: (SpeechPlayerEvent) -> Boolean): Sample {
        val deadline = System.nanoTime() + TimeUnit.SECONDS.toNanos(8)
        var last: SpeechPlayerEvent? = null
        while (true) {
            val sample = events.poll(deadline - System.nanoTime(), TimeUnit.NANOSECONDS)
                ?: error("Timed out waiting for playback. Last event was $last")
            val event = sample.event
            if (predicate(event)) return sample
            check(event.phase != SpeechPlayerPhase.ERROR) { "Unexpected playback failure: $event" }
            last = event
        }
    }

}

internal fun testWave(milliseconds: Int): ByteArray {
    val sampleRate = 24_000
    val sampleCount = sampleRate * milliseconds / 1_000
    val dataSize = sampleCount * 2
    return ByteBuffer.allocate(44 + dataSize).order(ByteOrder.LITTLE_ENDIAN).apply {
        put("RIFF".encodeToByteArray())
        putInt(36 + dataSize)
        put("WAVEfmt ".encodeToByteArray())
        putInt(16)
        putShort(1.toShort())
        putShort(1.toShort())
        putInt(sampleRate)
        putInt(sampleRate * 2)
        putShort(2.toShort())
        putShort(16.toShort())
        put("data".encodeToByteArray())
        putInt(dataSize)
        repeat(sampleCount) { index ->
            putShort((sin(2.0 * PI * 440.0 * index / sampleRate) * 4_000).toInt().toShort())
        }
    }.array()
}
