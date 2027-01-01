package ru.aequicor.uikit.chat

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ImageBitmap
import ru.aequicor.uikit.components.ai_chat.groupedWork

/** Capabilities already intersect the engine's permissions with those of the embedding screen. */
data class ChatCapabilities(
    val attachments: Boolean = true,
    val quotes: Boolean = true,
    val reply: Boolean = true,
    val edit: Boolean = true,
    val attachmentOnly: Boolean = true,
    val quoteOnly: Boolean = true,
    val stop: Boolean = true,
    val showTools: Boolean = true,
    val showSubagents: Boolean = true,
    val imageEditing: Boolean = true,
    val allowDeferredReading: Boolean = false,
    val inlineImageBytes: Long? = null,
    val maxFileBytes: Long? = null,
    val allowedMimeTypes: Set<String> = emptySet(),
    val sendEnabled: Boolean = true,
    val inputEnabled: Boolean = true,
)

enum class Delivery { Sending, Delivered, Failed }
enum class ReplyStatus { Running, Completed, Stopped, Failed }
enum class WorkStatus { Waiting, Running, Completed, Stopped, Failed }
enum class OutputKind { Text, Markdown, Code, Diff }
/** ACP category. Output formatting belongs to each content block. */
enum class ToolKind(val acp: String) {
    Read("read"), Edit("edit"), Delete("delete"), Move("move"), Search("search"),
    Execute("execute"), Think("think"), Fetch("fetch"), SwitchMode("switch_mode"), Other("other");

    companion object {
        fun fromAcp(kind: String?): ToolKind = entries.firstOrNull { it.acp == kind } ?: Other
    }
}
enum class ChatActivity { Idle, Sending, Running, Waiting, Stopping }

data class ToolEvent(
    val id: String,
    val title: String,
    val status: WorkStatus,
    val kind: ToolKind = ToolKind.Other,
    val content: List<ToolContent> = emptyList(),
    val subagentId: String? = null,
    /** Optional caption for the first text result. Never included in copied output. */
    val detailLabel: String? = null,
)

data class WorkStep(
    val id: String,
    val title: String,
    val status: WorkStatus,
    val events: List<ToolEvent> = emptyList(),
    val summary: String? = null,
)

sealed interface ChatMessage {
    val id: String
    val time: String
    val text: String
    val files: List<ChatFile>
}

data class UserMessage(
    override val id: String,
    val content: ChatDraft,
    override val time: String = "",
    val delivery: Delivery = Delivery.Delivered,
    val error: String? = null,
    val retryAllowed: Boolean = false,
    val promptId: String? = null,
    val canEdit: Boolean = true,
) : ChatMessage {
    override val text: String get() = content.text
    override val files: List<ChatFile> get() = content.files
}

data class AgentMessage(
    override val id: String,
    override val text: String = "",
    override val time: String = "",
    override val files: List<ChatFile> = emptyList(),
    val steps: List<WorkStep> = emptyList(),
    val status: ReplyStatus = ReplyStatus.Completed,
    val interim: String? = null,
    val error: String? = null,
    val canContinue: Boolean = false,
    val retryAllowed: Boolean = false,
    val promptId: String? = null,
) : ChatMessage {
    internal val workSteps = steps.groupedWork(status)

    // Keep reasoning in the live timeline so the same surface can fold into the answer.
    // Without an answer, interrupted or empty replies still need their inline text.
    internal val hasWorkHistory = workSteps.isNotEmpty() || !interim.isNullOrBlank() &&
        (status == ReplyStatus.Running || status == ReplyStatus.Completed && (text.isNotBlank() || files.isNotEmpty()))
}

data class RequestRecord(
    override val id: String,
    val prompt: String,
    override val text: String,
    override val time: String = "",
    val outcome: RequestOutcome = RequestOutcome.Accepted,
) : ChatMessage {
    override val files: List<ChatFile> get() = emptyList()
}

data class ChatSubagent(
    val id: String,
    val title: String,
    val status: WorkStatus,
    /** null until the host has loaded the history. An empty list is a completed empty result. */
    val history: List<ChatMessage>? = null,
    val error: String? = null,
    val output: String? = null,
)

