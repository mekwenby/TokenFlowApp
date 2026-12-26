package xyz.mek030399.tokenflow.ui

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.assertHasClickAction
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.junit4.StateRestorationTester
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextClearance
import androidx.compose.ui.test.performTextReplacement
import androidx.compose.ui.test.SemanticsMatcher
import androidx.lifecycle.ViewModelStore
import androidx.test.espresso.Espresso.pressBack
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import xyz.mek030399.tokenflow.R
import xyz.mek030399.tokenflow.ui.theme.TokenFlowTheme

class TokenFlowControlsAndroidTest {
    @get:Rule val compose = createComposeRule()

    @Test
    fun pickerFindsRemoteIdAndOnlyConfirmsTheFinalSelection() {
        val open = mutableStateOf(true)
        val saved = mutableStateOf(setOf("3"))
        val options = (1..120).map { PickerOption(it.toString(), "Choice $it", "Remote-$it") }
        compose.setContent {
            TokenFlowTheme {
                if (open.value) TokenFlowMultiPicker(
                    "Models", options, saved.value, onDismiss = { open.value = false },
                ) { saved.value = it; open.value = false }
            }
        }
        compose.onNodeWithTag("picker_search").performTextReplacement("remote-118")
        compose.onNodeWithText("Choice 118").assertIsDisplayed().performClick().assertIsOn()
        pressBack()
        compose.waitForIdle()
        if (open.value) pressBack()
        compose.waitUntil(5_000) { !open.value }
        assertEquals(setOf("3"), saved.value)
        compose.runOnIdle { open.value = true }
        compose.onNodeWithTag("picker_search").performTextReplacement("Remote-120")
        compose.onNodeWithText("Choice 120").performClick()
        compose.onNodeWithTag("picker_confirm").performClick()
        compose.runOnIdle { assertEquals(setOf("3", "120"), saved.value) }
    }

    @Test
    fun pickerRecreationPreservesUnconfirmedIdsAndSearch() {
        val tester = StateRestorationTester(compose)
        val options = (1..12).map { PickerOption(it.toString(), "Choice $it") }
        val saved = mutableStateOf(setOf("3"))
        tester.setContent {
            TokenFlowTheme {
                TokenFlowMultiPicker("Models", options, saved.value, onDismiss = {}) { saved.value = it }
            }
        }
        compose.onNodeWithTag("picker_search").performTextReplacement("12")
        compose.onNodeWithText("Choice 12").performClick().assertIsOn()
        tester.emulateSavedInstanceStateRestore()
        compose.onNodeWithText("Choice 12").assertIsOn()
        compose.onNodeWithText("Choice 3").assertDoesNotExist()
        assertEquals(setOf("3"), saved.value)
        compose.onNodeWithTag("picker_confirm").performClick()
        compose.runOnIdle { assertEquals(setOf("3", "12"), saved.value) }
    }

    @Test
    fun existingProviderWithBlankKeyCanFetchModelsAndGoBackToList() {
        val source = UiFakeDataSource(withModel = true)
        val vm = AppViewModel(source)
        val owner = ViewModelStore().apply { put("provider", vm) }
        try {
            val context = InstrumentationRegistry.getInstrumentation().targetContext
            compose.setContent { TokenFlowApp(vm) }
            compose.waitUntil(5_000) { vm.state.value.phase == AppPhase.READY }
            compose.runOnIdle { vm.editProvider(source.provider.id) }
            compose.waitUntil(5_000) { vm.state.value.providerEditor != null }
            compose.onNodeWithTag(UiTestTags.PROVIDER_API_KEY).performScrollTo().performTextClearance()
            compose.onNodeWithText(context.getString(R.string.test_and_fetch_models)).performScrollTo().performClick()
            compose.waitUntil(5_000) { vm.state.value.providerEditor?.remoteModels?.isNotEmpty() == true }
            compose.onNodeWithTag(UiTestTags.PROVIDER_SAVE).assertIsDisplayed()
            pressBack()
            compose.waitForIdle()
            if (vm.state.value.providerEditor != null) pressBack()
            compose.waitUntil(5_000) { vm.state.value.providerEditor == null }
            assertEquals(AppScreen.PROVIDERS, vm.state.value.screen)
        } finally {
            owner.clear()
        }
    }

    @Test
    fun singlePickerScrollsToCurrentAndDisabledRowsStayInert() {
        val selected = mutableStateOf("30")
        val options = (1..30).map { PickerOption(it.toString(), "Model $it", enabled = it != 29) }
        compose.setContent {
            TokenFlowTheme {
                TokenFlowPicker("Models", options, selected.value, onDismiss = {}) { selected.value = it }
            }
        }
        compose.onNodeWithText("Model 30").assertIsSelected().assertIsDisplayed()
        compose.onNodeWithText("Model 29").assertIsNotEnabled()
        compose.onNodeWithTag("picker_search").performTextReplacement("model 14")
        compose.onNodeWithText("Model 14").performClick().assertIsSelected()
        compose.runOnIdle { assertEquals("14", selected.value) }
    }

    @Test
    fun switchIsASingleToggleAndSegmentedControlSettlesOnTheLastTap() {
        val checked = mutableStateOf(false)
        val segment = mutableStateOf(0)
        compose.setContent {
            TokenFlowTheme {
                Column(Modifier.fillMaxWidth()) {
                    TokenFlowSwitchRow("Read", checked.value, modifier = Modifier.testTag("read")) { checked.value = it }
                    TokenFlowSegmentedControl(listOf("Off", "Low", "Medium", "High"), segment.value) { segment.value = it }
                }
            }
        }
        compose.onNode(hasText("Read") and SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.Switch))
            .assertHasClickAction().performClick().assertIsOn()
        compose.mainClock.autoAdvance = false
        try {
            compose.onNodeWithText("Medium").performClick()
            compose.mainClock.advanceTimeBy(80)
            compose.onNodeWithText("High").performClick()
            compose.mainClock.advanceTimeBy(200)
            compose.onNodeWithText("High").assertIsSelected()
        } finally {
            compose.mainClock.autoAdvance = true
        }
    }
}
