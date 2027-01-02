@file:OptIn(androidx.compose.ui.test.ExperimentalTestApi::class)

package ru.aequicor

import androidx.compose.foundation.layout.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.*
import androidx.compose.ui.test.v2.runDesktopComposeUiTest
import androidx.compose.ui.unit.dp
import kotlin.test.*
import ru.aequicor.uikit.components.*
import ru.aequicor.uikit.gallery.GalleryCatalog
import ru.aequicor.uikit.gallery.WorkbenchScreen
import ru.aequicor.uikit.theme.*
import ru.aequicor.uikit.tokens.AuroraStrings as S

class FeedbackControlsTest {
    @Test
    fun progressHasFiniteAndUnknownRanges() = runDesktopComposeUiTest(320, 160) {
        var value by mutableStateOf<Float?>(.42f)
        setContent { AuroraTheme(ThemeMode.AuroraLight) { AuroraProgress("Export", value) } }
        val meter = onNodeWithContentDescription("Export")
        fun range() = meter.fetchSemanticsNode().config[SemanticsProperties.ProgressBarRangeInfo]
        assertEquals(.42f, range().current)
        for (unknown in listOf(null, Float.NaN, Float.POSITIVE_INFINITY)) {
            runOnIdle { value = unknown }
            assertEquals(ProgressBarRangeInfo.Indeterminate, range())
        }
        runOnIdle { value = 4f }
        assertEquals(1f, range().current)
        runOnIdle { value = -1f }
        assertEquals(0f, range().current)
    }

    @Test
    fun dismissRestoresFocusAndCanBeReversed() = runDesktopComposeUiTest(1280, 980) {
        setContent {
            AuroraTheme(ThemeMode.AuroraDark) {
                WorkbenchScreen(GalleryCatalog.requireById("alert"), {})
            }
        }
        val live = hasAnyAncestor(hasTestTag("live-preview"))
        val close = onNode(hasContentDescription(S.FeedbackDismiss.ru) and live)
        close.requestFocus().performKeyInput { pressKey(Key.Enter) }
        val show = onNode(hasText(S.NoticeShow.ru) and live)
        show.assertIsFocused().performKeyInput { pressKey(Key.Spacebar) }
        close.assertIsDisplayed().performTouchInput { click() }
        show.assertIsDisplayed().performClick()
        close.assertIsDisplayed()
    }

    @Test
    fun iconOnlyRetainsNamesAndLongCaptionsWrap() = runDesktopComposeUiTest(240, 460) {
        setContent {
            CompositionLocalProvider(LocalAuroraPreferences provides AuroraPreferences(reduceMotion = true, textScale = 1.2f)) {
                AuroraTheme(ThemeMode.AuroraDark) {
                    Column {
                        AuroraStatusDot("Offline", AuroraStatusTone.Error, showLabel = false)
                        AuroraAvatar("Mia Park")
                        AuroraAvatar("", Modifier.testTag("fallback"), size = 56.dp)
                        AuroraDivider("A very long caption for two adjacent sections", Modifier.testTag("line"), dashed = true)
                        AuroraAlert("Warning", "Details", tone = AuroraStatusTone.Warning)
                    }
                }
            }
        }
        onNodeWithContentDescription("Offline").assertIsDisplayed()
        onNodeWithContentDescription("Mia Park").assertIsDisplayed()
        onNodeWithTag("fallback").assertWidthIsEqualTo(56.dp)
        onNodeWithTag("line").assertWidthIsEqualTo(240.dp)
        onNodeWithText("A very long caption for two adjacent sections").assertIsDisplayed()
        onNodeWithContentDescription(S.FeedbackDismiss.ru).assertDoesNotExist()
    }
}
