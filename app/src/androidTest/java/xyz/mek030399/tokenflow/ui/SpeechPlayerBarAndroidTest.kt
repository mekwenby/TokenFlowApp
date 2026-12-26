package xyz.mek030399.tokenflow.ui

import android.content.res.Configuration
import android.graphics.Bitmap
import android.graphics.Canvas
import androidx.activity.compose.LocalActivityResultRegistryOwner
import androidx.compose.foundation.layout.*
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.test.platform.app.InstrumentationRegistry
import java.io.File
import java.util.Locale
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Assume.assumeTrue
import org.junit.Rule
import org.junit.Test
import xyz.mek030399.tokenflow.R
import xyz.mek030399.tokenflow.ui.theme.AppTheme
import xyz.mek030399.tokenflow.ui.theme.TokenFlowTheme

@OptIn(ExperimentalTestApi::class)
class SpeechPlayerBarAndroidTest {
    @get:Rule val compose = createComposeRule()
    private val context get() = InstrumentationRegistry.getInstrumentation().targetContext
    private val calls = mutableListOf<String>()
    private val actions = object : SpeechActions {
        override fun toggle() { calls += "toggle" }
        override fun stop() { calls += "stop" }
        override fun jump(index: Int) { calls += "jump:$index" }
        override fun setSpeed(speed: Float) { calls += "speed:$speed" }
        override fun seek(positionMs: Long) { calls += "seek:$positionMs" }
        override fun retry() { calls += "retry" }
        override fun skip() { calls += "skip" }
    }
    private val segments = List(4) { SpeechSegment("Segment $it", SpeechSegmentStatus.READY, 20_000L) }
    private val playing = SpeechSessionState(
        messageId = "answer", conversationId = "demo", segments = segments,
        index = 1, phase = SpeechPhase.PLAYING, wantsPlay = true, positionMs = 4_000L,
    )

    @Test
    fun segmentSeekingAndTimeLabelsDistinguishPartialFromFullAudio() {
        val state = mutableStateOf(playing.copy(segments = segments.dropLast(1) + SpeechSegment("Pending")))
        compose.setContent { TokenFlowTheme { SpeechPlayerBar(state.value, actions) } }
        compose.onNodeWithTag("speech_time").assertTextEquals(context.getString(R.string.speech_time_segment, "0:04", "0:20"))
        compose.runOnIdle { state.value = playing }
        compose.onNodeWithTag("speech_time").assertTextEquals(context.getString(R.string.speech_time_total, "0:24", "1:20"))
        compose.onNodeWithTag("speech_seek").performSemanticsAction(SemanticsActions.SetProgress) { it(.5f) }
        compose.onNodeWithTag("speech_previous").performClick()
        compose.onNodeWithTag("speech_toggle").performClick()
        compose.onNodeWithTag("speech_next").performClick()
        compose.onNodeWithTag("speech_speed").performClick()
        compose.onNodeWithTag("speech_speed_1.75").performScrollTo().performClick()
        compose.onNodeWithTag("speech_stop").performClick()
        compose.runOnIdle {
            assertEquals(listOf("seek:10000", "jump:0", "toggle", "jump:2", "speed:1.75", "stop"), calls)
        }
    }

    @Test
    fun segmentSheetOpensAtCurrentAndJumpsToTheChosenSegment() {
        val longList = List(34) { SpeechSegment("Section $it", if (it > 26) SpeechSegmentStatus.PENDING else SpeechSegmentStatus.READY) }
        val chinese = context.createConfigurationContext(Configuration(context.resources.configuration).apply {
            setLocale(Locale.SIMPLIFIED_CHINESE)
        })
        compose.setContent {
            CompositionLocalProvider(
                LocalContext provides chinese, LocalConfiguration provides chinese.resources.configuration,
            ) {
                TokenFlowTheme { SpeechPlayerBar(playing.copy(index = 26, segments = longList), actions) }
            }
        }
        compose.onNodeWithTag("speech_segments").performClick()
        compose.onNodeWithText("朗读分段").assertIsDisplayed()
        compose.onNodeWithTag("speech_segment_26").assertIsDisplayed().assertIsSelected().assertTextContains("已缓存")
        compose.onNodeWithTag("speech_segment_27").performScrollTo().performClick()
        compose.onNodeWithTag("speech_segment_list").assertDoesNotExist()
        compose.runOnIdle { assertEquals(listOf("jump:27"), calls) }
    }

