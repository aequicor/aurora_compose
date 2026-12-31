@file:OptIn(androidx.compose.ui.test.ExperimentalTestApi::class)

package ru.aequicor.chat

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.platform.LocalCursorBlinkEnabled
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.*
import androidx.compose.ui.test.v2.runDesktopComposeUiTest
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextRange
import kotlin.test.*
import ru.aequicor.uikit.chat.*
import ru.aequicor.uikit.components.ai_chat.AuroraPromptComposer
import ru.aequicor.uikit.theme.AuroraTheme
import ru.aequicor.uikit.theme.ThemeMode

class DraftSystemKeysTest {
    @Test fun endAndCommandRightStopAtTheVisibleEndOfASoftWrappedLine() {
        for (includeQuote in listOf(false, true)) checkWrappedLineEdges(includeQuote)
    }

    private fun checkWrappedLineEdges(includeQuote: Boolean) =
        runDesktopComposeUiTest(320, 345) {
            val paragraph = "One short phrase. Another example continues on the next line. " +
                "Three more words before the fourth line. A short end to this paragraph."
            val reference = if (includeQuote) "$QuoteMarker\n" else ""
            val state = open("$paragraph\n${reference}Following paragraph")
            val input = onNodeWithTag("chat-input")
            val layout = input.textLayout()
            val line = (1 until layout.lineCount - 1).first { row ->
                val next = layout.getLineStart(row + 1)
                next < paragraph.length && layout.getLineEnd(row, visibleEnd = true) < next
            }
            val start = layout.getLineStart(line)
            val end = layout.getLineEnd(line, visibleEnd = true)
            val following = layout.getLineStart(line + 1)
            assertTrue(start + 1 < end && end < following && following < paragraph.length)

            for ((left, right, modifier) in listOf(
                Triple(Key.MoveHome, Key.MoveEnd, null),
                Triple(Key.DirectionLeft, Key.DirectionRight, Key.MetaLeft),
            )) {
                for (anchor in listOf(start, start + 1, end)) {
                    place(state, anchor)
                    input.press(right, modifier, repeat = 2)
                    checkRange(state, TextRange(end), "$right repeated from $anchor")
                    input.press(left, modifier, repeat = 2)
                    checkRange(state, TextRange(start), "$left repeated from $end")
                }
                place(state, start + 1)
                input.press(right, modifier, shift = true)
                checkRange(state, TextRange(start + 1, end), "$right extends to the visible line end")
                input.press(left, modifier, shift = true)
                checkRange(state, TextRange(start + 1, start), "$left retains the anchor")
            }
            input.assertIsFocused()
        }

    @Test fun endKeepsThePreviousVisualRowAtASoftWrapInsideALongWord() =
        runDesktopComposeUiTest(320, 345) {
            val word = "abcdefghij".repeat(16)
            val state = open("$word\n$QuoteMarker\nFollowing paragraph")
            val input = onNodeWithTag("chat-input")
            val layout = input.textLayout()
            val line = 1
            val start = layout.getLineStart(line)
            val end = layout.getLineEnd(line, visibleEnd = true)
            assertEquals(end, layout.getLineStart(line + 1), "This fixture wraps inside the word")
            assertTrue(end < word.length)

            for ((left, right, modifier) in listOf(
                Triple(Key.MoveHome, Key.MoveEnd, null),
                Triple(Key.DirectionLeft, Key.DirectionRight, Key.MetaLeft),
            )) {
                place(state, start + 4)
                input.press(right, modifier, repeat = 2)
                checkRange(state, TextRange(end), "$right must stay on the same visual row")
                input.press(left, modifier)
                checkRange(state, TextRange(start), "$left returns to the start of that row")
            }
        }

