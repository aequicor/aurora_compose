@file:OptIn(androidx.compose.ui.test.ExperimentalTestApi::class, androidx.compose.ui.ExperimentalComposeUiApi::class)
@file:Suppress("DEPRECATION")

package ru.aequicor.chat

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.platform.ClipEntry
import androidx.compose.ui.platform.Clipboard
import androidx.compose.ui.platform.ClipboardManager
import androidx.compose.ui.platform.LocalClipboard
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.asAwtTransferable
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.*
import androidx.compose.ui.test.v2.runDesktopComposeUiTest
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.font.FontWeight
import java.awt.datatransfer.DataFlavor
import java.awt.datatransfer.StringSelection
import kotlin.test.*
import ru.aequicor.uikit.chat.*
import ru.aequicor.uikit.components.ai_chat.AuroraPromptComposer
import ru.aequicor.uikit.theme.Aurora
import ru.aequicor.uikit.theme.AuroraTheme
import ru.aequicor.uikit.theme.ThemeMode

class InlineQuoteEditingTest {
    private val reference = MessageReference(
        "source", "First **quoted** line.\nSecond `quoted` line.\nThird quoted line.",
    )
    private val quotedMarkdown = "> First **quoted** line.\n> Second `quoted` line.\n> Third quoted line."

    @Test fun clickingQuoteEdgesPlacesAVisibleCaretAndTypesOnTheChosenSide() =
        runDesktopComposeUiTest(640, 680) {
            val state = editorState("**lead**\n$QuoteMarker\n`tail`", selection = TextRange(0))
            val actions = mutableListOf<ChatAction>()
            showEditor(state, onAction = actions::add)
            val field = onNodeWithTag("chat-input")
            val card = onNodeWithTag("quote-card", useUnmergedTree = true)

            onNodeWithTag("quote-before", useUnmergedTree = true).performMouseInput { click(center) }
            field.assertIsFocused()
            assertSelection(state, TextRange(9))
            val before = onNodeWithTag("quote-caret", useUnmergedTree = true).fetchSemanticsNode().boundsInRoot
            val firstBounds = card.fetchSemanticsNode().boundsInRoot
            assertEquals(field.fetchSemanticsNode().boundsInRoot.left, firstBounds.left)
            assertEquals(firstBounds.left, before.left)
            val accent = onNodeWithTag("quote-accent", useUnmergedTree = true).fetchSemanticsNode().boundsInRoot
            assertEquals(4f, accent.left - before.left)
            assertTrue(before.right < accent.left)
            assertTrue(before.height > 0 && before.right <= firstBounds.left + 1f, "$before / $firstBounds")
            assertTrue(before.center.y >= firstBounds.center.y, "$before / $firstBounds")
            field.performTextInput("before")
            runOnIdle {
                assertEquals("**lead**\nbefore\n$QuoteMarker\n`tail`", state.draft.text)
                assertEquals(TextRange(15), state.draft.selection)
            }

            onNodeWithTag("quote-after", useUnmergedTree = true).performMouseInput { click(center) }
            field.assertIsFocused()
            assertSelection(state, TextRange(17))
            val after = onNodeWithTag("quote-caret", useUnmergedTree = true).fetchSemanticsNode().boundsInRoot
            val secondBounds = card.fetchSemanticsNode().boundsInRoot
            assertTrue(after.height > 0 && after.left > secondBounds.right, "$after / $secondBounds")
            assertTrue(after.center.y >= secondBounds.center.y, "$after / $secondBounds")
            field.performTextInput("after")
            val edited = runOnIdle {
                assertEquals("**lead**\nbefore\n$QuoteMarker\nafter\n`tail`", state.draft.text)
                assertEquals("**lead**\nbefore\n$quotedMarkdown\nafter\n`tail`", state.draft.markdown)
                assertEquals(listOf(reference), state.draft.quotes)
                assertTrue(actions.isEmpty())
                state.draft
            }

            onNodeWithTag("quote-follow", useUnmergedTree = true).performMouseInput { click(center) }
            runOnIdle {
                assertEquals(listOf<ChatAction>(ChatAction.OpenSource(state.chatId, "source")), actions)
                assertEquals(edited, state.draft)
            }
        }

