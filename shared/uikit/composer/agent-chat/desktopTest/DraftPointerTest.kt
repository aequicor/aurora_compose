@file:OptIn(androidx.compose.ui.test.ExperimentalTestApi::class, androidx.compose.ui.ExperimentalComposeUiApi::class)

package ru.aequicor.chat

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.platform.ClipEntry
import androidx.compose.ui.platform.Clipboard
import androidx.compose.ui.platform.LocalClipboard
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

class DraftPointerTest {
    private val first = "first **bravo** [link](https://example.org) `code` last"
    private val last = "third **olive** [site](https://example.org) `info` next"

    private fun DesktopComposeUiTest.open(
        text: String,
        actions: MutableList<ChatAction> = mutableListOf(),
    ): AgentChatState {
        val references = List(text.count { it == QuoteMarker }) { MessageReference("source-$it", "quote $it") }
        val state = AgentChatState(ChatSnapshot("test", draft = ChatDraft(text, references, selection = TextRange(0))))
        val clipboard = object : Clipboard {
            @Suppress("OVERRIDE_DEPRECATION")
            override val nativeClipboard = java.awt.datatransfer.Clipboard("pointer-tests")
            override suspend fun getClipEntry(): ClipEntry? = null
            override suspend fun setClipEntry(clipEntry: ClipEntry?) = fail("Unexpected clipboard write")
        }
        setContent {
            CompositionLocalProvider(LocalClipboard provides clipboard) {
                AuroraTheme(ThemeMode.AuroraLight) { AuroraPromptComposer(state, actions::add) }
            }
        }
        onNodeWithTag("chat-input").requestFocus()
        waitForIdle()
        return state
    }

    private fun SemanticsNodeInteraction.layout(): TextLayoutResult {
        val layouts = mutableListOf<TextLayoutResult>()
        performSemanticsAction(SemanticsActions.GetTextLayoutResult) { assertTrue(it(layouts)) }
        return layouts.single()
    }

    private fun SemanticsNodeInteraction.at(text: String, index: Int = 0): Offset {
        val result = layout()
        val start = result.layoutInput.text.text.indexOf(text)
        assertTrue(start >= 0, "Missing '$text' in ${result.layoutInput.text.text}")
        return result.getBoundingBox(start + index).center
    }

    private fun SemanticsNodeInteraction.mouseClick(position: Offset, delay: Long = 750) {
        performMouseInput {
            advanceEventTime(delay)
            moveTo(position)
            press()
            release()
        }
    }

    @Test fun doubleClickSelectsTheOriginalWordAndTripleClickOnlyItsParagraph() {
        for (between in listOf("\n", "\n$QuoteMarker\n")) runDesktopComposeUiTest(620, 340) {
            val text = first + between + last
            val state = open(text)
            val field = onNodeWithTag("chat-input")
            for (word in listOf("first", "bravo", "link", "code", "last", "third", "olive", "site", "info", "next")) {
                runOnIdle { state.editDraft(state.draft.copy(selection = TextRange(0))) }
                // The first glyph is particularly sensitive to delimiters appearing after the first press.
                val point = field.at(word)
                field.mouseClick(point)
                val start = text.indexOf(word)
                runOnIdle {
                    val caret = state.draft.selection
                    assertTrue(caret.collapsed && caret.start in start..start + 1, "$word: $caret")
                }
                field.mouseClick(point, 80)
                runOnIdle { assertEquals(TextRange(start, start + word.length), state.draft.selection, word) }
                field.mouseClick(point, 80)
                val paragraph = if (start < first.length) TextRange(0, first.length)
                    else TextRange(first.length + between.length, text.length)
                runOnIdle { assertEquals(paragraph, state.draft.selection, word) }
            }
        }
    }

    @Test fun doubleClickAndTypePreservesTheAddressAndUndoRestoresTheWord() =
        runDesktopComposeUiTest(620, 340) {
            val text = "$first\n$QuoteMarker\nlast"
            val state = open(text)
            val field = onNodeWithTag("chat-input")
            val point = field.at("link")
            field.mouseClick(point)
            field.mouseClick(point, 90)
            val selected = runOnIdle { state.draft }
            field.performTextInput("guide")
            runOnIdle { assertEquals(text.replace("[link]", "[guide]"), state.draft.text) }
            field.performKeyInput { withKeyDown(Key.CtrlLeft) { pressKey(Key.Z) } }
            runOnIdle { assertEquals(selected, state.draft) }
        }

    @Test fun shiftClickKeepsTheAnchorEvenWhenCrossingItOrClickingTheReference() =
        runDesktopComposeUiTest(620, 340) {
            val text = "$first\n$QuoteMarker\n$last"
            val actions = mutableListOf<ChatAction>()
            val state = open(text, actions)
            val field = onNodeWithTag("chat-input")
            field.mouseClick(field.at("last", 2))
            val anchor = runOnIdle { state.draft.selection.end }
            assertTrue(anchor in text.indexOf("last")..first.length)
            field.performKeyInput { keyDown(Key.ShiftLeft) }
            for (label in listOf("third", "first", "next")) {
                field.mouseClick(field.at(label))
                runOnIdle {
                    val target = text.indexOf(label)
                    assertEquals(anchor, state.draft.selection.start)
                    assertTrue(state.draft.selection.end in target..target + 1, label)
                }
            }
            val card = onNodeWithTag("quote-follow", useUnmergedTree = true)
            card.performMouseInput { click(Offset(12f, center.y)) }
            field.performKeyInput { keyUp(Key.ShiftLeft) }
            runOnIdle {
                assertEquals(TextRange(anchor, text.indexOf(QuoteMarker)), state.draft.selection)
                assertTrue(actions.isEmpty())
            }
            card.performMouseInput { click(center) }
            runOnIdle { assertEquals(ChatAction.OpenSource("test", "source-0"), actions.single()) }
        }

