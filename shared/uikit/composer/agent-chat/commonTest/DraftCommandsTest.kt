package ru.aequicor.uikit.chat

import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.input.TextFieldValue
import kotlin.test.*
import ru.aequicor.uikit.primitives.markdown.*
import ru.aequicor.uikit.tokens.auroraLightColors

class DraftCommandsTest {
    private val ink = MarkdownInk(auroraLightColors(), TextStyle.Default, TextStyle.Default)

    private fun display(draft: ChatDraft) =
        MarkdownProjection(parseDocument(draft.text, draft.quotes), ink, draft.selection).rendered

    @Test fun formattingPreservesDirectionTrimsExteriorSpaceAndTogglesOff() {
        for ((command, result) in listOf(
            DraftCommand.Bold to "**план**",
            DraftCommand.Italic to "*план*",
            DraftCommand.Strike to "~~план~~",
            DraftCommand.Code to "`план`",
            DraftCommand.Underline to "<u>план</u>",
        )) {
            for (range in listOf(TextRange(2, 8), TextRange(8, 2))) {
                val draft = ChatDraft("до план готов", selection = range)
                val edited = draft.formatted(command)
                assertEquals("до $result готов", edited.text, command.name)
                assertEquals("план", edited.text.substring(edited.selection.min, edited.selection.max))
                assertEquals(range.reversed, edited.selection.reversed)
                assertEquals(draft.text, display(edited).text, command.name)
                assertEquals(draft.text, edited.formatted(command).text)
                assertEquals(draft.text, edited.formatted(DraftCommand.Clear).text)
            }
        }
        val whitespace = ChatDraft("  ", selection = TextRange(0, 2))
        assertEquals(whitespace, whitespace.formatted(DraftCommand.Bold))
    }

    @Test fun formattedTypingAndEmptyModeDoNotProduceSendablePlaceholders() {
        val typing = DraftTyping()
        val empty = ChatDraft()
        val armed = typing.apply(DraftCommand.Bold, empty)
        assertEquals(empty, armed)
        assertFalse(armed.canSend(ChatCapabilities()))
        var edited = typing.edit(armed, TextFieldValue("A", TextRange(1))).draft
        assertEquals(ChatDraft("**A**", selection = TextRange(3)), edited)
        edited = typing.edit(edited, TextFieldValue("**AB**", TextRange(4))).draft
        assertEquals("**AB**", edited.text)
        assertEquals(TextRange(6), typing.apply(DraftCommand.Bold, edited).selection)
        typing.apply(DraftCommand.Italic, empty)
        typing.apply(DraftCommand.Italic, empty)
        assertEquals("A", typing.edit(empty, TextFieldValue("A")).draft.text)
    }

    @Test fun anImeCompositionIsNotWrappedUntilTheCommit() {
        val typing = DraftTyping()
        val draft = typing.apply(DraftCommand.Italic, ChatDraft())
        val first = typing.edit(draft, TextFieldValue("ka", TextRange(2), TextRange(0, 2)))
        assertEquals("ka", first.draft.text)
        assertEquals(TextRange(0, 2), first.composition)
        val result = typing.edit(first.draft, TextFieldValue("か", TextRange(1)))
        assertEquals("*か*", result.draft.text)
        assertEquals(TextRange(2), result.draft.selection)
        assertNull(result.composition)
    }