    @Test fun arrowKeysCrossTheWholeCardInOneStepAndCanLeaveEitherSide() =
        runDesktopComposeUiTest(640, 680) {
            val state = editorState("A\n$QuoteMarker\nB", selection = TextRange(1))
            showEditor(state)
            val field = onNodeWithTag("chat-input").requestFocus()

            for (offset in listOf(2, 3, 4)) {
                field.press(Key.DirectionRight)
                assertSelection(state, TextRange(offset))
            }
            for (offset in listOf(3, 2, 1)) {
                field.press(Key.DirectionLeft)
                assertSelection(state, TextRange(offset))
            }

            for ((key, offset) in listOf(
                Key.DirectionDown to 2, Key.DirectionDown to 4,
                Key.DirectionUp to 3, Key.DirectionUp to 1,
            )) {
                field.press(key)
                assertSelection(state, TextRange(offset))
            }
            field.assertIsFocused()
            runOnIdle {
                assertEquals("A\n$QuoteMarker\nB", state.draft.text)
                assertEquals(listOf(reference), state.draft.quotes)
            }
        }

    @Test fun copyAfterReversingAWordSelectionKeepsItsDirectionAndNoExtraSeparator() =
        runDesktopComposeUiTest(640, 680) {
            val text = "Проверка релиза\n$QuoteMarker\nОсталось проверить **Android**."
            val marker = text.indexOf(QuoteMarker)
            val last = text.substring(marker + 2)
            val initial = TextRange(text.length, marker + 2)
            val state = editorState(text, selection = initial)
            val clipboard = TestClipboard()
            showEditor(state, clipboard = clipboard)
            val field = onNodeWithTag("chat-input").requestFocus()
            for ((word, copy) in listOf(Key.AltLeft to Key.MetaLeft, Key.CtrlLeft to Key.CtrlLeft)) {
                runOnIdle { state.editDraft(state.draft.copy(selection = initial)) }
                field.press(Key.DirectionLeft, word, Key.ShiftLeft)
                field.press(Key.DirectionRight, word, Key.ShiftLeft)
                assertSelection(state, initial)
                field.press(Key.C, copy)
                waitForIdle()
                assertEquals(last, clipboard.read(DataFlavor.stringFlavor))
                assertSelection(state, initial)
                field.press(Key.DirectionLeft, word, Key.ShiftLeft)
                assertSelection(state, TextRange(text.length, marker))
                field.press(Key.C, copy)
                waitForIdle()
                assertEquals("$quotedMarkdown\n$last", clipboard.read(DataFlavor.stringFlavor))
                assertSelection(state, TextRange(text.length, marker))
                field.press(Key.DirectionRight, word, Key.ShiftLeft)
                assertSelection(state, initial)
                assertEquals(text, runOnIdle { state.draft.text })
            }
        }

    @Test fun reverseShiftSelectionCopiesAndCutsOneObjectAndUndoRestoresIt() =
        runDesktopComposeUiTest(640, 680) {
            val clipboard = TestClipboard()
            val state = editorState("A\n$QuoteMarker\nB", selection = TextRange(1))
            showEditor(state, clipboard = clipboard)
            val field = onNodeWithTag("chat-input")
            val card = onNodeWithTag("quote-card", useUnmergedTree = true)
            onNodeWithTag("quote-after", useUnmergedTree = true).performMouseInput { click(center) }
            field.press(Key.DirectionLeft, Key.ShiftLeft)
            assertSelection(state, TextRange(3, 2))
            card.assertIsSelected()

            val markdown = DataFlavor("text/markdown;class=java.lang.String")
            field.press(Key.C, Key.CtrlLeft)
            runOnIdle {
                assertEquals(quotedMarkdown, clipboard.read(markdown))
                assertFalse(QuoteMarker in assertNotNull(clipboard.read(DataFlavor.stringFlavor)))
                assertEquals(listOf(reference), state.draft.quotes)
                clipboard.setClip(null)
            }

            field.press(Key.X, Key.CtrlLeft)
            card.assertDoesNotExist()
            runOnIdle {
                assertEquals(quotedMarkdown, clipboard.read(markdown))
                assertEquals(ChatDraft("A\nB", selection = TextRange(2)), state.draft)
            }

            field.press(Key.Z, Key.CtrlLeft)
            card.assertIsDisplayed().assertIsSelected()
            runOnIdle {
                assertEquals(ChatDraft("A\n$QuoteMarker\nB", listOf(reference), selection = TextRange(3, 2)), state.draft)
            }
            field.press(Key.Z, Key.CtrlLeft, Key.ShiftLeft)
            card.assertDoesNotExist()
            runOnIdle { assertEquals(ChatDraft("A\nB", selection = TextRange(2)), state.draft) }
            field.assertIsFocused()
        }

