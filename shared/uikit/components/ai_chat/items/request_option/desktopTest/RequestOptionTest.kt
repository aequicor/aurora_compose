@file:OptIn(androidx.compose.ui.test.ExperimentalTestApi::class)

package ru.aequicor.chat

import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.state.ToggleableState
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.*
import androidx.compose.ui.test.v2.runDesktopComposeUiTest
import kotlin.test.*
import kotlin.time.Duration
import ru.aequicor.uikit.components.ai_chat.items.AuroraRequestOption
import ru.aequicor.uikit.theme.Aurora
import ru.aequicor.uikit.theme.AuroraTheme
import ru.aequicor.uikit.tokens.AuroraMotion
import ru.aequicor.uikit.theme.ThemeMode

class RequestOptionTest {
    @Test
    fun multipleChoiceExposesCheckedStateAndDoesNotActivateWhileDisabled() = runDesktopComposeUiTest(320, 180) {
        var selected by mutableStateOf(false)
        var enabled by mutableStateOf(true)
        var activations = 0
        setContent {
            AuroraTheme(ThemeMode.AuroraDark) {
                AuroraRequestOption("Include links", selected, {
                    activations++
                    selected = !selected
                }, Modifier.testTag("option"), multiple = true, enabled = enabled)
            }
        }
        val option = onNodeWithTag("option")
        option.assert(SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.Checkbox))
            .assert(SemanticsMatcher.expectValue(SemanticsProperties.ToggleableState, ToggleableState.Off))
            .requestFocus().performKeyInput { pressKey(Key.Enter) }
        option.assert(SemanticsMatcher.expectValue(SemanticsProperties.ToggleableState, ToggleableState.On))
        runOnIdle { enabled = false }
        option.assertIsNotEnabled().performMouseInput { moveTo(center); press(); release(); exit() }
        option.performTouchInput { click() }
        runOnIdle { assertEquals(1, activations) }
    }

    @Test
    fun hoverUsesSurfaceTintAndLeavesSelectionToTheCaller() = runDesktopComposeUiTest(320, 180) {
        var surface = Color.Unspecified
        var activations = 0
        setContent {
            AuroraTheme(ThemeMode.AuroraLight, motion = AuroraMotion(fast = Duration.ZERO, normal = Duration.ZERO)) {
                surface = Aurora.colors.surfaceInset
                AuroraRequestOption("Compare results", false, { activations++ }, Modifier.testTag("option"))
            }
        }
        val option = onNodeWithTag("option")
        fun fill(): Color = option.captureToImage().toPixelMap().let { it[3, it.height / 2] }
        assertEquals(surface, fill())
        option.performMouseInput { moveTo(center) }
        assertNotEquals(surface, fill())
        option.performMouseInput { press() }
        runOnIdle { assertEquals(0, activations) }
        option.performMouseInput { release(); exit() }
        option.assertIsNotSelected()
        assertEquals(surface, fill())
        runOnIdle { assertEquals(1, activations) }
    }


    @Test
    fun itemDispatchesActivation() = runDesktopComposeUiTest(320, 180) {
        var selected by mutableStateOf(false)
        var enabled by mutableStateOf(true)
        setContent {
            AuroraTheme(ThemeMode.AuroraLight) {
                AuroraRequestOption("Option", selected, { selected = true }, Modifier.testTag("item"), enabled = enabled)
            }
        }
        onNodeWithTag("item").assertIsNotSelected().performClick().assertIsSelected()
        runOnIdle { enabled = false }
        onNodeWithTag("item").assertIsNotEnabled().assertIsSelected()
    }
}
