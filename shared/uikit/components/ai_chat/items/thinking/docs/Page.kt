package ru.aequicor.uikit.pages.ai_chat.items.thinking

import androidx.compose.foundation.layout.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import ru.aequicor.uikit.motion.smoothContentSize
import androidx.compose.ui.unit.dp
import ru.aequicor.uikit.chat.*
import ru.aequicor.uikit.components.ai_chat.items.AuroraThinking
import ru.aequicor.uikit.gallery.*
import ru.aequicor.uikit.gallery.motion.rememberExampleValue
import ru.aequicor.uikit.pages.motion.aiChatThinkingMotion
import ru.aequicor.uikit.tokens.AuroraStrings as S

internal val page = Page(
    addedAt = kotlin.time.Instant.parse("2026-12-31T07:27:22.818624Z"),
    section = aiChatItems.section,
    group = aiChatItems,
    title = S.ThinkingTitle,
    codeName = "AuroraThinking",
    description = S.ThinkingDescription,
    searchAliases = S.ThinkingKeywords,
    content = { Example() },
    includes = listOf("tool-call", "streaming-text"),
    related = listOf("tool-result"),
    preview = {
        Box(Modifier.widthIn(max = 296.dp).height(148.dp), contentAlignment = Alignment.Center) {
            ThinkingCompact()
        }
    },
    spec = Specification(
        anatomy = S.ThinkingAnatomy,
        variants = S.ThinkingVariants,
        states = S.ThinkingStates,
        behavior = S.ThinkingBehavior,
        accessibility = S.ThinkingAccessibility,
        keyboard = S.ThinkingKeyboard,
        sizing = ComponentSizing(S.AiWorkWidth, S.ThinkingHeight, S.ThinkingPadding),
        motion = aiChatThinkingMotion,
        usage = listOf(
            UsageTopic(S.ThinkingActionTitle, S.ThinkingActionGuide, UsageExamples.ThinkingActionExample),
            UsageTopic(S.ThinkingDetailTitle, S.ThinkingDetailGuide, UsageExamples.ThinkingDetailExample),
        ),
        requirements = listOf(
            WidgetRequirement("THK-01", S.ThinkingActionTitle, S.ThinkingBehavior),
            WidgetRequirement("THK-02", S.ThinkingDetailTitle, S.ThinkingAccessibility),
            WidgetRequirement("THK-03", S.ThinkingNavigation, S.ThinkingKeyboard),
        ),
        api = listOf(
            ApiParameter("text: String", S.ThinkingApiText),
            ApiParameter("modifier: Modifier = Modifier", S.ApiModifier, inOverview = false),
            ApiParameter("title: String = \"Thinking\"", S.ThinkingApiTitle),
            ApiParameter("streaming: Boolean = false", S.ThinkingApiStreaming),
            ApiParameter("markdown: Boolean = true", S.ThinkingApiMarkdown),
            ApiParameter("expanded: Boolean? = null", S.AiWorkOpen),
            ApiParameter("onExpandedChange: ((Boolean) → Unit)? = null", S.ThinkingApiChange),
            ApiParameter("services: ChatServices = ChatServices()", S.ThinkingApiServices, inOverview = false),
            ApiParameter("onAction: (ChatAction) → Unit = {}", S.ThinkingApiAction, inOverview = false),
        ),
        tokens = listOf(Token.Surface, Token.LabelText, Token.Caption, Token.Small, Token.Padding, Token.Fast, Token.Slow),
    ),
)

private enum class Scenario(val label: S) {
    Preview(S.Collapsed), Full(S.Expanded), Stream(S.StreamingTextWorking),
}

@Composable
private fun ThinkingCompact() {
    AuroraThinking(S.ThinkingCompactText.text)
}

@Composable
private fun Example() {
    var mode by rememberExampleValue("state", Scenario.Preview)
    var heading by rememberExampleValue<String?>("title", null)
    var body by rememberExampleValue<String?>("text", null)
    var markdown by rememberExampleValue("markdown", true)
    val title = heading ?: "Thinking"
    val text = body ?: S.ThinkingDemoPlan.text
    val expanded = mode == Scenario.Full
    val streaming = mode == Scenario.Stream
    StatePreview(
        mode, Scenario.entries.map { it to it.label }, { mode = it },
        properties = {
            PropertyText("title", title) { heading = it }
            PropertyText("text", text, multiline = true) { body = it }
            PropertyToggle("markdown", markdown) { markdown = it }
            PropertyToggle("streaming", streaming) {
                mode = if (it) Scenario.Stream else Scenario.Preview
            }
        },
        code = {
            """var open by remember { mutableStateOf($expanded) }
AuroraThinking(
    text = ${text.kotlinLiteral()},
    title = ${title.kotlinLiteral()},
    streaming = $streaming,
    markdown = $markdown,
    expanded = open,
    onExpandedChange = { open = it },
)"""
        },
    ) {
        Box(Modifier.widthIn(max = 512.dp).fillMaxWidth().smoothContentSize().heightIn(min = 192.dp)) {
            AuroraThinking(
                text = text,
                title = title,
                streaming = streaming,
                markdown = markdown,
                expanded = expanded,
                onExpandedChange = { mode = if (it) Scenario.Full else Scenario.Preview },
            )
        }
    }
}
