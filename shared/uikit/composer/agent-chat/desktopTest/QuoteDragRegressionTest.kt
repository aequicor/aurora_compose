@file:OptIn(androidx.compose.ui.test.ExperimentalTestApi::class)

package ru.aequicor.chat

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.key.Key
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

class QuoteDragRegressionTest {
    private fun DesktopComposeUiTest.open(text: String): AgentChatState {
        val quotes = List(text.count { it == QuoteMarker }) { MessageReference("id-$it", "Quote $it") }
        val draft = ChatDraft(text, quotes, selection = TextRange(text.indexOf(QuoteMarker)))
        val state = AgentChatState(ChatSnapshot("select", draft = draft))
        setContent {
            AuroraTheme(ThemeMode.AuroraLight) {
                AuroraPromptComposer(state, { fail("Selecting text must not trigger a chat action: $it") })
            }
        }
        onNodeWithTag("chat-input").requestFocus()
        waitForIdle()
        return state
    }

    private fun SemanticsNodeInteraction.press(key: Key, modifier: Key) {
        performKeyInput { withKeyDown(modifier) { pressKey(key) } }
    }

    private fun SemanticsNodeInteraction.layout(): TextLayoutResult {
        val results = mutableListOf<TextLayoutResult>()
        performSemanticsAction(SemanticsActions.GetTextLayoutResult) { assertTrue(it(results)) }
        return results.single()
    }

    @Test fun selectAllShrinksAndExtendsWithoutRevealingMarkdownAtTheMovingEnd() =
        runDesktopComposeUiTest(540, 260) {
            val text = "**ABC**\n$QuoteMarker\n$QuoteMarker\n`DEF`"
            val state = open(text)
            val field = onNodeWithTag("chat-input")
            val cards = onAllNodesWithTag("quote-card", useUnmergedTree = true)
            val initial = field.layout().layoutInput.text.text
            assertFalse("**" in initial || '`' in initial)
            fun checkSelection() {
                waitForIdle()
                val range = state.draft.selection
                assertEquals(0, range.start, "Shift must retain the original anchor")
                if (!range.collapsed) assertEquals(initial, field.layout().layoutInput.text.text,
                    "Markdown delimiters appeared while selecting $range")
                text.indices.filter { text[it] == QuoteMarker }.forEachIndexed { index, offset ->
                    if (offset < range.end) cards[index].assertIsSelected() else cards[index].assertIsNotSelected()
                }
            }

            field.press(Key.A, Key.CtrlLeft)
            checkSelection()
            assertEquals(TextRange(0, text.length), state.draft.selection)
            for (direction in listOf(Key.DirectionLeft, Key.DirectionRight)) {
                val goal = if (direction == Key.DirectionLeft) 0 else text.length
                for (step in text.indices) {
                    val previous = state.draft.selection.end
                    if (previous == goal) break
                    field.press(direction, Key.ShiftLeft)
                    checkSelection()
                    val next = state.draft.selection.end
                    assertTrue(if (goal == 0) next < previous else next > previous, "$previous → $next")
                }
                assertEquals(TextRange(0, goal), state.draft.selection)
            }
            assertEquals(text, state.draft.text)
        }

    @Test fun reversedShiftSelectionKeepsTheAnchorAcrossTwoCardsAndAnEmoji() =
        runDesktopComposeUiTest(540, 260) {
            val text = "A😀\n$QuoteMarker\n$QuoteMarker\nB"
            val state = open(text)
            val field = onNodeWithTag("chat-input")
            val anchor = text.indexOf('B')
            runOnIdle { state.editDraft(state.draft.copy(selection = TextRange(anchor))) }
            fun shift(key: Key, vararg stops: Int) {
                for (end in stops) {
                    field.press(key, Key.ShiftLeft)
                    runOnIdle { assertEquals(TextRange(anchor, end), state.draft.selection, "$key to $end") }
                }
            }
            shift(Key.DirectionLeft, 7, 6, 5, 4, 3, 1, 0)
            shift(Key.DirectionRight, 1, 3, 4, 5, 6, 7, 8, 9)
            shift(Key.DirectionLeft, 8)
            shift(Key.DirectionUp, 7, 5, 3)
            shift(Key.DirectionDown, 4, 6, 8)
            assertEquals(text, state.draft.text)
        }

    @Test fun deletingAReversedCardSelectionAndUndoingRestoresItsSourceAndDirection() =
        runDesktopComposeUiTest(540, 260) {
            val text = "A\n$QuoteMarker\n$QuoteMarker\nB"
            val state = open(text)
            val field = onNodeWithTag("chat-input")
            val end = text.lastIndexOf(QuoteMarker) + 1
            runOnIdle { state.editDraft(state.draft.copy(selection = TextRange(end))) }
            field.press(Key.DirectionLeft, Key.ShiftLeft)
            val before = runOnIdle { state.draft }
            assertEquals(TextRange(end, end - 1), before.selection)
            field.performKeyInput { pressKey(Key.Backspace) }
            runOnIdle {
                assertEquals("A\n$QuoteMarker\nB", state.draft.text)
                assertEquals(listOf(before.quotes.first()), state.draft.quotes)
            }
            field.press(Key.Z, Key.CtrlLeft)
            runOnIdle { assertEquals(before, state.draft) }
        }

    @Test fun slowAndSingleEventDragsFromAfterGToAfterBSelectTheSameVisibleCharacters() =
        runDesktopComposeUiTest(540, 260) {
            val source = "**ABCDE**\n$QuoteMarker\nFGHIJ"
            val state = open(source)
            val field = onNodeWithTag("chat-input")
            val layout = field.layout()
            val visible = layout.layoutInput.text.text
            fun after(c: Char): Offset = layout.getCursorRect(visible.indexOf(c) + 1).center
            val from = after('G')
            val to = after('B')
            for (steps in listOf(1, 5, 10)) {
                runOnIdle {
                    state.editDraft(state.draft.copy(selection = TextRange(source.indexOf(QuoteMarker))))
                }
                waitForIdle()
                field.performMouseInput {
                    advanceEventTime(750)
                    moveTo(from)
                    press()
                }
                // A real slow drag gives the editor time to recompose between positions.
                for (i in 1..steps) {
                    waitForIdle()
                    field.performMouseInput { moveTo(from + (to - from) * (i.toFloat() / steps)) }
                }
                waitForIdle()
                field.performMouseInput { release() }
                runOnIdle {
                    assertEquals(TextRange(source.indexOf('H'), source.indexOf('C')),
                        state.draft.selection, "Drag with $steps moves")
                }
                onNodeWithTag("quote-card", useUnmergedTree = true).assertIsSelected()
            }
        }
}