    @Test fun linkShortcutsPreserveSelectionRejectUnknownSchemesAndCancelOnDrag() =
        runDesktopComposeUiTest(620, 340) {
            val actions = mutableListOf<ChatAction>()
            val text = "first [safe](https://example.org) [other](custom:abc) end\n$QuoteMarker"
            val state = open(text, actions)
            val field = onNodeWithTag("chat-input")
            val selected = state.draft.copy(selection = TextRange(4, 1))
            runOnIdle { state.editDraft(selected) }
            for (modifier in listOf(Key.CtrlLeft, Key.MetaLeft)) {
                field.performKeyInput { keyDown(modifier) }
                field.mouseClick(field.at("safe", 3))
                field.mouseClick(field.at("other"))
                field.performKeyInput { keyUp(modifier) }
                runOnIdle {
                    assertEquals(selected, state.draft)
                    assertEquals(ChatAction.OpenLink("https://example.org"), actions.single())
                    actions.clear()
                }
            }
            field.performKeyInput { keyDown(Key.CtrlLeft) }
            val from = field.at("safe")
            val to = field.at("end")
            field.performMouseInput { moveTo(from); press(); moveTo(to); release() }
            field.performKeyInput { keyUp(Key.CtrlLeft) }
            runOnIdle {
                assertTrue(actions.isEmpty())
                assertFalse(state.draft.selection.collapsed)
                assertEquals(text, state.draft.text)
            }
        }

    @Test fun taskBoxHasOneUndoStepAndDraggingOrRightClickingItNeverChecksIt() =
        runDesktopComposeUiTest(540, 340) {
            val text = "- [ ] review\n$QuoteMarker\nnotes"
            val state = open(text)
            val field = onNodeWithTag("chat-input")
            val initial = state.draft
            field.mouseClick(field.at("☐"))
            runOnIdle { assertEquals(initial.copy(text = text.replace("[ ]", "[x]")), state.draft) }
            field.performKeyInput { withKeyDown(Key.CtrlLeft) { pressKey(Key.Z) } }
            runOnIdle { assertEquals(initial, state.draft) }
            field.mouseClick(field.at("☐"))
            field.mouseClick(field.at("☑"))
            runOnIdle { assertEquals(initial, state.draft) }
            val box = field.at("☐")
            val word = field.at("review", 4)
            field.performMouseInput { moveTo(box); press(); moveTo(word); release() }
            runOnIdle {
                assertEquals(initial.text, state.draft.text)
                assertFalse(state.draft.selection.collapsed)
            }
            field.performMouseInput { rightClick(box) }
            onAllNodes(isPopup()).assertCountEquals(1)
            runOnIdle { assertEquals(initial.text, state.draft.text) }
        }

    @Test fun draggingOutAndBackScrollsWithOneStableAnchorAndCancelsFollow() =
        runDesktopComposeUiTest(620, 340) {
            val text = "$QuoteMarker\n" + List(35) { "line $it text" }.joinToString("\n")
            val actions = mutableListOf<ChatAction>()
            val state = open(text, actions)
            val field = onNodeWithTag("chat-input")
            val start = onNodeWithTag("quote-follow", useUnmergedTree = true).fetchSemanticsNode().boundsInRoot
            val origin = field.fetchSemanticsNode().positionInRoot
            val viewport = onNodeWithTag("chat-editor-viewport").fetchSemanticsNode().boundsInRoot
            mainClock.autoAdvance = false
            onRoot().performMouseInput {
                moveTo(Offset(start.left + 15, start.center.y))
                press()
                moveTo(Offset(origin.x + 25f, viewport.bottom + 45f))
            }
            mainClock.advanceTimeBy(90)
            val partial = state.draft.selection
            assertEquals(0, partial.start)
            assertTrue(partial.end in 1 until text.length, partial.toString())
            mainClock.advanceTimeBy(850)
            assertEquals(TextRange(0, text.length), state.draft.selection)
            assertTrue(field.fetchSemanticsNode().positionInRoot.y < origin.y)
            onRoot().performMouseInput { moveTo(Offset(25f, 1f)) }
            mainClock.advanceTimeBy(180)
            assertTrue(state.draft.selection.end in 1 until text.length)
            mainClock.advanceTimeBy(1800)
            onRoot().performMouseInput { release() }
            mainClock.autoAdvance = true
            waitForIdle()
            assertEquals(origin, field.fetchSemanticsNode().positionInRoot)
            assertTrue(state.draft.selection.collapsed)
            assertTrue(actions.isEmpty())
        }
}