    @Test fun typingOverASelectionAcrossTheCardReplacesTheWholeRangeInOneEdit() =
        runDesktopComposeUiTest(640, 680) {
            val source = "A\n$QuoteMarker\nB"
            val state = editorState(source, selection = TextRange(1))
            showEditor(state)
            val field = onNodeWithTag("chat-input").requestFocus()
            val card = onNodeWithTag("quote-card", useUnmergedTree = true)

            for (end in 2..4) {
                field.press(Key.DirectionRight, Key.ShiftLeft)
                assertSelection(state, TextRange(1, end))
            }
            card.assertIsSelected()
            field.performTextInput(" and ")
            card.assertDoesNotExist()
            runOnIdle { assertEquals(ChatDraft("A and B", selection = TextRange(6)), state.draft) }

            field.press(Key.Z, Key.CtrlLeft)
            card.assertIsDisplayed().assertIsSelected()
            runOnIdle { assertEquals(ChatDraft(source, listOf(reference), selection = TextRange(1, 4)), state.draft) }
        }

    @Test fun deleteAndBackspaceRemoveOnlyTheirQuoteAndKeepAuthoredBlankLineAndFormatting() =
        runDesktopComposeUiTest(640, 680) {
            val code = MessageReference("code", "val answer = 42", format = OutputKind.Code)
            val source = "**lead**\n$QuoteMarker\n\n$QuoteMarker\n`tail`"
            val state = editorState(source, listOf(reference, code), TextRange(0))
            showEditor(state)
            val field = onNodeWithTag("chat-input")
            val cards = onAllNodesWithTag("quote-card", useUnmergedTree = true)
            cards.assertCountEquals(2)
            onAllNodesWithTag("quote-before", useUnmergedTree = true)[0].performMouseInput { click(center) }
            field.press(Key.Delete)
            cards.assertCountEquals(1)
            runOnIdle {
                assertEquals(ChatDraft("**lead**\n\n$QuoteMarker\n`tail`", listOf(code), selection = TextRange(9)), state.draft)
                assertEquals("**lead**\n\n> ```\n> val answer = 42\n> ```\n`tail`", state.draft.markdown)
            }

            onNodeWithTag("quote-after", useUnmergedTree = true).performMouseInput { click(center) }
            field.press(Key.Backspace)
            cards.assertCountEquals(0)
            runOnIdle { assertEquals(ChatDraft("**lead**\n\n`tail`", selection = TextRange(10)), state.draft) }
            // Leave the active code span so its Markdown delimiters are hidden again.
            field.press(Key.DirectionLeft)
            val text = field.textLayout().layoutInput.text
            assertEquals("lead\n\ntail", text.text)
            assertTrue(text.spanStyles.any { it.start == 0 && it.end == 4 && it.item.fontWeight == FontWeight.SemiBold })
            assertTrue(text.spanStyles.any { it.start == 6 && it.end == 10 && it.item.fontFamily != null })
        }

