@file:OptIn(androidx.compose.ui.test.ExperimentalTestApi::class, androidx.compose.ui.ExperimentalComposeUiApi::class)

package ru.aequicor.chat

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.*
import androidx.compose.ui.test.v2.runDesktopComposeUiTest
import kotlin.test.*
import kotlin.time.Duration
import ru.aequicor.uikit.components.ai_chat.*
import ru.aequicor.uikit.chat.*
import ru.aequicor.uikit.theme.*
import ru.aequicor.uikit.tokens.AuroraMotion

class MessageActionsComponentTest {
    @Test fun hoverOpensWithoutTakingFocusAndClosesOnExit() {
        for (mode in ThemeMode.entries) runDesktopComposeUiTest(480, 320) {
            var chosen = 0
            setContent {
                AuroraTheme(mode) {
                    Box(Modifier.fillMaxSize().background(Aurora.colors.background).testTag("host"),
                        contentAlignment = Alignment.Center) {
                        Row {
                            val actions = listOf(MessageAction("Save") { chosen++ })
                            AuroraMessageActions(actions, Modifier.testTag("other"))
                            AuroraMessageActions(actions, Modifier.testTag("trigger"))
                        }
                    }
                }
            }
            val other = onNodeWithTag("other").requestFocus()
            val button = onNodeWithTag("trigger")
            val panel = onNodeWithTag("chat-action-menu")
            val item = onNodeWithText("Save")
            chatCapture("message-actions-$mode-before")
            button.performMouseInput { moveTo(center) }
            mainClock.advanceTimeBy(300)
            item.assertIsDisplayed().performMouseInput { moveTo(center) }
            mainClock.advanceTimeBy(300)
            other.assertIsFocused()
            panel.assertIsDisplayed()
            chatCapture("message-actions-$mode-hover")
            onNodeWithTag("host").performMouseInput { moveTo(Offset(8f, 8f)) }
            mainClock.advanceTimeBy(400)
            panel.assertDoesNotExist()
            other.assertIsFocused()
            chatCapture("message-actions-$mode-after")
            assertEquals(0, chosen)

            button.performMouseInput { moveTo(center) }
            mainClock.advanceTimeBy(300)
            item.performMouseInput { click() }
            mainClock.advanceTimeBy(400)
            panel.assertDoesNotExist()
            assertEquals(1, chosen)
            other.requestFocus().performKeyInput { pressKey(Key.Tab) }
            button.assertIsFocused().performKeyInput {
                keyDown(Key.ShiftLeft)
                pressKey(Key.Tab)
                keyUp(Key.ShiftLeft)
            }
            other.assertIsFocused()
            panel.assertDoesNotExist()
        }
    }

    @Test fun movingBetweenPointerAndKeysHighlightsOnlyTheActiveCommand() = runDesktopComposeUiTest(480, 320) {
        val chosen = mutableListOf<String>()
        setContent {
            AuroraTheme(ThemeMode.AuroraDark, motion = AuroraMotion(normal = Duration.ZERO)) {
                AuroraMessageActions(listOf(
                    MessageAction("First") { chosen.add("first") },
                    MessageAction("Last") { chosen.add("last") },
                ), Modifier.testTag("trigger"))
            }
        }
        onNodeWithTag("trigger").performClick()
        val panel = onNodeWithTag("chat-action-menu")
        val first = onNodeWithText("First")
        val last = onNodeWithText("Last")
        fun fills() = listOf(first, last).map { row ->
            row.captureToImage().toPixelMap().let { it[6, it.height / 2] }
        }
        panel.performKeyInput { pressKey(Key.MoveEnd) }
        val end = fills()
        assertNotEquals(end.first(), end.last())
        first.performMouseInput { moveTo(center - Offset(3f, 0f)); moveTo(center) }
        first.assertIsFocused()
        assertEquals(end.reversed(), fills())
        panel.performKeyInput { pressKey(Key.MoveEnd) }
        last.assertIsFocused()
        assertEquals(end, fills())
        first.performMouseInput { moveTo(center + Offset(3f, 0f)) }
        assertEquals(end.reversed(), fills())
        panel.performKeyInput { pressKey(Key.Enter) }
        assertEquals(listOf("first"), chosen)
    }

