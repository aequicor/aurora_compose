package ru.aequicor.uikit.chat

import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.TextFieldValue
import kotlin.test.*

class ConversationTest {
    private fun chat() = AgentChatState("one")
    private val quote = MessageReference("message", "Keep **bold**\nand code")

    @Test fun importedHistoryNeverLosesAMessageToAnIdCollision() {
        val old = UserMessage("user-1", ChatDraft("old"))
        val agent = AgentMessage("agent-2", "keep")
        val chat = AgentChatState(ChatSnapshot("restored", listOf(old, agent), ChatDraft("new")))
        val send = assertNotNull(chat.send())
        assertEquals(3L, send.turn.attempt.sequence)
        assertEquals(listOf(old, agent), chat.snapshot.messages.take(2))
    }

    @Test fun sendAndStopAreOnceOnlyAndLateUpdatesCannotCrossChats() {
        val chat = chat()
        assertNull(chat.send())
        chat.editDraft(ChatDraft("  \n"))
        assertNull(chat.send())
        chat.editDraft(ChatDraft("hello"))
        val action = assertNotNull(chat.send())
        val attempt = action.turn.attempt
        assertEquals(ChatActivity.Sending, chat.snapshot.activity)
        chat.editDraft(ChatDraft("next"))
        assertNull(chat.send())
        val reply = AgentMessage(action.turn.replyId, "a", status = ReplyStatus.Running)
        chat.receive(attempt.copy(chatId = "other"), 0, reply)
        assertEquals(1, chat.snapshot.messages.size)
        chat.delivery(attempt)
        chat.receive(attempt, 1, reply)
        chat.receive(attempt, 1, reply.copy(text = "stale"))
        assertEquals("a", chat.snapshot.messages.last().text)
        assertNotNull(chat.stop())
        assertNull(chat.stop())
        assertEquals(ChatActivity.Stopping, chat.snapshot.activity)
        chat.receive(attempt, 2, reply.copy(text = "", status = ReplyStatus.Stopped))
        chat.receive(attempt, 3, reply.copy(text = "late"))
        assertEquals("next", chat.draft.text)
        assertEquals("a", chat.snapshot.messages.last().text)
        assertEquals(2, chat.snapshot.messages.size)
        assertEquals(ChatActivity.Idle, chat.snapshot.activity)
    }

    @Test fun retryKeepsBothTheOriginalAndTheCurrentDraft() {
        val chat = chat()
        chat.addQuote(quote)
        val first = assertNotNull(chat.send())
        chat.delivery(first.turn.attempt, "offline", true)
        chat.editDraft(ChatDraft("pending"))
        val next = assertNotNull(chat.retryMessage(first.turn.userId!!))
        assertEquals(first.content, next.content)
        assertEquals(1, chat.snapshot.messages.size)
        assertEquals("pending", chat.draft.text)
        chat.delivery(first.turn.attempt, "late failure")
        assertEquals(ChatActivity.Sending, chat.snapshot.activity)
        chat.delivery(next.turn.attempt)
        assertEquals(Delivery.Delivered, (chat.snapshot.messages.single() as UserMessage).delivery)
    }

    @Test fun quotesAreAtomicAndShareTheUndoHistory() {
        val state = chat()
        state.editDraft(ChatDraft("**first**\n`last`", selection = TextRange(10)))
        state.addQuote(quote)
        assertEquals("**first**\n$QuoteMarker\n`last`", state.draft.text)
        val withOne = state.draft
        state.addQuote(quote.copy(text = "other"))
        assertEquals("**first**\n> Keep **bold**\n> and code\n> other\n`last`", state.draft.markdown)
        state.editDraft(state.draft.replace(TextRange(12, 13), ""))
        assertEquals(withOne.text, state.draft.text)
        assertEquals(quote, state.draft.quotes.single())
        state.undo()
        assertEquals(2, state.draft.quotes.size)
        state.redo()
        assertEquals(1, state.draft.quotes.size)
    }

    @Test fun quoteEdgesAndReverseSelection() {
        val doc = ChatDraft().quote(quote)
        assertEquals("text\n$QuoteMarker", doc.replace(TextRange(0), "text").text)
        assertEquals("$QuoteMarker\ntext", doc.replace(TextRange(1), "text").text)
        val around = ChatDraft("A\n$QuoteMarker\nB", listOf(quote), selection = TextRange(4, 1))
        val replaced = around.edit(TextFieldValue("A=B", TextRange(2)))
        assertEquals("A=B", replaced.text)
        assertTrue(replaced.quotes.isEmpty())
        assertEquals("A\nB", around.replace(TextRange(2, 3), "").text)
    }

    @Test fun filePolicyIsPerHostAndPerAttachment() {
        val chat = chat()
        val file = ChatFile("1", "one.png", "image/png", size = 400, canLink = true)
        val features = ChatCapabilities(inlineImageBytes = 400, allowDeferredReading = true)
        chat.capabilities(features)
        chat.attach(file)
        assertFalse(chat.draft.files.single().deferred)
        chat.attach(file.copy(size = 401))
        assertTrue(chat.draft.files.single().deferred)
        chat.attach(file.copy(size = 401, canLink = false))
        assertFalse(chat.snapshot.canSend)
        chat.attach(file.copy(name = "one.jpg"))
        assertFalse(chat.snapshot.canSend)
        chat.attach(file.copy(progress = 0.3f))
        assertFalse(chat.snapshot.canSend)
        chat.attach(file)
        assertTrue(chat.snapshot.canSend)
        chat.capabilities(features.copy(attachmentOnly = false))
        assertFalse(chat.snapshot.canSend)
        chat.editDraft(chat.draft.copy(text = "ok"))
        assertTrue(chat.snapshot.canSend)
    }

    @Test fun completionInsideAWordReplacesOnlyTheMatchingToken() {
        val text = "**A**\n$QuoteMarker\n@old.md tail"
        val value = TextFieldValue(text, TextRange(text.indexOf("ld.")))
        val query = assertNotNull(findCompletion("one", value, setOf('@')))
        assertEquals("o", query.term)
        val linked = CompletionItem("1", "README", "files", CompletionAction.Link("file:README"))
            .insertInto(ChatDraft(text, listOf(quote)), query.range)
        assertEquals("**A**\n$QuoteMarker\n[README](file:README) tail", linked.text)
        for (input in listOf("x@y", "`@code", "```kt\n@code", "[x](@file", "# Plan")) {
            assertNull(findCompletion("one", TextFieldValue(input, TextRange(input.length)), setOf('@', '#')))
        }
        assertNull(findCompletion("one", value.copy(composition = TextRange(1, 2)), setOf('@')))
    }
}
