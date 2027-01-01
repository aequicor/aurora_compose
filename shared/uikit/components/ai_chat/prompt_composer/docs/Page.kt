package ru.aequicor.uikit.pages.ai_chat.prompt_composer

import ru.aequicor.uikit.components.ai_chat.*
import ru.aequicor.uikit.gallery.*
import androidx.compose.foundation.layout.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import ru.aequicor.uikit.primitives.chatBackdrop
import ru.aequicor.uikit.theme.Aurora
import androidx.compose.ui.unit.dp
import ru.aequicor.uikit.chat.*
import ru.aequicor.uikit.gallery.motion.LocalExampleRevision
import ru.aequicor.uikit.gallery.motion.rememberExampleValue
import ru.aequicor.uikit.tokens.AuroraStrings as S

import ru.aequicor.uikit.pages.motion.aiChatPromptMotion

internal val page = Page(
    addedAt = kotlin.time.Instant.parse("2026-12-31T06:25:24.172372Z"),
    section = aiChat.section,
    group = aiChat,
    stage = Stage.Chat,
    title = S.PromptComposerTitle,
    codeName = "AuroraPromptComposer",
    description = S.PromptComposerDescription,
    searchAliases = S.PromptComposerKeywords,
    content = { Example() },
    includes = listOf("chat-reply", "chat-reference", "chat-attachment", "chat-suggestions"),
    related = listOf("agent-chat", "plain-text-area"),
    preview = {
        Box(Modifier.widthIn(max = 304.dp).fillMaxWidth().height(136.dp), contentAlignment = androidx.compose.ui.Alignment.Center) {
            PromptSendExample()
        }
    },
    spec = Specification(
        anatomy = S.PromptComposerAnatomy,
        variants = S.PromptComposerVariants,
        states = S.PromptComposerStates,
        sizing = ComponentSizing(
            width = S.PromptComposerLayoutWidth,
            height = S.PromptComposerLayoutHeight,
            padding = S.PromptComposerLayoutPadding,
        ),
        behavior = S.PromptComposerBehavior,
        motion = aiChatPromptMotion,
        accessibility = S.PromptComposerAccessibility,
        keyboard = S.PromptComposerKeyboard,
        placement = S.PromptComposerPlacement,
        input = S.PromptComposerInput,
        usage = listOf(
            UsageTopic(S.PromptSendTitle, S.PromptSendGuide, UsageExamples.PromptSendExample),
            UsageTopic(S.PromptCompletionTitle, S.PromptCompletionGuide, UsageExamples.PromptCompletionExample),
            UsageTopic(S.PromptFilesTitle, S.PromptFilesGuide, UsageExamples.PromptFilesExample),
        ),
        requirements = listOf(
            WidgetRequirement("PRM-01", S.PromptComposerRule1, S.PromptComposerBehavior),
            WidgetRequirement("PRM-02", S.PromptComposerRule2, S.PromptComposerKeyboard),
            WidgetRequirement("PRM-03", S.PromptComposerRule3, S.PromptComposerLayoutHeight),
            WidgetRequirement("PRM-04", S.PromptComposerRule4, S.PromptComposerAccessibility),
            WidgetRequirement("PRM-05", S.PromptComposerRule5, S.PromptComposerAnatomy),
            WidgetRequirement("PRM-06", S.PromptComposerRule6, S.PromptComposerInput),
            WidgetRequirement("PRM-07", S.PromptComposerRule7, S.PromptComposerScroll),
            WidgetRequirement("PRM-08", S.PromptComposerRule8, S.PromptComposerCheck8),
            WidgetRequirement("PRM-09", S.PromptComposerRule9, S.PromptComposerCheck9),
            WidgetRequirement("PRM-10", S.PromptComposerRule10, S.PromptComposerCheck10),
            WidgetRequirement("PRM-11", S.PromptComposerRule11, S.PromptComposerCheck11),
            WidgetRequirement("PRM-12", S.PromptComposerRule12, S.PromptComposerCheck12),
            WidgetRequirement("PRM-13", S.ChatReplyPinTitle, S.ChatReplyPlacement),
            WidgetRequirement("PRM-14", S.ChatPromptTrackTitle, S.ChatPromptTrackRule),
        ),
        api = listOf(
            ApiParameter("state: AgentChatState", S.PromptComposerApiState),
            ApiParameter("onAction: (ChatAction) → Unit", S.PromptComposerApiOnAction),
            ApiParameter("modifier: Modifier = Modifier", S.ApiModifier, inOverview = false),
            ApiParameter("services: ChatServices = ChatServices()", S.PromptComposerApiServices),
        ),
        tokens = listOf(Token.Primary, Token.Surface, Token.Body, Token.Caption, Token.Error,
            Token.Gap, Token.Padding, Token.Fast, Token.Spring),
    ),
)

