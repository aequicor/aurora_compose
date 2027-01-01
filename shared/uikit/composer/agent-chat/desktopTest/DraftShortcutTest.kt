@file:OptIn(androidx.compose.ui.test.ExperimentalTestApi::class)

package ru.aequicor.chat

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.platform.LocalCursorBlinkEnabled
import androidx.compose.ui.test.*
import androidx.compose.ui.test.v2.runDesktopComposeUiTest
import androidx.compose.ui.text.TextRange
import kotlin.test.*
import ru.aequicor.uikit.chat.*
import ru.aequicor.uikit.components.ai_chat.AuroraPromptComposer
import ru.aequicor.uikit.theme.*

/** Native Mac word, paragraph and line stops, without exposing the width of the quote placeholder. */
class DraftShortcutTest {
    private val value = "alpha beta, gamma.delta!\n$QuoteMarker\nomega zed"
    private val wordStops = listOf(5, 10, 11, 17, 18, 23, 24, 26, 32, 36)
    private val backwards = listOf(33, 27, 25, 23, 18, 12, 10, 6, 0)

    private fun DesktopComposeUiTest.open(text: String = value, start: Int = 0): AgentChatState {
        val entries = List(text.count { it == QuoteMarker }) { MessageReference("m$it", "Результат $it") }
        val state = AgentChatState(ChatSnapshot("draft", draft = ChatDraft(text, entries, selection = TextRange(start))))
        setContent {
            CompositionLocalProvider(LocalCursorBlinkEnabled provides false) {
                AuroraTheme(ThemeMode.AuroraLight) {
                    AuroraPromptComposer(state, { fail("A text shortcut should stay in the editor: $it") })
                }
            }
        }
        onNodeWithTag("chat-input").requestFocus()
        waitForIdle()
        return state
    }

    private fun DesktopComposeUiTest.press(key: Key, modifier: Key, selecting: Boolean = false) {
        onNodeWithTag("chat-input").performKeyInput {
            withKeyDown(modifier) {
                if (selecting) withKeyDown(Key.ShiftLeft) { pressKey(key) } else pressKey(key)
            }
        }
        waitForIdle()
    }

    private fun AgentChatState.at(offset: Int) = editDraft(draft.copy(selection = TextRange(offset)))

    @Test fun wordsCrossAQuoteExactlyOnceInBothDirections() {
        for (width in listOf(320, 780)) runDesktopComposeUiTest(width, 320) {
            val state = open()
            for (mod in listOf(Key.AltLeft, Key.CtrlLeft)) for (extend in listOf(true, false)) {
                for ((key, stops) in listOf(Key.DirectionRight to wordStops, Key.DirectionLeft to backwards)) {
                    val start = if (key == Key.DirectionLeft) value.length else 0
                    runOnIdle { state.at(start) }
                    for (stop in stops) {
                        press(key, mod, extend)
                        val expected = TextRange(if (extend) start else stop, stop)
                        assertEquals(expected, state.draft.selection, "$mod $key width=$width extend=$extend")
                        assertEquals(value, state.draft.text)
                    }
                    onNodeWithTag("chat-input").assertIsFocused()
                }
            }
        }
    }

    @Test fun edgesWorkWithOptionCommandHomeAndEnd() = runDesktopComposeUiTest(760, 310) {
        val state = open()
        fun verify(from: Int, key: Key, modifier: Key, expected: Int) {
            runOnIdle { state.at(from) }
            press(key, modifier, true)
            assertEquals(TextRange(from, expected), state.draft.selection, "$from $modifier $key")
        }
        verify(25, Key.DirectionRight, Key.AltLeft, 26)
        verify(26, Key.DirectionLeft, Key.AltLeft, 25)
        verify(26, Key.DirectionRight, Key.AltLeft, 32)
        verify(25, Key.DirectionLeft, Key.AltLeft, 23)
        verify(26, Key.DirectionLeft, Key.MetaLeft, 25)
        verify(25, Key.DirectionRight, Key.MetaLeft, 26)
        verify(13, Key.DirectionLeft, Key.MetaLeft, 0)
        verify(13, Key.DirectionRight, Key.MetaLeft, 24)
        verify(29, Key.DirectionLeft, Key.MetaLeft, 27)
        verify(13, Key.DirectionUp, Key.MetaLeft, 0)
        verify(13, Key.DirectionDown, Key.MetaLeft, value.length)
        verify(13, Key.MoveHome, Key.CtrlLeft, 0)
        verify(13, Key.MoveEnd, Key.CtrlLeft, value.length)
        verify(13, Key.DirectionDown, Key.AltLeft, 24)
        verify(24, Key.DirectionDown, Key.AltLeft, 26)
        verify(26, Key.DirectionDown, Key.AltLeft, 36)
        verify(36, Key.DirectionUp, Key.AltLeft, 27)
        verify(27, Key.DirectionUp, Key.AltLeft, 25)
        verify(25, Key.DirectionUp, Key.AltLeft, 0)
    }

