package ru.aequicor.chat

import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.TextFieldValue
import kotlin.test.*
import ru.aequicor.uikit.chat.*

class QuoteFragmentTest {
    private val quote = MessageReference("first", "Ответ\nпродолжение")
    private val copied = "> Ответ\n> продолжение"
    private val card = "\n$QuoteMarker\n"

    private fun eachDirection(text: String, start: Int, end: Int, verify: (ChatDraft) -> Unit) {
        for (range in listOf(TextRange(start, end), TextRange(end, start))) {
            verify(ChatDraft(text, listOf(quote), selection = range))
        }
    }

    @Test fun aWordOnEitherSideKeepsBothMarkdownDelimitersInTheCopyAndNeitherInTheRemainder() {
        val text = "до **раз**" + card + "[два](https://example.org) после"
        eachDirection(text, text.indexOf("раз"), text.indexOf("два") + 3) { draft ->
            assertEquals("**раз**\n$copied\n[два](https://example.org)", draft.selectedMarkdown(draft.selection))
            assertEquals(ChatDraft("до X после", selection = TextRange(4)), draft.replace(draft.selection, "X"))
        }
    }

    @Test fun aPartialGestureSplitsBothSpansWithoutDroppingTheUrlOrChangingTheSelection() {
        val text = "до **первая**" + card + "[вторая](https://example.org) после"
        eachDirection(text, text.indexOf("вая"), text.indexOf("рая")) { draft ->
            val original = draft.selection
            assertEquals("**вая**\n$copied\n[вто](https://example.org)", draft.selectedMarkdown(original))
            assertEquals(original, draft.selection)
            val replacement = draft.replace(original, "—")
            assertEquals("до **пер**—[рая](https://example.org) после", replacement.text)
            assertEquals(TextRange(replacement.text.indexOf('—') + 1), replacement.selection)
            assertTrue(replacement.quotes.isEmpty())
            val state = AgentChatState(ChatSnapshot("test", draft = draft))
            state.editDraft(replacement)
            state.undo()
            assertEquals(draft, state.draft)
            state.redo()
            assertEquals(replacement, state.draft)
        }
    }

    @Test fun aDragBetweenStylesPreservesNestedMarksAndWhitespaceAtBothCuts() {
        val text = "**один  два**" + card + "_три  четыре_"
        eachDirection(text, text.indexOf("два"), text.indexOf("три") + 3) { draft ->
            assertEquals("**два**\n$copied\n_три_", draft.selectedMarkdown(draft.selection))
            assertEquals("**один**  X  _четыре_", draft.replace(draft.selection, "X").text)
        }
        val nested = "[**тест**](https://example.org)" + card + "<u>код</u>"
        eachDirection(nested, nested.indexOf("ст"), nested.indexOf("код") + 1) { draft ->
            assertEquals("[**ст**](https://example.org)\n$copied\n<u>к</u>", draft.selectedMarkdown(draft.selection))
            assertEquals("[**те**](https://example.org)X<u>од</u>", draft.replace(draft.selection, "X").text)
        }
    }

    @Test fun rightAndLeftEdgesExcludeTheFormattingOfUnselectedNeighbours() {
        val text = "**до**" + card + "`код`"
        eachDirection(text, text.indexOf("до") + 2, text.indexOf("код")) { draft ->
            assertEquals("\n$copied\n", draft.selectedMarkdown(draft.selection))
            assertEquals("**до**X`код`", draft.replace(draft.selection, "X").text)
        }
    }

    @Test fun composingReplacementTracksOnlyTheImeTextAndPreservesUnaffectedReferences() {
        val other = MessageReference("second", "Ещё")
        val text = "x$card**Android**$card" + "y"
        val end = text.indexOf("roid")
        val range = TextRange(end, 0)
        val draft = ChatDraft(text, listOf(quote, other), selection = range)
        val raw = TextFieldValue("あ" + text.substring(end), TextRange(1), composition = TextRange(0, 1))
        val edited = draft.editField(raw)
        assertEquals(TextRange(0, 1), edited.composition)
        assertEquals(TextRange(1), edited.draft.selection)
        assertEquals("あ**roid**" + card + "y", edited.draft.text)
        assertEquals(listOf(other), edited.draft.quotes)
    }

    @Test fun aSelectionInsideOneWordDoesNotExposeItsMarkupOrConsumeItsFormatting() {
        val text = "до" + card + "**Android**"
        eachDirection(text, text.indexOf("Android"), text.indexOf("Android") + 7) { draft ->
            assertEquals("Android", draft.selectedMarkdown(draft.selection))
            assertEquals("до" + card + "**X**", draft.replace(draft.selection, "X").text)
        }
    }
}
