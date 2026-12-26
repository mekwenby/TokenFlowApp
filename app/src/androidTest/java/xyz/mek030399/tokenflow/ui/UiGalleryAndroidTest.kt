package xyz.mek030399.tokenflow.ui

import android.content.Context
import android.content.res.Configuration
import android.graphics.Bitmap
import android.graphics.Canvas
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.test.DeviceConfigurationOverride
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.FontScale
import androidx.compose.ui.test.ForcedSize
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.hasAnyDescendant
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isDialog
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModelStore
import androidx.test.platform.app.InstrumentationRegistry
import java.io.File
import java.util.Locale
import org.junit.Assume.assumeTrue
import org.junit.Rule
import org.junit.Test
import xyz.mek030399.tokenflow.R
import xyz.mek030399.tokenflow.data.AgentProfile
import xyz.mek030399.tokenflow.data.BookmarkedMessage
import xyz.mek030399.tokenflow.data.ChatDataSource
import xyz.mek030399.tokenflow.data.ChatMessage
import xyz.mek030399.tokenflow.data.CloudServerProfile
import xyz.mek030399.tokenflow.data.Conversation
import xyz.mek030399.tokenflow.data.KnowledgeDocument
import xyz.mek030399.tokenflow.data.MessageSearchCursor
import xyz.mek030399.tokenflow.data.MessageSearchHit
import xyz.mek030399.tokenflow.data.MessageSearchPage
import xyz.mek030399.tokenflow.data.Note
import xyz.mek030399.tokenflow.ui.theme.AppTheme

/** Opt in with -e captureGallery true on an isolated AVD. All content is synthetic and offline. */
@OptIn(ExperimentalTestApi::class)
class UiGalleryAndroidTest {
    @get:Rule val compose = createComposeRule()

    private data class Display(
        val theme: AppTheme = AppTheme.DAWN_WHITE,
        val night: Boolean = false,
        val size: DpSize = DpSize(390.dp, 820.dp),
    )

    private val context get() = InstrumentationRegistry.getInstrumentation().targetContext
    private val display = mutableStateOf(Display())
    private val chinese by lazy {
        context.createConfigurationContext(Configuration(context.resources.configuration).apply {
            setLocale(Locale.SIMPLIFIED_CHINESE)
        })
    }

