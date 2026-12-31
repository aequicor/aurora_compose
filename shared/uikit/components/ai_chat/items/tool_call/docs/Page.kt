package ru.aequicor.uikit.pages.ai_chat.items.tool_call

import androidx.compose.foundation.layout.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import ru.aequicor.uikit.chat.*
import ru.aequicor.uikit.components.ai_chat.items.AuroraToolCall
import ru.aequicor.uikit.gallery.*
import ru.aequicor.uikit.gallery.motion.rememberExampleValue
import ru.aequicor.uikit.pages.motion.aiChatToolCallMotion
import ru.aequicor.uikit.tokens.AuroraStrings as S

internal val page = Page(
    addedAt = kotlin.time.Instant.parse("2026-12-31T07:27:22.816104Z"),
    section = aiChatItems.section,
    group = aiChatItems,
    title = S.ToolCallTitle,
    codeName = "AuroraToolCall",
    description = S.ToolCallDescription,
    searchAliases = S.ToolCallKeywords,
    content = { Example() },
    related = listOf("tool-result", "work-history", "thinking"),
    preview = {
        Box(Modifier.widthIn(max = 296.dp).height(148.dp), contentAlignment = Alignment.Center) {
            ToolCallCompact()
        }
    },
    spec = Specification(
        anatomy = S.ToolCallAnatomy,
        variants = S.ToolCallVariants,
        states = S.ToolResultStates,
        behavior = S.ToolCallBehavior,
        accessibility = S.ToolCallAccessibility,
        keyboard = S.ToolCallKeyboard,
        sizing = ComponentSizing(S.AiWorkWidth, S.ToolCallHeight, S.ToolCallPadding),
        motion = aiChatToolCallMotion,
        usage = listOf(
            UsageTopic(S.ToolCallActionTitle, S.ToolCallActionGuide, UsageExamples.ToolCallActionExample),
            UsageTopic(S.ToolCallDetailTitle, S.ToolCallDetailGuide, UsageExamples.ToolCallDetailExample),
        ),
        requirements = listOf(
            WidgetRequirement("TCL-01", S.ToolCallActionTitle, S.ToolCallBehavior),
            WidgetRequirement("TCL-02", S.ToolCallDetailTitle, S.ToolCallAccessibility),
            WidgetRequirement("TCL-03", S.ToolCallNavigation, S.ToolCallKeyboard),
        ),
        api = listOf(
            ApiParameter("event: ToolEvent", S.ToolCallApiEvent),
            ApiParameter("expanded: Boolean", S.ToolCallApiExpanded),
            ApiParameter("onExpandedChange: (Boolean) → Unit", S.ToolCallApiChange),
            ApiParameter("modifier: Modifier = Modifier", S.ApiModifier, inOverview = false),
            ApiParameter("enabled: Boolean = true", S.ToolCallApiEnabled),
        ),
        tokens = listOf(Token.Surface, Token.LabelText, Token.Caption, Token.Small, Token.Padding, Token.Fast, Token.Slow),
    ),
)

@Composable
private fun ToolCallCompact() {
    var expanded by remember { mutableStateOf(false) }
    AuroraToolCall(ToolEvent("call", "NotesList.tsx", WorkStatus.Completed, tool = ToolKind.Read),
        expanded, { expanded = it })
}

@Composable
private fun Example() {
    var status by rememberExampleValue("state", WorkStatus.Completed)
    var expanded by rememberExampleValue("expanded", false)
    var enabled by rememberExampleValue("enabled", true)
    var kind by rememberExampleValue("tool", ToolKind.Call)
    var custom by rememberExampleValue<String?>("title", null)
    val title = custom ?: S.ChatDemoEvent.text
    StatePreview(
        status,
        listOf(
            WorkStatus.Waiting to S.ChatWaiting,
            WorkStatus.Running to S.ChatToolRunning,
            WorkStatus.Completed to S.ChatDone,
            WorkStatus.Stopped to S.ChatToolStopped,
            WorkStatus.Failed to S.ChatStatusError,
        ),
        { status = it },
        properties = {
            PropertyText("title", title) { custom = it }
            PropertyChoice("tool", kind, ToolKind.entries.map { it to it.name }) { kind = it }
            PropertyToggle("expanded", expanded) { expanded = it }
            PropertyToggle("enabled", enabled) { enabled = it }
        },
        code = {
            """var open by remember { mutableStateOf($expanded) }
AuroraToolCall(
    event = ToolEvent("call", ${title.kotlinLiteral()}, WorkStatus.$status, tool = ToolKind.$kind),
    expanded = open,
    onExpandedChange = { open = it },
    enabled = $enabled,
)"""
        },
    ) {
        Box(Modifier.widthIn(max = 512.dp).fillMaxWidth().heightIn(min = 100.dp), contentAlignment = Alignment.Center) {
            AuroraToolCall(
                event = ToolEvent("call", title, status, tool = kind),
                expanded = expanded,
                onExpandedChange = { expanded = it },
                enabled = enabled,
            )
        }
    }
}
