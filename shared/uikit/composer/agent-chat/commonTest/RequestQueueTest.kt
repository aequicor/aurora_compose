package ru.aequicor.uikit.chat

import kotlin.test.*

class RequestQueueTest {
    private val chat = AgentChatState("sandbox")
    private fun request(source: String) = AgentRequest(RequestKey(source, "request"), listOf(ChatQuestion("id", "path?")))
    private val permission = AgentRequest(
        RequestKey("root", "grant"), permission = PermissionDetails("save", decisions = mapOf("once" to "Once", "deny" to "Deny")),
    )
    private fun answer(value: String) = chat.answer(chat.requests.current!!.key, value)
    private val accepted = AnswerResult(RequestOutcome.Accepted)

    @Test fun anotherViewCanCloseAQueuedPermissionWithoutAdvancingTheCurrentQuestion() {
        val active = request("active")
        chat.enqueue(active)
        chat.enqueue(permission)
        chat.enqueue(request("later"))
        answer("keep")
        val key = AnswerKey(permission.key, "")
        chat.resolve(key, accepted, AnswerDraft(text = "Deny"))
        assertEquals("keep", chat.requests.answer(chat.requests.current!!.key).text)
        assertEquals("Deny", chat.snapshot.messages.single().text)
        chat.enqueue(permission)
        assertEquals(2, chat.requests.pending.size)
        val submitted = assertNotNull(chat.submit())
        chat.receipt(submitted.attempt, mapOf(submitted.answers.single().key to accepted))
        assertEquals("later", chat.requests.current!!.key.request.source)
    }

    @Test fun completedAnswersSurviveUnrelatedChangesButNeverBecomeEditableAgain() {
        chat.enqueue(request("first"))
        chat.enqueue(request("second"))
        answer("local")
        val key = chat.requests.current!!.key
        chat.resolve(key, accepted, AnswerDraft(text = "remote"))
        assertEquals("remote", chat.requests.answer(key).text)
        chat.goTo(0)
        chat.answer(key, "overwrite")
        assertEquals("remote", chat.requests.answer(key).text)
        chat.goTo(1)
        answer("other")
        assertEquals(1, chat.submit()!!.answers.size)
    }

    @Test fun partialReceiptAndUnknownOutcomeNeverResendAcceptedAnswers() {
        chat.enqueue(request("root"))
        chat.enqueue(request("child"))
        answer("first")
        chat.goTo(1)
        answer("second")
        chat.enqueue(request("late"))
        val submit = assertNotNull(chat.submit())
        assertEquals(2, submit.answers.size)
        val (a, b) = submit.answers.map { it.key }
        assertNull(chat.submit())
        chat.receipt(submit.attempt, mapOf(a to accepted))
        assertTrue(chat.requests.locked)
        chat.receipt(submit.attempt, mapOf(b to AnswerResult(RequestOutcome.Unknown)))
        assertNull(chat.submit())
        assertEquals("second", chat.requests.answer(b).text)
        chat.receipt(submit.attempt, mapOf(b to AnswerResult(RequestOutcome.Rejected, "wrong", true)))
        assertEquals(b, chat.requests.current!!.key)
        answer("corrected")
        val retry = assertNotNull(chat.submit())
        assertEquals(b, retry.answers.single().key)
        assertEquals("corrected", retry.answers.single().text)
        chat.receipt(submit.attempt, mapOf(b to accepted))
        assertTrue(chat.requests.sending)
        chat.receipt(retry.attempt, mapOf(b to accepted))
        assertEquals("late", chat.requests.current!!.key.request.source)
        assertEquals(listOf("first", "corrected"), chat.snapshot.messages.map { it.text })
        chat.enqueue(request("root"))
        assertEquals(1, chat.requests.pending.size)
    }

    @Test fun permissionIsAnExplicitFifoBarrier() {
        chat.enqueue(request("one"))
        chat.enqueue(permission)
        chat.enqueue(request("two"))
        chat.enqueue(permission)
        assertEquals(1, chat.requests.fields.size)
        val field = chat.requests.current!!
        chat.skip(field.key)
        assertNull(chat.submit())
        assertEquals(field.key, chat.requests.invalid)
        answer("ok")
        val send = chat.submit()!!
        chat.receipt(send.attempt, mapOf(field.key to accepted))
        assertEquals(permission, chat.requests.current!!.request)
        assertNull(chat.submit())
        assertNull(chat.submit("invented"))
        val allowed = chat.submit("once")!!
        assertEquals("once", allowed.answers.single().decision)
        assertNull(chat.submit("deny"))
        chat.resolve(allowed.answers.single().key, accepted)
        chat.receipt(allowed.attempt, mapOf(allowed.answers.single().key to accepted))
        assertEquals(2, chat.snapshot.messages.size)
        assertEquals("two", chat.requests.current!!.key.request.source)
    }

    @Test fun restoreRequiresConfirmationAndExpiryDoesNotImplyConsent() {
        val request = request("a")
        chat.enqueue(request)
        answer("draft")
        val restored = AgentChatState(chat.snapshot.copy(requests = chat.requests.restoring()))
        assertNull(restored.submit())
        assertTrue(restored.requests.waiting)
        restored.confirmActive(request.key)
        assertEquals("draft", restored.submit()!!.answers.single().text)
        restored.closeRequest(request.key, expired = true, outcome = "timeout")
        assertTrue(restored.requests.answers.isEmpty())
        assertEquals(RequestOutcome.Expired, (restored.snapshot.messages.single() as RequestRecord).outcome)
        assertEquals("timeout", restored.snapshot.messages.single().text)
    }

    @Test fun optionalStepsCanBeSkippedAndInvalidOptionsAreRejected() {
        val request = AgentRequest(RequestKey("a", "batch"), listOf(
            ChatQuestion("a", "choose", options = listOf("x", "y"), multiple = true),
            ChatQuestion("b", "details", required = false),
        ))
        chat.enqueue(request)
        val key = chat.requests.current!!.key
        chat.choose(key, "bad")
        assertTrue(chat.requests.answer(key).empty)
        chat.choose(key, "x")
        chat.choose(key, "y")
        chat.goTo(1)
        chat.skip(chat.requests.current!!.key)
        val result = chat.submit()!!
        assertEquals(setOf("x", "y"), result.answers.first().choices)
        assertTrue(result.answers.last().skipped)
    }
}
