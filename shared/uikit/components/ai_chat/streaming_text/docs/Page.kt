package ru.aequicor.uikit.pages.ai_chat.streaming_text

import androidx.compose.foundation.layout.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import ru.aequicor.uikit.components.ai_chat.*
import ru.aequicor.uikit.components.*
import ru.aequicor.uikit.gallery.*
import ru.aequicor.uikit.gallery.motion.LocalExampleRevision
import ru.aequicor.uikit.gallery.motion.LocalPlayback
import ru.aequicor.uikit.gallery.motion.rememberExampleValue
import ru.aequicor.uikit.icons.AuroraIcons
import ru.aequicor.uikit.motion.LocalMotionFrame
import ru.aequicor.uikit.motion.replayStream
import ru.aequicor.uikit.motion.smoothContentSize
import ru.aequicor.uikit.motion.streamReduced
import ru.aequicor.uikit.pages.motion.streamingTextMotion
import ru.aequicor.uikit.tokens.AuroraStrings as S

internal val page = Page(
    addedAt = kotlin.time.Instant.parse("2026-12-30T15:30:26.040332Z"),
    section = aiChat.section,
    group = aiChat,
    title = S.StreamingTextTitle,
    codeName = "AuroraStreamingText",
    description = S.StreamingTextDescription,
    searchAliases = S.StreamingTextKeywords,
    content = { Example() },
    includes = listOf("thinking"),
    related = listOf("work-history", "agent-chat"),
    preview = {
        // The caption and neighbouring tiles must not move when the summary is clicked.
        Box(Modifier.widthIn(max = 296.dp).height(144.dp)) {
            AuroraStreamingText(
                S.StreamingTextDemoA.text + "\n" + S.StreamingTextDemoB.text,
                streaming = false,
            )
        }
    },
    spec = Specification(
        anatomy = S.StreamingTextAnatomy,
        variants = S.StreamingTextVariants,
        states = S.StreamingTextStates,
        sizing = ComponentSizing(
            width = S.StreamingTextLayoutWidth,
            height = S.StreamingTextLayoutHeight,
            padding = S.StreamingTextLayoutPadding,
        ),
        usage = listOf(
            UsageTopic(S.ChatHistory, S.StreamingHistoryGuide, UsageExamples.StreamingHistoryExample),
            UsageTopic(S.StreamingTextFormatTitle, S.StreamingTextFormatGuide, UsageExamples.StreamingMarkupExample),
            UsageTopic(S.StreamingTextControlTitle, S.StreamingTextControlGuide, UsageExamples.StreamingDisclosureExample),
        ),
        behavior = S.StreamingTextBehavior,
        accessibility = S.StreamingTextAccessibility,
        keyboard = S.StreamingTextKeyboard,
        motion = streamingTextMotion,
        requirements = listOf(
            WidgetRequirement("STREAM-01", S.StreamingTextFormatTitle, S.StreamResponseExpectation),
            WidgetRequirement("STREAM-02", S.StreamingTextControlTitle, S.StreamDisclosureExpectation),
        ),
        api = listOf(
            ApiParameter("text: String", S.StreamingTextApiParameter),
            ApiParameter("streaming: Boolean", S.StreamingTextApiStreaming),
            ApiParameter("modifier: Modifier = Modifier", S.ApiModifier, inOverview = false),
            ApiParameter("presentation: StreamingTextPresentation = StreamingTextPresentation.Activity", S.StreamingTextApiMode),
            ApiParameter("markdown: Boolean = true", S.StreamingTextApiMarkdown),
            ApiParameter("maxHeight: Dp = 208.dp", S.StreamingTextApiHeight),
            ApiParameter("reserveHeight: Boolean = true", S.StreamingTextApiReserve),
            ApiParameter("duration: Duration = Duration.ZERO", S.StreamingTextApiDuration),
            ApiParameter("collapseOnComplete: Boolean = true", S.StreamingTextApiCollapse),
            ApiParameter("expanded: Boolean? = null", S.StreamingTextApiExpanded),
            ApiParameter("onExpandedChange: ((Boolean) → Unit)? = null", S.StreamingTextApiChange),
            ApiParameter("activeLabel: String? = null", S.StreamingTextApiActive),
            ApiParameter("summary: String? = null", S.StreamingTextApiSummary),
            ApiParameter("onLink: ((String) → Unit)? = null", S.StreamingTextApiLink, inOverview = false),
            ApiParameter("content: (@Composable (String) → Unit)? = null", S.StreamingTextApiContent, inOverview = false),
        ),
        tokens = listOf(Token.Secondary, Token.LabelText, Token.Padding, Token.Spring),
    ),
)

