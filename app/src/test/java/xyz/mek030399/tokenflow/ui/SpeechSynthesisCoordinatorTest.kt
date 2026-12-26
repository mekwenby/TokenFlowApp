package xyz.mek030399.tokenflow.ui

import java.io.File
import java.io.IOException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import xyz.mek030399.tokenflow.data.ApiException
import xyz.mek030399.tokenflow.data.ChatMessage
import xyz.mek030399.tokenflow.data.GlobalChatSettings
import xyz.mek030399.tokenflow.data.SpeechReplanRequiredException
import xyz.mek030399.tokenflow.data.SpeechSource
import xyz.mek030399.tokenflow.data.TtsAudio

@OptIn(ExperimentalCoroutinesApi::class)
class SpeechSynthesisCoordinatorTest {
    private val reply = ChatMessage("answer", "conversation", role = "assistant", content = "A long reply.")

    @Test
    fun firstPlaybackUnlocksTwoRequestsAndOnlyContiguousResultsAreEnqueued() = runTest {
        val source = ControlledSource()
        val session = session(source)
        session.speak(reply, source.voice)
        runCurrent()
        assertEquals(listOf(0), source.requested)
        source.ready(0)
        runCurrent()
        assertEquals(listOf(0), player.started)
        player.event(0, SpeechPlayerPhase.PREPARING)
        runCurrent()
        assertEquals(listOf(0), source.requested)
        player.event(0, SpeechPlayerPhase.PLAYING)
        player.event(0, SpeechPlayerPhase.PLAYING, positionMs = 200)
        runCurrent()
        assertEquals(listOf(0, 1, 2), source.requested)
        assertEquals(2, source.peak)
        source.ready(2)
        runCurrent()
        assertTrue(player.appended.isEmpty())
        assertEquals(SpeechSegmentStatus.READY, session.state.value.segments[2].status)
        source.ready(1)
        runCurrent()
        assertEquals(listOf(1, 2), player.appended)
        player.event(1, SpeechPlayerPhase.PLAYING)
        runCurrent()
        assertEquals(listOf(0, 1, 2, 3), source.requested)
        assertEquals(setOf(1, 2, 3), source.window)
        session.stop()
    }

    @Test
    fun gapBuffersUntilTheMissingPartArrivesThenStartsANewEpoch() = runTest {
        val source = ControlledSource()
        val session = playing(source)
        val previous = player.epoch
        player.event(0, SpeechPlayerPhase.ENDED)
        assertEquals(SpeechPhase.BUFFERING, session.state.value.phase)
        assertEquals(1, session.state.value.index)
        source.ready(2)
        runCurrent()
        assertEquals(listOf(0), player.started)
        source.ready(1)
        runCurrent()
        assertEquals(listOf(0, 1), player.started)
        assertNotEquals(previous, player.epoch)
        player.event(1, SpeechPlayerPhase.PLAYING)
        assertEquals(listOf(2), player.appended)
        player.event(1, SpeechPlayerPhase.ERROR, epoch = previous)
        assertEquals(SpeechPhase.PLAYING, session.state.value.phase)
        session.stop()
    }

    @Test
    fun completingTheWaitingSegmentDuringPauseDoesNotRestartSpeech() = runTest {
        val source = ControlledSource()
        val session = playing(source)
        player.event(0, SpeechPlayerPhase.ENDED)
        session.toggle()
        source.ready(1)
        source.ready(2)
        runCurrent()
        assertEquals(SpeechPhase.PAUSED, session.state.value.phase)
        assertFalse(session.state.value.wantsPlay)
        assertEquals(listOf(0), player.started)
        assertEquals(listOf(0, 1, 2), source.requested)
        session.toggle()
        assertEquals(listOf(0, 1), player.started)
        player.event(1, SpeechPlayerPhase.PLAYING)
        assertEquals(listOf(2), player.appended)
        session.stop()
    }

    @Test
    fun failedPrefetchKeepsPlayingThenRetryOnlyRequestsTheMissingSegment() = runTest {
        val source = ControlledSource(3)
        val session = playing(source)
        source.fail(1, IOException("Interrupted"))
        source.ready(2)
        runCurrent()
        assertEquals(SpeechPhase.PLAYING, session.state.value.phase)
        assertNull(session.state.value.error)
        assertTrue(player.appended.isEmpty())
        player.event(0, SpeechPlayerPhase.ENDED)
        assertEquals(SpeechPhase.FAILED, session.state.value.phase)
        assertEquals(1, session.state.value.index)
        session.retry()
        runCurrent()
        assertEquals(listOf(0, 1, 2, 1), source.requested)
        assertFalse(source.calls.last().force)
        source.ready(1)
        runCurrent()
        player.event(1, SpeechPlayerPhase.PLAYING)
        assertEquals(listOf(2), player.appended)
        session.stop()
    }

