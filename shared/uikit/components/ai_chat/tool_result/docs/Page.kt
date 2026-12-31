package ru.aequicor.uikit.pages.ai_chat.tool_result

import androidx.compose.foundation.layout.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import ru.aequicor.uikit.components.ai_chat.*
import ru.aequicor.uikit.chat.*
import ru.aequicor.uikit.gallery.*
import ru.aequicor.uikit.gallery.motion.rememberExampleValue
import ru.aequicor.uikit.motion.smoothContentSize
import ru.aequicor.uikit.tokens.AuroraStrings as S

import ru.aequicor.uikit.pages.motion.aiChatToolMotion

internal val page = Page(
    addedAt = kotlin.time.Instant.parse("2026-12-31T06:32:39Z"),
    section = aiChat.section,
    group = aiChat,
    title = S.ToolResultTitle,
    codeName = "AuroraToolResult",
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
        ),
        api = listOf(
            ApiParameter("event: ToolEvent", S.ToolResultEventApi),
            ApiParameter("modifier: Modifier = Modifier", S.ApiModifier, inOverview = false),
            ApiParameter("expanded: Boolean? = null", S.AiWorkOpen),
            ApiParameter("onExpandedChange: ((Boolean) → Unit)? = null", S.ApiOnExpandedChange),
            ApiParameter("services: ChatServices = ChatServices()", S.AiWorkServices, inOverview = false),
            ApiParameter("onAction: (ChatAction) → Unit = {}", S.AiWorkAction, inOverview = false),
        ),
        tokens = listOf(Token.Surface, Token.Border, Token.LabelText, Token.Caption, Token.Gap, Token.Fast, Token.Slow),
    ),
)

private const val changes = "- val retries = 1\n+ val retries = 3"

@Composable
private fun Compact() {
    val event = ToolEvent("edit", "Settings.kt", WorkStatus.Completed, changes, OutputKind.Diff, tool = ToolKind.Edit)
    Box(Modifier.widthIn(max = 310.dp).fillMaxWidth().height(154.dp)) {
        AuroraToolResult(event, expanded = true)
    }
}

@Composable
private fun Example() {
    var expanded by rememberExampleValue("state", true)
    var custom by rememberExampleValue<String?>("title", null)
    var kind by rememberExampleValue("kind", OutputKind.Diff)
    var failed by rememberExampleValue("failed", false)
    val title = custom ?: "Settings.kt"
    val status = if (failed) WorkStatus.Failed else WorkStatus.Completed
    val text = when (kind) {
        OutputKind.Text -> S.ChatDemoDetails.text
        OutputKind.Code -> "val retries = 3"
        OutputKind.Diff -> changes
        OutputKind.Markdown -> S.ChatDemoSummary.text
    }
    val event = ToolEvent("edit", title, status, text, kind, tool = ToolKind.Edit)
    StatePreview(
        expanded, listOf(true to S.Expanded, false to S.Collapsed), { expanded = it },
        properties = {
            PropertyText("title", title) { custom = it }
            PropertyChoice("kind", kind, OutputKind.entries.map { it to it.name }) { kind = it }
            PropertyToggle("failed", failed) { failed = it }
        },
        code = {
            """var open by remember { mutableStateOf($expanded) }
AuroraToolResult(
    event = ToolEvent(
        id = "edit",
        title = ${title.kotlinLiteral()},
        status = WorkStatus.$status,
        details = ${text.kotlinLiteral()},
        kind = OutputKind.$kind,
        tool = ToolKind.Edit,
    ),
    expanded = open,
    onExpandedChange = { open = it },
)"""
        },
    ) {
        Box(Modifier.widthIn(max = 560.dp).fillMaxWidth().smoothContentSize().heightIn(min = 196.dp)) {
            AuroraToolResult(event, Modifier.testTag("tool-result-demo"), expanded, { expanded = it })
        }
    }
}
