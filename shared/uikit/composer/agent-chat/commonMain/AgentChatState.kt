package ru.aequicor.uikit.chat

import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.text.TextRange

/**
 * Hoist one instance per conversation. All views of the same conversation share this instance.
 * Mutate on the UI thread. The caller persists [snapshot] and performs returned actions once.
 * A snapshot holds data, never a pending effect to replay on composition.
 */
@Stable
class AgentChatState(initial: ChatSnapshot) {
    constructor(chatId: String) : this(ChatSnapshot(chatId))

    var snapshot: ChatSnapshot by mutableStateOf(initial.withFreshSequence())
        private set

    val chatId get() = snapshot.chatId
    val draft get() = snapshot.draft
    private val history = DraftHistory()
    internal var host: HostedChat? = null

    internal fun applyHost(value: ChatSnapshot, recordInsertion: Boolean = false) {
        require(value.chatId == chatId)
        // Replacing a conversation's draft after send must not resurrect an old draft via undo.
        if (draft.editingId != value.draft.editingId) history.clear()
        else if (recordInsertion && draft != value.draft) history.push(draft)
        else if (draft != value.draft && value.draft == ChatDraft() && value.turn != null) history.clear()
        val updated = value.copy(nextSequence = maxOf(snapshot.nextSequence, value.nextSequence))
        snapshot = if (snapshot.messages === value.messages && snapshot.turn === value.turn &&
            snapshot.requests === value.requests && snapshot.settings === value.settings
        ) updated else updated.withFreshSequence()
    }

    private fun token() = ChatAttempt(chatId, snapshot.nextSequence)

    /** Apply new labels or metadata without replacing the editor, selection or undo history. */
    fun updatePresentation(
        messages: List<ChatMessage> = snapshot.messages,
        subagents: List<ChatSubagent> = snapshot.subagents,
        requests: List<AgentRequest> = snapshot.requests.pending,
        settings: ChatSettings? = snapshot.settings,
    ) {
        require(messages.map { it.id } == snapshot.messages.map { it.id })
        require(requests.map { it.key } == snapshot.requests.pending.map { it.key })
        require(requests.flatMap { it.entries() }.map { it.key } == snapshot.requests.pending.flatMap { it.entries() }.map { it.key })
        snapshot = snapshot.copy(messages = messages, subagents = subagents,
            requests = snapshot.requests.copy(pending = requests), settings = settings)
    }

    fun editDraft(value: ChatDraft, record: Boolean = true) {
        if (draft == value) return
        if (record && (value.text != draft.text || value.quotes != draft.quotes)) history.push(draft)
        snapshot = snapshot.copy(draft = value)
        host?.edit(value)
    }

    fun undo() { history.undo(draft)?.let { editDraft(it, record = false) } }
    fun redo() { history.redo(draft)?.let { editDraft(it, record = false) } }

    fun addQuote(reference: MessageReference) {
        if (snapshot.capabilities.quotes) editDraft(draft.quote(reference))
    }

    fun attach(file: ChatFile) {
        if (!snapshot.capabilities.attachments) return
        val prepared = file.prepare(snapshot.capabilities)
        val files = if (draft.files.any { it.id == file.id }) {
            draft.files.map { if (it.id == file.id) prepared else it }
        } else draft.files + prepared
        editDraft(draft.copy(files = files))
    }

    fun removeFile(id: String) = editDraft(draft.copy(files = draft.files.filterNot { it.id == id }))

    fun editMessage(id: String) {
        val message = snapshot.messages.filterIsInstance<UserMessage>().find { it.id == id } ?: return
        if (!snapshot.capabilities.edit || !message.canEdit || message.delivery == Delivery.Sending) return
        editDraft(message.content.copy(editingId = id, selection = TextRange(message.text.length)))
    }

    fun send(time: String = ""): ChatAction.Send? = send(time, retainDraft = false)

    internal fun send(time: String, retainDraft: Boolean): ChatAction.Send? {
        val s = snapshot
        if (!s.canSend) return null
        val previous = s.messages.find { it.id == draft.editingId } as? UserMessage
        val replacement = previous?.takeIf { it.delivery == Delivery.Failed }
        val turn = ChatTurn(token(), replacement?.id ?: "user-${s.nextSequence}", "agent-${s.nextSequence}", sending = true)
        val content = draft.copy(files = draft.files.map { it.prepare(s.capabilities) })
        val user = UserMessage(requireNotNull(turn.userId), content, time, Delivery.Sending)
        if (retainDraft && host != null) {
            // While a host creates a session, ownership has not transferred. Preserve text,
            // cursor, undo and previews until the host accepts or rejects the operation.
            snapshot = s.copy(
                nextSequence = s.nextSequence + 1,
                capabilities = s.capabilities.copy(inputEnabled = false, sendEnabled = false),
            )
            return ChatAction.Send(turn, content)
        }
        history.clear()
        host?.sent()
        // Hosted transcripts get their IDs and revisions from the store. Never flash a
        // locally invented bubble while awaiting its authoritative acknowledgement.
        snapshot = if (host != null) s.copy(
            draft = ChatDraft(), nextSequence = s.nextSequence + 1, stopError = null,
        ) else s.copy(
            messages = s.messages.upsert(user), draft = ChatDraft(), turn = turn,
            nextSequence = s.nextSequence + 1, stopError = null,
        )
        return ChatAction.Send(turn, content)
    }

