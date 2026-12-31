package ru.aequicor.uikit.pages.motion

import ru.aequicor.uikit.gallery.MotionProfile
import ru.aequicor.uikit.tokens.AuroraStrings as S

internal val aiChatRequestOptionMotion = MotionProfile(
    title = S.Press,
    description = S.AiRequestOptionMotion,
    scenarios = listOf("hover", "press"),
    usage = "AuroraRequestOption(label, selected, onSelect = { selected = true })",
)

internal val aiChatSuggestionItemMotion = MotionProfile(
    title = S.Press,
    description = S.SuggestionItemMotion,
    scenarios = listOf("hover", "press"),
    usage = "AuroraSuggestionItem(command, onChoose = { selected = true }, selected = selected)",
)

internal val aiChatTodoItemMotion = MotionProfile(
    title = S.Strikethrough,
    description = S.TodoItemBehavior,
    scenarios = listOf("complete", "hover"),
    usage = "AuroraTodoItem(item) { item = it.copy(status = TodoStatus.Completed) }",
)

internal val aiChatModelOptionMotion = MotionProfile(
    title = S.SurfaceTint,
    description = S.HoverMotion,
    scenarios = listOf("hover"),
    usage = "AuroraModelOption(name, selected = false, onChoose = onChoose)",
)

internal val aiChatMessageActionItemMotion = MotionProfile(
    title = S.SurfaceTint,
    description = S.AiMessageActionItemMotion,
    scenarios = listOf("hover"),
    usage = "AuroraMessageActionItem(action, message = false)",
)

internal val aiChatThinkingMotion = MotionProfile(
    title = S.ThinkingTitle,
    description = S.ThinkingBehavior,
    scenarios = listOf("cascade", ru.aequicor.uikit.motion.ThinkingCompletionScenario),
    usage = "AuroraThinking(text, expanded = expanded, onExpandedChange = { expanded = it })",
)

internal val aiChatToolCallMotion = MotionProfile(
    title = S.ChatToolMotion,
    description = S.ToolCallActionGuide,
    scenarios = listOf("chat-tool"),
    usage = "AuroraToolCall(event, expanded, onExpandedChange = { expanded = it })",
)

internal val aiChatToolOutputMotion = MotionProfile(
    title = S.StreamingTextMotion,
    description = S.AiToolOutputStates,
    scenarios = listOf("streaming-text"),
    usage = "AuroraToolOutput(event.copy(status = WorkStatus.Running, content = listOf(ToolContent.Markdown(text))))",
)

internal val aiChatWorkStepMotion = MotionProfile(
    title = S.ExpandCollapse,
    description = S.WorkStepBehavior,
    scenarios = listOf("cascade"),
    usage = "AuroraWorkStep(step, expanded = open, onExpandedChange = { open = it })",
)

internal val aiChatModelPickerMotion = MotionProfile(
    title = S.ChatLoading,
    description = S.ModelPickerLoadingMotion,
    scenarios = listOf("open"),
    usage = "AuroraModelPicker(settings.copy(loading = loading), onApply = onApply)",
)
