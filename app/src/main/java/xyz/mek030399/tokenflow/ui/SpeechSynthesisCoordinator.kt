package xyz.mek030399.tokenflow.ui

import android.content.Context
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.Job
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import xyz.mek030399.tokenflow.R
import xyz.mek030399.tokenflow.data.ApiException
import xyz.mek030399.tokenflow.data.ChatDisplayPreferences
import xyz.mek030399.tokenflow.data.ChatMessage
import xyz.mek030399.tokenflow.data.ConfigurationException
import xyz.mek030399.tokenflow.data.NoSpeechTextException
import xyz.mek030399.tokenflow.data.SpeechReplanRequiredException
import xyz.mek030399.tokenflow.data.SpeechSource
import xyz.mek030399.tokenflow.data.TtsAudio

/** No activity references. The ViewModel owns one lazy player even when Compose recreates the chat. */
internal class SpeechRuntime(
    val initialSpeed: Float = 1f,
    val saveSpeed: (Float) -> Unit = {},
    val createOutput: ((SpeechPlayerEvent) -> Unit) -> SpeechOutput,
) {
    companion object {
        fun android(context: Context): SpeechRuntime {
            val application = context.applicationContext
            val preferences = ChatDisplayPreferences(application)
            return SpeechRuntime(preferences.readSpeechSpeed(), preferences::writeSpeechSpeed) {
                SpeechPlaybackController(application, it)
            }
        }
    }
}

/**
 * Main-thread owner of a single reading session. A source is immutable for this reply and voice.
 * File paths only live in the current window. On a jump we ask the cache to revalidate old files.
 */