data class ChatModel(val id: String, val label: String, val reasoning: List<String> = emptyList(), val provider: String? = null)
data class ChatEngine(val id: String, val label: String, val models: List<ChatModel>)
data class ChatConfiguration(val engine: String, val model: String, val reasoning: String? = null)
data class ChatSettings(
    val applied: ChatConfiguration,
    val engines: List<ChatEngine>,
    val fixedEngine: Boolean = false,
    val fixedModel: Boolean = false,
    val fixedReasoning: Boolean = false,
    val loading: Boolean = false,
    val error: String? = null,
    val pending: ChatConfiguration? = null,
    val attempt: Long? = null,
) {
    fun allows(value: ChatConfiguration): Boolean {
        if (fixedEngine && applied.engine != value.engine ||
            fixedModel && applied.model != value.model ||
            fixedReasoning && applied.reasoning != value.reasoning) return false
        val model = engines.find { it.id == value.engine }?.models?.find { it.id == value.model } ?: return false
        return if (model.reasoning.isEmpty()) value.reasoning == null else value.reasoning in model.reasoning
    }
}

/** Stable across recompositions. Use the same token in every update for this attempt. */
data class ChatAttempt(val chatId: String, val sequence: Long)
data class ChatTurn(
    val attempt: ChatAttempt,
    val userId: String?,
    val replyId: String,
    val sending: Boolean = false,
    val stopping: Boolean = false,
    val lastRevision: Long = -1,
)

data class ChatSnapshot(
    val chatId: String,
    val messages: List<ChatMessage> = emptyList(),
    val draft: ChatDraft = ChatDraft(),
    val turn: ChatTurn? = null,
    val requests: RequestQueue = RequestQueue(),
    val subagents: List<ChatSubagent> = emptyList(),
    val settings: ChatSettings? = null,
    val capabilities: ChatCapabilities = ChatCapabilities(),
    val disconnected: String? = null,
    val nextSequence: Long = 1,
    val stopError: String? = null,
) {
    val activity: ChatActivity get() = when {
        turn?.stopping == true -> ChatActivity.Stopping
        turn?.sending == true -> ChatActivity.Sending
        requests.pending.isNotEmpty() -> ChatActivity.Waiting
        turn != null -> ChatActivity.Running
        else -> ChatActivity.Idle
    }
    val idle: Boolean get() = activity == ChatActivity.Idle && disconnected == null
    val canSend: Boolean get() = idle && settings?.pending == null && draft.canSend(capabilities)
    val canStop: Boolean get() = turn != null && !turn.stopping && capabilities.stop && disconnected == null
}

/** One-shot effects. A saved snapshot never replays one when a view is recreated. */
sealed interface ChatAction {
    data class Send(val turn: ChatTurn, val content: ChatDraft) : ChatAction
    data class Stop(val attempt: ChatAttempt) : ChatAction
    data class Resume(val turn: ChatTurn, val previousId: String, val retry: Boolean) : ChatAction
    data class Submit(val attempt: ChatAttempt, val answers: List<SubmittedAnswer>) : ChatAction
    data class CheckAnswer(val chatId: String, val key: AnswerKey) : ChatAction
    data class ApplySettings(val attempt: ChatAttempt, val selection: ChatConfiguration) : ChatAction
    data class LoadSettings(val chatId: String) : ChatAction
    data class OpenSubagent(val chatId: String, val id: String) : ChatAction
    data class Completion(val chatId: String, val item: CompletionItem) : ChatAction
    data class RetryAttachment(val chatId: String, val file: ChatFile) : ChatAction
    data class OpenSource(val chatId: String, val id: String) : ChatAction
    data class OpenLink(val url: String) : ChatAction
    data class Reconnect(val chatId: String) : ChatAction
}

/** Rendering failures leave the source available to inspect or edit. */
fun interface DiagramRenderer {
    suspend fun render(language: String, source: String): ImageBitmap
}

/** Optional platform features. File bytes and results are always under the caller's control. */
data class ChatServices(
    val completions: List<CompletionSource> = emptyList(),
    val diagrams: DiagramRenderer? = null,
    val files: ChatFileAccess? = null,
    val htmlPreview: (@Composable (file: ChatFile, modifier: Modifier) -> Unit)? = null,
    val clock: () -> String = { "" },
)
