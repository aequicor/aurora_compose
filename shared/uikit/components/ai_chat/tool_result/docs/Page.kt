package ru.aequicor.uikit.pages.ai_chat.tool_result

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import ru.aequicor.uikit.components.ai_chat.*
import ru.aequicor.uikit.chat.*
import ru.aequicor.uikit.gallery.*
import ru.aequicor.uikit.gallery.motion.rememberExampleValue
import ru.aequicor.uikit.pages.ai_chat.items.tool_output.resultChart
import ru.aequicor.uikit.pages.ai_chat.items.tool_output.sampleSource
import ru.aequicor.uikit.pages.motion.aiChatToolMotion
import ru.aequicor.uikit.tokens.AuroraStrings as S

internal val page = Page(
    addedAt = kotlin.time.Instant.parse("2026-12-31T06:32:39Z"),
    section = aiChat.section,
    group = aiChat,
    title = S.ToolResultTitle,
    codeName = "auroraToolResult",
    description = S.ToolResultDescription,
    searchAliases = S.ToolResultKeywords,
    content = { Example() },
    preview = { Compact() },
    includes = listOf("tool-call", "thinking", "tool-output"),
    related = listOf("agent-chat", "work-history", "streaming-text"),
    spec = Specification(
        anatomy = S.ToolResultAnatomy,
        variants = S.ToolResultVariants,
        states = S.ToolResultStates,
        behavior = S.ToolResultBehavior,
        motion = aiChatToolMotion,
        keyboard = S.ToolResultKeyboard,
        accessibility = S.ToolResultAccessibility,
        sizing = ComponentSizing(S.AiWorkWidth, S.ToolResultHeight, S.AiWorkPadding),
        usage = listOf(
            UsageTopic(S.ToolResultShowTitle, S.ToolResultShowGuide, UsageExamples.ToolResultShowExample),
            UsageTopic(S.ToolResultFormatTitle, S.ToolResultFormatGuide, UsageExamples.ToolResultFormatExample),
        ),
        requirements = listOf(
            WidgetRequirement("TOOL-01", S.ToolResultShowTitle, S.ToolResultShowCheck),
            WidgetRequirement("TOOL-02", S.ToolResultFormatTitle, S.ToolResultFormatCheck),
            WidgetRequirement("TOOL-03", S.ChatToolSlicesTitle, S.ChatToolSlicesRule),
        ),
        api = listOf(
            ApiParameter("event: ToolEvent", S.ToolResultEventApi),
            ApiParameter("expanded: Boolean", S.ToolResultExpandedApi),
            ApiParameter("onExpandedChange: (Boolean) → Unit", S.ApiOnExpandedChange),
            ApiParameter("modifier: Modifier = Modifier", S.ToolResultModifierApi, inOverview = false),
            ApiParameter("services: ChatServices = ChatServices()", S.AiWorkServices, inOverview = false),
            ApiParameter("onAction: (ChatAction) → Unit = {}", S.AiWorkAction, inOverview = false),
        ),
        tokens = listOf(Token.Surface, Token.Border, Token.LabelText, Token.Caption, Token.Gap, Token.Fast, Token.Slow),
    ),
)

internal const val editSample = "@@ -18,2 +18,2 @@\n- val retries = 1\n+ val retries = 3\n" +
    "- active = capture(mode, bounds)\n+ active = capture(mode, bounds, captureInjector)"

@Composable
private fun Compact() {
    val event = ToolEvent("edit", "Settings.kt", WorkStatus.Completed, ToolKind.Edit,
        listOf(ToolContent.Diff(editSample, "Settings.kt")))
    var expanded by remember { mutableStateOf(true) }
    LazyColumn(Modifier.widthIn(max = 310.dp).fillMaxWidth().height(154.dp)) {
        auroraToolResult(event, expanded, { expanded = it })
    }
}

