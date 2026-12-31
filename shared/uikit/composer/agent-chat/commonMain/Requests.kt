package ru.aequicor.uikit.chat

/** Sources may reuse request IDs. A request key is unique within one chat. */
data class RequestKey(val source: String, val id: String)
data class AnswerKey(val request: RequestKey, val questionId: String)

data class ChatQuestion(
    val id: String,
    val prompt: String,
    val options: List<String> = emptyList(),
    val multiple: Boolean = false,
    val freeText: Boolean = options.isEmpty(),
    val required: Boolean = true,
    val description: String? = null,
)

data class PermissionDetails(
    val action: String,
    val target: String? = null,
    val arguments: String? = null,
    val scope: String? = null,
    /** Wire ID to user-facing title, in display order. */
    val decisions: Map<String, String>,
)

data class AgentRequest(
    val key: RequestKey,
    val questions: List<ChatQuestion> = emptyList(),
    val permission: PermissionDetails? = null,
    val subagentId: String? = null,
) {
    init {
        require((permission != null) == questions.isEmpty())
        require(questions.distinctBy { it.id }.size == questions.size)
        require(permission == null || permission.decisions.isNotEmpty())
    }

    internal fun entries(): List<RequestField> = permission?.let {
        listOf(RequestField(AnswerKey(key, ""), ChatQuestion("", it.action), this))
    } ?: questions.map { RequestField(AnswerKey(key, it.id), it, this) }
}

data class RequestField(val key: AnswerKey, val question: ChatQuestion, val request: AgentRequest)

enum class RequestOutcome { Editing, Sending, Accepted, Rejected, Unknown, Closed, Expired }

data class AnswerDraft(
    val choices: Set<String> = emptySet(),
    val text: String = "",
    val skipped: Boolean = false,
    val outcome: RequestOutcome = RequestOutcome.Editing,
    val attempt: ChatAttempt? = null,
    val error: String? = null,
    val retryAllowed: Boolean = false,
) {
    val empty: Boolean get() = choices.isEmpty() && text.isBlank()
    val editable: Boolean get() = outcome == RequestOutcome.Editing || outcome == RequestOutcome.Rejected && retryAllowed
    val ready: Boolean get() = editable
    val display: String get() = (choices + listOfNotNull(text.takeIf { it.isNotBlank() })).joinToString("\n")
}

data class SubmittedAnswer(
    val key: AnswerKey,
    val choices: Set<String>,
    val text: String,
    val skipped: Boolean,
    val decision: String? = null,
)

data class AnswerResult(
    val outcome: RequestOutcome,
    val error: String? = null,
    val retryAllowed: Boolean = false,
) {
    init { require(outcome != RequestOutcome.Editing && outcome != RequestOutcome.Sending) }
}

/**
 * A frozen batch is kept intact while any of its answers are unresolved. A permission is a
 * barrier: later questions cannot jump over it. Receipt order is preserved, including on restore.
 */
