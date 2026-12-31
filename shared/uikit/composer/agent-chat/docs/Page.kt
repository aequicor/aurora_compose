package ru.aequicor.uikit.pages.agent_chat

import ru.aequicor.uikit.components.ai_chat.*
import ru.aequicor.uikit.gallery.*
import ru.aequicor.uikit.pages.motion.chatHistory
import ru.aequicor.uikit.tokens.AuroraStrings as S

internal val page = Page(
    section = GallerySection.Composer,
    stage = Stage.Screen,
    title = S.AgentChatTitle,
    codeName = "AuroraAgentChat",
    description = S.AgentChatDescription,
    keywords = "AuroraAgentChat AgentChatState ChatSnapshot Markdown",
    searchAliases = S.AgentChatKeywords,
    content = { AgentChatDemo() },
    includes = listOf(
        "chat-message", "message-actions", "work-history", "prompt-composer", "working-bubble",
        "agent-request", "model-picker", "streaming-text", "chat-attachment",
        "chat-reference", "chat-code",
    ),
    related = listOf("todo-list", "chat-suggestions"),
    preview = { AgentChatPreview() },
    snippet = { exampleCode },
    spec = Specification(
        anatomy = S.AgentChatAnatomy,
        variants = S.AgentChatVariants,
        states = S.AgentChatStates,
        sizing = ComponentSizing(S.AgentChatLayoutWidth, S.AgentChatLayoutHeight, S.AgentChatLayoutPadding),
        behavior = S.AgentChatBehavior,
        accessibility = S.AgentChatAccessibility,
        input = S.AgentChatInput,
        keyboard = S.AgentChatKeyboard,
        placement = S.AgentChatPlacement,
        motion = chatHistory,
        requirements = listOf(
            WidgetRequirement("CHAT-01", S.ChatReqScope, S.ChatReqScopeRule),
            WidgetRequirement("CHAT-02", S.ChatReqLayout, S.ChatReqLayoutRule),
            WidgetRequirement("CHAT-03", S.ChatReqBadge, S.ChatReqBadgeRule),
            WidgetRequirement("CHAT-04", S.ChatReqMenu, S.ChatReqMenuRule),
            WidgetRequirement("CHAT-05", S.ChatReqCollapse, S.ChatReqCollapseRule),
            WidgetRequirement("CHAT-06", S.ChatReqEvents, S.ChatReqEventsRule),
            WidgetRequirement("CHAT-07", S.ChatReqSelection, S.ChatReqSelectionRule),
            WidgetRequirement("CHAT-08", S.ChatReqEditor, S.ChatReqEditorRule),
            WidgetRequirement("CHAT-09", S.ChatReqStream, S.ChatReqStreamRule),
            WidgetRequirement("CHAT-10", S.ChatReqDiagram, S.ChatReqDiagramRule),
            WidgetRequirement("CHAT-11", S.ChatReqCompletion, S.ChatReqCompletionRule),
            WidgetRequirement("CHAT-12", S.ChatReqFiles, S.ChatReqFilesRule),
            WidgetRequirement("CHAT-13", S.ChatReqIslands, S.ChatReqIslandsRule),
            WidgetRequirement("CHAT-14", S.ChatReqPalette, S.ChatReqPaletteRule),
            WidgetRequirement("CHAT-15", S.ChatReqRequests, S.ChatReqRequestsRule),
            WidgetRequirement("CHAT-16", S.ChatReqState, S.ChatReqStateRule),
            WidgetRequirement("CHAT-17", S.ChatReqAccess, S.ChatReqAccessRule),
            WidgetRequirement("CHAT-18", S.ChatReqDocs, S.ChatReqDocsRule),
            WidgetRequirement("CHAT-19", S.ChatReqCatalog, S.ChatReqCatalogRule),
            WidgetRequirement("CHAT-20", S.ChatReqPackages, S.ChatReqPackagesRule),
            WidgetRequirement("CHAT-21", S.ChatReqPicker, S.ChatReqPickerRule),
            WidgetRequirement("CHAT-22", S.ChatReqPickerInput, S.ChatReqPickerInputRule),
            WidgetRequirement("CHAT-23", S.ChatReqItems, S.ChatReqItemsRule),
            WidgetRequirement("CHAT-24", S.ChatReqRail, S.ChatReqRailRule),
            WidgetRequirement("CHAT-25", S.ChatReqThought, S.ChatReqThoughtRule),
            WidgetRequirement("CHAT-26", S.ChatReqRun, S.ChatReqRunRule),
            WidgetRequirement("CHAT-27", S.ChatReqRelease, S.ChatReqReleaseRule),
        ),
        api = listOf(
            ApiParameter("state: AgentChatState", S.AgentChatApiState),
            ApiParameter("onAction: (ChatAction) → Unit", S.AgentChatApiAction),
            ApiParameter("modifier: Modifier = Modifier", S.ApiModifier),
            ApiParameter("services: ChatServices = ChatServices()", S.AgentChatApiServices),
            ApiParameter("backdropColor: Color = Color.Unspecified", S.AgentChatApiBackdrop),
            ApiParameter("header: ChatHeader? = null", S.ChatHeaderHelp),
        ),
        parts = listOf(
            ApiOverload("ChatHeader", listOf(
                ApiParameter("project: String? = null", S.ChatProjectTitle),
                ApiParameter("title: String? = null", S.ChatTitleLabel),
                ApiParameter("contextPercent: Int? = null", S.ChatContextHelp),
                ApiParameter("onRename: ((String) → Unit)? = null", S.ChatRenameHelp),
                ApiParameter("engineSettings: (@Composable (String) → Unit)? = null", S.ChatEngineHelp),
                ApiParameter("mode: ChatAgentMode? = null", S.ChatModeTitle),
            )),
            ApiOverload("ChatAgentMode", listOf(
                ApiParameter("engineId: String", S.ChatEngine),
                ApiParameter("selected: String?", S.ChatModeConfirmed),
                ApiParameter("choices: Map<String, String>", S.ChatModeChoices),
                ApiParameter("onSelect: ((String) → Unit)? = null", S.ChatModeSelect),
                ApiParameter("pending: String? = null", S.ChatModeApplying),
                ApiParameter("error: String? = null", S.ChatStatusError),
                ApiParameter("descriptions: Map<String, String> = emptyMap()", S.ChatModeHints),
            )),
            ApiOverload("ChatSnapshot", listOf(
                ApiParameter("chatId: String", S.ChatSnapshotChatId),
                ApiParameter("messages: List<ChatMessage> = emptyList()", S.ChatSnapshotMessages),
                ApiParameter("draft: ChatDraft = ChatDraft()", S.ChatSnapshotDraft),
                ApiParameter("turn: ChatTurn? = null", S.ChatSnapshotTurn),
                ApiParameter("requests: RequestQueue = RequestQueue()", S.ChatSnapshotRequests),
                ApiParameter("subagents: List<ChatSubagent> = emptyList()", S.ChatSnapshotSubagents),
                ApiParameter("settings: ChatSettings? = null", S.ChatSnapshotSettings),
                ApiParameter("capabilities: ChatCapabilities = ChatCapabilities()", S.ChatSnapshotCapabilities),
                ApiParameter("disconnected: String? = null", S.ChatSnapshotDisconnected),
                ApiParameter("nextSequence: Long = 1", S.ChatSnapshotNextSequence),
                ApiParameter("stopError: String? = null", S.ChatSnapshotStopError),
            )),
            ApiOverload("ChatServices", listOf(
                ApiParameter("completions: List<CompletionSource> = emptyList()", S.ChatServicesCompletions),
                ApiParameter("diagrams: DiagramRenderer? = null", S.ChatServicesDiagrams),
                ApiParameter("files: ChatFileAccess? = null", S.ChatServicesFiles),
                ApiParameter("htmlPreview: (@Composable (file: ChatFile, modifier: Modifier) → Unit)? = null", S.ChatServicesHtmlPreview),
                ApiParameter("clock: () → String = { \"\" }", S.ChatServicesClock),
            )),
            ApiOverload("ChatDraft", listOf(
                ApiParameter("text: String = \"\"", S.ChatDraftText),
                ApiParameter("quotes: List<MessageReference> = emptyList()", S.ChatDraftQuotes),
                ApiParameter("files: List<ChatFile> = emptyList()", S.ChatDraftFiles),
                ApiParameter("replyTo: MessageReference? = null", S.ChatDraftReplyTo),
                ApiParameter("editingId: String? = null", S.ChatDraftEditingId),
                ApiParameter("selection: TextRange = TextRange(text.length)", S.ChatDraftSelection),
            )),
            ApiOverload("CompletionSource", listOf(
                ApiParameter("triggers: Set<Char>", S.ChatProviderTriggers),
                ApiParameter("search: suspend (CompletionQuery) → List<CompletionItem>", S.ChatProviderSearch),
            )),
            ApiOverload("ChatCapabilities", listOf(
                ApiParameter("attachments: Boolean = true", S.ChatAllowAttachments),
                ApiParameter("quotes: Boolean = true", S.ChatAllowQuotes),
                ApiParameter("reply: Boolean = true", S.ChatAllowReply),
                ApiParameter("edit: Boolean = true", S.ChatAllowEdit),
                ApiParameter("attachmentOnly: Boolean = true", S.ChatAllowAttachmentOnly),
                ApiParameter("quoteOnly: Boolean = true", S.ChatAllowQuoteOnly),
                ApiParameter("stop: Boolean = true", S.ChatAllowStop),
                ApiParameter("showTools: Boolean = true", S.ChatAllowShowTools),
                ApiParameter("showSubagents: Boolean = true", S.ChatAllowShowSubagents),
                ApiParameter("imageEditing: Boolean = true", S.ChatAllowImageEditing),
                ApiParameter("allowDeferredReading: Boolean = false", S.ChatAllowDeferredReading),
                ApiParameter("inlineImageBytes: Long? = null", S.ChatAllowInlineImageBytes),
                ApiParameter("maxFileBytes: Long? = null", S.ChatAllowMaxFileBytes),
                ApiParameter("allowedMimeTypes: Set<String> = emptySet()", S.ChatAllowedMimeTypes),
            )),
        ),
        tokens = listOf(Token.Primary, Token.Surface, Token.Body, Token.LabelText, Token.Caption, Token.Border,
            Token.Error, Token.Medium, Token.Large, Token.Gap, Token.Padding, Token.Fast, Token.Slow),
    ),
)

internal const val exampleCode = """val chat = remember { AgentChatState("demo") }
val files = rememberChatFileAccess()
AuroraAgentChat(
    state = chat,
    onAction = { action ->
        if (action is ChatAction.Send) {
            val turn = action.turn
            chat.delivery(turn.attempt)
            chat.receive(turn.attempt, 1, AgentMessage(turn.replyId, action.content.markdown))
        }
    },
    modifier = Modifier.fillMaxSize(),
    services = ChatServices(files = files),
)"""
