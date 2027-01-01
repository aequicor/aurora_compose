package ru.aequicor.uikit.components.ai_chat

import ru.aequicor.uikit.chat.*
import ru.aequicor.uikit.components.ai_chat.items.isStageTitle

/** Each entry is a complete revision. Reusing its ID replaces it in place. */
sealed interface WorkEntry {
    val id: String

    data class Item(
        val event: ToolEvent,
        val stageTitle: String = event.title,
    ) : WorkEntry {
        override val id get() = event.id
    }

    data class Text(
        override val id: String,
        val text: String,
    ) : WorkEntry
}

/** Project one ordered transcript into the same model used by the chat and standalone history. */
fun workMessage(
    id: String,
    entries: List<WorkEntry>,
    status: ReplyStatus = ReplyStatus.Completed,
    time: String = "",
): AgentMessage {
    val ordered = entries.associateBy { it.id }.values.filterNot { it is WorkEntry.Text && it.text.isBlank() }
    val answer = (ordered.lastOrNull() as? WorkEntry.Text)?.takeIf { status == ReplyStatus.Completed }
    val intro = mutableListOf<String>()
    val history = if (answer == null) ordered else ordered.subList(0, ordered.lastIndex)
    val steps = groupWork(history, status, intro)
    return AgentMessage(id, answer?.text.orEmpty(), time, steps = steps, status = status, interim = intro.paragraphs())
}

// Older callers send batches of events. Only a nonblank summary separates batches.
// Keep their final summary inside the history: AgentMessage.text already owns the answer.
internal fun List<WorkStep>.groupedWork(status: ReplyStatus): List<WorkStep> {
    if (size < 2 || (0 until lastIndex).all { !this[it].summary.isNullOrBlank() }) return this
    val entries = buildList {
        for (step in this@groupedWork) {
            for (event in step.events) add(WorkEntry.Item(event, step.title))
            step.summary?.takeIf { it.isNotBlank() }?.let { add(WorkEntry.Text(step.id, it)) }
        }
    }
    // Label-only plans contain no calls to group.
    return if (none { it.events.isNotEmpty() }) this else groupWork(entries, status)
}

private fun groupWork(
    entries: List<WorkEntry>, status: ReplyStatus, intro: MutableList<String> = mutableListOf(),
): List<WorkStep> {
    val steps = mutableListOf<WorkStep>()
    val items = mutableListOf<WorkEntry.Item>()
    val summaries = mutableListOf<String>()

    fun finish() {
        if (items.isEmpty()) return
        val events = items.map { it.event }
        val state = when {
            summaries.isEmpty() && status == ReplyStatus.Running -> WorkStatus.Running
            summaries.isEmpty() && status == ReplyStatus.Failed -> WorkStatus.Failed
            summaries.isEmpty() && status == ReplyStatus.Stopped -> WorkStatus.Stopped
            events.any { it.status == WorkStatus.Failed } -> WorkStatus.Failed
            events.any { it.status == WorkStatus.Stopped } -> WorkStatus.Stopped
            else -> WorkStatus.Completed
        }
        val heading = items.firstOrNull { it.stageTitle != it.event.title && it.stageTitle.isStageTitle() }
            ?: items.firstOrNull { it.event.kind != ToolKind.Think && it.stageTitle.isStageTitle() }
            ?: items.first()
        steps += WorkStep(items.first().id, heading.stageTitle, state, events, summaries.paragraphs())
        items.clear()
        summaries.clear()
    }

    for (entry in entries) {
        when (entry) {
            is WorkEntry.Item -> {
                if (summaries.isNotEmpty()) finish()
                items += entry
            }
            is WorkEntry.Text -> if (items.isEmpty()) intro += entry.text else summaries += entry.text
        }
    }
    finish()
    return steps
}

private fun List<String>.paragraphs() = takeIf { it.isNotEmpty() }?.joinToString("\n\n")
