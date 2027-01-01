package ru.aequicor.uikit.chat

import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.Dp
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.remember

/**
 * First visible message and its non-negative scroll offset from the bottom
 * of the reverse-layout list, in pixels. Applied once, without a jump highlight.
 */
data class ChatReadingAnchor(
    val messageId: String,
    val offsetPx: Int = 0,
)

/** A stable address. IDs may contain separators, so they are never joined or parsed. */
data class ChatWorkKey(
    val messageId: String,
    val stepId: String? = null,
    val eventId: String? = null,
) {
    init { require(stepId != null || eventId == null) }
}

/**
 * Host extensions to the standard conversation. A non-null callback for a draft action
 * delegates that action to the host. The host supplies the accepted draft in its next
 * snapshot, which allows references and files to be validated before they enter the editor.
 */
data class ChatSlots(
    val readOnly: Boolean = false,
    val inputLabel: String? = null,
    val autoFocus: Boolean = false,
    val focusRequest: Long = 0L,
    val onAutoFocus: (() -> Unit)? = null,
    val retainDraftOnSend: Boolean = false,
    val attachmentEnabled: Boolean = true,
    val attachmentImporting: Boolean = false,
    val contentWidth: Dp? = null,
    val transcriptOverlay: (@Composable BoxScope.(LazyListState, PaddingValues, () -> Unit) -> Unit)? = null,
    val top: (@Composable () -> Unit)? = null,
    val aboveComposer: (@Composable () -> Unit)? = null,
    val empty: (@Composable () -> Unit)? = null,
    val messageFooter: (@Composable (ChatMessage) -> Unit)? = null,
    val initialAnchor: ChatReadingAnchor? = null,
    val onReadingPosition: ((messageId: String?, offsetPx: Int) -> Unit)? = null,
    val onLoadEarlier: (() -> Unit)? = null,
    val expandedWork: Set<ChatWorkKey>? = null,
    val onAllWorkExpanded: ((messageId: String, expanded: Boolean) -> Unit)? = null,
    val onWorkExpanded: ((messageId: String, expanded: Boolean, stepId: String?, eventId: String?) -> Unit)? = null,
    val onOpenSource: ((MessageReference) -> Unit)? = null,
    val navigateTo: MessageReference? = null,
    val navigationSequence: Long = 0L,
    val onNavigated: (() -> Unit)? = null,
    val onReply: ((MessageReference) -> Unit)? = null,
    val onQuote: ((references: List<MessageReference>, draft: ChatDraft) -> Unit)? = null,
    val onEdit: ((UserMessage) -> Unit)? = null,
    val onFilesAdded: ((List<ChatFile>) -> Unit)? = null,
    val onFileRemoved: ((String) -> Unit)? = null,
    val onFileEdited: ((original: ChatFile, updated: ChatFile, imageChanged: Boolean) -> Unit)? = null,
    /** Return true when the host accepted the file. False keeps the built-in preview. */
    val tryOpenFile: ((messageId: String?, file: ChatFile) -> Boolean)? = null,
    /** The default compact row keeps actions in the file dialog. */
    val showDraftFileActions: Boolean = false,
    /** Desktop badge for expanding or closing tool details without hiding the current stage. */
    val liveWorkActions: Boolean = false,
)

/**
 * One editor, undo history and reading position per mounted chat ID. All rendering
 * stays in [AuroraAgentChat]. Changes from the external store are never sent back as
 * edits. [ChatAction.Send] carries the final draft, so it can be persisted atomically.
 */
@Composable
fun rememberHostedAgentChatState(
    snapshot: ChatSnapshot,
    onDraftChange: (ChatDraft) -> Unit,
): AgentChatState = rememberHostedAgentChatState(snapshot, false, onDraftChange)

/** Record a quote only when the host has supplied the verified, canonical draft. */
@Composable
fun rememberHostedAgentChatState(
    snapshot: ChatSnapshot,
    recordQuoteInsertion: Boolean,
    onDraftChange: (ChatDraft) -> Unit,
): AgentChatState {
    val latest = rememberUpdatedState(onDraftChange)
    val bridge = remember(snapshot.chatId) {
        HostedChat(snapshot).also { controller ->
            controller.onDraftChange = { next -> latest.value(next) }
        }
    }
    val state = remember(bridge) { AgentChatState(snapshot).also { it.host = bridge } }
    // Project a new host value before any child reads it. A post-composition
    // update leaves the previous disabled state or thumbnail visible for a frame.
    return remember(bridge, snapshot, recordQuoteInsertion) {
        state.also { bridge.update(it, snapshot, recordQuoteInsertion) }
    }
}

/** An acknowledgement of an older local edit must never replace a newer IME composition. */
internal class HostedChat(private var applied: ChatSnapshot) {
    var onDraftChange: (ChatDraft) -> Unit = {}
    private val outstanding = ArrayDeque<ChatDraft>()

    fun edit(next: ChatDraft) {
        // An unresponsive host cannot retain unbounded file and text history.
        if (outstanding.size == 64) outstanding.removeFirst()
        outstanding.addLast(next)
        onDraftChange(next)
    }

    fun sent() {
        outstanding.clear()
    }

    fun update(state: AgentChatState, incoming: ChatSnapshot, recordQuoteInsertion: Boolean = false) {
        require(state.chatId == incoming.chatId)
        if (applied == incoming) return
        val local = state.snapshot
        val before = applied
        val accepted = recordQuoteInsertion && incoming.draft != before.draft
        val draft = when {
            accepted -> {
                outstanding.clear()
                incoming.draft
            }
            incoming.draft == before.draft -> local.draft
            else -> reconcile(local.draft, incoming.draft)
        }
        // Answer selection, navigation and edits are local until a new queue is supplied.
        val requests = if (before.requests == incoming.requests) local.requests else incoming.requests
        applied = incoming
        state.applyHost(incoming.copy(draft = draft, requests = requests), accepted)
    }

    private fun reconcile(current: ChatDraft, received: ChatDraft): ChatDraft {
        val acknowledged = outstanding.indexOfLast { it.sameContent(received) }
        if (acknowledged >= 0) {
            repeat(acknowledged + 1) { outstanding.removeFirst() }
            if (!received.sameContent(current)) return current
        } else {
            outstanding.clear()
        }
        // The host may deliver a better preview together with an acknowledgement.
        return if (received.sameContent(current)) received.copy(selection = current.selection) else received
    }
}

private fun ChatDraft.sameContent(other: ChatDraft): Boolean =
    text == other.text && editingId == other.editingId && replyTo.sameSource(other.replyTo) &&
        quotes.size == other.quotes.size && quotes.indices.all { quotes[it].sameSource(other.quotes[it]) } &&
        files.sameFiles(other.files)

private fun MessageReference?.sameSource(other: MessageReference?): Boolean {
    if (this === other) return true
    if (this == null || other == null) return false
    return sourceId == other.sourceId && sourceRevision == other.sourceRevision && target == other.target &&
        text == other.text && format == other.format && author == other.author && fragments == other.fragments &&
        files.sameFiles(other.files)
}

// ImageBitmap uses reference equality. A newly decoded thumbnail is not a different input edit.
private fun List<ChatFile>.sameFiles(other: List<ChatFile>): Boolean {
    if (this === other) return true
    return size == other.size && indices.all { index ->
        val a = this[index]
        val b = other[index]
        a === b || (a.copy(preview = b.preview, bytes = b.bytes) == b && a.bytes.contentEquals(b.bytes))
    }
}
