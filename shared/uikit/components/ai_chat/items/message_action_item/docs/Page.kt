package ru.aequicor.uikit.pages.ai_chat.items.message_action_item

import androidx.compose.foundation.layout.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import ru.aequicor.uikit.components.ai_chat.MessageAction
import ru.aequicor.uikit.components.ai_chat.items.AuroraMessageActionItem
import ru.aequicor.uikit.gallery.*
import ru.aequicor.uikit.gallery.motion.rememberExampleValue
import ru.aequicor.uikit.pages.motion.aiChatMessageActionItemMotion
import ru.aequicor.uikit.tokens.AuroraStrings as S

internal val page = Page(
    section = aiChatItems.section,
    group = aiChatItems,
    stage = Stage.Component,
    addedAt = kotlin.time.Instant.parse("2026-12-31T07:18:19Z"),
    title = S.AiMessageActionItemTitle,
    codeName = "AuroraMessageActionItem",
    description = S.AiMessageActionItemDescription,
    searchAliases = S.AiMessageActionItemKeywords,
    content = { Preview() },
    preview = { MessageActionItemExample() },
    related = listOf("message-actions"),
    spec = Specification(
        anatomy = S.AiMessageActionItemAnatomy,
        variants = S.AiMessageActionItemVariants,
        states = S.AiMessageActionItemStates,
        behavior = S.AiMessageActionItemBehavior,
        accessibility = S.AiMessageActionItemAccessibility,
        keyboard = S.AiMessageActionItemKeyboard,
        sizing = ComponentSizing(S.AiMessageActionItemWidth, S.AiMessageActionItemHeight, S.AiMessageActionItemPadding),
        motion = aiChatMessageActionItemMotion,
        api = listOf(
            ApiParameter("action: MessageAction", S.AiMessageActionItemApiAction),
            ApiParameter("modifier: Modifier = Modifier", S.ApiModifier, inOverview = false),
            ApiParameter("message: Boolean = true", S.AiMessageActionItemApiMessage),
            ApiParameter("keyboardActive: Boolean = false", S.AiMessageActionItemApiKeyboardActive),
            ApiParameter("surface: Color = Aurora.colors.chatBadge", S.AiMessageActionItemApiSurface),
            ApiParameter("onChoose: () → Unit = action.choose", S.ApiOnClick),
        ),
        tokens = listOf(Token.LabelText, Token.Text, Token.Inset, Token.Small, Token.Gap),
        requirements = listOf(
            WidgetRequirement("MAI-01", S.AiMessageActionItemTitle, S.AiMessageActionItemBehavior),
            WidgetRequirement("MAI-02", S.AiMessageActionItemAlternative, S.AiMessageActionItemAccessibility),
        ),
        usage = listOf(
            UsageTopic(S.AiMessageActionItemTitle, S.AiMessageActionItemBehavior, UsageExamples.MessageActionItemExample),
            UsageTopic(S.AiMessageActionItemAlternative, S.AiMessageActionItemVariants, UsageExamples.MessageActionItemAlternativeExample),
        ),
    ),
)

@Composable
private fun Preview() {
    var selected by rememberExampleValue("state", false)
    var message by rememberExampleValue("message", true)
    var edited by rememberExampleValue<String?>("label", null)
    val label = edited ?: S.AiMessageActionItemSample.text
    StatePreview(
        selected, listOf(false to S.AiMessageActionItemDefault, true to S.AiMessageActionItemAlternative), { selected = it },
        properties = {
            PropertyText("label", label) { edited = it }
            PropertyToggle("message", message) { message = it }
        },
        code = {
            """var selected by remember { mutableStateOf($selected) }
AuroraMessageActionItem(action = MessageAction(${label.kotlinLiteral()}, destructive = selected, choose = { selected = !selected }), message = $message)"""
        },
    ) {
        Box(Modifier.widthIn(max = 320.dp).fillMaxWidth().heightIn(min = 56.dp)) {
            AuroraMessageActionItem(action = MessageAction(label, destructive = selected, choose = { selected = !selected }), message = message)
        }
    }
}
