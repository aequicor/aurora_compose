package ru.aequicor.uikit.chat

import androidx.compose.runtime.Composable
import ru.aequicor.uikit.icons.AuroraIcons
import ru.aequicor.uikit.i18n.ai_chat.AuroraStrings as S

internal fun copySelection(parts: List<SelectedPart>, copy: MessageCopy) {
    val plain = parts.joinToString("\n") { it.plain }
    if (parts.all { it.reference.format == OutputKind.Markdown }) {
        copy(parts.joinToString("\n") { it.reference.text }, plain)
    } else copy.source(plain)
}

/** The badge operates on the original message. A context click operates on the hit
 * part and captures selection before the popup takes focus. */
@Composable
internal fun messageOptions(
    message: ChatMessage,
    source: MessageReference,
    ui: ChatUi,
    touch: Boolean,
    context: MessageContext?,
    work: ChatOption?,
    copy: MessageCopy,
): List<ChatOption> {
    val options = mutableListOf<ChatOption>()
    val state = ui.state
    val caps = state.snapshot.capabilities
    val canReply = caps.reply && ui.editable && (message !is UserMessage || message.delivery == Delivery.Delivered)
    val primary = context?.source ?: source
    val reply = if (canReply && (primary.text.isNotBlank() || message.files.isNotEmpty())) {
        ChatOption(S.ChatReply.text, ChatIcons.Reply) {
            val hit = primary.target
            val event = (message as? AgentMessage)?.workSteps?.find { it.id == hit.stepId }?.events?.find { it.id == hit.eventId }
            val command = (event?.content?.firstOrNull() as? ToolContent.Console)?.command
            val reference = when {
                event != null -> primary.copy(text = command ?: event.title,
                    target = MessageTarget(MessagePart.Tool, hit.stepId, event.id),
                    format = if (command == null) OutputKind.Text else OutputKind.Code)
                source.text.isNotBlank() -> source
                message.files.isNotEmpty() -> source.copy(
                    text = message.files.joinToString { it.name }, format = OutputKind.Text)
                else -> primary
            }
            ui.slots.onReply?.invoke(reference) ?: state.editDraft(state.draft.copy(replyTo = reference))
            ui.selection.clear()
            ui.focusAfterMenu()
        }
    } else null

    if (context != null) {
        if (context.files.isNotEmpty()) return context.files
        reply?.let(options::add)
        if (context.selected.isNotEmpty()) {
            if (caps.quotes && ui.editable) options += ChatOption(S.ChatQuote.text, ChatIcons.ReferenceQuote) {
                val references = context.selected.map { it.reference }
                ui.slots.onQuote?.invoke(references, state.draft)
                    ?: state.editDraft(state.draft.quoteAll(references))
                ui.selection.clear()
                ui.focusAfterMenu()
            }
            options += ChatOption(S.ChatCopySelection.text, ChatIcons.ReferenceCopy) { copySelection(context.selected, copy) }
        } else if (primary.text.isNotEmpty()) {
            options += ChatOption(S.ChatCopyText.text, ChatIcons.ReferenceCopy) {
                if (primary.format == OutputKind.Markdown) copy(primary.text, null)
                else copy.source(primary.text)
            }
        }
        context.fold?.let(options::add)
        if (!touch && options.isNotEmpty()) return options
    }

    // On a touch screen a hold is the single route to both selection and message actions.
    if (context == null && (message is UserMessage || touch)) reply?.let(options::add)
    if (source.text.isNotEmpty() && (context == null || context.selected.isNotEmpty())) {
        options += ChatOption(S.Copy.text, TranscriptIcons.Copy) { copy(source.text, source.text) }
    }
    if (message is UserMessage && message.delivery != Delivery.Sending && message.canEdit && caps.edit && ui.editable) {
        options += ChatOption(S.ChatEdit.text, TranscriptIcons.Edit) {
            ui.slots.onEdit?.invoke(message) ?: state.editMessage(message.id)
            ui.focusAfterMenu()
        }
    }
    if (state.snapshot.idle && ui.child == null) {
        if (message is UserMessage && message.delivery == Delivery.Failed && message.retryAllowed) {
            options += ChatOption(if (touch) S.ChatRetry.text else S.ChatResend.text, AuroraIcons.Replay,
                destructive = true) { ui.emit(state.retryMessage(message.id)) }
        }
        if (message is AgentMessage && message.canContinue) {
            options += ChatOption(S.ChatContinue.text, AuroraIcons.Play) { ui.emit(state.resume(message.id)) }
        }
        if (message is AgentMessage && message.status == ReplyStatus.Failed && message.retryAllowed) {
            options += ChatOption(S.ChatRetry.text, AuroraIcons.Replay, destructive = true) {
                ui.emit(state.resume(message.id, true))
            }
        }
    }
    work?.let(options::add)
    return options
}