    @Test
    fun skipUsesReadySuccessorAndPlaybackErrorForcesOnlyThatFile() = runTest {
        val source = ControlledSource(3)
        val session = playing(source)
        source.fail(1, IOException("Unavailable"))
        source.ready(2)
        runCurrent()
        player.event(0, SpeechPlayerPhase.ENDED)
        session.skip()
        assertEquals(listOf(0, 2), player.started)
        player.event(2, SpeechPlayerPhase.ERROR)
        assertEquals(SpeechPhase.FAILED, session.state.value.phase)
        session.retry()
        runCurrent()
        assertEquals(listOf(0, 1, 2, 2), source.requested)
        assertTrue(source.calls.last().force)
        source.ready(2)
        runCurrent()
        assertEquals(listOf(0, 2, 2), player.started)
        player.event(2, SpeechPlayerPhase.ENDED)
        assertEquals(SpeechPhase.ENDED, session.state.value.phase)
        assertTrue(source.window.isEmpty())
        session.stop()
    }

    @Test
    fun jumpReusesInFlightTargetAndStopRejectsLateLoadsAndPlayerEvents() = runTest {
        val source = ControlledSource()
        val session = playing(source)
        val oldEpoch = player.epoch
        session.jump(2)
        runCurrent()
        assertEquals(listOf(1), source.cancelled)
        assertEquals(listOf(0, 1, 2), source.requested)
        assertEquals(SpeechSegmentStatus.PENDING, session.state.value.segments[1].status)
        source.ready(2)
        runCurrent()
        assertEquals(listOf(0, 2), player.started)
        player.event(2, SpeechPlayerPhase.PLAYING)
        runCurrent()
        val currentEpoch = player.epoch
        player.event(2, SpeechPlayerPhase.ENDED, epoch = oldEpoch)
        assertEquals(SpeechPhase.PLAYING, session.state.value.phase)
        session.stop()
        runCurrent()
        player.event(2, SpeechPlayerPhase.ERROR, epoch = currentEpoch)
        assertEquals(setOf(1, 3, 4), source.cancelled.toSet())
        assertTrue(source.closed)
        assertTrue(source.window.isEmpty())
        assertEquals(SpeechPhase.IDLE, session.state.value.phase)
        assertEquals(listOf(0, 2), player.started)
        assertTrue(player.appended.isEmpty())
    }

    @Test
    fun backgroundPausesCancelsPrefetchAndRequiresExplicitResume() = runTest {
        val source = ControlledSource()
        val session = playing(source)
        session.setForeground(false)
        runCurrent()
        assertEquals(setOf(1, 2), source.cancelled.toSet())
        session.setForeground(true)
        player.event(0, SpeechPlayerPhase.PLAYING)
        assertEquals(SpeechPhase.PAUSED, session.state.value.phase)
        assertEquals(0, player.resumes)
        session.toggle()
        player.event(0, SpeechPlayerPhase.PLAYING)
        runCurrent()
        assertEquals(1, player.resumes)
        assertEquals(listOf(0, 1, 2, 1, 2), source.requested)
        session.release()
        assertTrue(player.released)
        assertTrue(source.closed)
    }

    @Test
    fun ownerChangeStopsPromptlyAndMessagesCannotTakeOverAnotherQueue() = runTest {
        val source = ControlledSource()
        val session = playing(source)
        val app = AppUiState(
            activeConversationId = reply.conversationId,
            messages = mapOf(reply.conversationId to listOf(reply)),
            globalSettings = GlobalChatSettings(mimoTtsConfigured = true, mimoTtsVoice = source.voice),
        )
        session.validateOwner(app)
        assertEquals(SpeechPhase.PLAYING, session.state.value.phase)
        session.validateOwner(app.copy(messages = mapOf(reply.conversationId to listOf(reply.copy(content = "Changed")))))
        assertEquals(SpeechPhase.IDLE, session.state.value.phase)
        assertTrue(source.closed)
    }

    @Test
    fun stalePreparationIsClosedWithoutStartingAfterReplacement() = runTest {
        val old = ControlledSource()
        val replacement = ControlledSource()
        val gate = CompletableDeferred<Unit>()
        val session = SpeechSynthesisCoordinator(backgroundScope, runtime) { message, _ ->
            if (message == reply) {
                try { gate.await() } catch (_: CancellationException) { /* simulate a late callback */ }
                old
            } else replacement
        }
        session.speak(reply, old.voice)
        runCurrent()
        session.speak(reply.copy(id = "replacement"), replacement.voice)
        runCurrent()
        assertTrue(old.closed)
        assertTrue(old.requested.isEmpty())
        assertEquals(listOf(0), replacement.requested)
        assertEquals("replacement", session.state.value.messageId)
        session.stop()
    }

    @Test
    fun missingLegacyRecordingReplansOnceAndCannotLoopOnRepeatedLoss() = runTest {
        val legacy = ControlledSource(1)
        val replacement = ControlledSource(4)
        val session = session(legacy, replacement)
        session.speak(reply, legacy.voice)
        runCurrent()
        legacy.fail(0, SpeechReplanRequiredException())
        runCurrent()
        assertTrue(legacy.closed)
        assertEquals(4, session.state.value.segments.size)
        assertEquals(listOf(0), replacement.requested)
        replacement.fail(0, SpeechReplanRequiredException())
        runCurrent()
        assertEquals(SpeechPhase.FAILED, session.state.value.phase)
        assertTrue(player.started.isEmpty())
        session.stop()
    }