    @Test fun narrowEditorWrapsTextBeforeTheCardAndVerticalNavigationSkipsItsPreviewLines() =
        runDesktopComposeUiTest(320, 680) {
            val paragraph = "This paragraph crosses the narrow width of the composer."
            val source = "$paragraph\n$QuoteMarker\nTail"
            val state = editorState(source, selection = TextRange(paragraph.length))
            showEditor(state, mode = ThemeMode.AuroraDark)
            val field = onNodeWithTag("chat-input").requestFocus()
            val card = onNodeWithTag("quote-card", useUnmergedTree = true)
            val layout = field.textLayout()
            val lastLeadingLine = layout.getLineForOffset(paragraph.lastIndex)
            val tail = layout.layoutInput.text.text.lastIndexOf("Tail")
            assertTrue(lastLeadingLine > 0, "Expected the paragraph to wrap at 320 dp")
            assertTrue(tail >= 0)
            val origin = field.fetchSemanticsNode().positionInRoot.y
            val bounds = card.fetchSemanticsNode().boundsInRoot
            assertTrue(origin + layout.getLineBottom(lastLeadingLine) <= bounds.top + 1f, "$origin / $bounds")
            assertTrue(bounds.bottom <= origin + layout.getLineTop(layout.getLineForOffset(tail)) + 1f, "$origin / $bounds")

            field.press(Key.DirectionDown)
            assertSelection(state, TextRange(paragraph.length + 1))
            field.press(Key.DirectionDown)
            assertSelection(state, TextRange(paragraph.length + 3))
            field.performTextInput("new ")
            runOnIdle {
                assertEquals("$paragraph\n$QuoteMarker\nnew Tail", state.draft.text)
                assertEquals(listOf(reference), state.draft.quotes)
            }
        }

    @Test fun neighbouringCardsShareOneCaretAndClipboardRangeWithoutAnExtraLine() =
        runDesktopComposeUiTest(640, 680) {
            val source = "A\n$QuoteMarker\n$QuoteMarker\nB"
            val references = listOf(reference.copy(text = "one"), reference.copy(text = "two"))
            val state = editorState(source, references, TextRange(1))
            val clipboard = TestClipboard()
            showEditor(state, clipboard = clipboard)
            val field = onNodeWithTag("chat-input").requestFocus()
            val cards = onAllNodesWithTag("quote-card", useUnmergedTree = true)
            assertEquals(4, field.textLayout().lineCount)
            field.press(Key.DirectionDown)
            assertSelection(state, TextRange(2))
            field.press(Key.DirectionDown, Key.ShiftLeft)
            assertSelection(state, TextRange(2, 4))
            cards[0].assertIsSelected()
            cards[1].assertIsNotSelected()
            field.press(Key.DirectionDown, Key.ShiftLeft)
            assertSelection(state, TextRange(2, 6))
            cards[1].assertIsSelected()
            field.press(Key.DirectionUp)
            assertSelection(state, TextRange(5))
            field.press(Key.DirectionUp)
            assertSelection(state, TextRange(3))
            onAllNodesWithTag("quote-caret", useUnmergedTree = true).assertCountEquals(1)
            chatCapture("quote-adjacent")

            field.press(Key.A, Key.CtrlLeft)
            field.press(Key.X, Key.CtrlLeft)
            assertEquals(ChatDraft(), state.draft)
            val markdown = "A\n> one\n> two\nB"
            assertEquals(markdown, clipboard.read(DataFlavor.stringFlavor))
            field.performSemanticsAction(SemanticsActions.PasteText) { assertTrue(it()) }
            runOnIdle { assertEquals(ChatDraft(markdown), state.draft) }
            field.press(Key.Z, Key.CtrlLeft)
            assertEquals(ChatDraft(), state.draft)
            field.press(Key.Z, Key.CtrlLeft)
            assertSelection(state, TextRange(0, source.length))
            assertEquals(references, state.draft.quotes)
        }