    @Test fun paragraphShortcutsPreserveWholeCrLfAndVisitEachQuoteAndBlankRow() {
        for (separator in listOf("\n", "\r\n")) runDesktopComposeUiTest(430, 350) {
            val text = listOf("Top", "$QuoteMarker", "$QuoteMarker", "", "Last line").joinToString(separator)
            val first = text.indexOf(QuoteMarker)
            val second = text.lastIndexOf(QuoteMarker)
            val blank = second + 1 + separator.length
            val tail = blank + separator.length
            val state = open(text)
            val input = onNodeWithTag("chat-input")
            val before = state.draft
            val forward = listOf(3, first + 1, second + 1, blank, text.length)
            val backward = listOf(tail, blank, second, first, 0)

            for (modifier in listOf(Key.AltLeft, Key.CtrlLeft)) {
                for ((arrow, stops, anchor) in listOf(
                    Triple(Key.DirectionDown, forward, 1),
                    Triple(Key.DirectionUp, backward, text.length),
                )) {
                    for (shift in listOf(false, true)) {
                        place(state, anchor)
                        for (stop in stops) {
                            input.press(arrow, modifier, shift)
                            checkRange(state, TextRange(if (shift) anchor else stop, stop), "$modifier $arrow $shift")
                        }
                    }
                    place(state, anchor)
                    input.press(arrow, modifier, shift = true, repeat = stops.size - 1)
                    checkRange(state, TextRange(anchor, stops[stops.lastIndex - 1]), "$modifier $arrow repeated")
                }
            }
            runOnIdle { assertEquals(before.copy(selection = state.draft.selection), state.draft) }
        }
    }

    @Test fun repeatedArrowsCrossAQuoteAndKeepAdjacentEmojiClustersWhole() =
        runDesktopComposeUiTest(430, 320) {
            val prefix = "A\r\n$QuoteMarker\r\n"
            val firstEmoji = "👍🏽"
            val secondEmoji = "👩‍💻"
            val text = "$prefix$firstEmoji${secondEmoji}B"
            val firstEnd = prefix.length + firstEmoji.length
            val secondEnd = firstEnd + secondEmoji.length
            val state = open(text, start = 1)
            val input = onNodeWithTag("chat-input")
            val stops = listOf(3, 4, prefix.length, firstEnd, secondEnd, text.length)

            for (stop in stops) {
                input.press(Key.DirectionRight, shift = true)
                checkRange(state, TextRange(1, stop), "One stop per object, CRLF, or grapheme")
            }
            place(state, 1)
            input.press(Key.DirectionRight, shift = true, repeat = 5)
            checkRange(state, TextRange(1, secondEnd), "A batch of forward Shift+Right events")
            input.press(Key.DirectionLeft, shift = true, repeat = 2)
            checkRange(state, TextRange(1, prefix.length), "A batch of backward Shift+Left events")

            place(state, firstEnd)
            input.press(Key.Delete)
            runOnIdle { assertEquals("$prefix${firstEmoji}B", state.draft.text) }
            input.press(Key.Backspace)
            runOnIdle {
                assertEquals(1, state.draft.quotes.size)
                assertEquals("${prefix}B", state.draft.text)
                assertEquals(TextRange(prefix.length), state.draft.selection)
            }
        }

    @Test fun documentEdgesAndBothSelectAllShortcutsWorkAcrossScrollAndBlocks() =
        runDesktopComposeUiTest(340, 315) {
            val rows = List(35) { "Line $it holding the editor open" }.joinToString("\n")
            val text = "$QuoteMarker\n# Heading\n$rows\n$QuoteMarker\n```\nsource\n```\nLast line"
            val state = open(text, start = text.indexOf("Line 22"))
            val input = onNodeWithTag("chat-input")
            val cards = onAllNodesWithTag("quote-card", useUnmergedTree = true)
            cards.assertCountEquals(2)

            input.press(Key.MoveHome, Key.CtrlLeft)
            checkRange(state, TextRange(0), "Ctrl+Home goes to the document start")
            cards[0].assertIsDisplayed()
            cards[1].assertIsNotDisplayed()
            input.press(Key.MoveEnd, Key.CtrlLeft, shift = true)
            checkRange(state, TextRange(0, text.length), "Ctrl+Shift+End crosses all blocks")
            input.press(Key.MoveEnd, Key.CtrlLeft)
            checkRange(state, TextRange(text.length), "Ctrl+End collapses at the document end")
            cards[1].assertIsDisplayed()
            cards[0].assertIsNotDisplayed()
            input.press(Key.A, Key.CtrlLeft)
            checkRange(state, TextRange(0, text.length), "Ctrl+A at bottom of the scroll viewport")
            cards[0].assertIsSelected()
            cards[1].assertIsSelected()

            input.press(Key.MoveHome, Key.CtrlLeft)
            input.press(Key.A, Key.MetaLeft)
            checkRange(state, TextRange(0, text.length), "Command+A at top of the scroll viewport")
            cards[0].assertIsSelected()
            cards[1].assertIsSelected()
            input.assertIsFocused()
        }

