package xyz.mek030399.tokenflow.ui

import android.content.res.Configuration
import android.graphics.Bitmap
import android.os.SystemClock
import android.util.Log
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.lifecycle.ViewModelStore
import androidx.test.platform.app.InstrumentationRegistry
import java.io.File
import java.util.Locale
import java.util.UUID
import java.util.concurrent.atomic.AtomicInteger
import java.util.concurrent.atomic.AtomicLong
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import xyz.mek030399.tokenflow.data.ChatDataSource
import xyz.mek030399.tokenflow.data.ChatDisplayPreferences
import xyz.mek030399.tokenflow.data.ChatMessage
import xyz.mek030399.tokenflow.data.Conversation
import xyz.mek030399.tokenflow.data.SpeechCache
import xyz.mek030399.tokenflow.data.SpeechSegmenter
import xyz.mek030399.tokenflow.data.SpeechTextFormatter
import xyz.mek030399.tokenflow.data.prepareMimoSource

/** Offline integration: real parser, disk cache, ViewModel, chat and Media3. Only the voice service is simulated. */
class SpeechReadingAndroidTest {
    @get:Rule val compose = createComposeRule()
    private val context get() = InstrumentationRegistry.getInstrumentation().targetContext

    @Test
    fun longReplyStartsBeforePrefetchCompletesAndReusesCachedSpeech() {
        val folder = File(context.cacheDir, "speech-check-" + UUID.randomUUID())
        val disk = SpeechCache(folder)
        val text = (1..300).joinToString("\n\n") { "第 ${it} 节，沿着山路向前走。经过小溪再向左转，有一座可以看到日落的观景台。" }
        val reply = ChatMessage("reply", "trip", role = "assistant", content = text)
        val fake = UiFakeDataSource(withModel = true).apply {
            conversations += Conversation(id = "trip", title = "Walk", model = model.id)
            seedMessages("trip", listOf(reply))
        }
        val generated = AtomicInteger()
        val active = AtomicInteger()
        val peak = AtomicInteger()
        val firstPlay = AtomicLong()
        val releasePrefetch = CompletableDeferred<Unit>()
        val fixture = testWave(3_000)
        val repository = object : ChatDataSource by fake {
            override suspend fun workspace() = fake.workspace().let {
                it.copy(globalSettings = it.globalSettings.copy(mimoTtsConfigured = true))
            }

            override suspend fun prepareSpeech(message: ChatMessage, voice: String) = withContext(Dispatchers.IO) {
                prepareMimoSource(disk, message.id, message.content, voice) {
                    val n = generated.incrementAndGet()
                    peak.accumulateAndGet(active.incrementAndGet(), ::maxOf)
                    try {
                        if (n == 1) delay(180) else releasePrefetch.await()
                        fixture
                    } finally {
                        active.decrementAndGet()
                    }
                }
            }

            override suspend fun speechCacheBytes() = withContext(Dispatchers.IO) { disk.sizeBytes() }
            override suspend fun clearSpeechCache() = withContext(Dispatchers.IO) { disk.clear() }
        }
        val runtime = SpeechRuntime { send ->
            SpeechPlaybackController(context) { event ->
                if (event.phase == SpeechPlayerPhase.PLAYING)
                    firstPlay.compareAndSet(0, SystemClock.elapsedRealtime())
                send(event)
            }
        }
        val model = AppViewModel(repository, speechRuntime = runtime)
        val reader = requireNotNull(model.speech)
        val owner = ViewModelStore().apply { put("reading", model) }
        try {
            compose.setContent { TokenFlowApp(model) }
            compose.waitUntil(10_000) { model.state.value.phase == AppPhase.READY }
            compose.runOnIdle { model.openConversation("trip") }
            compose.waitUntil(10_000) { model.state.value.activeMessages.isNotEmpty() }
            val started = SystemClock.elapsedRealtime()
            compose.runOnIdle { model.synthesizeSpeech(reply.id) }
            compose.waitUntil(15_000) { firstPlay.get() != 0L && generated.get() == 3 }
            val session = reader.state.value
            assertTrue(session.segments.size > 30)
            assertEquals(SpeechPhase.PLAYING, session.phase)
            assertEquals(2, peak.get())
            assertEquals(2, active.get())
            Log.i("TokenFlowTtsTest", "chars=${text.length} parts=${session.segments.size} first_ms=${firstPlay.get() - started} simulated_delay_ms=180 peak=${peak.get()}")
            compose.onNodeWithTag(UiTestTags.SPEECH_CONTROLS).assertIsDisplayed()
            compose.runOnIdle { reader.setForeground(false) }
            compose.waitUntil(5_000) { active.get() == 0 }
            assertEquals(SpeechPhase.PAUSED, reader.state.value.phase)
            compose.runOnIdle { reader.setForeground(true) }
            assertEquals(SpeechPhase.PAUSED, reader.state.value.phase)
            compose.onNodeWithTag("speech_stop").performClick()
            assertEquals(SpeechPhase.IDLE, reader.state.value.phase)
            val count = generated.get()
            firstPlay.set(0)
            val restart = SystemClock.elapsedRealtime()
            compose.runOnIdle { model.synthesizeSpeech(reply.id) }
            compose.waitUntil(10_000) { firstPlay.get() > 0L && active.get() == 2 }
            assertEquals(count + 2, generated.get())
            Log.i("TokenFlowTtsTest", "cached_first_ms=${firstPlay.get() - restart} first_segment_network_calls=0")
            compose.runOnIdle { model.openScreen(AppScreen.GLOBAL_SETTINGS) }
            assertEquals(SpeechPhase.IDLE, reader.state.value.phase)
            compose.waitUntil(5_000) { active.get() == 0 }
            val clear = compose.onNodeWithTag("speech_clear_cache")
            clear.performScrollTo().assertIsDisplayed().performClick()
            compose.onNodeWithTag("speech_confirm_clear").performClick()
            compose.waitUntil(5_000) { kotlinx.coroutines.runBlocking { repository.speechCacheBytes() == 0L } }
            clear.assertIsNotEnabled()
        } finally {
            compose.runOnIdle { owner.clear() }
            releasePrefetch.complete(Unit)
            kotlinx.coroutines.runBlocking { repository.clearSpeechCache() }
            folder.resolve("v2").delete()
            folder.delete()
        }
    }

