package ru.aequicor.uikit.pages.ai_chat.chat_suggestions

import ru.aequicor.uikit.components.ai_chat.*
import ru.aequicor.uikit.gallery.*
import androidx.compose.foundation.layout.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import ru.aequicor.uikit.chat.*
import ru.aequicor.uikit.gallery.motion.rememberExampleValue
import ru.aequicor.uikit.tokens.AuroraStrings as S

import ru.aequicor.uikit.pages.motion.aiChatSuggestionsMotion

internal val page = Page(
    addedAt = kotlin.time.Instant.parse("2026-12-31T06:34:26.677663Z"),
    section = aiChat.section,
    group = aiChat,
    title = S.ChatSuggestionsTitle,
    codeName = "AuroraChatSuggestions",
    description = S.ChatSuggestionsDescription,
    searchAliases = S.ChatSuggestionsKeywords,
    content = { Example() },
    includes = listOf("suggestion-item"),
    related = listOf("prompt-composer", "agent-chat", "message-actions"),
    preview = {
        Box(Modifier.widthIn(max = 280.dp).height(144.dp)) {
            ChatSuggestionChoiceExample()
        }
    },
    spec = Specification(
        anatomy = S.ChatSuggestionsAnatomy,
        variants = S.ChatSuggestionsVariants,
        states = S.ChatSuggestionsStates,
        sizing = ComponentSizing(S.ChatSuggestionsLayoutWidth, S.ChatSuggestionsLayoutHeight, S.ChatSuggestionsLayoutPadding),
        behavior = S.ChatSuggestionsBehavior,
        motion = aiChatSuggestionsMotion,
        accessibility = S.ChatSuggestionsAccessibility,
        keyboard = S.ChatSuggestionsKeyboard,
        placement = S.ChatSuggestionsPlacement,
        usage = listOf(
            UsageTopic(S.ChatSuggestionsChoiceTitle, S.ChatSuggestionsChoiceGuide, UsageExamples.ChatSuggestionChoiceExample),
            UsageTopic(S.ChatSuggestionsRetryTitle, S.ChatSuggestionsRetryGuide, UsageExamples.ChatSuggestionRetryExample),
        ),
        requirements = listOf(
            WidgetRequirement("SUG-01", S.ChatSuggestionsChoiceTitle, S.ChatSuggestionsBehavior),
            WidgetRequirement("SUG-02", S.ChatSuggestionsRetryTitle, S.ChatSuggestionsStates),
            WidgetRequirement("SUG-03", S.ChatSuggestionsNavigation, S.ChatSuggestionsKeyboard),
            WidgetRequirement("SUG-04", S.ChatSuggestionsSize, S.ChatSuggestionsLayoutHeight),
        ),
        api = listOf(
            ApiParameter("items: List<CompletionItem>", S.ChatSuggestionsApiItems),
            ApiParameter("onChoose: (CompletionItem) → Unit", S.ChatSuggestionsApiOnChoose),
            ApiParameter("modifier: Modifier = Modifier", S.ApiModifier, inOverview = false),
            ApiParameter("selectedIndex: Int = 0", S.ChatSuggestionsApiSelectedIndex),
            ApiParameter("loading: Boolean = false", S.ChatSuggestionsApiLoading),
            ApiParameter("failed: Boolean = false", S.ChatSuggestionsApiFailed),
            ApiParameter("onRetry: (() → Unit)? = null", S.ChatSuggestionsApiOnRetry),
        ),
        tokens = listOf(Token.LabelText, Token.Caption, Token.Primary, Token.Menu,
            Token.Error, Token.Gap, Token.Padding, Token.Fast, Token.Spring),
    ),
)

private enum class Scenario(val label: S) {
    Results(S.ChatSuggestions), Loading(S.ChatLoading), Empty(S.ChatNoMatches), Error(S.Error),
}

@Composable
private fun Example() {
    var mode by rememberExampleValue("state", Scenario.Results)
    var index by rememberExampleValue("selectedIndex", 0)
    var title by rememberExampleValue("title", "/review")
    var retry by rememberExampleValue("onRetry", true)
    val commands = S.ChatCommands.text
    val files = S.ChatProjectFiles.text
    val loading = mode == Scenario.Loading
    val failed = mode == Scenario.Error
    val items = if (mode == Scenario.Empty) emptyList() else listOf(
        CompletionItem("review", title, commands, CompletionAction.Custom("review")),
        CompletionItem("diff", "/diff", commands, CompletionAction.Custom("diff")),
        CompletionItem("doc", "README.md", files, CompletionAction.Attach(ChatFile("doc", "README.md", "text/markdown"))),
    )
    StatePreview(
        mode, Scenario.entries.map { it to it.label }, { mode = it },
        properties = {
            PropertyText("title", title) { title = it }
            PropertyChoice("selectedIndex", index, (0..2).map { it to it.toString() }) { index = it }
            PropertyToggle("onRetry", retry) { retry = it }
        },
        code = {
            val data = if (items.isEmpty()) "emptyList<CompletionItem>()" else """listOf(
    CompletionItem("review", ${title.kotlinLiteral()}, ${commands.kotlinLiteral()}, CompletionAction.Custom("review")),
    CompletionItem("diff", "/diff", ${commands.kotlinLiteral()}, CompletionAction.Custom("diff")),
    CompletionItem("doc", "README.md", ${files.kotlinLiteral()}, CompletionAction.Attach(ChatFile("doc", "README.md", "text/markdown"))),
)"""
            """val items = $data
var index by remember { mutableIntStateOf($index) }
var failed by remember { mutableStateOf($failed) }
AuroraChatSuggestions(
    items = items,
    onChoose = { index = items.indexOf(it) },
    selectedIndex = index,
    loading = $loading,
    failed = failed,
    onRetry = ${if (retry) "{ failed = false }" else "null"},
)"""
        },
    ) {
        AuroraChatSuggestions(
            items = items,
            onChoose = { index = items.indexOf(it) },
            selectedIndex = index,
            loading = loading,
            failed = failed,
            onRetry = if (retry) ({ mode = Scenario.Results }) else null,
        )
    }
}