    fun retryMessage(id: String): ChatAction.Send? {
        val s = snapshot
        if (!s.idle) return null
        val message = s.messages.filterIsInstance<UserMessage>().find { it.id == id } ?: return null
        if (message.delivery != Delivery.Failed || !message.retryAllowed || !message.content.canSend(s.capabilities)) return null
        val turn = ChatTurn(token(), id, "agent-${s.nextSequence}", sending = true)
        snapshot = s.copy(
            turn = turn, nextSequence = s.nextSequence + 1, stopError = null,
            messages = s.messages.upsert(message.copy(delivery = Delivery.Sending, error = null, retryAllowed = false)),
        )
        return ChatAction.Send(turn, message.content)
    }

    fun resume(id: String, retry: Boolean = false): ChatAction.Resume? {
        val s = snapshot
        if (!s.idle) return null
        val message = s.messages.filterIsInstance<AgentMessage>().find { it.id == id } ?: return null
        if (if (retry) !message.retryAllowed else !message.canContinue) return null
        val turn = ChatTurn(token(), null, id)
        snapshot = s.copy(
            turn = turn, nextSequence = s.nextSequence + 1, stopError = null,
            messages = s.messages.upsert(message.copy(
                status = ReplyStatus.Running, error = null, canContinue = false, retryAllowed = false,
            )),
        )
        return ChatAction.Resume(turn, id, retry)
    }

    fun stop(): ChatAction.Stop? {
        val s = snapshot
        if (!s.canStop) return null
        val turn = requireNotNull(s.turn)
        snapshot = s.copy(turn = turn.copy(stopping = true), stopError = null)
        return ChatAction.Stop(turn.attempt)
    }

    fun stopFailed(attempt: ChatAttempt, error: String) {
        val turn = snapshot.turn?.takeIf { it.attempt == attempt && it.stopping } ?: return
        snapshot = snapshot.copy(turn = turn.copy(stopping = false), stopError = error)
    }

    fun delivery(attempt: ChatAttempt, error: String? = null, retryAllowed: Boolean = false) {
        val s = snapshot
        val turn = s.turn?.takeIf { it.attempt == attempt && it.sending } ?: return
        val user = s.messages.find { it.id == turn.userId } as? UserMessage ?: return
        snapshot = s.copy(
            messages = s.messages.upsert(user.copy(
                delivery = if (error == null) Delivery.Delivered else Delivery.Failed,
                error = error, retryAllowed = error != null && retryAllowed,
            )),
            turn = if (error == null) turn.copy(sending = false) else null,
        )
    }

    /**
     * Each update is the full reply so far, not a delta. Duplicate and late revisions are ignored.
     * A reply is associated with the attempt, never with the most recently displayed chat.
     */
    fun receive(attempt: ChatAttempt, revision: Long, reply: AgentMessage) {
        val active = snapshot.turn?.takeIf {
            it.attempt == attempt && revision > it.lastRevision && it.replyId == reply.id
        } ?: return
        if (active.sending) delivery(attempt)
        val s = snapshot
        val turn = s.turn ?: return
        val previous = s.messages.find { it.id == reply.id } as? AgentMessage
        val merged = if (previous != null && reply.status in listOf(ReplyStatus.Failed, ReplyStatus.Stopped)) {
            reply.copy(
                text = reply.text.ifEmpty { previous.text },
                interim = reply.interim ?: previous.interim,
                steps = reply.steps.ifEmpty { previous.steps },
                files = (reply.files + previous.files).distinctBy { it.id },
            )
        } else reply
        snapshot = s.copy(
            messages = s.messages.upsert(merged),
            turn = if (reply.status == ReplyStatus.Running) turn.copy(lastRevision = revision) else null,
            stopError = null,
        )
    }

    fun connection(error: String?) {
        val old = snapshot
        snapshot = old.copy(
            disconnected = error,
            requests = if (error == null) old.requests else old.requests.deliveryInterrupted(),
        )
    }

    fun capabilities(value: ChatCapabilities) {
        snapshot = snapshot.copy(capabilities = value)
    }

    fun subagent(value: ChatSubagent) {
        val agents = snapshot.subagents
        snapshot = snapshot.copy(subagents = if (agents.none { it.id == value.id }) agents + value
            else agents.map { if (it.id == value.id) value else it })
    }

    fun configure(value: ChatConfiguration): ChatAction.ApplySettings? {
        val s = snapshot
        val settings = s.settings ?: return null
        if (!s.idle || settings.loading || settings.pending != null || !settings.allows(value)) return null
        val attempt = token()
        snapshot = s.copy(
            settings = settings.copy(pending = value, attempt = attempt.sequence, error = null),
            nextSequence = s.nextSequence + 1,
        )
        return ChatAction.ApplySettings(attempt, value)
    }

