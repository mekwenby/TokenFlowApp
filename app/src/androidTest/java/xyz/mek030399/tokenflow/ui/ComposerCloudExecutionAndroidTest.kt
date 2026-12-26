package xyz.mek030399.tokenflow.ui

import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.DeviceConfigurationOverride
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.FontScale
import androidx.compose.ui.test.ForcedSize
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import xyz.mek030399.tokenflow.data.CloudServerProfile
import xyz.mek030399.tokenflow.data.ComposerDraft
import xyz.mek030399.tokenflow.data.PendingAttachment
import xyz.mek030399.tokenflow.ui.theme.TokenFlowTheme

class ComposerCloudExecutionAndroidTest {
    @get:Rule val composeRule = createAndroidComposeRule<ComponentActivity>()

    @OptIn(ExperimentalTestApi::class)
    @Test
    fun expandingAndCollapsingPreservesTextSelectionAndAttachmentsOnNarrowScreens() {
        // Match MainActivity. A default test window pans the whole screen when the IME appears.
        composeRule.runOnUiThread {
            composeRule.activity.enableEdgeToEdge()
            composeRule.activity.window.setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE)
        }
        val file = PendingAttachment("content://test/note", "draft.md", "text/markdown")
        val state = mutableStateOf(AppUiState(
            activeConversationId = "chat",
            drafts = mapOf("chat" to ComposerDraft("First", listOf(file))),
            pendingAttachments = listOf(file),
        ))
        composeRule.setContent {
            DeviceConfigurationOverride(DeviceConfigurationOverride.ForcedSize(DpSize(320.dp, 680.dp))) {
                DeviceConfigurationOverride(DeviceConfigurationOverride.FontScale(1.5f)) {
                    TokenFlowTheme {
                        Column(Modifier.fillMaxSize().statusBarsPadding()) {
                            Spacer(Modifier.weight(1f))
                            Composer(state.value, {}, {}, {}, {}, {}, onSend = { false }, onStop = {})
                        }
                    }
                }
            }
        }
        val input = composeRule.onNodeWithTag(UiTestTags.MESSAGE_INPUT)
        val expand = composeRule.onNodeWithTag("composer_expand")
        val single = input.fetchSemanticsNode().boundsInRoot
        expand.assertDoesNotExist()
        val text = (1..10).joinToString("\n") { "line $it" }
        composeRule.runOnIdle {
            state.value = state.value.copy(drafts = mapOf("chat" to ComposerDraft(text, listOf(file))))
        }
        val compact = input.fetchSemanticsNode().boundsInRoot
        assertEquals(single.width, compact.width, 1f)
        assertTrue(compact.height > single.height)
        input.performSemanticsAction(SemanticsActions.SetSelection) { select -> select(1, 4, false) }
        // Selection may open the keyboard asynchronously. Compare heights after it has settled.
        expand.assertIsDisplayed().performClick()
        val expanded = input.fetchSemanticsNode().boundsInRoot
        assertTrue(expanded.width > compact.width)
        fun assertDraft() {
            val config = input.fetchSemanticsNode().config
            assertEquals(text, config[SemanticsProperties.EditableText].text)
            assertEquals(TextRange(1, 4), config[SemanticsProperties.TextSelectionRange])
            val chip = composeRule.onNodeWithText("draft.md")
            val chipBounds = chip.fetchSemanticsNode().boundsInRoot
            assertTrue("Attachment $chipBounds, compact $compact, expanded $expanded, current ${input.fetchSemanticsNode().boundsInRoot}", chipBounds.height > 0 && chipBounds.width > 0)
            chip.assertIsDisplayed()
        }
        assertDraft()
        expand.performClick()
        val collapsed = input.fetchSemanticsNode().boundsInRoot
        assertEquals(compact.width, collapsed.width, 1f)
        assertTrue("Expanded $expanded should be taller than $collapsed", expanded.height > collapsed.height)
        assertDraft()
    }

    @Test
    fun modelSaveBlocksSendingAndSendBecomesStopWithoutMovingTheAction() {
        val state = mutableStateOf(AppUiState(
            activeConversationId = "chat",
            drafts = mapOf("chat" to ComposerDraft("Hi")),
            pendingChatSettingsConversationIds = setOf("chat"),
        ))
        var sent = ""
        var stopped = false
        composeRule.setContent {
            TokenFlowTheme {
                Composer(state.value, {}, {}, {}, {}, {}, onSend = { sent = it; true }, onStop = { stopped = true })
            }
        }
        val action = composeRule.onNodeWithTag(UiTestTags.MESSAGE_ACTION)
        action.assertIsNotEnabled()
        composeRule.runOnIdle { state.value = state.value.copy(pendingChatSettingsConversationIds = setOf("other")) }
        val bounds = action.assertIsEnabled().getUnclippedBoundsInRoot()
        action.performClick()
        composeRule.runOnIdle {
            assertEquals("Hi", sent)
            state.value = state.value.copy(generations = mapOf("chat" to GenerationState()), drafts = emptyMap())
        }
        composeRule.onNodeWithTag(UiTestTags.MESSAGE_INPUT).assertIsNotEnabled()
        assertEquals(bounds, action.assertIsEnabled().getUnclippedBoundsInRoot())
        action.performClick()
        composeRule.runOnIdle { assertTrue(stopped) }
    }

    @Test
    fun enablingCloudDoesNotChangeComposerBoundsAndPendingSettingsBlockSend() {
        val server = CloudServerProfile(id = "cloud-ui", name = "My Linux", host = "example.com", username = "runner",
            keyConfigured = true, hostKeyFingerprint = "SHA256:test")
        val state = mutableStateOf(AppUiState(activeConversationId = "chat", cloudServers = listOf(server),
            config = ConversationConfig(),
            drafts = mapOf("chat" to ComposerDraft("generate a file"))))
        composeRule.setContent {
            TokenFlowTheme {
                Composer(state.value, {}, {}, {}, {}, {}, onSend = { true }, onStop = {})
            }
        }
        val input = composeRule.onNodeWithTag(UiTestTags.MESSAGE_INPUT)
        val action = composeRule.onNodeWithTag(UiTestTags.MESSAGE_ACTION)
        val inputBefore = input.getUnclippedBoundsInRoot()
        val actionBefore = action.getUnclippedBoundsInRoot()
        composeRule.runOnIdle {
            state.value = state.value.copy(config = state.value.config.copy(enableInfiniteCloud = true, cloudServerId = server.id))
        }
        assertEquals(inputBefore, input.getUnclippedBoundsInRoot())
        assertEquals(actionBefore, action.getUnclippedBoundsInRoot())
        action.assertIsEnabled()
        composeRule.runOnIdle {
            state.value = state.value.copy(config = state.value.config.copy(maxToolCalls = 0, cloudServerId = null))
        }
        assertEquals(inputBefore, input.getUnclippedBoundsInRoot())
        assertEquals(actionBefore, action.getUnclippedBoundsInRoot())
        action.assertIsEnabled()
        composeRule.runOnIdle { state.value = state.value.copy(pendingToolSettingsConversationIds = setOf("chat")) }
        action.assertIsNotEnabled()
        composeRule.runOnIdle { state.value = state.value.copy(pendingToolSettingsConversationIds = setOf("other")) }
        action.assertIsEnabled()
    }
}
