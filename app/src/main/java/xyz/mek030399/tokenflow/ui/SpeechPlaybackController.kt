package xyz.mek030399.tokenflow.ui

import android.content.Context
import android.net.Uri
import android.os.Handler
import android.os.Looper
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer
import java.io.File

/** One local WAV playlist at a time. All Media3 operations and callbacks run on the main looper. */
internal class SpeechPlaybackController(
    context: Context,
    private val onEvent: (SpeechPlayerEvent) -> Unit,
) : SpeechOutput {
    private val appContext = context.applicationContext
    private val main = Handler(Looper.getMainLooper())
    private var player: ExoPlayer? = null
    private var queue: Queue? = null
    private var speed = 1f
    private var released = false

    private fun onMain(action: () -> Unit) {
        if (Looper.myLooper() == main.looper) {
            if (!released) action()
        } else {
            main.post { if (!released) action() }
        }
    }

    private fun createPlayer(): ExoPlayer = ExoPlayer.Builder(appContext)
        .setAudioAttributes(
            AudioAttributes.Builder()
                .setUsage(C.USAGE_MEDIA)
                .setContentType(C.AUDIO_CONTENT_TYPE_SPEECH)
                .build(),
            true,
        )
        .setHandleAudioBecomingNoisy(true)
        .build()

    private fun item(index: Int, path: String) = MediaItem.Builder()
        .setMediaId(index.toString())
        .setUri(Uri.fromFile(File(path)))
        .build()

    override fun start(epoch: Long, index: Int, path: String, positionMs: Long, play: Boolean) = onMain {
        clearQueue()
        val output = player ?: createPlayer().also { player = it }
        output.setMediaItem(item(index, path), positionMs.coerceAtLeast(0L))
        output.setPlaybackSpeed(speed)
        output.playWhenReady = play
        val active = Queue(epoch, output, index)
        queue = active
        output.addListener(active)
        output.prepare()
        active.publish()
    }

    override fun append(index: Int, path: String) = onMain {
        val active = queue ?: return@onMain
        if (index != active.tail + 1 || active.finished) return@onMain
        active.tail = index
        player?.addMediaItem(item(index, path))
    }

    override fun pause() = onMain { player?.pause() }

    override fun resume() = onMain {
        if (queue?.finished == false) player?.play()
    }

    override fun seek(positionMs: Long) = onMain {
        val output = player ?: return@onMain
        if (queue?.finished != false) return@onMain
        val duration = output.duration.takeIf { it > 0 } ?: Long.MAX_VALUE
        output.seekTo(positionMs.coerceIn(0L, duration))
    }

    override fun setSpeed(speed: Float) = onMain {
        if (speed in .5f..2f) {
            this.speed = speed
            player?.setPlaybackSpeed(speed)
        }
    }

    override fun stop() = onMain { clearQueue() }

    override fun release() = onMain {
        released = true
        clearQueue()
        player?.release()
        player = null
    }

    private fun clearQueue() {
        val previous = queue ?: return
        queue = null
        main.removeCallbacks(previous)
        player?.run {
            removeListener(previous)
            pause()
            stop()
            clearMediaItems()
        }
    }

    private inner class Queue(
        private val epoch: Long,
        private val output: Player,
        var tail: Int,
    ) : Player.Listener, Runnable {
        private var last: SpeechPlayerEvent? = null
        var finished = false
            private set

        override fun run() = publish()

        override fun onPlaybackSuppressionReasonChanged(playbackSuppressionReason: Int) {
            // ExoPlayer would otherwise resume on transient focus gain, even after an interruption.
            if (queue === this && playbackSuppressionReason == Player.PLAYBACK_SUPPRESSION_REASON_TRANSIENT_AUDIO_FOCUS_LOSS) {
                output.pause()
            }
        }

        override fun onEvents(player: Player, events: Player.Events) = publish()

        fun publish() {
            if (queue !== this || finished) return
            val index = output.currentMediaItem?.mediaId?.toIntOrNull()
                ?: if (output.playerError != null) last?.index ?: tail else return
            val phase = when {
                output.playerError != null -> SpeechPlayerPhase.ERROR
                output.playbackState == Player.STATE_IDLE -> return
                output.playbackState == Player.STATE_ENDED -> SpeechPlayerPhase.ENDED
                !output.playWhenReady -> SpeechPlayerPhase.PAUSED
                output.isPlaying -> SpeechPlayerPhase.PLAYING
                else -> SpeechPlayerPhase.PREPARING
            }
            val event = SpeechPlayerEvent(
                epoch = epoch, index = index, phase = phase,
                positionMs = output.currentPosition.coerceAtLeast(0L),
                durationMs = output.duration.coerceAtLeast(0L),
            )
            main.removeCallbacks(this)
            if (phase == SpeechPlayerPhase.PLAYING) main.postDelayed(this, 250L)
            finished = phase == SpeechPlayerPhase.ENDED || phase == SpeechPlayerPhase.ERROR
            if (last != event) {
                last = event
                onEvent(event)
            }
        }
    }
}