    @Test
    fun narrowLargeTextControlsRemainAccessibleDuringBufferingAndFailure() {
        val state = mutableStateOf(playing.copy(phase = SpeechPhase.BUFFERING))
        compose.setContent {
            DeviceConfigurationOverride(DeviceConfigurationOverride.ForcedSize(DpSize(320.dp, 640.dp))) {
                DeviceConfigurationOverride(DeviceConfigurationOverride.FontScale(1.8f)) {
                    TokenFlowTheme { SpeechPlayerBar(state.value, actions) }
                }
            }
        }
        listOf("previous", "toggle", "next", "stop", "speed", "segments", "seek").forEach { name ->
            val bounds = compose.onNodeWithTag("speech_$name").assertIsDisplayed().getUnclippedBoundsInRoot()
            assertTrue("$name too small $bounds", bounds.right - bounds.left >= 47.dp && bounds.bottom - bounds.top >= 47.dp)
        }
        compose.onNodeWithTag("speech_toggle").assertIsEnabled().performClick()
        compose.runOnIdle { state.value = playing.copy(phase = SpeechPhase.FAILED, wantsPlay = false) }
        compose.onNodeWithTag("speech_retry").assertIsDisplayed().performClick()
        compose.onNodeWithTag("speech_skip").assertIsDisplayed().performClick()
        compose.runOnIdle { state.value = state.value.copy(index = segments.lastIndex) }
        compose.onNodeWithTag("speech_skip").assertDoesNotExist()
        compose.onNodeWithTag("speech_next").assertIsNotEnabled()
        compose.runOnIdle { assertEquals(listOf("toggle", "retry", "skip"), calls) }
    }

    @Test
    fun compactLandscapeKeepsTheTransportOnOneLineWithDetailsAvailable() {
        val state = mutableStateOf(playing)
        compose.setContent {
            DeviceConfigurationOverride(DeviceConfigurationOverride.ForcedSize(DpSize(320.dp, 270.dp))) {
                DeviceConfigurationOverride(DeviceConfigurationOverride.FontScale(1.5f)) {
                    TokenFlowTheme {
                        Column(Modifier.fillMaxSize()) {
                            SpeechPlayerBar(state.value, actions, Modifier.testTag("speech_slot"), compact = true)
                        }
                    }
                }
            }
        }
        val slot = compose.onNodeWithTag("speech_slot").getUnclippedBoundsInRoot()
        assertTrue(slot.bottom - slot.top <= 57.dp)
        listOf("segments", "previous", "toggle", "next", "stop").forEach { name ->
            compose.onNodeWithTag("speech_$name").assertIsDisplayed()
        }
        compose.onNodeWithTag("speech_expand").performClick()
        compose.onNodeWithTag("speech_speed").performScrollTo().assertIsDisplayed()
        compose.onNodeWithTag("speech_collapse").performScrollTo().performClick()
        compose.runOnIdle { state.value = state.value.copy(phase = SpeechPhase.FAILED, wantsPlay = false) }
        compose.onNodeWithTag("speech_retry").assertIsDisplayed().performClick()
        compose.runOnIdle { assertEquals(listOf("retry"), calls) }
    }

    private data class Display(
        val chinese: Boolean = true,
        val dark: Boolean = false,
        val phase: SpeechPhase = SpeechPhase.PLAYING,
        val size: DpSize = DpSize(390.dp, 800.dp),
        val scale: Float = 1f,
    )

