package ru.aequicor.uikit.pages.ai_chat.chat_code

import androidx.compose.foundation.layout.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import ru.aequicor.uikit.components.ai_chat.*
import ru.aequicor.uikit.gallery.*
import ru.aequicor.uikit.gallery.motion.rememberExampleValue
import ru.aequicor.uikit.tokens.AuroraStrings as S

import ru.aequicor.uikit.pages.ai_chat.tool_result.editSample
import ru.aequicor.uikit.pages.motion.aiChatCodeMotion

internal val page = Page(
    group = aiChat,
    section = aiChat.section,
    stage = Stage.Chat,
    addedAt = kotlin.time.Instant.parse("2026-12-31T06:35:40Z"),
    title = S.ChatCodeTitle,
    codeName = "AuroraChatCode",
    description = S.ChatCodeDescription,
    searchAliases = S.ChatCodeKeywords,
    content = { ChatCodePreview() },
    preview = { DiffChatCodeExample() },
    related = listOf("agent-chat", "tool-result", "chat-reference"),
    spec = Specification(
        anatomy = S.ChatCodeAnatomy,
        variants = S.ChatCodeVariants,
        states = S.ChatCodeStates,
        behavior = S.ChatCodeBehavior,
        motion = aiChatCodeMotion,
        accessibility = S.ChatCodeAccessibility,
        keyboard = S.ChatCodeKeyboard,
        sizing = ComponentSizing(S.ChatCodeWidth, S.ChatCodeHeight, S.ChatCodePadding),
        api = listOf(
            ApiParameter("source: String", S.ChatCodeApiSource),
            ApiParameter("modifier: Modifier = Modifier", S.ApiModifier, inOverview = false),
            ApiParameter("language: String = \"\"", S.ChatCodeApiLanguage),
            ApiParameter("maxHeight: Dp = 280.dp", S.ChatCodeApiHeight),
            ApiParameter("onCopy: (suspend (String) → Unit)? = null", S.ChatCodeApiCopy),
        ),
        overloads = listOf(
            ApiOverload("AuroraChatCode", listOf(
                ApiParameter("source: String", S.ChatCodeApiSource),
                ApiParameter("path: String", S.ChatCodeApiPath),
                ApiParameter("modifier: Modifier = Modifier", S.ApiModifier),
                ApiParameter("language: String = \"\"", S.ChatCodeApiLanguage),
                ApiParameter("maxHeight: Dp = 280.dp", S.ChatCodeApiHeight),
                ApiParameter("onCopy: (suspend (String) → Unit)? = null", S.ChatCodeApiCopy),
            )),
        ),
        tokens = listOf(Token.Inset, Token.Border, Token.Error, Token.Small, Token.Caption, Token.Gap, Token.Spring),
        requirements = listOf(
            WidgetRequirement("CODE-01", S.ChatCodeDiffState, S.ChatCodeDiffRule),
            WidgetRequirement("CODE-02", S.Copy, S.ChatCodeCopyRule),
            WidgetRequirement("CODE-03", S.ChatCodeLongState, S.ChatCodeScrollRule),
            WidgetRequirement("CODE-04", S.ToolResultFormatTitle, S.ToolResultFormatGuide),
        ),
        usage = listOf(
            UsageTopic(S.CodeTab, S.ChatCodeCopyRule, UsageExamples.KotlinChatCodeExample),
            UsageTopic(S.ChatCodeDiffState, S.ChatCodeDiffRule, UsageExamples.DiffChatCodeExample),
        ),
    ),
)

private enum class PreviewState(val label: S) {
    Code(S.CodeTab), Diff(S.ChatCodeDiffState), Long(S.ChatCodeLongState), Empty(S.ChatCodeEmptyState),
}

@Composable
private fun ChatCodePreview() {
    var mode by rememberExampleValue("state", PreviewState.Diff)
    var path by rememberExampleValue("path", "src/config/Settings.kt")
    var height by rememberExampleValue("maxHeight", 160)
    var overrides by rememberExampleValue<Map<PreviewState, String>>("source", emptyMap())
    val code = "val retries = 3\nfun ready(value: Int) = value <= retries\nprintln(ready(1))"
    val data = when (mode) {
        PreviewState.Code -> code
        PreviewState.Diff -> editSample
        PreviewState.Long -> (1..24).joinToString("\n") { "val retryCount$it = listOf(10, 20, 30, 40, 50).sum() * $it" }
        PreviewState.Empty -> ""
    }
    val source = overrides[mode] ?: data
    val language = when (mode) {
        PreviewState.Diff -> "diff"
        PreviewState.Empty -> ""
        else -> "kotlin"
    }
    StatePreview(
        mode, PreviewState.entries.map { it to it.label }, { mode = it },
        properties = {
            PropertyText("path", path) { path = it }
            PropertyText("source", source, multiline = true) { overrides = overrides + (mode to it) }
            PropertyChoice("maxHeight", height, listOf(96, 160, 280).map { it to "$it dp" }) { height = it }
        },
        code = {
            """AuroraChatCode(
    source = ${source.kotlinLiteral()},
    path = ${path.kotlinLiteral()},
    language = ${language.kotlinLiteral()},
    maxHeight = $height.dp,
)"""
        },
    ) {
        Box(Modifier.widthIn(max = 560.dp).fillMaxWidth().heightIn(min = 332.dp)) {
            AuroraChatCode(source, path = path, language = language, maxHeight = height.dp)
        }
    }
}