    @Test fun draggingFromTheCardAndBackSelectsOneContinuousRangeWithoutFollowingIt() =
        runDesktopComposeUiTest(640, 680) {
            val actions = mutableListOf<ChatAction>()
            val source = "first line\n$QuoteMarker\nlast line"
            val quote = source.indexOf(QuoteMarker)
            val state = editorState(source, selection = TextRange(0))
            showEditor(state, onAction = actions::add)
            val field = onNodeWithTag("chat-input")
            val card = onNodeWithTag("quote-card", useUnmergedTree = true)
            val bounds = card.fetchSemanticsNode().boundsInRoot
            val origin = field.fetchSemanticsNode().positionInRoot
            // Sample inside the leading hit area, just past the 2 dp accent.
            val marginX = bounds.left.toInt() + 3
            val marginY = bounds.center.y.toInt()
            // The glass tint varies horizontally. Compare each stop with its own idle pixel.
            val idle = captureToImage().toPixelMap()
            val background = idle[marginX, marginY]
            val rightX = bounds.right.toInt() + 10
            val start = Offset(1f, 10f)
            val leftHalf = Offset(bounds.left + 28f, bounds.center.y) - origin
            val rightHalf = Offset(bounds.right - 90f, bounds.center.y) - origin
            val lastLine = Offset(48f, bounds.bottom - origin.y + 13f)
            fun drag(from: Offset, to: Offset) {
                field.performMouseInput {
                    moveTo(from)
                    press()
                    moveTo((from + to) / 2f)
                    moveTo(to)
                    release()
                }
                waitForIdle()
                field.assertIsFocused()
                card.assertIsSelected()
                assertTrue(actions.isEmpty(), "Dragging must not follow the reference")
                // The selected object and its left caret stop must share one fill.
                val pixels = captureToImage().toPixelMap()
                val selected = pixels[bounds.right.toInt() - 76, marginY]
                assertNotEquals(background, selected)
                assertEquals(selected, pixels[marginX, marginY], "A second highlight overlaps the selected quote")
                assertEquals(idle[rightX, marginY], pixels[rightX, marginY], "Highlight beyond the right stop")
            }

            drag(leftHalf, lastLine)
            runOnIdle {
                assertEquals(quote, state.draft.selection.start)
                assertTrue(state.draft.selection.end > quote + 2)
            }
            chatCapture("quote-drag-to-text")
            drag(start, rightHalf)
            assertSelection(state, TextRange(0, quote + 1))
            chatCapture("quote-drag-from-text")
            drag(rightHalf, start)
            assertSelection(state, TextRange(quote + 1, 0))
            assertEquals(source, state.draft.text)
        }

    @Test fun standaloneComposerKeepsTheQuoteInteractiveWhenItsHeightChanges() {
        for (mode in ThemeMode.entries) runDesktopComposeUiTest(520, 420) {
            val text = "one\ntwo\nthree\nfour"
            val state = editorState("A\n$QuoteMarker\nB", listOf(reference.copy(text = text)), TextRange(0))
            val actions = mutableListOf<ChatAction>()
            var idle = 0
            var hover = 0
            setContent {
                AuroraTheme(mode) {
                    idle = Aurora.colors.chatQuoteReply.toArgb()
                    hover = Aurora.colors.chatQuoteReplyHover.toArgb()
                    AuroraPromptComposer(state, actions::add)
                }
            }
            val card = onNodeWithTag("quote-card", useUnmergedTree = true)
            val field = onNodeWithTag("chat-input")
            val toggle = onNodeWithTag("quote-toggle", useUnmergedTree = true)
            val after = onNodeWithTag("quote-after", useUnmergedTree = true)
            val remove = onNodeWithTag("quote-remove", useUnmergedTree = true)
            val initial = card.fetchSemanticsNode().boundsInRoot
            fun checkFill(fill: Int) {
                mainClock.advanceTimeBy(300)
                waitForIdle()
                val image = captureToImage().toPixelMap()
                val bounds = card.fetchSemanticsNode().boundsInRoot
                for (y in bounds.top.toInt() + 1 until bounds.bottom.toInt() - 1) {
                    assertEquals(fill, image[bounds.center.x.toInt(), y].toArgb(), "$mode at y=$y")
                }
            }
            checkFill(idle)
            card.performMouseInput { moveTo(center) }
            checkFill(hover)
            chatCapture("quote-composer-hover-$mode")
            after.performMouseInput { moveTo(center) }
            checkFill(idle)
            assertEquals(initial, card.fetchSemanticsNode().boundsInRoot)

            onNodeWithTag("quote-before", useUnmergedTree = true).performTouchInput { click() }
            field.assertIsFocused()
            assertSelection(state, TextRange(2))
            assertTrue(actions.isEmpty())
            after.performTouchInput { click() }
            field.assertIsFocused()
            assertSelection(state, TextRange(3))
            toggle.assertDoesNotExist()
            card.performMouseInput { rightClick(center) }
            toggle.performMouseInput { click(center) }
            mainClock.advanceTimeBy(640)
            val expanded = card.fetchSemanticsNode().boundsInRoot
            assertTrue(expanded.height > initial.height, "$expanded / $initial")
            val layout = field.textLayout()
            val bottomLine = layout.getLineForOffset(layout.layoutInput.text.text.lastIndex)
            val tailTop = field.fetchSemanticsNode().positionInRoot.y + layout.getLineTop(bottomLine)
            assertTrue(expanded.bottom <= tailTop + 1f, "$expanded overlaps tail at $tailTop")
            assertSelection(state, TextRange(3))
            chatCapture("quote-composer-expanded-$mode")
            card.performTouchInput { longClick() }
            toggle.performTouchInput { click() }
            mainClock.advanceTimeBy(640)
            assertEquals(initial.height, card.fetchSemanticsNode().boundsInRoot.height)
            after.performMouseInput { click(center) }
            field.press(Key.MoveHome)
            assertSelection(state, TextRange(2))
            field.press(Key.MoveEnd)
            assertSelection(state, TextRange(3))
            mainClock.advanceTimeBy(420)
            chatCapture("quote-composer-caret-$mode")
            remove.assertDoesNotExist()
            card.performMouseInput { rightClick(center) }
            remove.performMouseInput { click(center) }
            card.assertDoesNotExist()
            field.assertIsFocused()
            assertTrue(actions.isEmpty())
            assertEquals("A\nB", state.draft.text)
        }
    }

