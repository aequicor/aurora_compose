package ru.aequicor.uikit.chat

import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.text.TextRange
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlin.test.*

class HostedChatTest {
    private val draft = ChatDraft("one two", selection = TextRange(3))
    private val original = ChatSnapshot("room", listOf(AgentMessage("source", "first")), draft)

    @Test fun acknowledgementStreamAndUndoDoNotCompeteWithTheCaret() {
        val state = AgentChatState(original)
        val out = mutableListOf<ChatDraft>()
        val host = HostedChat(original).also { it.onDraftChange = { next -> out += next } }
        state.host = host
        val intermediate = ChatDraft("one more two", selection = TextRange(8))
        val last = intermediate.copy(text = "one more! two", selection = TextRange(9))
        state.editDraft(intermediate)
        state.editDraft(last)
        val stream = original.copy(messages = listOf(AgentMessage("source", "first chunk")))
        host.update(state, stream)
        assertEquals(last, state.draft)
        assertEquals("first chunk", state.snapshot.messages.single().text)
        host.update(state, stream.copy(draft = intermediate.copy(selection = TextRange(0))))
        assertEquals(last, state.draft)
        host.update(state, stream.copy(draft = last.copy(selection = TextRange(0))))
        assertEquals(last, state.draft)
        state.undo()
        assertEquals(intermediate, state.draft)
        assertEquals(listOf(intermediate, last, intermediate), out)
        assertFailsWith<IllegalArgumentException> { host.update(state, stream.copy(chatId = "another")) }
    }

    @Test fun sendDoesNotCreateATemporaryMessageOrEchoAnEmptyDraft() {
        val state = AgentChatState(original)
        val host = HostedChat(original)
        host.onDraftChange = { fail("A remote update or Send echoed as an edit") }
        state.host = host
        val sent = assertNotNull(state.send())
        assertNull(state.send())
        assertEquals(draft, sent.content)
        assertEquals(original.messages, state.snapshot.messages)
        val accepted = UserMessage("server-message", sent.content)
        val remote = original.copy(messages = original.messages + accepted, draft = ChatDraft())
        host.update(state, remote)
        assertEquals(accepted, state.snapshot.messages.last())
        state.undo()
        assertEquals(ChatDraft(), state.draft)
        val block = original.capabilities.copy(sendEnabled = false)
        host.update(state, original.copy(capabilities = block))
        assertFalse(state.snapshot.canSend)
        assertNull(state.send())
        host.update(state, original.copy(capabilities = original.capabilities.copy(inputEnabled = false)))
        assertFalse(state.snapshot.canSend)
    }

    @Test fun richQuotePreservesOrderAndNeverExportsUrisOrRevisions() {
        val source = MessageReference(
            "private-id", "fallback", sourceRevision = "private-revision",
            fragments = listOf(ReferenceFragment("**intro**"), ReferenceFragment("check()", OutputKind.Code)),
            files = listOf(ChatFile("secret", "report.md", "text/markdown", originalUri = "file:///private/report.md")),
        )
        val result = ChatDraft().quote(source).markdown
        assertTrue("**intro**" in result && "check()" in result && "report.md" in result)
        assertTrue(result.indexOf("**intro**") < result.indexOf("check()"))
        assertTrue(result.indexOf("check()") < result.indexOf("report.md"))
        assertFalse("secret" in result || "private" in result || "file:" in result)
    }

    @Test fun removingAReattachedSentFileNeverDiscardsItsSource() {
        val releases = mutableListOf<String>()
        val effects = mutableListOf<ChatAction>()
        val state = AgentChatState(original)
        val services = ChatServices(files = ChatFileAccess(discard = { releases += it.id }))
        val ui = ChatUi(state, CoroutineScope(Dispatchers.Unconfined),
            mutableStateOf<(ChatAction) -> Unit>({ effects += it }), mutableStateOf(services), hasFeed = false)
        val first = ChatFile("one", "first.txt", "text/plain", bytes = byteArrayOf(1))
        val second = first.copy(id = "two", name = "second.txt")
        ui.attach(first, imported = first)
        ui.removeFile(first.id)
        assertEquals(listOf("one"), releases)
        ui.attach(second, imported = second)
        ui.send()
        assertEquals(second.id, assertIs<ChatAction.Send>(effects.single()).content.files.single().id)
        ui.attach(second)
        ui.removeFile(second.id)
        assertEquals(listOf("one"), releases)
    }

    @Test fun aVerifiedQuoteIsOneReversibleEditWithAnExactCaret() {
        val state = AgentChatState(original)
        val bridge = HostedChat(original)
        state.host = bridge
        val a = MessageReference("a", "A", sourceRevision = "A8")
        val b = MessageReference("b", "B", sourceRevision = "B2")
        val accepted = original.copy(draft = draft.quoteAll(listOf(a, b)))
        bridge.update(state, accepted, recordQuoteInsertion = true)
        assertEquals(accepted.draft, state.draft)
        assertTrue(state.draft.text.contains("$QuoteMarker\n$QuoteMarker"))
        bridge.update(state, accepted.copy(messages = emptyList()), recordQuoteInsertion = true)
        state.undo()
        assertEquals(original.draft, state.draft)
        state.redo()
        assertEquals(accepted.draft, state.draft)
    }

    @Test fun holdingADraftUntilSessionCreationDoesNotAllowDuplicateSubmission() {
        val state = AgentChatState(original)
        val bridge = HostedChat(original)
        state.host = bridge
        val send = assertNotNull(state.send("11:02", retainDraft = true))
        assertEquals(draft, send.content)
        assertEquals(draft, state.draft)
        assertNull(state.send("11:03", retainDraft = true))
        bridge.update(state, original.copy(capabilities = original.capabilities.copy(inputEnabled = false)))
        bridge.update(state, original)
        assertEquals(draft, state.draft)
        assertTrue(state.snapshot.canSend)
    }
}
