package ru.aequicor.uikit.pages.ai_chat.items.tool_output

import androidx.compose.foundation.layout.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import ru.aequicor.uikit.chat.*
import ru.aequicor.uikit.components.ai_chat.items.AuroraToolOutput
import ru.aequicor.uikit.gallery.*
import ru.aequicor.uikit.gallery.motion.rememberExampleValue
import ru.aequicor.uikit.pages.motion.aiChatToolOutputMotion
import ru.aequicor.uikit.tokens.AuroraStrings as S

internal val page = Page(
    section = aiChatItems.section,
    group = aiChatItems,
    stage = Stage.Component,
    addedAt = kotlin.time.Instant.parse("2026-12-31T07:22:52Z"),
    title = S.AiToolOutputTitle,
    codeName = "AuroraToolOutput",
    description = S.AiToolOutputDescription,
    searchAliases = S.AiToolOutputKeywords,
    content = { Preview() },
    preview = { ToolOutputDiffExample() },
    includes = listOf("chat-code", "chat-attachment", "streaming-text"),
    related = listOf("tool-result"),
    spec = Specification(
        anatomy = S.AiToolOutputAnatomy,
        variants = S.AiToolOutputVariants,
        states = S.AiToolOutputStates,
        behavior = S.AiToolOutputBehavior,
        accessibility = S.AiToolOutputAccessibility,
        keyboard = S.AiToolOutputKeyboard,
        sizing = ComponentSizing(S.AiToolOutputWidth, S.AiToolOutputHeight, S.AiToolOutputPadding),
        motion = aiChatToolOutputMotion,
        api = listOf(
            ApiParameter("event: ToolEvent", S.AiToolOutputApiEvent),
            ApiParameter("modifier: Modifier = Modifier", S.ApiModifier, inOverview = false),
            ApiParameter("services: ChatServices = ChatServices()", S.AiToolOutputApiServices),
            ApiParameter("onAction: (ChatAction) → Unit = {}", S.AiToolOutputApiAction),
        ),
        tokens = listOf(Token.Inset, Token.Caption, Token.LabelText, Token.Border, Token.Small, Token.Gap),
        requirements = listOf(
            WidgetRequirement("OUT-01", S.AiToolOutputFormats, S.AiToolOutputVariants),
            WidgetRequirement("OUT-02", S.Copy, S.AiToolOutputBehavior),
        ),
        usage = listOf(
            UsageTopic(S.ChatCodeDiffState, S.AiToolOutputVariants, UsageExamples.ToolOutputDiffExample),
            UsageTopic(S.ChatFiles, S.AiToolOutputBehavior, UsageExamples.ToolOutputFileExample),
        ),
    ),
)

private enum class PreviewState(val label: S, val kind: OutputKind) {
    Text(S.AiToolOutputText, OutputKind.Text),
    Markdown(S.AiToolOutputMarkdown, OutputKind.Markdown),
    Code(S.CodeTab, OutputKind.Code),
    Diff(S.ChatCodeDiffState, OutputKind.Diff),
    File(S.ChatFiles, OutputKind.Text),
    Empty(S.ChatNoData, OutputKind.Text),
}

@Composable
private fun Preview() {
    var mode by rememberExampleValue("state", PreviewState.Text)
    var titleOverride by rememberExampleValue<String?>("title", null)
    var command by rememberExampleValue("command", "")
    var tool by rememberExampleValue("tool", ToolKind.Call)
    var status by rememberExampleValue("status", WorkStatus.Completed)
    var edits by rememberExampleValue<Map<PreviewState, String>>("details", emptyMap())
    val title = titleOverride ?: S.AiToolOutputSampleTitle.text
    val data = edits[mode] ?: when (mode) {
        PreviewState.Text -> S.AiToolOutputSampleText.text
        PreviewState.Markdown -> "**${S.AiToolOutputSampleText.text}**\n\n[notes.md](https://example.com/notes)"
        PreviewState.Code -> "val retries = 3\nprintln(retries)"
        PreviewState.Diff -> "-val retries = 2\n+val retries = 3"
        PreviewState.File, PreviewState.Empty -> ""
    }
    val files = if (mode == PreviewState.File) listOf(ChatFile("notes", "notes.md", "text/markdown", size = 96)) else emptyList()
    val event = ToolEvent("preview", title, status, data, mode.kind,
        command = command.takeIf { it.isNotBlank() }, files = files, tool = tool)
    StatePreview(mode, PreviewState.entries.map { it to it.label }, { mode = it },
        properties = {
            PropertyText("title", title) { titleOverride = it }
            PropertyText("details", data, multiline = true) { edits = edits + (mode to it) }
            PropertyText("command", command) { command = it }
            PropertyChoice("tool", tool, ToolKind.entries.map { it to it.name }) { tool = it }
            PropertyChoice("status", status, WorkStatus.entries.map { it to it.name }) { status = it }
        },
        code = {
            val fileCode = if (files.isEmpty()) "emptyList()" else """listOf(ChatFile("notes", "notes.md", "text/markdown", size = 96))"""
            """AuroraToolOutput(
    event = ToolEvent(
        id = "preview",
        title = ${title.kotlinLiteral()},
        status = WorkStatus.$status,
        details = ${data.kotlinLiteral()},
        kind = OutputKind.${mode.kind.name},
        command = ${event.command?.kotlinLiteral() ?: "null"},
        files = $fileCode,
        tool = ToolKind.$tool,
    ),
)"""
        },
    ) {
        Box(Modifier.widthIn(max = 440.dp).fillMaxWidth().heightIn(min = 124.dp)) {
            AuroraToolOutput(event)
        }
    }
}