private enum class Scenario(val label: S) {
    Draft(S.Filled), Empty(S.Empty), Working(S.ChatDemoPending), Lines(S.PromptLines),
    Scroll(S.PromptScroll), Markdown(S.ChatDemoMarkdown), Quote(S.PromptQuote), Reply(S.ChatReply),
    Edit(S.ChatEdit), Files(S.ChatFiles), Loading(S.ChatLoading), FileError(S.PromptFileError),
    Plain(S.PromptPlain), Sending(S.ChatSending), Waiting(S.PromptWaiting), Stopping(S.ChatStopping),
    StopError(S.PromptStopError), Offline(S.ChatDemoOff),
}

private fun ChatSnapshot.scenario(): Scenario = when {
    disconnected != null -> Scenario.Offline
    stopError != null -> Scenario.StopError
    activity == ChatActivity.Stopping -> Scenario.Stopping
    activity == ChatActivity.Sending -> Scenario.Sending
    activity == ChatActivity.Waiting -> Scenario.Waiting
    turn != null -> Scenario.Working
    !capabilities.attachments -> Scenario.Plain
    draft.files.any { it.error != null } -> Scenario.FileError
    draft.files.any { it.progress != null } -> Scenario.Loading
    draft.files.isNotEmpty() -> Scenario.Files
    draft.quotes.isNotEmpty() -> Scenario.Quote
    draft.replyTo != null -> Scenario.Reply
    draft.editingId != null -> Scenario.Edit
    draft.text.isEmpty() -> Scenario.Empty
    draft.text.count { it == '\n' } >= 10 -> Scenario.Scroll
    draft.text.startsWith("## ") -> Scenario.Markdown
    '\n' in draft.text -> Scenario.Lines
    else -> Scenario.Draft
}

@Composable
private fun Example() {
    val sample = S.ChatDemoInput.text
    val source = S.ChatDemoSource.text
    val summary = S.ChatDemoSummary.text
    val failure = S.ChatFileError.text
    val stopError = S.PromptStopFailed.text
    val offline = S.ChatDisconnected.text
    val waiting = S.ChatDemoAsk.text
    val access = remember { ChatFileAccess(pick = { listOf(sampleFile()) }) }
    fun create(mode: Scenario): AgentChatState {
        val ref = MessageReference("original", summary, "Alex")
        val file = sampleFile()
        val draft = when (mode) {
            Scenario.Empty, Scenario.Sending, Scenario.Waiting, Scenario.Working, Scenario.Stopping,
            Scenario.StopError -> ChatDraft()
            Scenario.Lines -> ChatDraft("$sample\n$source\n$summary")
            Scenario.Scroll -> ChatDraft((1..16).joinToString("\n") { "$it. $source" })
            Scenario.Markdown -> ChatDraft("## Aurora\n$sample\n$source")
            Scenario.Quote -> ChatDraft().quote(ref).let { it.replace(it.selection, "\n$sample") }
            Scenario.Reply -> ChatDraft(sample, replyTo = ref.copy(text = source))
            Scenario.Edit -> ChatDraft(sample, editingId = "original")
            Scenario.Files -> ChatDraft(sample, files = listOf(file))
            Scenario.Loading -> ChatDraft(files = listOf(file.copy(progress = .65f)))
            Scenario.FileError -> ChatDraft(files = listOf(file.copy(error = failure, retryAllowed = true)))
            else -> ChatDraft(sample)
        }
        val active = mode in listOf(Scenario.Sending, Scenario.Working, Scenario.Waiting, Scenario.Stopping, Scenario.StopError)
        return AgentChatState(ChatSnapshot("demo", draft = draft,
            messages = if (mode == Scenario.Edit) listOf(UserMessage("original", ChatDraft(source))) else emptyList(),
            turn = if (active) ChatTurn(ChatAttempt("demo", 1), null, "reply",
                sending = mode == Scenario.Sending, stopping = mode == Scenario.Stopping) else null,
            requests = if (mode == Scenario.Waiting) RequestQueue(listOf(AgentRequest(RequestKey("demo", "q"),
                listOf(ChatQuestion("q", waiting))))) else RequestQueue(),
            stopError = stopError.takeIf { mode == Scenario.StopError },
            disconnected = offline.takeIf { mode == Scenario.Offline },
            capabilities = ChatCapabilities(attachments = mode != Scenario.Plain),
        ))
    }
    val initial = remember(LocalExampleRevision.current) { create(Scenario.Draft) }
    var state by rememberExampleValue("state", initial)
    var seed by rememberExampleValue("seed", initial.draft)
    val snapshot = state.snapshot
    val draft = snapshot.draft
    val mode = snapshot.scenario()
    fun select(next: Scenario) {
        state = create(next)
        seed = state.draft
    }
    var lastSample by rememberExampleValue("sample", sample)
    LaunchedEffect(sample) {
        if (lastSample != sample && draft == seed && (snapshot.turn == null || snapshot.messages.isEmpty())) {
            val translated = create(mode).snapshot
            state = AgentChatState(translated.copy(capabilities = snapshot.capabilities))
            seed = state.draft
        }
        lastSample = sample
    }
    StatePreview(
        mode, Scenario.entries.map { it to it.label }, ::select,
        properties = {
            val start = draft.text.lastIndexOf(QuoteMarker) + 1
            PropertyText("text", draft.text.drop(start), multiline = true) { text ->
                state.editDraft(draft.replace(androidx.compose.ui.text.TextRange(start, draft.text.length), text))
            }
            PropertyToggle("files", snapshot.capabilities.attachments) {
                state.capabilities(snapshot.capabilities.copy(attachments = it))
            }
            PropertyToggle("stop", snapshot.capabilities.stop) { state.capabilities(snapshot.capabilities.copy(stop = it)) }
        },
        code = { snapshot.exampleCode() },
    ) {
        val wallpaper = rememberPromptWallpaper()
        Box(Modifier.widthIn(max = 560.dp).fillMaxWidth().height(240.dp).clip(Aurora.shapes.large),
            contentAlignment = androidx.compose.ui.Alignment.BottomCenter) {
            Box(Modifier.matchParentSize().then(wallpaper?.source ?: Modifier).chatBackdrop())
            CompositionLocalProvider(LocalPromptWallpaper provides wallpaper) {
                AuroraPromptComposer(state, { action ->
                    when (action) {
                        is ChatAction.Send -> state.delivery(action.turn.attempt)
                        is ChatAction.Stop -> {
                            val reply = requireNotNull(state.snapshot.turn).replyId
                            state.receive(action.attempt, 1, AgentMessage(reply, status = ReplyStatus.Stopped))
                        }
                        is ChatAction.RetryAttachment -> state.attach(action.file.copy(error = null, retryAllowed = false))
                        else -> Unit
                    }
                }, Modifier.padding(Aurora.spacing.medium), services = ChatServices(files = access))
            }
        }
    }
}

