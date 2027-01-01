package ru.aequicor.uikit.pages.ai_chat.items.thinking

import androidx.compose.foundation.layout.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import ru.aequicor.uikit.components.ai_chat.items.AuroraThinking
import ru.aequicor.uikit.gallery.*
import ru.aequicor.uikit.gallery.motion.LocalPlayback
import ru.aequicor.uikit.gallery.motion.rememberExampleValue
import ru.aequicor.uikit.motion.ThinkingCompletionScenario
import ru.aequicor.uikit.motion.replayStream
import ru.aequicor.uikit.motion.streamReduced
import ru.aequicor.uikit.motion.thinkingTail
import ru.aequicor.uikit.motion.workPreviewSize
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
    includes = listOf("tool-call"),
    related = listOf("tool-result", "streaming-text"),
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
            WidgetRequirement("THK-04", S.ChatThinkingHandoffTitle, S.ChatThinkingHandoffRule),
        ),
        api = listOf(
            ApiParameter("text: String", S.ThinkingApiText),
            ApiParameter("modifier: Modifier = Modifier", S.ApiModifier, inOverview = false),
            ApiParameter("title: String = S.ChatToolReason.text", S.ThinkingApiTitle),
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
    val title = heading ?: S.ChatToolReason.text
    val text = body ?: S.ThinkingDemoPlan.text
    val inspected = LocalPlayback.current?.frame
    val completion = inspected?.takeIf { it.scenario == ThinkingCompletionScenario }
    val shown = when {
        completion == null -> mode
        completion.thinkingTail == 1f -> Scenario.Stream
        else -> Scenario.Preview
    }
    val streaming = shown == Scenario.Stream
    var liveOpen by rememberExampleValue("streamOpen", false)
    inspected?.takeIf { it.scenario == "cascade" }?.let { frame ->
        SideEffect {
            val open = frame.progress >= .5f
            if (streaming) liveOpen = open else mode = if (open) Scenario.Full else Scenario.Preview
        }
    }
    val expanded = completion == null && (if (streaming) liveOpen else mode == Scenario.Full)
    var prefix by remember(text, streaming) { mutableStateOf("") }
    val reduced = streamReduced()
    LaunchedEffect(text, streaming, reduced, completion != null) {
        if (streaming && completion == null) {
            if (!reduced) replayStream(text) { prefix = it }
            mode = if (liveOpen) Scenario.Full else Scenario.Preview
        }
    }
    val displayed = if (streaming && !reduced && completion == null) prefix else text
    StatePreview(
        shown, Scenario.entries.map { it to it.label }, { mode = it; liveOpen = false },
        properties = {
            PropertyText("title", title) { heading = it }
            PropertyText("text", text, multiline = true) { body = it }
            PropertyToggle("markdown", markdown) { markdown = it }
            PropertyToggle("streaming", streaming) {
                mode = if (it) Scenario.Stream else if (liveOpen) Scenario.Full else Scenario.Preview
            }
        },
        code = {
            """var open by remember { mutableStateOf($expanded) }
AuroraThinking(
    text = ${displayed.kotlinLiteral()},
    title = ${title.kotlinLiteral()},
    streaming = $streaming,
    markdown = $markdown,
    expanded = open,
    onExpandedChange = { open = it },
)"""
        },
    ) {
        Box(Modifier.widthIn(max = 512.dp).fillMaxWidth().workPreviewSize().heightIn(min = 272.dp)) {
            AuroraThinking(
                text = displayed,
                title = title,
                streaming = streaming,
                markdown = markdown,
                expanded = expanded,
                onExpandedChange = {
                    if (streaming) liveOpen = it else mode = if (it) Scenario.Full else Scenario.Preview
                },
            )
        }
    }
}
