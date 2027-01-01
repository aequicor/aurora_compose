package ru.aequicor.uikit.pages.ai_chat.items.tool_output

import androidx.compose.foundation.layout.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import ru.aequicor.uikit.chat.*
import ru.aequicor.uikit.components.ai_chat.items.AuroraToolOutput
import ru.aequicor.uikit.gallery.*
import ru.aequicor.uikit.motion.smoothContentSize
import ru.aequicor.uikit.theme.Aurora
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
            WidgetRequirement("OUT-03", S.ChatToolCaptionTitle, S.ChatToolCaptionRule),
        ),
        usage = listOf(
            UsageTopic(S.ChatCodeDiffState, S.AiToolOutputVariants, UsageExamples.ToolOutputDiffExample),
            UsageTopic(S.ChatFiles, S.AiToolOutputBehavior, UsageExamples.ToolOutputFileExample),
        ),
    ),
)

private enum class PreviewState(val label: S) {
    Text(S.AiToolOutputText),
    Console(S.ChatToolCommand),
    Markdown(S.AiToolOutputMarkdown),
    Code(S.CodeTab),
    Diff(S.ChatCodeDiffState),
    Image(S.ChatImage),
    File(S.ChatFiles),
    Empty(S.ChatNoData),
}

@Composable
private fun Preview() {
    var mode by rememberExampleValue("state", PreviewState.Text)
    var titleOverride by rememberExampleValue<String?>("title", null)
    var command by rememberExampleValue("command", "gradle check")
    var kind by rememberExampleValue("kind", ToolKind.Other)
    var status by rememberExampleValue("status", WorkStatus.Completed)
    var edits by rememberExampleValue<Map<PreviewState, String>>("content", emptyMap())
    val title = titleOverride ?: S.AiToolOutputSampleTitle.text
    val data = edits[mode] ?: when (mode) {
        PreviewState.Text, PreviewState.Console -> S.AiToolOutputSampleText.text
        PreviewState.Markdown -> "**${S.AiToolOutputSampleText.text}**\n\n[notes.md](https://example.com/notes)"
        PreviewState.Code -> "val retries = 3\nprintln(retries)"
        PreviewState.Diff -> "-val retries = 2\n+val retries = 3"
        else -> ""
    }
    val block = when (mode) {
        PreviewState.Text -> ToolContent.Text(data)
        PreviewState.Markdown -> ToolContent.Markdown(data)
        PreviewState.Code -> ToolContent.Code(data, "kotlin")
        PreviewState.Diff -> ToolContent.Diff(data, "Settings.kt")
        PreviewState.Console -> ToolContent.Console(command, data, exitCode = when (status) {
            WorkStatus.Completed -> 0
            WorkStatus.Failed -> 1
            else -> null
        })
        PreviewState.File -> ToolContent.File(ChatFile("notes", "notes.md", "text/markdown", size = 96))
        PreviewState.Image -> resultChart()
        PreviewState.Empty -> null
    }
    val event = ToolEvent("preview", title, status, kind, listOfNotNull(block))
    StatePreview(mode, PreviewState.entries.map { it to it.label }, { mode = it },
        properties = {
            PropertyText("title", title) { titleOverride = it }
            Column(Modifier.fillMaxWidth().smoothContentSize(), verticalArrangement = Arrangement.spacedBy(Aurora.spacing.small)) {
                if (block is ToolContent.Console) PropertyText("command", command) { command = it }
                if (block != null && block !is ToolContent.File && block !is ToolContent.Image) {
                    PropertyText("content", data, multiline = true) { edits = edits + (mode to it) }
                }
            }
            PropertyChoice("kind", kind, ToolKind.entries.map { it to it.acp }) { kind = it }
            PropertyChoice("status", status, WorkStatus.entries.map { it to it.name }) { status = it }
        },
        code = { event.sampleSource() + "\nAuroraToolOutput(event)" },
    ) {
        Box(Modifier.widthIn(max = 440.dp).fillMaxWidth().heightIn(min = 124.dp)) {
            AuroraToolOutput(event)
        }
    }
}
