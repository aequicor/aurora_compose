@file:OptIn(androidx.compose.ui.test.ExperimentalTestApi::class)

package ru.aequicor.chat

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.test.*
import androidx.compose.ui.test.v2.runDesktopComposeUiTest
import androidx.compose.ui.unit.dp
import kotlin.test.*
import ru.aequicor.uikit.chat.*
import ru.aequicor.uikit.components.AuroraButton
import ru.aequicor.uikit.components.ai_chat.AuroraChatCode
import ru.aequicor.uikit.components.ai_chat.auroraToolResult
import ru.aequicor.uikit.theme.*
import ru.aequicor.uikit.tokens.AuroraStrings as S

class TranscriptActionTest {
    @Test fun delayedHintFollowsThePointerAcrossTheGapAndBetweenCopyActions() {
        for (theme in ThemeMode.entries) runDesktopComposeUiTest(320, 400) {
            setContent {
                AuroraTheme(theme) {
                    Column(Modifier.padding(top = 80.dp), verticalArrangement = Arrangement.spacedBy(24.dp)) {
                        AuroraChatCode("val n = 1")
                        LazyColumn {
                            auroraToolResult(ToolEvent("build", "Compile", WorkStatus.Completed,
                                content = listOf(ToolContent.Text("Done"))), expanded = true, onExpandedChange = {})
                        }
                    }
                }
            }
            val code = onNodeWithTag("copy-code")
            val result = onNodeWithTag("copy-output-build")
            for ((button, label) in listOf(code to S.Copy.ru, result to S.ChatCopyOutput.ru)) {
                val hint = onNode(hasText(label) and hasAnyAncestor(isPopup()))
                val initial = button.fetchSemanticsNode().boundsInWindow
                val idle = button.captureToImage().toPixelMap()
                button.performMouseInput { moveTo(center) }
                mainClock.advanceTimeBy(200)
                onNode(isPopup()).assertDoesNotExist()
                val hover = button.captureToImage().toPixelMap()
                val y = idle.height / 2
                assertNotEquals(idle[2, y], hover[2, y], label)
                assertEquals(idle[0, 0], hover[0, 0], label)
                mainClock.advanceTimeBy(640)
                hint.assertIsDisplayed()
                val target = hint.fetchSemanticsNode().boundsInWindow
                assertTrue(target.bottom <= initial.top)
                // Pause for longer than the delayed reset while over the hint.
                for (dy in 0..(initial.top - target.center.y).toInt() step 2) {
                    button.performMouseInput { moveTo(Offset(center.x, -dy.toFloat())) }
                    hint.assertIsDisplayed()
                }
                mainClock.advanceTimeBy(600)
                hint.assertIsDisplayed()
                assertEquals(initial, button.fetchSemanticsNode().boundsInWindow)
            }
            result.performMouseInput { moveTo(Offset(-100f, center.y)) }
            onNode(isPopup()).assertDoesNotExist()
        }
    }

    @Test fun keyboardDismissesTheHintAndCanStillCopy() = runDesktopComposeUiTest(320, 320) {
        val copies = mutableListOf<String>()
        setContent {
            AuroraTheme(ThemeMode.AuroraDark) {
                Column {
                    AuroraButton("Before", {})
                    AuroraChatCode("check()", onCopy = { copies += it })
                }
            }
        }
        val copy = onNodeWithTag("copy-code")
        onNodeWithText("Before").requestFocus().performKeyInput { pressKey(Key.Tab) }
        copy.assertIsFocused()
        mainClock.advanceTimeBy(760)
        onNode(isPopup()).assertIsDisplayed()
        copy.performKeyInput { pressKey(Key.Escape) }
        mainClock.advanceTimeBy(760)
        onNode(isPopup()).assertDoesNotExist()
        copy.assertIsFocused().performKeyInput { pressKey(Key.Enter) }
        assertEquals(listOf("check()"), copies)
        copy.performKeyInput { withKeyDown(Key.ShiftLeft) { pressKey(Key.Tab) } }
        onNodeWithText("Before").assertIsFocused()
    }
}
