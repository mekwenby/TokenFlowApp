package xyz.mek030399.tokenflow.ui

import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextClearance
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTextReplacement
import androidx.compose.ui.text.AnnotatedString
import androidx.lifecycle.ViewModelStore
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.After
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import xyz.mek030399.tokenflow.R

class WorkspaceControlsAndroidTest {
    @get:Rule val composeRule = createComposeRule()

    private val context = InstrumentationRegistry.getInstrumentation().targetContext
    private val store = ViewModelStore()

    @Before
    fun openNewServerEditor() {
        val viewModel = AppViewModel(UiFakeDataSource(withModel = true))
        store.put("cloud-editor", viewModel)
        composeRule.setContent { TokenFlowApp(viewModel) }
        composeRule.waitUntil(5_000) { viewModel.state.value.phase == AppPhase.READY }
        composeRule.runOnIdle { viewModel.openScreen(AppScreen.INFINITE_CLOUD) }
        composeRule.onNodeWithContentDescription(context.getString(R.string.cloud_add_server)).performClick()
    }

    @After
    fun clearViewModel() = store.clear()

    @Test
    fun clearingAndRetypingPortAndCorrectingOutOfRangeNumbersUpdatesSave() {
        // Exercise the form only. No test key is saved and no connection is attempted.
        listOf(
            R.string.cloud_name to "Test server",
            R.string.cloud_host to "example.invalid",
            R.string.cloud_username to "test",
        ).forEach { (label, text) ->
            composeRule.onNodeWithText(context.getString(label)).performScrollTo().performTextReplacement(text)
        }
        composeRule.onNodeWithTag("cloud_private_key").performScrollTo().performTextReplacement("sample")
        val save = composeRule.onNodeWithText(context.getString(R.string.save))
        save.assertIsEnabled()

        val port = composeRule.onNodeWithTag("cloud_port")
        port.performScrollTo().performTextClearance()
        port.assert(editableText(""))
        save.assertIsNotEnabled()
        port.performTextInput("2222")
        port.assert(editableText("2222"))
        save.assertIsEnabled()

        listOf(
            "cloud_port" to 65535,
            "cloud_concurrency" to 4,
            "cloud_timeout" to 1440,
        ).forEach { (tag, maximum) ->
            val field = composeRule.onNodeWithTag(tag).performScrollTo()
            field.performTextReplacement("0")
            save.assertIsNotEnabled()
            field.performTextReplacement((maximum + 1).toString())
            field.assert(SemanticsMatcher.keyIsDefined(SemanticsProperties.Error))
            save.assertIsNotEnabled()
            field.performTextReplacement(maximum.toString())
            field.assert(SemanticsMatcher.keyNotDefined(SemanticsProperties.Error))
            save.assertIsEnabled()
        }
    }

    @Test
    fun privateKeyAndPassphraseAreMaskedAndCanBeRevealedIndependently() {
        val masked = SemanticsMatcher.keyIsDefined(SemanticsProperties.Password)
        val key = composeRule.onNodeWithTag("cloud_private_key")
        val passphrase = composeRule.onNodeWithTag("cloud_passphrase")
        val multiline = "sample line one\nsample line two"
        key.performScrollTo().performTextReplacement(multiline)
        passphrase.performScrollTo().performTextReplacement("sample phrase")
        key.assert(masked)
        passphrase.assert(masked)

        val inKeyField = hasAnyAncestor(hasTestTag("cloud_private_key"))
        composeRule.onNode(inKeyField and hasContentDescription(context.getString(R.string.tf_show_secret)))
            .performScrollTo().performClick()
        key.assert(editableText(multiline))
        passphrase.assert(masked)
        composeRule.onNode(inKeyField and hasContentDescription(context.getString(R.string.tf_hide_secret)))
            .performClick()
        key.assert(masked)
        passphrase.assert(masked)
    }

    private fun editableText(value: String) =
        SemanticsMatcher.expectValue(SemanticsProperties.EditableText, AnnotatedString(value))
}