    @Test
    fun captureScreens() {
        assumeTrue(InstrumentationRegistry.getArguments().getString("captureGallery") == "true")
        val prefs = context.getSharedPreferences("tokenflow_display", Context.MODE_PRIVATE)
        val previousTheme = prefs.getString("app_theme", null)
        val vm = AppViewModel(galleryRepository())
        val owner = ViewModelStore().apply { put("gallery", vm) }
        try {
            fun show(variant: Display) {
                prefs.edit().putString("app_theme", variant.theme.storageValue).apply()
                compose.runOnIdle { display.value = variant }
            }
            prefs.edit().putString("app_theme", display.value.theme.storageValue).apply()
            compose.setContent {
                val variant = display.value
                key(variant) {
                    DeviceConfigurationOverride(DeviceConfigurationOverride.ForcedSize(variant.size)) {
                        DeviceConfigurationOverride(DeviceConfigurationOverride.FontScale(1f)) {
                            val base = LocalContext.current
                            val configuration = LocalConfiguration.current
                            val localized = remember(base, configuration) {
                                base.createConfigurationContext(Configuration(configuration).apply {
                                    setLocale(Locale.SIMPLIFIED_CHINESE)
                                    val night = if (variant.night) Configuration.UI_MODE_NIGHT_YES else Configuration.UI_MODE_NIGHT_NO
                                    uiMode = (uiMode and Configuration.UI_MODE_NIGHT_MASK.inv()) or night
                                })
                            }
                            CompositionLocalProvider(
                                LocalConfiguration provides localized.resources.configuration,
                                LocalContext provides localized,
                            ) { TokenFlowApp(vm) }
                        }
                    }
                }
            }
            compose.waitUntil(10_000) { vm.state.value.phase == AppPhase.READY }
            capture("00-welcome", hasTestTag(UiTestTags.EMPTY_STATE))
            compose.runOnIdle { vm.openConversation("trip") }
            compose.waitUntil(10_000) { vm.state.value.activeMessages.size == 2 }
            val answer = hasTestTag(UiTestTags.messageBody("answer"))
            capture("01-chat", answer)
            val draft = "再帮我留出半小时喝咖啡。\n如果下雨，可以改去哪里？"
            compose.runOnIdle { vm.setComposerText(draft) }
            compose.waitUntil(10_000) { vm.state.value.composerText == draft }
            val expand = "composer_expand"
            capture("01a-composer", hasTestTag(expand))
            compose.onNodeWithTag(UiTestTags.MESSAGE_ACTION).assertIsEnabled()
            compose.onNodeWithTag(expand).performClick()
            capture("01b-expanded", hasContentDescription(chinese.getString(R.string.chat_collapse_editor)))
            compose.onNodeWithTag(UiTestTags.MESSAGE_INPUT).assertTextEquals(draft)
            compose.onNodeWithTag(expand).performClick()
            compose.runOnIdle { vm.setComposerText("") }
            compose.waitUntil(10_000) { compose.onAllNodes(hasTestTag(expand)).fetchSemanticsNodes().isEmpty() }

            for (screen in AppScreen.entries.filterNot { it == AppScreen.CHAT }) {
                compose.runOnIdle {
                    vm.openScreen(screen)
                    if (screen == AppScreen.MESSAGE_SEARCH) vm.searchMessages("周末")
                }
                compose.waitUntil(10_000) { vm.state.value.screen == screen && !vm.state.value.loading }
                val ready = when (screen) {
                    AppScreen.CHAT -> answer
                    AppScreen.MESSAGE_SEARCH -> hasTestTag("search_hit_match-0")
                    AppScreen.BOOKMARKS -> hasTestTag(UiTestTags.bookmarkItem("answer"))
                    AppScreen.NOTES -> hasTestTag(UiTestTags.noteItem("note-0"))
                    AppScreen.AGENTS -> hasText("旅行规划师")
                    AppScreen.KNOWLEDGE -> hasTestTag(UiTestTags.knowledgeDocument("doc-0"))
                    AppScreen.INFINITE_CLOUD -> hasText(chinese.getString(R.string.infinite_cloud))
                    AppScreen.GLOBAL_SETTINGS -> hasTestTag(UiTestTags.THEME_SELECTOR)
                    AppScreen.PROVIDERS -> hasTestTag(UiTestTags.ADD_PROVIDER)
                    AppScreen.EXA -> hasText(chinese.getString(R.string.exa_not_configured))
                    AppScreen.TRANSFER -> hasText(chinese.getString(R.string.export_configuration))
                    AppScreen.ABOUT -> hasTestTag(UiTestTags.ABOUT_SCREEN)
                }
                val index = (screen.ordinal + 1).toString().padStart(2, '0')
                capture("$index-${screen.name.lowercase()}", ready)
                if (screen == AppScreen.PROVIDERS) {
                    compose.runOnIdle { vm.beginNewProvider() }
                    capture("09a-provider-editor", hasTestTag(UiTestTags.PROVIDER_NAME))
                    compose.runOnIdle { vm.closeProviderEditor() }
                }
            }
            compose.runOnIdle { vm.openScreen(AppScreen.CHAT) }
            compose.onNodeWithTag("chat_model_picker").assertIsDisplayed().performClick()
            capture("13-model-picker", hasTestTag("picker_search"), dialog = true)
            show(Display(AppTheme.VIOLET_DUSK, night = true))
            capture("14-chat-dark", answer)
            compose.runOnIdle { vm.openScreen(AppScreen.GLOBAL_SETTINGS) }
            capture("15-settings-dark", hasTestTag(UiTestTags.THEME_SELECTOR))
            show(Display(AppTheme.AMOLED_BLACK))
            compose.runOnIdle { vm.openScreen(AppScreen.CHAT) }
            capture("16-chat-amoled", answer)
            show(Display(AppTheme.JADE_MIST, size = DpSize(1280.dp, 800.dp)))
            capture("17-chat-tablet", hasTestTag(UiTestTags.SIDEBAR_CONVERSATIONS))
            compose.runOnIdle { vm.openScreen(AppScreen.GLOBAL_SETTINGS) }
            capture("18-settings-tablet", hasTestTag(UiTestTags.THEME_SELECTOR))
        } finally {
            owner.clear()
            prefs.edit().putString("app_theme", previousTheme).apply()
        }
    }