    fun settingsLoaded(settings: ChatSettings) {
        if (snapshot.settings?.pending == null) snapshot = snapshot.copy(settings = settings)
    }

    fun settingsApplied(attempt: ChatAttempt, error: String? = null) {
        val current = snapshot.settings ?: return
        if (attempt.chatId != chatId || attempt.sequence != current.attempt) return
        val value = current.pending ?: return
        snapshot = snapshot.copy(settings = current.copy(
            applied = if (error == null) value else current.applied,
            pending = null, attempt = null, error = error,
        ))
    }

    val requests get() = snapshot.requests
    private fun queue(next: RequestQueue) { snapshot = snapshot.copy(requests = next) }

    fun enqueue(request: AgentRequest) = queue(requests.add(request))
    fun goTo(index: Int) = queue(requests.navigate(index))

    fun choose(key: AnswerKey, choice: String) {
        val field = requests.current?.takeIf { it.key == key } ?: return
        val draft = requests.answer(key)
        val values = when {
            !field.question.multiple -> setOf(choice)
            choice in draft.choices -> draft.choices - choice
            else -> draft.choices + choice
        }
        queue(requests.change(key, values, draft.text, false))
    }

    fun answer(key: AnswerKey, text: String) = queue(requests.change(key, requests.answer(key).choices, text, false))
    fun skip(key: AnswerKey) = queue(requests.change(key, emptySet(), "", true))

    fun submit(decision: String? = null): ChatAction.Submit? {
        if (snapshot.disconnected != null || snapshot.turn?.stopping == true) return null
        val (next, effect) = requests.submit(token(), decision)
        snapshot = snapshot.copy(requests = next, nextSequence = snapshot.nextSequence + if (effect == null) 0 else 1)
        return effect
    }

    /** A partial result only updates the named answers. Unmentioned replies are still pending. */
    fun receipt(attempt: ChatAttempt, results: Map<AnswerKey, AnswerResult>) {
        if (attempt.chatId != chatId) return
        results.forEach { (key, value) ->
            val prior = requests.answers[key] ?: return@forEach
            if (prior.attempt == attempt && prior.outcome in setOf(RequestOutcome.Sending, RequestOutcome.Unknown)) {
                resolve(key, value)
            }
        }
    }

    /** An authoritative update can also come from another view or a restored request. */
    fun resolve(key: AnswerKey, result: AnswerResult, confirmed: AnswerDraft? = null) {
        val field = requests.pending.find { it.key == key.request }?.entries()?.find { it.key == key } ?: return
        val before = requests.answer(key)
        if (before.outcome in RequestQueue.finalOutcomes) return
        val updated = requests.result(key, result, confirmed)
        val answer = confirmed ?: before
        val record = when (result.outcome) {
            RequestOutcome.Accepted -> answer.display.takeUnless { answer.skipped }
            RequestOutcome.Closed, RequestOutcome.Expired -> result.error.orEmpty()
            else -> null
        }
        val messages = if (record == null) snapshot.messages else snapshot.messages.upsert(RequestRecord(
            recordId(key), field.question.prompt, record, outcome = result.outcome,
        ))
        snapshot = snapshot.copy(requests = updated, messages = messages)
    }

    fun confirmActive(key: RequestKey) = queue(requests.copy(awaitingConfirmation = requests.awaitingConfirmation - key))

    fun closeRequest(key: RequestKey, expired: Boolean = false, outcome: String? = null) {
        val request = requests.pending.find { it.key == key } ?: return
        val status = if (expired) RequestOutcome.Expired else RequestOutcome.Closed
        val records = request.entries().filter { requests.answer(it.key).outcome !in RequestQueue.finalOutcomes }
            .map { RequestRecord(recordId(it.key), it.question.prompt, outcome.orEmpty(), outcome = status) }
        snapshot = snapshot.copy(requests = requests.remove(setOf(key)), messages = snapshot.messages + records)
    }
}

// Imported chats can contain IDs from a previous run even if the host supplies only history.
private fun ChatSnapshot.withFreshSequence(): ChatSnapshot {
    require(chatId.isNotBlank())
    require(messages.distinctBy { it.id }.size == messages.size) { "Duplicate message ID" }
    require(turn == null || turn.attempt.chatId == chatId)
    var last = maxOf(nextSequence - 1, turn?.attempt?.sequence ?: 0, settings?.attempt ?: 0)
    requests.answers.values.forEach { last = maxOf(last, it.attempt?.sequence ?: 0) }
    for (message in messages) {
        val id = message.id
        if (id.startsWith("user-") || id.startsWith("agent-")) last = maxOf(last, id.substringAfter('-').toLongOrNull() ?: 0)
    }
    return if (last < nextSequence) this else copy(nextSequence = last + 1)
}

private fun recordId(key: AnswerKey) = with(key.request) {
    "request-${source.length}:$source-${id.length}:$id-${key.questionId}"
}

private fun List<ChatMessage>.upsert(item: ChatMessage): List<ChatMessage> =
    if (any { it.id == item.id }) map { if (it.id == item.id) item else it } else this + item