    /** This gallery uses fictional text and never starts synthesis or playback. */
    @Test
    fun captureSpeechGallery() {
        assumeTrue(InstrumentationRegistry.getArguments().getString("captureSpeech") == "true")
        val display = mutableStateOf(Display())
        compose.setContent {
            val variant = display.value
            key(variant) {
                DeviceConfigurationOverride(DeviceConfigurationOverride.ForcedSize(variant.size)) {
                    DeviceConfigurationOverride(DeviceConfigurationOverride.FontScale(variant.scale)) {
                        val owner = requireNotNull(LocalActivityResultRegistryOwner.current)
                        val localized = LocalContext.current.createConfigurationContext(Configuration(LocalConfiguration.current).apply {
                            setLocale(if (variant.chinese) Locale.SIMPLIFIED_CHINESE else Locale.ENGLISH)
                        })
                        CompositionLocalProvider(
                            LocalContext provides localized,
                            LocalConfiguration provides localized.resources.configuration,
                            LocalActivityResultRegistryOwner provides owner,
                        ) {
                            TokenFlowTheme(AppTheme.JADE_MIST, darkTheme = variant.dark) { Demo(variant) }
                        }
                    }
                }
            }
        }
        fun capture(fileName: String, variant: Display, sheet: Boolean = false) {
            compose.runOnIdle { display.value = variant }
            compose.waitForIdle()
            val page = compose.onNodeWithTag("speech_demo").captureToImage().asAndroidBitmap()
            val bitmap = if (sheet) {
                compose.onNodeWithTag("speech_segments").performClick()
                compose.onNodeWithTag("speech_segment_1").assertIsDisplayed()
                val overlay = compose.onNode(isDialog() and hasAnyDescendant(hasTestTag("speech_segment_list")))
                    .captureToImage().asAndroidBitmap()
                Bitmap.createBitmap(overlay.width, overlay.height, Bitmap.Config.ARGB_8888).also { image ->
                    Canvas(image).apply {
                        drawColor(AppTheme.JADE_MIST.colorScheme(variant.dark).background.toArgb())
                        drawBitmap(page, (image.width - page.width) / 2f, (image.height - page.height) / 2f, null)
                        drawBitmap(overlay, 0f, 0f, null)
                    }
                }
            } else page
            val directory = File(context.filesDir, "speech-gallery")
            check(directory.isDirectory || directory.mkdirs())
            File(directory, "$fileName.png").outputStream().use { check(bitmap.compress(Bitmap.CompressFormat.PNG, 100, it)) }
        }
        capture("01-playing-zh", Display())
        capture("02-paused-dark-zh", Display(dark = true, phase = SpeechPhase.PAUSED))
        capture("03-buffering-en", Display(chinese = false, phase = SpeechPhase.BUFFERING))
        capture("04-retry-zh", Display(phase = SpeechPhase.FAILED))
        capture("05-landscape-en", Display(chinese = false, size = DpSize(780.dp, 390.dp)))
        capture("06-narrow-zh", Display(size = DpSize(320.dp, 640.dp), scale = 1.6f))
        capture("07-segments-zh", Display(), sheet = true)
    }

    @Composable
    private fun Demo(variant: Display) {
        val chinese = variant.chinese
        val lines = if (chinese) listOf(
            "下午四点从旧码头出发，沿滨海步道向西走。这个时候阳光已经柔和，拍照时可以把帆船放在画面的一侧。",
            "走到灯塔大约需要二十分钟。想找个安静的地方坐一会儿，可以试试灯塔后面的小花园。",
            "离日落还有一小时，顺路去老街喝杯咖啡。窗边有几张小桌，抬头就能看见海面。",
            "傍晚沿原路回码头，坐最后一班渡轮。记得提前十分钟到候船厅。",
        ) else listOf(
            "Start at the old pier around four and walk west along the waterfront. The afternoon light is soft enough for photographs.",
            "The lighthouse is twenty minutes away. A small garden behind it has a few quiet benches.",
            "Stop for coffee on the old high street. There are sea views from the window tables.",
            "Walk back to the pier for the last ferry. Arrive ten minutes before departure.",
        )
        val clips = lines.mapIndexed { index, line ->
            val status = when {
                index == 1 && variant.phase == SpeechPhase.FAILED -> SpeechSegmentStatus.FAILED
                index == 1 && variant.phase == SpeechPhase.BUFFERING -> SpeechSegmentStatus.LOADING
                variant.phase == SpeechPhase.PAUSED || index < 2 -> SpeechSegmentStatus.READY
                index == 2 -> SpeechSegmentStatus.LOADING
                else -> SpeechSegmentStatus.PENDING
            }
            SpeechSegment(line, status, if (status == SpeechSegmentStatus.READY) 16_000L else 0L)
        }
        val state = playing.copy(
            segments = clips, phase = variant.phase, speed = 1.25f, positionMs = if (clips[1].durationMs == 0L) 0L else 6_000L,
            wantsPlay = variant.phase == SpeechPhase.PLAYING || variant.phase == SpeechPhase.BUFFERING,
            error = if (variant.phase == SpeechPhase.FAILED) UiText.Resource(R.string.speech_playback_failed) else null,
        )
        Surface(Modifier.fillMaxSize().testTag("speech_demo"), color = MaterialTheme.colorScheme.background) {
            Column(Modifier.fillMaxSize()) {
                Text(if (chinese) "周末海边散步计划" else "A weekend by the sea",
                    modifier = Modifier.padding(16.dp), style = MaterialTheme.typography.titleMedium)
                Column(Modifier.weight(1f).padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        AppLogo(32.dp)
                        Text(if (chinese) "一念无限" else "TokenFlow", style = MaterialTheme.typography.titleSmall)
                    }
                    Text(lines.joinToString("\n\n"), style = MaterialTheme.typography.bodyLarge)
                }
                SpeechPlayerBar(state, actions, compact = variant.size.height < 420.dp)
                Composer(AppUiState(), {}, {}, {}, {}, {}, onSend = { false }, onStop = {})
            }
        }
    }
}