    @Test fun formatAllKeepsBothReferencesAndWholeCodeBlocksIntact() {
        val q = MessageReference("1", "Source")
        val code = "```kt\n- example\n```"
        val source = "до\n$QuoteMarker\n$QuoteMarker\n$code\nпосле"
        val draft = ChatDraft(source, listOf(q,q.copy(sourceId = "2")), selection = TextRange(0, source.length))
        val edited = draft.formatted(DraftCommand.Bold)
        assertEquals("**до**\n$QuoteMarker\n$QuoteMarker\n$code\n**после**", edited.text)
        assertEquals(draft.quotes, edited.quotes)
        assertEquals(draft.text, edited.formatted(DraftCommand.Bold).text)
        val quoteOnly = draft.copy(selection = TextRange(3, 4))
        for (command in DraftCommand.entries) assertEquals(quoteOnly, quoteOnly.formatted(command), command.name)
        val codeItem = source.indexOf("example")
        assertEquals(source, draft.copy(selection = TextRange(codeItem + 7)).newLine().text.replace("example\n\n", "example\n"))
        val plainCode = ChatDraft("`код`", selection = TextRange(1, 4))
        assertEquals(plainCode, plainCode.formatted(DraftCommand.Bold))
    }

    @Test fun linkEditKeepsVisibleLabelAndSelectsOnlyTheAddress() {
        val draft = ChatDraft("вот сайт", selection = TextRange(4, 8))
        val edited = draft.formatted(DraftCommand.Link)
        assertEquals("вот [сайт](https://)", edited.text)
        assertEquals("https://", edited.text.substring(edited.selection.min, edited.selection.max))
        assertEquals(edited.text, display(edited).text)
        val link = edited.replace(edited.selection, "https://example.org")
        val document = parseDocument(link.text)
        assertEquals("вот сайт", MarkdownProjection(document, ink).rendered.text)
        val again = link.copy(selection = TextRange(7)).formatted(DraftCommand.Link)
        assertEquals("https://example.org", again.text.substring(again.selection.min, again.selection.max))
        assertEquals(link.text, again.text)
    }

    @Test fun underlineRecognizesOnlyTheExactInlinePairOutsideCode() {
        val marked = parseDocument("до <u>тест</u> после")
        val rich = MarkdownProjection(marked, ink).rendered
        assertEquals("до тест после", rich.text)
        assertEquals(marked.source, rich.selectedMarkdown())
        for (text in listOf("`<u>код</u>`", "<u title='a'>метка</u>", "```html\n<u>код</u>\n```")) {
            assertTrue(parseDocument(text).decorations.none { it.format == Format.Underline })
        }
    }

    @Test fun paragraphActionsRespectCrLfLastBoundaryAndOriginalDirection() {
        val draft = ChatDraft("раз\r\nдва\r\nтри", selection = TextRange(10, 0))
        for ((cmd, result) in listOf(
            DraftCommand.Bullet to "- раз\r\n- два\r\nтри",
            DraftCommand.Number to "1. раз\r\n2. два\r\nтри",
            DraftCommand.Task to "- [ ] раз\r\n- [ ] два\r\nтри",
            DraftCommand.Quote to "> раз\r\n> два\r\nтри",
        )) {
            val changed = draft.formatted(cmd)
            assertEquals(result, changed.text)
            assertTrue(changed.selection.reversed)
            assertEquals(draft.text, changed.formatted(cmd).text)
        }
        val header = ChatDraft("день").formatted(DraftCommand.Heading1).formatted(DraftCommand.Heading3)
        assertEquals("### день", header.text)
        assertEquals("день", header.formatted(DraftCommand.Paragraph).text)
        val task = ChatDraft("- один\n- два", selection = TextRange(0, 12))
        val nested = task.formatted(DraftCommand.Indent)
        assertEquals("  - один\n  - два", nested.text)
        assertEquals(task, nested.formatted(DraftCommand.Outdent))
    }

    @Test fun listContinuationRequiresTheCaretToBeInContent() {
        assertEquals("- \n- текст", ChatDraft("- текст", selection = TextRange(2)).newLine().text)
        assertEquals("- [x] один\n- [ ] ", ChatDraft("- [x] один").newLine().text)
        assertEquals("  10) x\n  11) ", ChatDraft("  10) x").newLine().text)
        assertEquals("```kt\n- текст\n", ChatDraft("```kt\n- текст").newLine().text)
    }
}