    @Test fun undoAndRedoShortcutsShareHistoryAcrossTypedTextAndQuoteRemoval() =
        runDesktopComposeUiTest(410, 325) {
            val text = "Start\n$QuoteMarker\nEnd"
            val state = open(text, start = text.indexOf(QuoteMarker))
            val input = onNodeWithTag("chat-input")
            val initial = state.draft
            input.press(Key.Delete)
            input.press(Key.MoveEnd, Key.CtrlLeft)
            val withoutQuote = runOnIdle { state.draft }
            input.performTextInput(" again")
            val typed = runOnIdle { state.draft }
            assertEquals("Start\nEnd again", typed.text)

            input.press(Key.Z, Key.CtrlLeft, repeat = 2)
            runOnIdle { assertEquals(initial, state.draft) }
            input.press(Key.Y, Key.CtrlLeft)
            runOnIdle { assertEquals(withoutQuote.text, state.draft.text) }
            input.press(Key.Z, Key.MetaLeft, shift = true)
            runOnIdle { assertEquals(typed, state.draft) }
            input.press(Key.Z, Key.MetaLeft)
            runOnIdle { assertEquals(withoutQuote, state.draft) }
            input.press(Key.Y, Key.MetaLeft)
            runOnIdle { assertEquals(typed, state.draft) }
            input.press(Key.Z, Key.MetaLeft)
            input.press(Key.Z, Key.CtrlLeft, shift = true)
            runOnIdle { assertEquals(typed, state.draft) }

            input.press(Key.Z, Key.CtrlLeft)
            input.performTextInput(" now")
            input.press(Key.Z, Key.CtrlLeft, shift = true)
            runOnIdle { assertEquals("Start\nEnd now", state.draft.text) }
            input.assertIsFocused()
        }

    private fun DesktopComposeUiTest.open(text: String, start: Int = 0): AgentChatState {
        val quotes = List(text.count { it == QuoteMarker }) { MessageReference("source-$it", "Quote $it") }
        val draft = ChatDraft(text, quotes, selection = TextRange(start))
        val state = AgentChatState(ChatSnapshot("draft-system-keys", draft = draft))
        setContent {
            CompositionLocalProvider(LocalCursorBlinkEnabled provides false) {
                AuroraTheme(ThemeMode.AuroraLight) {
                    AuroraPromptComposer(state, { fail("Editing must stay inside the draft: $it") })
                }
            }
        }
        onNodeWithTag("chat-input").requestFocus().assertIsFocused()
        return state
    }

    private fun DesktopComposeUiTest.place(state: AgentChatState, position: Int) {
        runOnIdle { state.editDraft(state.draft.copy(selection = TextRange(position))) }
        waitForIdle()
    }

    private fun DesktopComposeUiTest.checkRange(state: AgentChatState, expected: TextRange, label: String) =
        runOnIdle { assertEquals(expected, state.draft.selection, label) }

    private fun SemanticsNodeInteraction.press(key: Key, modifier: Key? = null, shift: Boolean = false, repeat: Int = 1) =
        performKeyInput {
            if (modifier != null) keyDown(modifier)
            if (shift) keyDown(Key.ShiftLeft)
            repeat(repeat) { pressKey(key) }
            if (shift) keyUp(Key.ShiftLeft)
            if (modifier != null) keyUp(modifier)
        }

    private fun SemanticsNodeInteraction.textLayout(): TextLayoutResult {
        val layouts = mutableListOf<TextLayoutResult>()
        performSemanticsAction(SemanticsActions.GetTextLayoutResult) { assertTrue(it(layouts)) }
        return layouts.single()
    }
}