    @Test
    fun chatRecreationPreservesPausedSegmentAndVoicePlaybackWithoutResubmitting() {
        val folder = File(context.cacheDir, "speech-check-" + UUID.randomUUID())
        val disk = SpeechCache(folder)
        val reply = ChatMessage("reading", "coffee", role = "assistant", content = """
            ## 从一杯手冲开始
            **准备。** 取十五克咖啡豆，磨成粗砂糖大小的颗粒。用热水润湿滤纸，再倒掉分享壶里的水。这样既能带走纸味，也能让器具提前升温。

            **焖蒸。** 先倒入三十克热水，让咖啡粉均匀浸湿。等三十秒，观察表面的小气泡慢慢消失。

            **注水。** 由中心向外画小圈，分两次加水至二百二十五克。等水滴完，轻轻摇匀再品尝。
        """.trimIndent())
        val demo = UiFakeDataSource(withModel = true, modelDisplayName = "星河 Pro", modelRemoteId = "galaxy-pro", assistantNickname = "小流").apply {
            conversations += Conversation(id = "coffee", title = "第一杯手冲咖啡", model = model.id)
            seedMessages("coffee", listOf(ChatMessage("question", "coffee", role = "user", content = "刚开始学手冲，怎么泡出一杯好喝的咖啡？"), reply))
        }
        val calls = AtomicInteger()
        val wave = testWave(16_000)
        val repository = object : ChatDataSource by demo {
            override suspend fun workspace() = demo.workspace().let {
                it.copy(globalSettings = it.globalSettings.copy(mimoTtsConfigured = true))
            }
            override suspend fun prepareSpeech(message: ChatMessage, voice: String) = withContext(Dispatchers.IO) {
                prepareMimoSource(disk, message.id, message.content, voice) { calls.incrementAndGet(); wave }
            }
        }
        val runtime = SpeechRuntime { SpeechPlaybackController(context, it) }
        val vm = AppViewModel(repository, speechRuntime = runtime)
        val reader = requireNotNull(vm.speech)
        val owner = ViewModelStore().apply { put("reading", vm) }
        val screen = mutableIntStateOf(0)
        val locale = context.createConfigurationContext(Configuration(context.resources.configuration).apply {
            setLocale(Locale.SIMPLIFIED_CHINESE)
        })
        try {
            compose.setContent {
                key(screen.intValue) {
                    CompositionLocalProvider(LocalContext provides locale, LocalConfiguration provides locale.resources.configuration) {
                        TokenFlowApp(vm)
                    }
                }
            }
            compose.waitUntil(10_000) { vm.state.value.phase == AppPhase.READY }
            compose.runOnIdle { vm.openConversation("coffee") }
            compose.waitUntil(10_000) { vm.state.value.activeMessages.size == 2 }
            compose.onNodeWithTag(UiTestTags.SPEECH_ACTION).performScrollTo().performClick()
            compose.waitUntil(10_000) { reader.state.value.phase == SpeechPhase.PLAYING &&
                reader.state.value.segments.count { it.status == SpeechSegmentStatus.READY } >= 2 }
            compose.onNodeWithTag("speech_speed").performClick()
            compose.onNodeWithTag("speech_speed_1.25").performClick()
            compose.runOnIdle { reader.seek(5_000L) }
            compose.waitUntil(5_000) { reader.state.value.positionMs >= 5_000L }
            if (InstrumentationRegistry.getArguments().getString("captureSpeech") == "true") {
                val bitmap = compose.onNodeWithTag(UiTestTags.APP_BACKGROUND).captureToImage().asAndroidBitmap()
                val directory = File(context.filesDir, "speech-gallery").apply { mkdirs() }
                File(directory, "00-chat-player.png").outputStream().use {
                    check(bitmap.compress(Bitmap.CompressFormat.PNG, 100, it))
                }
            }
            compose.onNodeWithTag("speech_toggle").performClick()
            compose.waitUntil(5_000) { reader.state.value.phase == SpeechPhase.PAUSED }
            compose.onNodeWithTag("speech_next").performClick()
            val before = calls.get()
            compose.runOnIdle { screen.intValue++ }
            compose.onNodeWithTag(UiTestTags.SPEECH_CONTROLS).assertIsDisplayed()
            assertEquals(1, reader.state.value.index)
            assertEquals(1.25f, reader.state.value.speed)
            assertEquals(SpeechPhase.PAUSED, reader.state.value.phase)
            assertEquals(before, calls.get())
            compose.onNodeWithTag("speech_toggle").performClick()
            compose.waitUntil(5_000) { reader.state.value.phase == SpeechPhase.PLAYING }
            compose.runOnIdle { vm.newConversation() }
            compose.onNodeWithTag(UiTestTags.SPEECH_CONTROLS).assertDoesNotExist()
        } finally {
            compose.runOnIdle { owner.clear() }
            kotlinx.coroutines.runBlocking { disk.clear() }
            folder.resolve("v2").delete()
            folder.delete()
        }
    }

    @Test
    fun speedSurvivesNewRuntimeAndInvalidValuesFallBackToNormalSpeed() {
        val display = ChatDisplayPreferences(context)
        val previous = display.readSpeechSpeed()
        try {
            SpeechRuntime.android(context).saveSpeed(1.75f)
            assertEquals(1.75f, SpeechRuntime.android(context).initialSpeed)
            display.writeSpeechSpeed(Float.NaN)
            assertEquals(1f, SpeechRuntime.android(context).initialSpeed)
        } finally {
            display.writeSpeechSpeed(previous)
        }
    }

    @Test
    fun androidGraphemeBoundariesAndLimitsMatchJvmRules() {
        val family = "👨‍👩‍👧‍👦"
        val text = "甲".repeat(99) + family + "。\n" + "乙".repeat(500)
        val parts = SpeechSegmenter.split(text)
        assertEquals(text, parts.joinToString(""))
        assertTrue(parts.any { family in it })
        assertTrue(parts.first().codePointCount(0, parts.first().length) <= 120)
        assertTrue(parts.drop(1).all { it.codePointCount(0, it.length) <= 300 })
        assertEquals("", SpeechTextFormatter.format("```\nignored()\n```"))
    }
}