data class RequestQueue(
    val pending: List<AgentRequest> = emptyList(),
    val answers: Map<AnswerKey, AnswerDraft> = emptyMap(),
    val frozen: List<RequestKey> = emptyList(),
    val step: Int = 0,
    val invalid: AnswerKey? = null,
    val resolved: Set<RequestKey> = emptySet(),
    val awaitingConfirmation: Set<RequestKey> = emptySet(),
) {
    val batch: List<AgentRequest> get() = when {
        pending.isEmpty() -> emptyList()
        frozen.isNotEmpty() -> pending.filter { it.key in frozen }
        pending.first().permission != null -> pending.take(1)
        else -> pending.takeWhile { it.permission == null }
    }

    val fields: List<RequestField> get() = batch.flatMap { it.entries() }
    val current: RequestField? get() = fields.getOrNull(step)
    val sending: Boolean get() = answers.values.any { it.outcome == RequestOutcome.Sending }
    val waiting: Boolean get() = batch.any { it.key in awaitingConfirmation }
    val locked: Boolean get() = sending || waiting
    fun answer(key: AnswerKey) = answers[key] ?: AnswerDraft()

    internal fun add(request: AgentRequest): RequestQueue {
        if (request.key in resolved || pending.any { it.key == request.key }) return this
        return copy(pending = pending + request)
    }

    internal fun navigate(index: Int): RequestQueue {
        if (locked || index !in fields.indices) return this
        return copy(frozen = batch.map { it.key }, step = index, invalid = null)
    }

    internal fun change(key: AnswerKey, choices: Set<String>, text: String, skip: Boolean): RequestQueue {
        val field = current?.takeIf { it.key == key && it.request.permission == null } ?: return this
        val question = field.question
        val before = answer(key)
        if (locked || !before.editable || skip && question.required) return this
        if ((!question.multiple && choices.size > 1) || !question.options.containsAll(choices)) return this
        if (!question.freeText && text.isNotEmpty()) return this
        val edited = before.copy(
            choices = if (skip) emptySet() else choices.toSet(),
            text = if (skip) "" else text,
            skipped = skip,
            error = null,
        )
        return copy(
            frozen = batch.map { it.key }, answers = answers + (key to edited), invalid = null,
            step = if (skip) minOf(step + 1, fields.lastIndex) else step,
        )
    }

    internal fun submit(attempt: ChatAttempt, decision: String?): Pair<RequestQueue, ChatAction.Submit?> {
        if (locked) return this to null
        val active = current ?: return this to null
        val permission = active.request.permission
        if (permission != null && decision !in permission.decisions.keys ||
            permission == null && decision != null) return this to null
        val updates = answers.toMutableMap()
        val payload = mutableListOf<SubmittedAnswer>()
        val group = batch.map { it.key }
        for ((index, field) in fields.withIndex()) {
            val draft = answer(field.key)
            if (!draft.ready) continue
            if (permission == null && field.question.required && (draft.empty || draft.skipped)) {
                return copy(frozen = group, step = index, invalid = field.key) to null
            }
            val skipped = permission == null && (draft.skipped || draft.empty)
            // The previous permission label is display-only, never part of a new wire decision.
            payload += if (decision == null) SubmittedAnswer(field.key, draft.choices, draft.text, skipped)
                else SubmittedAnswer(field.key, emptySet(), "", skipped = false, decision = decision)
            updates[field.key] = draft.copy(
                text = if (decision == null) draft.text else permission!!.decisions.getValue(decision),
                skipped = skipped, error = null, outcome = RequestOutcome.Sending,
                attempt = attempt, retryAllowed = false,
            )
        }
        if (payload.isEmpty()) return this to null
        return copy(answers = updates, frozen = group, invalid = null) to ChatAction.Submit(attempt, payload)
    }

    internal fun result(key: AnswerKey, result: AnswerResult, confirmed: AnswerDraft?): RequestQueue {
        val request = pending.find { it.key == key.request } ?: return this
        if (request.entries().none { it.key == key }) return this
        val old = answer(key)
        if (old.outcome in finalOutcomes) return this
        val updated = answers + (key to (confirmed ?: old).copy(
            outcome = result.outcome,
            error = result.error,
            retryAllowed = result.outcome == RequestOutcome.Rejected && result.retryAllowed,
        ))
        val complete = request.entries().all { updated[it.key]?.outcome in finalOutcomes }
        val q = copy(
            answers = updated,
            awaitingConfirmation = if (complete) awaitingConfirmation - request.key else awaitingConfirmation,
        )
        // A hidden or queued request may have been answered by another surface.
        if (q.batch.none { it.key == key.request }) {
            return if (complete) q.remove(setOf(key.request)) else q
        }
        val done = q.batch.isNotEmpty() && q.fields.all { q.answer(it.key).outcome in finalOutcomes }
        if (done) return q.remove(q.batch.map { it.key }.toSet())
        // Only a completed *batch* may advance the queue. Keep successful answers visible on
        // partial failures, but place the cursor on the first answer still needing attention.
        val first = q.fields.indexOfFirst { q.answer(it.key).outcome !in finalOutcomes }
        return if (q.sending || first < 0) q else q.copy(step = first, invalid = null)
    }

    internal fun remove(keys: Set<RequestKey>): RequestQueue {
        val queue = copy(
            pending = pending.filterNot { it.key in keys },
            frozen = frozen.filterNot { it in keys },
            answers = answers.filterKeys { it.request !in keys },
            resolved = resolved + keys,
            awaitingConfirmation = awaitingConfirmation - keys,
            invalid = null,
        )
        // Closing the only unresolved request must release its already completed siblings.
        val remaining = queue.fields
        if (remaining.isNotEmpty() && remaining.all { queue.answer(it.key).outcome in finalOutcomes }) {
            return queue.remove(queue.batch.map { it.key }.toSet())
        }
        val currentKey = current?.key
        val keptStep = remaining.indexOfFirst { it.key == currentKey }
        return queue.copy(step = when {
            queue.frozen.isEmpty() -> 0
            keptStep >= 0 -> keptStep
            else -> step.coerceIn(0, remaining.lastIndex.coerceAtLeast(0))
        })
    }

    /** A process restart is not evidence of a failed delivery or of a closed request. */
    fun restoring(): RequestQueue = deliveryInterrupted().copy(
        awaitingConfirmation = pending.filter { request ->
            request.entries().any { answer(it.key).outcome !in finalOutcomes }
        }.map { it.key }.toSet(),
    )

    companion object {
        internal val finalOutcomes = setOf(RequestOutcome.Accepted, RequestOutcome.Closed, RequestOutcome.Expired)
    }
}

/** Preserve the attempt so a late receipt can settle it without sending the answer twice. */
internal fun RequestQueue.deliveryInterrupted(): RequestQueue {
    if (!sending) return this
    val next = copy(answers = answers.mapValues { (_, draft) ->
        if (draft.outcome == RequestOutcome.Sending) draft.copy(outcome = RequestOutcome.Unknown) else draft
    })
    val firstUnknown = next.fields.indexOfFirst { next.answer(it.key).outcome == RequestOutcome.Unknown }
    return if (firstUnknown < 0) next else next.copy(step = firstUnknown)
}