internal class SpeechSynthesisCoordinator(
    private val scope: CoroutineScope,
    private val runtime: SpeechRuntime,
    private val prepare: suspend (ChatMessage, String) -> SpeechSource,
) : SpeechActions {
    private val mutableState = MutableStateFlow(SpeechSessionState(speed = runtime.initialSpeed))
    val state = mutableState.asStateFlow()
    private var current: SpeechSessionState
        get() = mutableState.value
        set(value) { mutableState.value = value }

    private var output: SpeechOutput? = null
    private var message: ChatMessage? = null
    private var voice = ""
    private var source: SpeechSource? = null
    private var planning: Job? = null
    private var cacheLookup: Job? = null
    private val needsRefresh = mutableSetOf<Int>()
    private val requests = mutableMapOf<Int, Job>()
    private val permits = Semaphore(2)
    private val audio = mutableMapOf<Int, TtsAudio>()
    private val errors = mutableMapOf<Int, UiText>()
    private var blocked: UiText? = null
    private var playerEpoch = 0L
    private var tail = -1
    private var replanned = false
    private var foreground = true
    private var closed = false

    fun speak(reply: ChatMessage, selectedVoice: String) {
        if (closed || !foreground || reply.role != "assistant" || reply.status != "completed") return
        if (sameReply(reply) && voice == selectedVoice) {
            toggle()
            return
        }
        stop()
        message = reply
        voice = selectedVoice
        current = SpeechSessionState(
            messageId = reply.id, conversationId = reply.conversationId, speed = current.speed,
            phase = SpeechPhase.PREPARING, wantsPlay = true,
        )
        plan()
    }

    private fun sameReply(reply: ChatMessage?) = reply != null && reply.id == message?.id &&
        reply.conversationId == message?.conversationId && reply.status == "completed" &&
        reply.role == "assistant" && reply.content == message?.content

    /** Also covers implicit navigation (share, notifications, search) and message deletion. */
    fun validateOwner(app: AppUiState) {
        val active = message ?: return
        if (app.screen != AppScreen.CHAT || app.activeConversationId != active.conversationId ||
            !app.globalSettings.mimoTtsConfigured || app.globalSettings.mimoTtsVoice != voice ||
            !sameReply(app.activeMessages.firstOrNull { it.id == active.id })) stop()
    }

    private fun plan() {
        val reply = message ?: return
        planning?.cancel()
        val task = scope.launch(start = CoroutineStart.LAZY) {
            try {
                val prepared = prepare(reply, voice)
                if (planning !== coroutineContext[Job]) {
                    prepared.close()
                    return@launch
                }
                planning = null
                source = prepared
                if (prepared.segments.isEmpty()) throw NoSpeechTextException()
                current = current.copy(segments = prepared.segments.map { SpeechSegment(it) })
                drive()
                // Do not delay the first request while checking which later parts are already cached.
                cacheLookup = scope.launch lookup@{
                    val durations = try {
                        prepared.cachedDurations()
                    } catch (cancelled: CancellationException) {
                        throw cancelled
                    } catch (_: Exception) {
                        return@lookup // The cache is still checked at point of use.
                    }
                    ensureActive()
                    if (source === prepared && durations.isNotEmpty()) {
                        current = current.copy(segments = current.segments.mapIndexed { i, item ->
                            val duration = durations[i]
                            if (duration != null && item.status == SpeechSegmentStatus.PENDING && i !in needsRefresh)
                                item.copy(status = SpeechSegmentStatus.READY, durationMs = duration)
                            else item
                        })
                    }
                }
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (error: Exception) {
                ensureActive()
                planning = null
                source?.close()
                source = null
                current = current.copy(phase = SpeechPhase.FAILED, error = speechError(error), wantsPlay = false)
            }
        }
        planning = task
        task.start()
    }

    private fun updateSegment(index: Int, status: SpeechSegmentStatus, durationMs: Long = 0L) {
        val old = current.segments.getOrNull(index) ?: return
        val next = old.copy(status = status, durationMs = durationMs.takeIf { it > 0 } ?: old.durationMs)
        if (old != next) {
            current = current.copy(segments = current.segments.toMutableList().apply { this[index] = next })
        }
    }

    private fun request(index: Int) {
        val plan = source ?: return
        if (index !in current.segments.indices || index in requests || index in audio || index in errors ||
            !foreground || !current.wantsPlay || blocked != null) return
        updateSegment(index, SpeechSegmentStatus.LOADING)
        val job = scope.launch(start = CoroutineStart.LAZY) {
            val loaded = try {
                permits.withPermit { plan.load(index, force = index in needsRefresh) }
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (error: Exception) {
                ensureActive()
                if (source !== plan || requests[index] !== coroutineContext[Job]) return@launch
                requests.remove(index)
                if (error is SpeechReplanRequiredException && !replanned) {
                    replanned = true
                    resetQueue()
                    plan.close()
                    source = null
                    current = current.copy(index = 0, segments = emptyList(), positionMs = 0L)
                    this@SpeechSynthesisCoordinator.plan()
                    return@launch
                }
                val reason = speechError(error)
                errors[index] = reason
                if (error is ApiException && error.status in setOf(401, 402, 403)) blocked = reason
                updateSegment(index, SpeechSegmentStatus.FAILED)
                drive()
                return@launch
            }
            ensureActive()
            if (source !== plan || requests[index] !== coroutineContext[Job]) return@launch
            requests.remove(index)
            needsRefresh.remove(index)
            audio[index] = loaded
            updateSegment(index, SpeechSegmentStatus.READY, loaded.durationMs)
            drive()
        }
        requests[index] = job
        job.start()
    }

    /** Never enqueue a file across a missing segment, even when requests finish out of order. */
    private fun drive() {
        val plan = source ?: return
        val index = current.index
        val last = minOf(index + 2, current.segments.lastIndex)
        val window = (index..last).toSet()
        plan.protect(window)
        audio.keys.retainAll(window)
        if (!foreground || !current.wantsPlay || current.phase == SpeechPhase.ENDED) return
        if (tail < 0) {
            val file = audio[index]
            if (file == null) {
                // A later prefetch can hit a quota limit before this request finishes.
                if (index in requests) return
                val failure = errors[index] ?: blocked
                if (failure != null) {
                    failAt(index, failure)
                } else {
                    request(index)
                }
                return
            }
            try {
                val player = output ?: runtime.createOutput(::onPlayerEvent).also { output = it }
                tail = index
                player.setSpeed(current.speed)
                player.start(++playerEpoch, index, file.file.absolutePath, current.positionMs, true)
            } catch (_: RuntimeException) {
                failAt(index, UiText.Resource(R.string.speech_playback_failed))
            }
            return
        }
        while (tail < last && tail >= index) {
            val next = audio[tail + 1] ?: break
            val nextIndex = tail + 1
            try {
                output?.append(nextIndex, next.file.absolutePath)
                tail = nextIndex
            } catch (_: RuntimeException) {
                // Keep the current audio playing. A new queue can start when we reach its end.
                break
            }
        }
        if (current.phase == SpeechPhase.PLAYING) {
            for (i in index + 1..last) {
                if (i in errors) break
                request(i)
            }
        }
    }

    private fun onPlayerEvent(event: SpeechPlayerEvent) {
        val i = event.index
        if (event.epoch != playerEpoch || i !in current.index..tail || closed) return
        val changed = current.index != i
        if (event.durationMs > 0) updateSegment(i, SpeechSegmentStatus.READY, event.durationMs)
        val wasPlaying = current.phase == SpeechPhase.PLAYING
        val position = current.copy(index = i, positionMs = event.positionMs.coerceAtLeast(0L))
        when (event.phase) {
            SpeechPlayerPhase.PLAYING, SpeechPlayerPhase.PREPARING -> {
                if (!foreground || !current.wantsPlay) return
                current = position.copy(phase = if (event.phase == SpeechPlayerPhase.PLAYING) SpeechPhase.PLAYING else SpeechPhase.BUFFERING)
                if (changed || !wasPlaying && current.phase == SpeechPhase.PLAYING) drive()
            }
            SpeechPlayerPhase.PAUSED -> {
                current = position.copy(phase = SpeechPhase.PAUSED, wantsPlay = false)
            }
            SpeechPlayerPhase.ERROR -> {
                current = position
                audio.remove(i)
                needsRefresh += i
                failAt(i, UiText.Resource(R.string.speech_playback_failed))
            }
            SpeechPlayerPhase.ENDED -> {
                invalidatePlayer()
                if (i == current.segments.lastIndex) {
                    current = position.copy(phase = SpeechPhase.ENDED, wantsPlay = false,
                        positionMs = current.segments[i].durationMs.takeIf { it > 0 } ?: position.positionMs)
                    source?.protect(emptySet())
                    audio.clear()
                } else {
                    current = position.copy(index = i + 1, positionMs = 0L,
                        phase = if (current.wantsPlay) SpeechPhase.BUFFERING else SpeechPhase.PAUSED)
                    drive()
                }
            }
        }
    }

    private fun failAt(index: Int, reason: UiText) {
        invalidatePlayer()
        errors[index] = reason
        updateSegment(index, SpeechSegmentStatus.FAILED)
        current = current.copy(phase = SpeechPhase.FAILED, error = reason, wantsPlay = false)
    }

    private fun invalidatePlayer() {
        playerEpoch++
        tail = -1
        output?.stop()
    }

    private fun cancelRequests(keep: Set<Int> = emptySet()) {
        (requests.keys - keep).forEach { index ->
            requests.remove(index)?.cancel()
            updateSegment(index, SpeechSegmentStatus.PENDING)
        }
    }

    private fun resetQueue() {
        invalidatePlayer()
        cancelRequests()
        cacheLookup?.cancel()
        cacheLookup = null
        needsRefresh.clear()
        audio.clear()
        errors.clear()
        blocked = null
    }

    override fun stop() {
        planning?.cancel()
        planning = null
        resetQueue()
        source?.close()
        source = null
        replanned = false
        message = null
        current = SpeechSessionState(speed = current.speed)
    }

    fun release() {
        closed = true
        stop()
        output?.release()
        output = null
    }

    override fun toggle() {
        if (!foreground || message == null) return
        when {
            current.phase == SpeechPhase.FAILED -> retry()
            current.phase == SpeechPhase.ENDED -> move(0, true)
            current.wantsPlay -> pause()
            else -> {
                current = current.copy(wantsPlay = true, phase = SpeechPhase.BUFFERING)
                if (tail >= 0) output?.resume()
                if (source == null && planning == null) plan() else drive()
            }
        }
    }

    private fun pause() {
        current = current.copy(phase = SpeechPhase.PAUSED, wantsPlay = false)
        output?.pause()
    }

    fun setForeground(visible: Boolean) {
        foreground = visible
        if (!visible && message != null) {
            if (current.wantsPlay) pause()
            planning?.cancel()
            planning = null
            cancelRequests()
        }
    }

    override fun jump(index: Int) {
        if (!foreground || index !in current.segments.indices) return
        move(index, current.phase != SpeechPhase.PAUSED)
    }

    private fun move(index: Int, play: Boolean) {
        invalidatePlayer()
        // A jump may retain a request already fetching the target. All other work is optional.
        cancelRequests(if (play) setOf(index) else emptySet())
        audio.keys.retainAll(setOf(index))
        current = current.copy(index = index, positionMs = 0L, wantsPlay = play, error = null,
            phase = if (play) SpeechPhase.BUFFERING else SpeechPhase.PAUSED)
        drive()
    }

    override fun seek(positionMs: Long) {
        val item = current.segments.getOrNull(current.index) ?: return
        if (item.durationMs <= 0 || current.phase == SpeechPhase.FAILED || !foreground) return
        val offset = positionMs.coerceIn(0L, item.durationMs)
        if (current.phase == SpeechPhase.ENDED) current = current.copy(phase = SpeechPhase.PAUSED)
        current = current.copy(positionMs = offset)
        if (tail >= 0) output?.seek(offset)
    }

    override fun retry() {
        if (!foreground || current.phase != SpeechPhase.FAILED || message == null) return
        val index = current.index
        errors.remove(index)
        blocked = null
        current = current.copy(phase = SpeechPhase.PREPARING, error = null, wantsPlay = true)
        if (source == null) plan() else drive()
    }

    override fun skip() {
        if (current.phase == SpeechPhase.FAILED) jump(current.index + 1)
    }

    override fun setSpeed(speed: Float) {
        if (speed !in .5f..2f || speed * 4 != (speed * 4).toInt().toFloat()) return
        current = current.copy(speed = speed)
        output?.setSpeed(speed)
        runtime.saveSpeed(speed)
    }
}

private fun speechError(error: Exception): UiText = when (error) {
    is NoSpeechTextException -> UiText.Resource(R.string.speech_empty_text)
    is ConfigurationException -> UiText.Resource(R.string.speech_invalid_settings)
    is ApiException -> when (error.status) {
        401, 403 -> UiText.Resource(R.string.speech_invalid_settings)
        402 -> UiText.Resource(R.string.speech_no_credit)
        429 -> UiText.Resource(R.string.speech_limited)
        else -> UiText.Resource(R.string.speech_http_error, listOf(error.status))
    }
    else -> UiText.Resource(R.string.speech_generation_error)
}