    private fun editorState(text: String, quotes: List<MessageReference> = listOf(reference), selection: TextRange) =
        AgentChatState(ChatSnapshot("inline-quote", draft = ChatDraft(text, quotes, selection = selection)))

    private fun DesktopComposeUiTest.showEditor(
        state: AgentChatState,
        mode: ThemeMode = ThemeMode.AuroraLight,
        clipboard: TestClipboard = TestClipboard(),
        onAction: (ChatAction) -> Unit = {},
    ) {
        setContent {
            CompositionLocalProvider(LocalClipboard provides clipboard, LocalClipboardManager provides clipboard) {
                AuroraTheme(mode) { AuroraAgentChat(state, onAction, Modifier.fillMaxSize()) }
            }
        }
        waitForIdle()
    }

    private fun DesktopComposeUiTest.assertSelection(state: AgentChatState, selection: TextRange) =
        runOnIdle { assertEquals(selection, state.draft.selection) }

    private fun SemanticsNodeInteraction.press(key: Key, modifier: Key? = null, secondModifier: Key? = null) =
        performKeyInput {
            val modifiers = listOfNotNull(modifier, secondModifier)
            modifiers.forEach { keyDown(it) }
            pressKey(key)
            modifiers.reversed().forEach { keyUp(it) }
        }

    private fun SemanticsNodeInteraction.textLayout(): TextLayoutResult {
        val layouts = mutableListOf<TextLayoutResult>()
        performSemanticsAction(SemanticsActions.GetTextLayoutResult) { assertTrue(it(layouts)) }
        return layouts.single()
    }

    private class TestClipboard : Clipboard, ClipboardManager {
        override val nativeClipboard = java.awt.datatransfer.Clipboard("inline-quote-test")

        override suspend fun getClipEntry() = getClip()
        override suspend fun setClipEntry(clipEntry: ClipEntry?) = setClip(clipEntry)
        override fun getClip() = nativeClipboard.getContents(null)?.let(::ClipEntry)
        override fun setClip(clipEntry: ClipEntry?) { nativeClipboard.setContents(clipEntry?.asAwtTransferable, null) }

        override fun getText() = read(DataFlavor.stringFlavor)?.let(::AnnotatedString)
        override fun setText(annotatedString: AnnotatedString) = setClip(ClipEntry(StringSelection(annotatedString.text)))

        fun read(flavor: DataFlavor): String? = nativeClipboard.getContents(null)?.getTransferData(flavor) as? String
    }
}