private fun sampleFile() = ChatFile("note", "README.md", "text/markdown", "# Aurora".encodeToByteArray())

private fun ChatSnapshot.exampleCode(): String {
    fun MessageReference.code() = """MessageReference("original", ${text.kotlinLiteral()}, "Alex")"""
    val fields = buildList {
        add("text = ${draft.text.kotlinLiteral().replace(QuoteMarker.toString(), "\\uFFFC")}")
        if (draft.quotes.isNotEmpty()) add("quotes = listOf(${draft.quotes.joinToString { it.code() }})")
        draft.replyTo?.let { add("replyTo = ${it.code()}") }
        draft.editingId?.let { add("editingId = ${it.kotlinLiteral()}") }
        if (draft.files.isNotEmpty()) add("files = listOf(" + draft.files.joinToString { file ->
            "sample.copy(name = ${file.name.kotlinLiteral()}, progress = ${file.progress?.let { "${it}f" }}, " +
                "error = ${file.error?.kotlinLiteral()}, retryAllowed = ${file.retryAllowed})"
        } + ")")
    }
    val extra = buildString {
        turn?.let { appendLine("""        turn = ChatTurn(ChatAttempt("demo", 1), null, "reply", sending = ${it.sending}, stopping = ${it.stopping}),""") }
        stopError?.let { appendLine("        stopError = ${it.kotlinLiteral()},") }
        disconnected?.let { appendLine("        disconnected = ${it.kotlinLiteral()},") }
        draft.editingId?.let { appendLine("""        messages = listOf(UserMessage("original", ChatDraft(${messages.first().text.kotlinLiteral()}))),""") }
        requests.pending.firstOrNull()?.let {
            appendLine("""        requests = RequestQueue(listOf(AgentRequest(RequestKey("demo", "q"), listOf(ChatQuestion("q", ${it.questions.first().prompt.kotlinLiteral()}))))),""")
        }
    }
    return """val sample = ChatFile("note", "README.md", "text/markdown", "# Aurora".encodeToByteArray())
val access = ChatFileAccess(pick = { listOf(sample) })
val state = remember {
    AgentChatState(ChatSnapshot("demo",
        draft = ChatDraft(${fields.joinToString()}),
${extra}        capabilities = ChatCapabilities(attachments = ${capabilities.attachments}, stop = ${capabilities.stop}),
    ))
}
AuroraPromptComposer(state, { action ->
    when (action) {
        is ChatAction.Send -> state.delivery(action.turn.attempt)
        is ChatAction.Stop -> {
            val reply = requireNotNull(state.snapshot.turn).replyId
            state.receive(action.attempt, 1, AgentMessage(reply, status = ReplyStatus.Stopped))
        }
        is ChatAction.RetryAttachment -> state.attach(action.file.copy(error = null, retryAllowed = false))
        else -> Unit
    }
}, services = ChatServices(files = access))"""
}