    @Test fun escapeCancelsAndArrowNavigationWraps() = runDesktopComposeUiTest(480, 320) {
        val chosen = mutableListOf<String>()
        setContent {
            AuroraTheme(ThemeMode.AuroraLight, motion = AuroraMotion(normal = Duration.ZERO)) {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    AuroraMessageActions(listOf(
                        MessageAction("First") { chosen.add("first") },
                        MessageAction("Last", destructive = true) { chosen.add("last") },
                    ), Modifier.testTag("trigger"), outgoing = true, title = "Options")
                }
            }
        }
        val button = onNodeWithTag("trigger")
        button.assertContentDescriptionEquals("Options").performClick()
        val panel = onNodeWithTag("chat-action-menu")
        panel.performKeyInput { pressKey(Key.Escape) }
        panel.assertDoesNotExist()
        assertTrue(chosen.isEmpty())
        button.performKeyInput { pressKey(Key.Spacebar) }
        panel.performKeyInput { pressKey(Key.DirectionUp) }
        onNodeWithText("Last").assertIsFocused()
        panel.performKeyInput { pressKey(Key.Enter) }
        panel.assertDoesNotExist()
        assertEquals(listOf("last"), chosen)
    }

    @Test fun revocationRemovesTheTriggerAndDoesNotReopen() = runDesktopComposeUiTest(480, 320) {
        var available by mutableStateOf(true)
        setContent {
            AuroraTheme(ThemeMode.AuroraDark) {
                val action = MessageAction("Save") { fail("Revocation must not invoke the action") }
                AuroraMessageActions(if (available) listOf(action) else emptyList(), Modifier.testTag("trigger"))
            }
        }
        val button = onNodeWithTag("trigger")
        button.performTouchInput { click() }
        mainClock.advanceTimeBy(240)
        onNodeWithText("Save").assertExists()
        runOnIdle { available = false }
        button.assertDoesNotExist()
        mainClock.advanceTimeBy(240)
        runOnIdle { available = true }
        button.assertExists()
        onNodeWithTag("chat-action-menu").assertDoesNotExist()
    }

    @Test fun replacingAPressedCommandCancelsTheGesture() = runDesktopComposeUiTest(480, 320) {
        val chosen = mutableListOf<String>()
        val actions = mutableStateListOf(MessageAction("Save") { chosen.add("save") })
        setContent {
            AuroraTheme(ThemeMode.AuroraLight) {
                AuroraMessageActions(actions, Modifier.testTag("trigger"))
            }
        }
        onNodeWithTag("trigger").performClick()
        mainClock.advanceTimeBy(240)
        onNodeWithText("Save").performTouchInput { down(center) }
        runOnIdle { actions[0] = MessageAction("Delete", destructive = true) { chosen.add("delete") } }
        val replacement = onNodeWithText("Delete")
        replacement.assertIsFocused().performTouchInput { up() }
        assertTrue(chosen.isEmpty())
        // Skiko does not dispatch cancel(), so move outside the hit target and release.
        replacement.performTouchInput {
            down(center)
            moveBy(Offset(width.toFloat(), 0f))
            up()
        }
        assertTrue(chosen.isEmpty())
        replacement.performTouchInput { click() }
        assertEquals(listOf("delete"), chosen)
    }

    @Test fun losingFocusDuringActivationCancelsTheShortcut() = runDesktopComposeUiTest(480, 320) {
        setContent {
            AuroraTheme(ThemeMode.AuroraDark) {
                Row {
                    val actions = listOf(MessageAction("Save") { fail("Unexpected command") })
                    AuroraMessageActions(actions, Modifier.testTag("first"))
                    AuroraMessageActions(actions, Modifier.testTag("second"))
                }
            }
        }
        val first = onNodeWithTag("first")
        first.requestFocus().performKeyInput { keyDown(Key.Spacebar) }
        onNodeWithTag("second").requestFocus().performKeyInput { keyUp(Key.Spacebar) }
        onNodeWithTag("chat-action-menu").assertDoesNotExist()
        first.requestFocus().performKeyInput { pressKey(Key.NumPadEnter) }
        onNodeWithText("Save").assertExists()
    }
}