private enum class ExampleState(val label: S) {
    Streaming(S.StreamingTextWorking), Open(S.Expanded), Closed(S.Collapsed),
}

@Composable
private fun Example() {
    val playback = LocalPlayback.current
    val inspecting = (playback?.frame ?: LocalMotionFrame.current)?.takeIf { it.scenario == "streaming-text" }
    var mode by rememberExampleValue("state", ExampleState.Streaming)
    var markdown by rememberExampleValue("markdown", true)
    var liveOpen by rememberExampleValue("expanded", false)
    var collapse by rememberExampleValue("collapse", true)
    var label by rememberExampleValue<String?>("label", null)
    val status = label ?: S.ChatToolReason.text
    var run by remember { mutableIntStateOf(0) }
    val source = listOf(S.StreamingTextDemoA.text, S.StreamingTextDemoB.text, S.StreamingTextDemoC.text,
        S.StreamingTextDemoD.text, S.StreamingTextDemoE.text, S.StreamingTextDemoF.text, S.StreamingTextDemoG.text)
        .joinToString("\n")
    val reduced = streamReduced()
    val preview = when {
        inspecting != null -> if (inspecting.progress > 0f) ExampleState.Open else ExampleState.Closed
        else -> mode
    }
    val streaming = preview == ExampleState.Streaming
    val open = if (streaming) liveOpen else preview == ExampleState.Open
    var prefix by remember(source, run) { mutableStateOf("") }
    LaunchedEffect(run, streaming, source, reduced, LocalExampleRevision.current) {
        if (streaming) {
            prefix = ""
            if (!reduced) replayStream(source) { prefix = it }
            mode = if (collapse && !liveOpen) ExampleState.Closed else ExampleState.Open
        }
    }
    fun start() {
        playback?.release()
        liveOpen = false
        run++
        mode = ExampleState.Streaming
    }
    fun changeOpen(value: Boolean) {
        if (streaming) liveOpen = value else mode = if (value) ExampleState.Open else ExampleState.Closed
    }
    val text = if (streaming && !reduced) prefix else source
    StatePreview(
        preview, ExampleState.entries.map { it to it.label }, {
            if (it == ExampleState.Streaming) start() else mode = it
        },
        properties = {
            PropertyText("activeLabel", status) { label = it }
            PropertyToggle("markdown", markdown) { markdown = it }
            PropertyToggle("expanded", open) { changeOpen(it) }
            PropertyToggle("collapseOnComplete", collapse) { collapse = it }
        },
        code = {
            """var expanded by remember { mutableStateOf($open) }
AuroraStreamingText(
    text = ${text.kotlinLiteral()},
    streaming = $streaming,
    markdown = $markdown,
    collapseOnComplete = $collapse,
    activeLabel = ${status.kotlinLiteral()},
    expanded = expanded,
    onExpandedChange = { expanded = it },
)"""
        },
    ) {
        // Fill the desktop preview beside the editor so recentering never moves the heading.
        Column(Modifier.widthIn(max = 512.dp).fillMaxWidth().smoothContentSize().heightIn(min = 272.dp),
            verticalArrangement = Arrangement.SpaceBetween) {
            AuroraStreamingText(
                text, streaming, markdown = markdown, collapseOnComplete = collapse,
                expanded = open, activeLabel = status,
                onExpandedChange = ::changeOpen,
            )
            AuroraButton(S.Replay.text, ::start, Modifier.testTag("stream-replay"),
                style = AuroraButtonStyle.Ghost, leadingIcon = AuroraIcons.Replay)
        }
    }
}