    @Test fun modifiedDeleteNeverSwallowsAdjacentWordsAndIsOneUndoableEdit() =
        runDesktopComposeUiTest(640, 310) {
            val state = open()
            val windows = System.getProperty("os.name").startsWith("Windows", ignoreCase = true)
            for (modifier in listOf(Key.AltLeft, Key.CtrlLeft, Key.MetaLeft)) {
                for ((offset, key) in listOf(25 to Key.Delete, 26 to Key.Backspace)) {
                    runOnIdle { state.at(offset) }
                    val original = state.draft
                    // C16 reserves Alt+Backspace for Undo on Windows.
                    val windowsUndo = windows && key == Key.Backspace && modifier == Key.AltLeft
                    press(key, if (windowsUndo) Key.CtrlLeft else modifier)
                    assertEquals("alpha beta, gamma.delta!\nomega zed", state.draft.text)
                    assertTrue(state.draft.quotes.isEmpty())
                    if (windowsUndo) {
                        val deleted = state.draft
                        press(Key.Backspace, Key.AltLeft)
                        assertEquals(original, state.draft)
                        press(Key.Backspace, Key.AltLeft, true)
                        assertEquals(deleted, state.draft)
                    }
                    press(Key.Z, Key.MetaLeft)
                    assertEquals(original, state.draft)
                }
            }
            runOnIdle { state.at(value.length) }
            press(Key.Backspace, if (windows) Key.CtrlLeft else Key.AltLeft)
            assertEquals(value.removeSuffix("zed"), state.draft.text)
            assertEquals(1, state.draft.quotes.size)
            press(Key.Z, Key.CtrlLeft)
            runOnIdle { state.editDraft(state.draft.copy(selection = TextRange(32, 27))) }
            press(Key.Delete, Key.AltLeft)
            assertEquals(value.replace("omega", ""), state.draft.text)
            press(Key.Z, Key.CtrlLeft)
            assertEquals(TextRange(32, 27), state.draft.selection)
        }

    @Test fun repeatedSelectionSkipsHiddenUrlsWithAdjacentQuotesAndUnicode() =
        runDesktopComposeUiTest(380, 320) {
            val start = "Сверь **план**"
            val before = "$start\n$QuoteMarker\n$QuoteMarker\n"
            val link = "[две вещи](https://aurora.example/a.b)"
            val text = "$before$link 👍🏽 ещё"
            val state = open(text)
            val stops = listOf(5, start.length, start.length + 2, start.length + 4,
                before.length + 4, before.length + link.length, text.indexOf(" ещё"), text.length)
            for (stop in stops) {
                press(Key.DirectionRight, Key.AltLeft, true)
                assertEquals(TextRange(0, stop), state.draft.selection)
            }
            press(Key.A, Key.MetaLeft)
            assertEquals(TextRange(0, text.length), state.draft.selection)
            press(Key.DirectionLeft, Key.AltLeft, true)
            assertEquals(TextRange(0, text.indexOf("ещё")), state.draft.selection)
            assertEquals(2, state.draft.quotes.size)
        }

    @Test fun changingDirectionExtendsFromTheSameAnchorAsANativeField() = runDesktopComposeUiTest(640, 280) {
        val state = open(start = 7)
        press(Key.DirectionRight, Key.AltLeft, true)
        assertEquals(TextRange(7, 10), state.draft.selection)
        press(Key.DirectionLeft, Key.AltLeft, true)
        assertEquals(TextRange(7, 6), state.draft.selection)
        press(Key.DirectionRight, Key.AltLeft, true)
        assertEquals(TextRange(7, 10), state.draft.selection)
    }
}
