package xyz.mek030399.tokenflow.ui

internal enum class SpeechPhase { IDLE, PREPARING, BUFFERING, PLAYING, PAUSED, FAILED, ENDED }
internal enum class SpeechSegmentStatus { PENDING, LOADING, READY, FAILED }

internal data class SpeechSegment(
    val text: String,
    val status: SpeechSegmentStatus = SpeechSegmentStatus.PENDING,
    val durationMs: Long = 0L,
)

internal data class SpeechSessionState(
    val messageId: String? = null,
    val conversationId: String? = null,
    val segments: List<SpeechSegment> = emptyList(),
    val index: Int = 0,
    val phase: SpeechPhase = SpeechPhase.IDLE,
    val positionMs: Long = 0L,
    val speed: Float = 1f,
    val error: UiText? = null,
    val wantsPlay: Boolean = false,
)

internal interface SpeechActions {
    fun toggle()
    fun stop()
    fun jump(index: Int)
    fun setSpeed(speed: Float)
    fun seek(positionMs: Long)
    fun retry()
    fun skip()
}

internal enum class SpeechPlayerPhase { PREPARING, PLAYING, PAUSED, ENDED, ERROR }

internal data class SpeechPlayerEvent(
    val epoch: Long,
    val index: Int,
    val phase: SpeechPlayerPhase,
    val positionMs: Long = 0L,
    val durationMs: Long = 0L,
)

/** Main-thread player. Only contiguous files are submitted, with a new epoch after each seek to another segment. */
internal interface SpeechOutput {
    fun start(epoch: Long, index: Int, path: String, positionMs: Long, play: Boolean)
    fun append(index: Int, path: String)
    fun pause()
    fun resume()
    fun seek(positionMs: Long)
    fun setSpeed(speed: Float)
    fun stop()
    fun release()
}
