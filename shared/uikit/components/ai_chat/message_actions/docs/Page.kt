package ru.aequicor.uikit.pages.ai_chat.message_actions

import androidx.compose.foundation.layout.*
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import ru.aequicor.uikit.components.ai_chat.*
import ru.aequicor.uikit.chat.*
import ru.aequicor.uikit.gallery.*
import ru.aequicor.uikit.gallery.motion.rememberExampleValue
import ru.aequicor.uikit.icons.AuroraIcons
import ru.aequicor.uikit.motion.smoothContentSize
import ru.aequicor.uikit.theme.Aurora
import ru.aequicor.uikit.tokens.AuroraStrings as S

import ru.aequicor.uikit.pages.motion.aiChatMessageActionsMotion

internal val page = Page(
    addedAt = kotlin.time.Instant.parse("2026-12-31T06:24:36.481825Z"),
    section = aiChat.section,
    group = aiChat,
    stage = Stage.Popup,
    title = S.MessageActionsTitle,
    codeName = "AuroraMessageActions",
    description = S.MessageActionsDescription,
    searchAliases = S.MessageActionsKeywords,
    content = { Example() },
    includes = listOf("message-action-item"),
    related = listOf("chat-message", "agent-chat"),
    preview = { Compact() },
    spec = Specification(
        anatomy = S.MessageActionsAnatomy,
        variants = S.MessageActionsVariants,
        states = S.MessageActionsStates,
        sizing = ComponentSizing(
            width = S.MessageActionsLayoutWidth,
            height = S.MessageActionsLayoutHeight,
            padding = S.MessageActionsLayoutPadding,
        ),
        behavior = S.MessageActionsBehavior,
        motion = aiChatMessageActionsMotion,
        accessibility = S.MessageActionsAccessibility,
        keyboard = S.MessageActionsKeyboard,
        usage = listOf(
            UsageTopic(S.MessageActionsToggleTitle, S.MessageActionsToggleGuide, UsageExamples.MessageActionsToggleExample),
            UsageTopic(S.MessageActionsRevokeTitle, S.MessageActionsRevokeGuide, UsageExamples.MessageActionsRevokeExample),
        ),
        placement = S.MessageActionsPlacement,
        requirements = listOf(
            WidgetRequirement("ACT-01", S.MessageActionsRevokeTitle, S.MessageActionsRevokeRule),
            WidgetRequirement("ACT-02", S.MessageActionsChooseTitle, S.MessageActionsChooseRule),
            WidgetRequirement("ACT-03", S.MessageActionsHoverTitle, S.MessageActionsHoverRule),
            WidgetRequirement("ACT-04", S.ChatBadgeReverseTitle, S.ChatBadgeReverseRule),
        ),
        api = listOf(
            ApiParameter("actions: List<MessageAction>", S.MessageActionsApiActions),
            ApiParameter("modifier: Modifier = Modifier", S.ApiModifier, inOverview = false),
            ApiParameter("outgoing: Boolean = false", S.MessageActionsApiOutgoing),
            ApiParameter("title: String = AuroraStrings.ChatMore.text", S.MessageActionsApiTitle),
        ),
        parts = listOf(
            ApiOverload("MessageAction", listOf(
                ApiParameter("text: String", S.MessageActionsApiText),
                ApiParameter("icon: ImageVector? = null", S.MessageActionsApiIcon),
                ApiParameter("destructive: Boolean = false", S.MessageActionsApiDestructive),
                ApiParameter("choose: () → Unit", S.MessageActionsApiChoose),
            )),
        ),
        tokens = listOf(Token.LabelText, Token.Pill, Token.Small, Token.Error, Token.Gap, Token.Menu),
    ),
)

@Composable
private fun Compact() {
    var saved by remember { mutableStateOf(false) }
    Row(Modifier.widthIn(max = 240.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(if (saved) S.MessageActionsSaved.text else S.MessageActionsIdle.text,
            Modifier.weight(1f).smoothContentSize(), style = Aurora.typography.label, color = Aurora.colors.chatInk)
        AuroraMessageActions(listOf(
            MessageAction(if (saved) S.MessageActionsRemove.text else S.Save.text, AuroraIcons.Star, saved) { saved = !saved },
        ), Modifier.testTag("message-actions-card"))
    }
}

@Composable
private fun Example() {
    var saved by rememberExampleValue("state", false)
    var outgoing by rememberExampleValue("outgoing", false)
    var custom by rememberExampleValue<String?>("title", null)
    var icons by rememberExampleValue("icon", true)
    val title = custom?.takeIf { it.isNotBlank() } ?: S.ChatMore.text
    val label = if (saved) S.MessageActionsRemove.text else S.Save.text
    StatePreview(saved, listOf(false to S.MessageActionsIdle, true to S.MessageActionsSaved), { saved = it },
        properties = {
            PropertyText("title", custom ?: title) { custom = it }
            PropertyToggle("outgoing", outgoing) { outgoing = it }
            PropertyToggle("icon", icons) { icons = it }
        },
        code = {
            """var saved by remember { mutableStateOf($saved) }
val label = if (saved) ${S.MessageActionsRemove.text.kotlinLiteral()} else ${S.Save.text.kotlinLiteral()}
Row(Modifier.widthIn(max = 240.dp), verticalAlignment = Alignment.CenterVertically) {
    Text(if (saved) ${S.MessageActionsSaved.text.kotlinLiteral()} else ${S.MessageActionsIdle.text.kotlinLiteral()},
        Modifier.weight(1f).smoothContentSize(), style = Aurora.typography.label, color = Aurora.colors.chatInk)
    AuroraMessageActions(
        actions = listOf(MessageAction(label, ${if (icons) "AuroraIcons.Star" else "null"}, saved) { saved = !saved }),
        outgoing = $outgoing,
        title = ${title.kotlinLiteral()},
    )
}"""
        },
    ) {
        Row(Modifier.widthIn(max = 240.dp).heightIn(min = 64.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(if (saved) S.MessageActionsSaved.text else S.MessageActionsIdle.text,
                Modifier.weight(1f).smoothContentSize(), style = Aurora.typography.label, color = Aurora.colors.chatInk)
            AuroraMessageActions(listOf(
                MessageAction(label, if (icons) AuroraIcons.Star else null, saved) { saved = !saved },
            ), Modifier.testTag("message-actions-demo"), outgoing, title)
        }
    }
}