    private fun capture(name: String, ready: SemanticsMatcher, dialog: Boolean = false) {
        compose.waitUntilAtLeastOneExists(ready, timeoutMillis = 10_000)
        compose.waitForIdle()
        val page = compose.onNodeWithTag(UiTestTags.APP_BACKGROUND)
            .assertIsDisplayed().captureToImage().asAndroidBitmap()
        val bitmap = if (dialog) {
            // Material bottom sheets render in a separate window. Include the dimmed page beneath it.
            val overlay = compose.onNode(isDialog() and hasAnyDescendant(ready)).captureToImage().asAndroidBitmap()
            Bitmap.createBitmap(overlay.width, overlay.height, Bitmap.Config.ARGB_8888).also { result ->
                val canvas = Canvas(result)
                val variant = display.value
                canvas.drawColor(variant.theme.colorScheme(variant.night).background.toArgb())
                canvas.drawBitmap(page, (result.width - page.width) / 2f, (result.height - page.height) / 2f, null)
                canvas.drawBitmap(overlay, 0f, 0f, null)
            }
        } else page
        val directory = File(context.filesDir, "ui-gallery")
        check(directory.isDirectory || directory.mkdirs())
        File(directory, "$name.png").outputStream().use { output ->
            check(bitmap.compress(Bitmap.CompressFormat.PNG, 100, output))
        }
    }

    private fun galleryRepository(): ChatDataSource {
        val fake = UiFakeDataSource(
            withModel = true, modelDisplayName = "星河 Pro", modelRemoteId = "galaxy-pro", assistantNickname = "小流",
        )
        val titles = listOf("周末海边散步计划", "相机与镜头的选择", "咖啡手冲笔记", "整理本周的灵感", "城市漫步地图")
        val excerpts = listOf(
            "周末从海滨长廊出发，沿海岸慢慢走到灯塔，在旧码头等日落。",
            "周末拍海边日落，带一支轻便的 35mm 定焦镜头就够了。",
            "周末试试浅烘豆，水温 92 °C，粉水比 1∶15，分三段注水。",
        )
        titles.forEachIndexed { i, title ->
            fake.conversations += Conversation(id = if (i == 0) "trip" else "chat-$i", title = title, model = fake.model.id)
            fake.notes += Note(id = "note-$i", title = title, body = excerpts[i % excerpts.size])
        }
        excerpts.forEachIndexed { i, text ->
            fake.bookmarks += BookmarkedMessage(
                messageId = if (i == 0) "answer" else "saved-$i",
                conversationId = fake.conversations[i].id, conversationTitle = titles[i], content = text,
            )
        }
        fake.seedMessages("trip", listOf(
            ChatMessage("question", "trip", role = "user", content = "周末想去海边散步。帮我安排一个轻松的下午，最好能看到日落。"),
            ChatMessage("answer", "trip", role = "assistant", content = """
                ## 沿着海岸，慢慢走到日落

                **15:30 · 海滨长廊**
                从地铁站出来，沿树荫下的步道往东走。

                **16:30 · 白色灯塔**
                这里视野开阔，适合拍照。可以在石阶边坐一会儿。

                **17:30 · 旧码头**
                找个靠海的长椅等日落。记得带一件薄外套，傍晚海风会有些凉。
            """.trimIndent()),
        ))
        listOf("滨海徒步指南.pdf", "街头摄影构图.md", "咖啡产区与风味.md").forEachIndexed { i, name ->
            fake.knowledgeDocuments += KnowledgeDocument(
                id = "doc-$i", name = name, mimeType = if (i == 0) "application/pdf" else "text/markdown",
                storedPath = "gallery/$i", sizeBytes = 103_824L / (i + 1), chunkCount = 12 - i * 4,
            )
        }
        return object : ChatDataSource by fake {
            override suspend fun workspace() = fake.workspace().copy(
                providers = listOf(fake.provider.copy(name = "星河模型服务")),
                models = listOf(fake.model) + listOf("星河 Lite", "星河 Vision", "清风", "清风 Pro", "远山").mapIndexed { i, title ->
                    fake.model.copy(id = "extra-$i", remoteId = "model-$i", displayName = title, isDefault = false)
                },
                agents = listOf(
                    AgentProfile(id = "guide", name = "旅行规划师", description = "规划轻松的行程，留出自由探索的时间。"),
                    AgentProfile(id = "editor", name = "文字编辑", description = "保留原意，梳理文章结构和措辞。"),
                    AgentProfile(id = "reader", name = "阅读伙伴", description = "把长篇材料整理成清晰的阅读笔记。"),
                ),
                cloudServers = listOf(
                    CloudServerProfile(id = "work", name = "个人工作站", username = "demo", host = "work.example.org", keyConfigured = true),
                    CloudServerProfile(id = "lab", name = "云端实验室", username = "demo", host = "lab.example.org"),
                ),
            )

            override suspend fun searchMessages(query: String, cursor: MessageSearchCursor?) = MessageSearchPage(
                excerpts.mapIndexed { i, text ->
                    MessageSearchHit("match-$i", fake.conversations[i].id, titles[i], null, "assistant",
                        fake.conversations[i].createdAt, text)
                },
            )
        }
    }
}