@Composable
private fun Example() {
    var expanded by rememberExampleValue("state", true)
    var custom by rememberExampleValue<String?>("title", null)
    var kind by rememberExampleValue("kind", ToolKind.Edit)
    var status by rememberExampleValue("status", WorkStatus.Completed)
    var hasContent by rememberExampleValue("content", true)
    val target = when (kind) {
        ToolKind.Read -> "shared/uikit/README.md"
        ToolKind.Edit -> "Settings.kt"
        ToolKind.Delete -> "build/reports/checks.txt"
        ToolKind.Move -> "app/Main.kt → src/Main.kt"
        ToolKind.Search -> "ToolContent"
        ToolKind.Execute -> "gradle check"
        ToolKind.Think -> S.ChatDemoReview.text
        ToolKind.Fetch -> "https://example.com/notes"
        ToolKind.SwitchMode -> S.ToolResultModeSample.text
        ToolKind.Other -> S.ChatDemoReportName.text
    }
    val title = custom ?: target
    val note = S.ChatDemoDetails.text
    val summary = S.ChatDemoSummary.text
    val content = if (!hasContent) emptyList() else when (kind) {
        ToolKind.Read -> listOf(ToolContent.Markdown("# Aurora\n\n$summary", path = target))
        ToolKind.Edit -> listOf(ToolContent.Diff(editSample, "src/config/Settings.kt"))
        ToolKind.Delete -> listOf(ToolContent.Text(when (status) {
            WorkStatus.Completed -> S.ToolResultDeleted.text
            WorkStatus.Failed -> S.ToolResultDenied.text
            else -> target
        }))
        ToolKind.Move -> listOf(ToolContent.Text("app/Main.kt\n→ src/Main.kt"))
        ToolKind.Search -> listOf(ToolContent.Code("ChatModel.kt:45    val content: List<ToolContent>\nToolContent.kt:4    sealed class ToolContent"))
        ToolKind.Execute -> listOf(ToolContent.Console(title, when (status) {
            WorkStatus.Failed -> "BUILD FAILED"
            WorkStatus.Completed -> "BUILD SUCCESSFUL"
            WorkStatus.Waiting -> ""
            else -> "> Task :shared:jvmTest"
        }, workingDirectory = "/project", exitCode = when (status) {
            WorkStatus.Failed -> 1
            WorkStatus.Completed -> 0
            else -> null
        }))
        ToolKind.Think -> listOf(ToolContent.Markdown("$note\n\n$summary\n\n${S.ChatDemoNext.text}"))
        ToolKind.Fetch -> listOf(ToolContent.Markdown("[notes.md]($target)\n\n$note"))
        ToolKind.SwitchMode -> listOf(ToolContent.Markdown(when (status) {
            WorkStatus.Completed -> S.ToolResultModeApplied.text
            WorkStatus.Failed -> S.ChatDemoConfigError.text
            WorkStatus.Stopped -> S.ChatDemoStop.text
            else -> S.ChatDemoPending.text
        }))
        ToolKind.Other -> listOf(ToolContent.Markdown(summary), resultChart(), ToolContent.Text(note))
    }
    val event = ToolEvent("example", title, status, kind, content)
    StatePreview(
        expanded, listOf(true to S.Expanded, false to S.Collapsed), { expanded = it },
        properties = {
            PropertyText("title", title) { custom = it }
            PropertyChoice("kind", kind, ToolKind.entries.map { it to it.acp }) { kind = it }
            PropertyChoice("status", status, WorkStatus.entries.map { it to it.name }) { status = it }
            PropertyToggle("content", hasContent) { hasContent = it }
        },
        code = {
            """${event.sampleSource()}
var open by remember { mutableStateOf($expanded) }
LazyColumn(Modifier.height(300.dp)) {
    auroraToolResult(event, expanded = open, onExpandedChange = { open = it })
}"""
        },
    ) {
        key(kind) {
            LazyColumn(Modifier.widthIn(max = 560.dp).fillMaxWidth().height(300.dp).testTag("tool-result-demo")) {
                auroraToolResult(event, expanded = expanded, onExpandedChange = { expanded = it })
            }
        }
    }
}
