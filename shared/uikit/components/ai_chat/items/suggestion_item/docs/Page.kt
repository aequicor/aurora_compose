package ru.aequicor.uikit.pages.ai_chat.items.suggestion_item

import androidx.compose.foundation.layout.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import ru.aequicor.uikit.chat.*
import ru.aequicor.uikit.components.ai_chat.items.AuroraSuggestionItem
import ru.aequicor.uikit.gallery.*
import ru.aequicor.uikit.gallery.motion.rememberExampleValue
import ru.aequicor.uikit.pages.motion.aiChatSuggestionItemMotion
import ru.aequicor.uikit.tokens.AuroraStrings as S

internal val page = Page(
    addedAt = kotlin.time.Instant.parse("2026-12-31T07:23:37.596122Z"),
    section = aiChatItems.section,
    group = aiChatItems,
    title = S.SuggestionItemTitle,
    codeName = "AuroraSuggestionItem",
    description = S.SuggestionItemDescription,
    searchAliases = S.SuggestionItemKeywords,
    content = { Example() },
    related = listOf("chat-suggestions", "prompt-composer"),
    preview = {
        Box(Modifier.widthIn(max = 288.dp).height(112.dp), contentAlignment = Alignment.Center) {
            SuggestionItemActionExample()
        }
    },
    spec = Specification(
        anatomy = S.SuggestionItemAnatomy,
        variants = S.ChatSuggestionsVariants,
        states = S.SuggestionItemStates,
        behavior = S.SuggestionItemBehavior,
        accessibility = S.SuggestionItemAccessibility,
        keyboard = S.SuggestionItemKeyboard,
        sizing = ComponentSizing(S.SuggestionItemWidth, S.SuggestionItemHeight, S.SuggestionItemPadding),
        motion = aiChatSuggestionItemMotion,
        usage = listOf(
            UsageTopic(S.SuggestionItemActionTitle, S.SuggestionItemActionGuide, UsageExamples.SuggestionItemActionExample),
            UsageTopic(S.SuggestionItemDetailTitle, S.SuggestionItemDetailGuide, UsageExamples.SuggestionItemDetailExample),
        ),
        requirements = listOf(
            WidgetRequirement("SGI-01", S.SuggestionItemActionTitle, S.SuggestionItemBehavior),
            WidgetRequirement("SGI-02", S.SuggestionItemDetailTitle, S.SuggestionItemAccessibility),
            WidgetRequirement("SGI-03", S.SuggestionItemLayout, S.SuggestionItemWidth),
        ),
        api = listOf(
            ApiParameter("item: CompletionItem", S.SuggestionItemApiItem),
            ApiParameter("onChoose: (CompletionItem) → Unit", S.SuggestionItemApiChoose),
            ApiParameter("modifier: Modifier = Modifier", S.ApiModifier, inOverview = false),
            ApiParameter("selected: Boolean = false", S.SuggestionItemApiSelected),
        ),
        tokens = listOf(Token.Primary, Token.LabelText, Token.Caption, Token.Small, Token.Padding, Token.Fast, Token.Slow),
    ),
)

private enum class Kind(val label: S) {
    Command(S.ChatToolCommand), Text(S.ChatPlain), File(S.ChatToolFile), Link(S.SuggestionItemLink),
}

@Composable
private fun Example() {
    var kind by rememberExampleValue("state", Kind.Command)
    var selected by rememberExampleValue("selected", false)
    var heading by rememberExampleValue<String?>("title", null)
    var note by rememberExampleValue<String?>("detail", null)
    val title = heading ?: when (kind) {
        Kind.Command -> "/review"
        Kind.Text -> S.Verify.text
        Kind.File -> "README.md"
        Kind.Link -> "Aurora"
    }
    val group = kind.label.text
    val detail = note ?: group
    val action = when (kind) {
        Kind.Command -> CompletionAction.Custom("review")
        Kind.Text -> CompletionAction.Insert(title)
        Kind.File -> CompletionAction.Attach(ChatFile("doc", "README.md", "text/markdown"))
        Kind.Link -> CompletionAction.Link("https://example.org")
    }
    StatePreview(
        kind, Kind.entries.map { it to it.label }, { kind = it },
        properties = {
            PropertyText("title", title) { heading = it }
            PropertyText("detail", detail) { note = it }
            PropertyToggle("selected", selected) { selected = it }
        },
        code = {
            val code = when (action) {
                is CompletionAction.Custom -> """CompletionAction.Custom(${action.id.kotlinLiteral()})"""
                is CompletionAction.Insert -> """CompletionAction.Insert(${action.text.kotlinLiteral()})"""
                is CompletionAction.Attach -> """CompletionAction.Attach(ChatFile("doc", "README.md", "text/markdown"))"""
                is CompletionAction.Link -> """CompletionAction.Link(${action.url.kotlinLiteral()})"""
            }
            """var selected by remember { mutableStateOf($selected) }
AuroraSuggestionItem(
    item = CompletionItem("sample", ${title.kotlinLiteral()}, ${group.kotlinLiteral()},
        action = $code, detail = ${detail.takeIf { it.isNotEmpty() }?.kotlinLiteral() ?: "null"}),
    onChoose = { selected = !selected },
    selected = selected,
)"""
        },
    ) {
        AuroraSuggestionItem(
            CompletionItem("sample", title, group, action, detail.takeIf { it.isNotEmpty() }),
            onChoose = { selected = !selected },
            modifier = Modifier.widthIn(max = 436.dp),
            selected = selected,
        )
    }
}
