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
            WidgetRequirement("TCL-04", S.ChatToolTitleWidthTitle, S.ChatToolTitleWidthRule),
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
    AuroraToolCall(ToolEvent("call", "NotesList.tsx", WorkStatus.Completed, kind = ToolKind.Read),
        expanded, { expanded = it })
}

@Composable
private fun Example() {
    var status by rememberExampleValue("state", WorkStatus.Completed)
    var expanded by rememberExampleValue("expanded", false)
    var enabled by rememberExampleValue("enabled", true)
    var kind by rememberExampleValue("kind", ToolKind.Other)
    var custom by rememberExampleValue<String?>("title", null)
    val sample = when (kind) {
        ToolKind.Read -> "NotesList.tsx"
        ToolKind.Edit -> "Settings.kt"
        ToolKind.Delete -> "${S.ChatToolDelete.text} · cache.tmp"
        ToolKind.Move -> "old.kt → new.kt"
        ToolKind.Search -> "ToolContent"
        ToolKind.Execute -> "gradle check"
        ToolKind.Think -> S.ChatToolReason.text
        ToolKind.Fetch -> "https://example.com/notes"
        ToolKind.SwitchMode -> S.ToolResultModeSample.text
        ToolKind.Other -> S.ChatDemoEvent.text
    }
    val title = if (kind == ToolKind.Think) sample else custom ?: sample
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
            PropertyChoice("kind", kind, ToolKind.entries.map { it to it.acp }) { kind = it }
            PropertyToggle("expanded", expanded) { expanded = it }
            PropertyToggle("enabled", enabled) { enabled = it }
            if (kind != ToolKind.Think) PropertyText("title", title) { custom = it }
        },
        code = {
            """var open by remember { mutableStateOf($expanded) }
AuroraToolCall(
    event = ToolEvent("call", ${title.kotlinLiteral()}, WorkStatus.$status, kind = ToolKind.$kind),
    expanded = open,
    onExpandedChange = { open = it },
    enabled = $enabled,
)"""
        },
    ) {
        Box(Modifier.widthIn(max = 512.dp).fillMaxWidth().heightIn(min = 100.dp), contentAlignment = Alignment.Center) {
            AuroraToolCall(
                event = ToolEvent("call", title, status, kind = kind),
                expanded = expanded,
                onExpandedChange = { expanded = it },
                enabled = enabled,
            )
        }
    }
}
