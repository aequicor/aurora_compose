package ru.aequicor.uikit.chat

import kotlin.test.*

class RequestDeliveryTest {
    private val state = AgentChatState("delivery")
    private val permission = AgentRequest(
        RequestKey("tool", "write"),
        permission = PermissionDetails("Write?", decisions = linkedMapOf("yes" to "Allow", "no" to "Decline")),
    )
    private val accepted = AnswerResult(RequestOutcome.Accepted)
    private fun question(id: String) = AgentRequest(RequestKey("agent", id), listOf(ChatQuestion("q", id)))

    @Test
    fun disconnectPreservesDraftAndUnknownDecisionUntilLateReceipt() {
        state.enqueue(permission)
        val next = question("next")
        state.enqueue(next)
        state.connection("offline")
        assertNull(state.submit("yes"))
        state.connection(null)
        assertNull(state.submit())
        val sent = assertNotNull(state.submit("no"))
        val key = sent.answers.single().key
        state.connection("offline")
        state.connection(null)
        assertEquals(RequestOutcome.Unknown, state.requests.answer(key).outcome)
        assertEquals(sent.attempt, state.requests.answer(key).attempt)
        assertNull(state.submit("yes"))
        repeat(2) { state.receipt(sent.attempt, mapOf(key to accepted)) }
        assertEquals("Decline", state.snapshot.messages.single().text)
        assertEquals(next, state.requests.current?.request)
        val nextKey = state.requests.current!!.key
        state.answer(nextKey, "draft")
        state.connection("offline")
        assertNull(state.submit())
        state.connection(null)
        assertEquals("draft", state.submit()!!.answers.single().text)
    }

    @Test
    fun retryReplacesDecisionWithoutTransmittingPreviousDisplayLabel() {
        state.enqueue(permission)
        val sent = state.submit("yes")!!
        val key = sent.answers.single().key
        state.receipt(sent.attempt, mapOf(key to AnswerResult(RequestOutcome.Rejected, retryAllowed = true)))
        assertNull(state.submit())
        val retry = state.submit("no")!!
        assertEquals(SubmittedAnswer(key, emptySet(), "", false, "no"), retry.answers.single())
        state.receipt(sent.attempt, mapOf(key to accepted))
        assertTrue(state.requests.sending)
        state.receipt(retry.attempt, mapOf(key to accepted))
        assertEquals("Decline", state.snapshot.messages.single().text)
    }

    @Test
    fun restoredPartialBatchReleasesAcceptedSiblingWhenUnknownExpires() {
        state.enqueue(question("a"))
        state.enqueue(question("b"))
        state.enqueue(permission)
        val (a, b) = state.requests.fields.map { it.key }
        state.answer(a, "first")
        state.goTo(1)
        state.answer(b, "second")
        val sent = state.submit()!!
        state.receipt(sent.attempt, mapOf(a to accepted))
        val restored = AgentChatState(state.snapshot.copy(requests = state.requests.restoring()))
        restored.confirmActive(b.request)
        assertFalse(restored.requests.waiting)
        assertEquals(RequestOutcome.Unknown, restored.requests.answer(b).outcome)
        assertNull(restored.submit())
        restored.closeRequest(b.request, expired = true)
        assertEquals(permission, restored.requests.current?.request)
        assertTrue(restored.requests.waiting)
        restored.confirmActive(permission.key)
        assertNull(restored.submit())
        assertEquals("no", restored.submit("no")!!.answers.single().decision)
        assertEquals(listOf(RequestOutcome.Accepted, RequestOutcome.Expired),
            restored.snapshot.messages.filterIsInstance<RequestRecord>().map { it.outcome })
    }

    @Test
    fun nonRetryableRejectionKeepsOriginalAnswerAndError() {
        state.enqueue(question("q"))
        val key = state.requests.current!!.key
        state.answer(key, "original")
        val sent = state.submit()!!
        state.receipt(sent.attempt, mapOf(key to AnswerResult(RequestOutcome.Rejected, "closed")))
        state.answer(key, "overwrite")
        assertEquals("original", state.requests.answer(key).text)
        assertEquals("closed", state.requests.answer(key).error)
        assertNull(state.submit())
    }
}
