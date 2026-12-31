@file:OptIn(androidx.compose.ui.test.ExperimentalTestApi::class)

package ru.aequicor.uikit.components.selection

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.test.*
import androidx.compose.ui.test.v2.runDesktopComposeUiTest
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import ru.aequicor.uikit.theme.AuroraPreferences
import ru.aequicor.uikit.theme.AuroraTheme
import ru.aequicor.uikit.theme.LocalAuroraPreferences
import ru.aequicor.uikit.theme.ThemeMode
import kotlin.test.*

class AuroraSwitchTest {
    @Test
    fun controlledStateSemanticsAndKeyboard() = runDesktopComposeUiTest(300, 180) {
        var checked by mutableStateOf(false)
        var enabled by mutableStateOf(true)
        val values = mutableListOf<Boolean>()
        setContent {
            AuroraTheme(ThemeMode.AuroraLight) {
                AuroraSwitch("Sync", checked, { values += it; checked = it }, Modifier.testTag("switch"), enabled)
            }
        }
        val control = onNodeWithTag("switch")
        control.assertIsOff().assert(hasText("Sync"))
        assertEquals(Role.Switch, control.fetchSemanticsNode().config[SemanticsProperties.Role])
        control.performClick().assertIsOn()
        control.requestFocus().performKeyInput { pressKey(Key.Spacebar) }
        control.assertIsOff().performKeyInput { pressKey(Key.Enter) }
        control.assertIsOn()
        runOnIdle { enabled = false }
        control.assertIsNotEnabled().performMouseInput { click() }
        runOnIdle { assertEquals(listOf(true, false, true), values) }
    }

    @Test
    fun blankLabelAcceptsParentNameAndTouchSize() = runDesktopComposeUiTest(200, 120) {
        var checked by mutableStateOf(false)
        setContent {
            CompositionLocalProvider(LocalAuroraPreferences provides AuroraPreferences(touchLayout = true)) {
                AuroraTheme(ThemeMode.AuroraDark) {
                    AuroraSwitch("", checked, { checked = it }, Modifier.semantics { contentDescription = "Startup" })
                }
            }
        }
        onNodeWithContentDescription("Startup").assertHeightIsAtLeast(48.dp).assertWidthIsEqualTo(48.dp)
            .assertIsOff().performTouchInput { click() }
        onNodeWithContentDescription("Startup").assertIsOn()
    }

    @Test
    fun thumbMovesFromLogicalStartToEndInBothDirectionsAndThemes() {
        for (direction in LayoutDirection.entries) for (theme in ThemeMode.entries) {
            verifyDirection(direction, theme)
        }
    }

    private fun verifyDirection(direction: LayoutDirection, theme: ThemeMode) = runDesktopComposeUiTest(240, 120) {
        var checked by mutableStateOf(false)
        setContent {
            CompositionLocalProvider(
                LocalLayoutDirection provides direction,
                LocalAuroraPreferences provides AuroraPreferences(reduceMotion = true),
            ) {
                AuroraTheme(theme) { AuroraSwitch("Switch", checked, { checked = it }, Modifier.testTag("switch")) }
            }
        }
        val thumb = onNodeWithTag("aurora-switch-thumb", useUnmergedTree = true)
        val start = thumb.fetchSemanticsNode().boundsInRoot.center.x
        onNodeWithTag("switch").performClick()
        val end = thumb.fetchSemanticsNode().boundsInRoot.center.x
        if (direction == LayoutDirection.Ltr) assertTrue(end > start) else assertTrue(end < start)
        assertTrue(kotlin.math.abs(end - start) >= 12f)
    }

    @Test
    fun hoverAndPressChangeTrackWithoutChangingGeometry() = runDesktopComposeUiTest(240, 120) {
        setContent {
            CompositionLocalProvider(LocalAuroraPreferences provides AuroraPreferences(reduceMotion = true)) {
                AuroraTheme(ThemeMode.AuroraLight) {
                    Box(Modifier.fillMaxSize()) { AuroraSwitch("Sync", false, {}, Modifier.testTag("switch")) }
                }
            }
        }
        val control = onNodeWithTag("switch")
        val track = onNodeWithTag("aurora-switch-track", useUnmergedTree = true)
        fun fill() = track.captureToImage().toPixelMap().let { it[it.width - 5, it.height / 2] }
        val geometry = control.fetchSemanticsNode().size
        onRoot().performMouseInput { moveTo(Offset(230f, 110f)) }
        val idle = fill()
        control.performMouseInput { moveTo(center) }
        val hover = fill()
        control.performMouseInput { press() }
        val pressed = fill()
        control.performMouseInput { release() }
        assertNotEquals(idle, hover)
        assertNotEquals(hover, pressed)
        assertEquals(geometry, control.fetchSemanticsNode().size)
    }
}