    @Test
    fun accountFailureBlocksAdditionalPrefetchUntilRetry() = runTest {
        val source = ControlledSource()
        val session = playing(source)
        source.fail(2, ApiException(402, message = "No credit"))
        source.ready(1)
        runCurrent()
        player.event(1, SpeechPlayerPhase.PLAYING)
        runCurrent()
        assertEquals(listOf(0, 1, 2), source.requested)
        player.event(1, SpeechPlayerPhase.ENDED)
        assertEquals(SpeechPhase.FAILED, session.state.value.phase)
        session.retry()
        runCurrent()
        assertEquals(listOf(0, 1, 2, 2), source.requested)
        session.stop()
    }

    @Test
    fun laterQuotaFailureCannotBlockCompletionOfAnEarlierPendingRequest() = runTest {
        val source = ControlledSource()
        val session = playing(source)
        source.fail(2, ApiException(402, message = "Quota"))
        runCurrent()
        player.event(0, SpeechPlayerPhase.ENDED)
        assertEquals(SpeechPhase.BUFFERING, session.state.value.phase)
        source.ready(1)
        runCurrent()
        assertEquals(listOf(0, 1), player.started)
        player.event(1, SpeechPlayerPhase.PLAYING)
        player.event(1, SpeechPlayerPhase.ENDED)
        assertEquals(2, session.state.value.index)
        assertEquals(SpeechPhase.FAILED, session.state.value.phase)
        session.retry()
        runCurrent()
        assertEquals(listOf(0, 1, 2, 2), source.requested)
        session.stop()
    }

    @Test
    fun refreshSurvivesANetworkFailureUntilBadAudioIsReplaced() = runTest {
        val source = ControlledSource(1)
        val session = playing(source)
        player.event(0, SpeechPlayerPhase.ERROR)
        session.retry()
        runCurrent()
        source.fail(0, IOException())
        runCurrent()
        session.retry()
        runCurrent()
        assertEquals(listOf(false, true, true), source.calls.map { it.force })
        source.ready(0)
        runCurrent()
        player.event(0, SpeechPlayerPhase.ENDED)
        session.toggle()
        runCurrent()
        assertFalse(source.calls.last().force)
        session.stop()
    }

    private val player = FakeOutput()
    private val runtime = SpeechRuntime { listener -> player.apply { callback = listener } }

    private fun TestScope.session(vararg sources: ControlledSource): SpeechSynthesisCoordinator {
        val iterator = sources.iterator()
        return SpeechSynthesisCoordinator(backgroundScope, runtime) { _, _ -> iterator.next() }
    }

    private fun TestScope.playing(source: ControlledSource): SpeechSynthesisCoordinator {
        val session = session(source)
        session.speak(reply, source.voice)
        runCurrent()
        source.ready(0)
        runCurrent()
        player.event(0, SpeechPlayerPhase.PLAYING)
        runCurrent()
        return session
    }

    private class ControlledSource(size: Int = 5) : SpeechSource {
        data class Call(val index: Int, val force: Boolean, val result: CompletableDeferred<Unit> = CompletableDeferred())
        override val voice = "冰糖"
        override val segments = List(size) { "part-$it" }
        val calls = mutableListOf<Call>()
        val requested get() = calls.map { it.index }
        val cancelled = mutableListOf<Int>()
        var window = emptySet<Int>()
        var closed = false
        var peak = 0
        private var active = 0

        override suspend fun load(index: Int, force: Boolean): TtsAudio {
            val call = Call(index, force)
            calls += call
            peak = maxOf(peak, ++active)
            try {
                call.result.await()
            } catch (_: CancellationException) {
                // Cancellation can race a remote callback. Deliberately return a stale success.
                cancelled += index
            } finally {
                active--
            }
            return TtsAudio(File("part-$index.wav"), fromCache = false, durationMs = 1_000L)
        }

        fun ready(index: Int) = calls.last { it.index == index }.result.complete(Unit)
        fun fail(index: Int, error: Exception) = calls.last { it.index == index }.result.completeExceptionally(error)
        override fun protect(indices: Set<Int>) { window = indices }
        override fun close() {
            closed = true
            window = emptySet()
        }
    }

    private class FakeOutput : SpeechOutput {
        lateinit var callback: (SpeechPlayerEvent) -> Unit
        var epoch = 0L
        var released = false
        var resumes = 0
        val started = mutableListOf<Int>()
        val appended = mutableListOf<Int>()

        fun event(index: Int, phase: SpeechPlayerPhase, epoch: Long = this.epoch, positionMs: Long = 0L) {
            callback(SpeechPlayerEvent(epoch, index, phase, positionMs))
        }

        override fun start(epoch: Long, index: Int, path: String, positionMs: Long, play: Boolean) {
            this.epoch = epoch
            started += index
        }
        override fun append(index: Int, path: String) { appended += index }
        override fun pause() = Unit
        override fun resume() { resumes++ }
        override fun seek(positionMs: Long) = Unit
        override fun setSpeed(speed: Float) = Unit
        override fun stop() = Unit
        override fun release() { released = true }
    }
}
