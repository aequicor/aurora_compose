package ru.aequicor.uikit.pages.motion

import ru.aequicor.uikit.gallery.MotionProfile
import ru.aequicor.uikit.tokens.AuroraStrings

internal val aiChatRequestMotion = MotionProfile(
    title = AuroraStrings.ExpandCollapse,
    description = AuroraStrings.AgentRequestBehavior,
    scenarios = listOf("cascade"),
    usage = "AuroraAgentRequest(queue, onInteraction = onInteraction)",
)

internal val aiChatAttachmentMotion = MotionProfile(
    title = AuroraStrings.ExpandCollapse,
    description = AuroraStrings.ChatAttachmentBehavior,
    scenarios = listOf("cascade"),
    usage = "AuroraChatAttachment(file, onOpen = onOpen, onRetry = onRetry)",
)

internal val aiChatCodeMotion = MotionProfile(
    title = AuroraStrings.ExpandCollapse,
    description = AuroraStrings.ChatCodeBehavior,
    scenarios = listOf("cascade"),
    usage = "AuroraChatCode(source, language = \"diff\", onCopy = copyToClipboard)",
)

internal val aiChatMessageMotion = MotionProfile(
    title = AuroraStrings.ExpandCollapse,
    description = AuroraStrings.ChatMessageBehavior,
    scenarios = listOf("cascade"),
    usage = "AuroraChatMessage(message)",
)

internal val aiChatReferenceMotion = MotionProfile(
    title = AuroraStrings.ExpandCollapse,
    description = AuroraStrings.ChatReferenceBehavior,
    scenarios = listOf("cascade"),
    usage = "AuroraChatReference(reference, expanded = expanded, onExpandedChange = onExpand)",
)

internal val aiChatSuggestionsMotion = MotionProfile(
    title = AuroraStrings.SurfaceTint,
    description = AuroraStrings.ChatSuggestionsBehavior,
    scenarios = listOf("hover"),
    usage = "AuroraChatSuggestions(items, onChoose = onChoose)",
)

internal val aiChatMessageActionsMotion = MotionProfile(
    title = AuroraStrings.Expansion,
    description = AuroraStrings.MessageActionsBehavior,
    scenarios = listOf("open"),
    usage = "AuroraMessageActions(actions)",
)

internal val aiChatReplyMotion = MotionProfile(
    title = AuroraStrings.ExpandCollapse,
    description = AuroraStrings.ChatReplyBehavior,
    scenarios = listOf("hover", "cascade", ru.aequicor.uikit.motion.ReplyJumpScenario),
    usage = "AuroraChatReply(source, onFollow = onOpen, onRemove = onDismiss)",
)

internal val aiChatPromptMotion = MotionProfile(
    title = AuroraStrings.ExpandCollapse,
    description = AuroraStrings.PromptComposerBehavior,
    scenarios = listOf("cascade"),
    usage = "AuroraPromptComposer(state, onAction = onAction)",
)

internal val aiChatToolMotion = MotionProfile(
    title = AuroraStrings.ExpandCollapse,
    description = AuroraStrings.ToolResultBehavior,
    scenarios = listOf("cascade"),
    usage = "auroraToolResult(event, expanded = expanded, onExpandedChange = onExpand)",
)

internal val aiChatHistoryMotion = MotionProfile(
    title = AuroraStrings.ChatHistory,
    description = AuroraStrings.WorkHistoryBehavior,
    scenarios = listOf("cascade", ru.aequicor.uikit.motion.ThinkingCompletionScenario,
        ru.aequicor.uikit.motion.StageHandoffScenario, ru.aequicor.uikit.motion.AnswerHandoffScenario,
        ru.aequicor.uikit.motion.LongAnswerHandoffScenario),
    usage = "AuroraWorkHistory(steps, expanded = expanded, onExpandedChange = onExpand)",
)
