package ru.aequicor.uikit.components.ai_chat

import ru.aequicor.uikit.chat.*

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
        val heading = items.firstOrNull { it.event.kind != ToolKind.Think } ?: items.first()
        steps += WorkStep(items.first().id, heading.stageTitle, state, events, summaries.paragraphs())
        items.clear()
        summaries.clear()
    }

    for (entry in ordered) {
        if (entry === answer) break
        when (entry) {
            is WorkEntry.Item -> {
                if (summaries.isNotEmpty()) finish()
                items += entry
            }
            is WorkEntry.Text -> if (items.isEmpty()) intro += entry.text else summaries += entry.text
        }
    }
    finish()
    return AgentMessage(id, answer?.text.orEmpty(), time, steps = steps, status = status, interim = intro.paragraphs())
}

private fun List<String>.paragraphs() = takeIf { it.isNotEmpty() }?.joinToString("\n\n")
