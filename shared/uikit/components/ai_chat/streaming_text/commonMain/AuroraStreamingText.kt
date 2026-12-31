package ru.aequicor.uikit.components.ai_chat

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.text.selection.SelectionState
import androidx.compose.foundation.text.selection.rememberSelectionState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.key.*
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds
import kotlinx.coroutines.launch
import ru.aequicor.getPlatform
import ru.aequicor.uikit.motion.*
import ru.aequicor.uikit.primitives.auroraClickable
import ru.aequicor.uikit.primitives.markdown.markdownInk
import ru.aequicor.uikit.theme.Aurora
import ru.aequicor.uikit.tokens.AuroraStrings as S

enum class StreamingTextPresentation { Activity, Response }

/** A document host can paint words at their final layout coordinates. Plain
 * custom slots continue to receive incremental strings as promised by the API. */
internal val LocalResponseWordLayout = staticCompositionLocalOf { false }

/** An embedding transcript can share its selection with the activity's popup actions. */
internal val LocalStreamSelection = staticCompositionLocalOf<SelectionState?> { null }

/**
 * Supply the latest accumulated string, not a delta. Activity follows a measured text log and
 * switches to a disclosure on completion. Response is an uncapped, inline part of a transcript.
 * A custom [content] receives the current displayed prefix and can render domain-specific blocks.
 */
@Composable
fun AuroraStreamingText(
    text: String,
    streaming: Boolean,
    modifier: Modifier = Modifier,
    presentation: StreamingTextPresentation = StreamingTextPresentation.Activity,
    markdown: Boolean = true,
    maxHeight: Dp = 208.dp,
    reserveHeight: Boolean = true,
    duration: Duration = Duration.ZERO,
    collapseOnComplete: Boolean = true,
    expanded: Boolean? = null,
    onExpandedChange: ((Boolean) -> Unit)? = null,
    activeLabel: String? = null,
    summary: String? = null,
    onLink: ((String) -> Unit)? = null,
    content: (@Composable (String) -> Unit)? = null,
) {
    // A transport can split a UTF-16 pair between two revisions.
    val input = if (streaming && text.lastOrNull()?.isHighSurrogate() == true) text.dropLast(1) else text
    val paintWords = presentation == StreamingTextPresentation.Response &&
        (content == null || LocalResponseWordLayout.current)
    val displayed = if (paintWords) input else streamedPrefix(input, streaming)
    val source = remember(displayed, streaming, markdown) {
        if (streaming && markdown) streamingMarkdownPreview(displayed) else displayed
    }
    if (presentation == StreamingTextPresentation.Response) {
        Box(modifier.testTag("stream-response"), propagateMinConstraints = true) {
            if (content != null) content(source) else {
                val body = formatted(source, markdown, onLink)
                var layout by remember { mutableStateOf<TextLayoutResult?>(null) }
                SelectionContainer {
                    BasicText(body, Modifier.revealResponseWords(body.text, streaming) { layout },
                        style = Aurora.typography.body.copy(color = Aurora.colors.chatInk), onTextLayout = { layout = it })
                }
            }
        }
        return
    }
    require(maxHeight.value.isFinite() && maxHeight >= 0.dp)
    val colors = Aurora.colors
    val space = Aurora.spacing
    val reduce = streamReduced()
    var localOpen by remember(streaming) { mutableStateOf(!collapseOnComplete || reduce) }
    val open = streaming || (expanded ?: localOpen)
    val disclosure = streamDisclosure(open)
    val anchor = rememberDisclosureTarget()
    val focus = remember { FocusRequester() }
    val touch = getPlatform().usesTouchLayout
    var previous by remember { mutableStateOf(streaming) }
    // Do not flash the beginning of a long log during its closing animation.
    // Only an explicit reopen resets the scroll position.
    val folding = remember(streaming, open) { previous && !streaming && !open }
    val following = streaming || folding
    val list = remember(following) { ScrollState(0) }
    val scope = rememberCoroutineScope()
    val status = activeLabel ?: S.StreamingTextThinking.text
    val finished = summary ?: streamSummary(duration)
    val changed by rememberUpdatedState(onExpandedChange)
    LaunchedEffect(streaming) {
        if (previous && !streaming && expanded == null) changed?.invoke(!collapseOnComplete || reduce)
        previous = streaming
    }
    LaunchedEffect(open, streaming) {
        if (open && !streaming) list.scrollTo(0)
    }
    val activate = {
        if (!touch) focus.requestFocus()
        anchor.hold()
        if (expanded == null) localOpen = !open
        changed?.invoke(!open)
        Unit
    }
    val keyboard = if (streaming) Modifier else Modifier.onPreviewKeyEvent { key ->
        if (key.isCtrlPressed || key.isAltPressed || key.isMetaPressed) return@onPreviewKeyEvent false
        if (key.key == Key.Enter || key.key == Key.NumPadEnter || key.key == Key.Spacebar) {
            // Foundation's activation keys differ by platform. Consume the pair here so
            // autorepeat never toggles twice and Enter works in web canvases as well.
            if (key.type == KeyEventType.KeyUp) activate()
            return@onPreviewKeyEvent true
        }
        if (!open || key.type != KeyEventType.KeyDown || list.maxValue == Int.MAX_VALUE || list.maxValue == 0)
            return@onPreviewKeyEvent false
        val destination = when (key.key) {
            Key.DirectionUp -> list.value - list.viewportSize / 4
            Key.DirectionDown -> list.value + list.viewportSize / 4
            Key.PageUp -> list.value - list.viewportSize
            Key.PageDown -> list.value + list.viewportSize
            Key.MoveHome -> 0
            Key.MoveEnd -> list.maxValue
            else -> return@onPreviewKeyEvent false
        }
        scope.launch { list.scrollTo(destination.coerceIn(0, list.maxValue)) }
        true
    }
    val control = remember { MutableInteractionSource() }
    val hovered by control.collectIsHoveredAsState()
    val pressed by control.collectIsPressedAsState()
    val scale = if (reduce) 1f else Press.Compact.scale(pressed)
    val emphasis = !streaming && hovered
    val titleColor = surfaceTint(if (emphasis) colors.textPrimary else colors.textTertiary)
    val arrowColor = surfaceTint(if (emphasis) colors.textPrimary else colors.textTertiary.copy(alpha = .7f))
    val labelStyle = Aurora.typography.label.copy(fontWeight = FontWeight.Medium, color = titleColor,
        fontFeatureSettings = "tnum")
    val header = if (touch) 48.dp else 28.dp
    observeMotion("streaming-text") {
        mapOf("alpha" to disclosure.amount, "reveal" to disclosure.angle / 180f, "scale" to scale)
    }

    Column(modifier.fillMaxWidth().testTag("streaming-text")) {
        if (streaming) {
            Box(Modifier.fillMaxWidth().heightIn(min = header).testTag("stream-status")
                .semantics { liveRegion = LiveRegionMode.Polite }, contentAlignment = Alignment.CenterStart) {
                BasicText(status, Modifier.streamShimmer(colors.textTertiary, colors.textPrimary), style = labelStyle)
            }
        } else {
            val description = if (open) S.Expanded.text else S.Collapsed.text
            Row(anchor.modifier.heightIn(min = header).testTag("stream-toggle").focusRequester(focus)
                .semantics { stateDescription = description }
                .then(keyboard)
                .auroraClickable(Aurora.shapes.pill, control, role = Role.Button, onClick = activate),
                verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                BasicText(finished, Modifier.weight(1f, fill = false), style = labelStyle)
                Canvas(Modifier.size(14.dp).graphicsLayer { scaleX = scale; scaleY = scale }.rotate(disclosure.angle)) {
                    val unit = size.width / 24f
                    val mid = Offset(12f,15f) * unit
                    drawLine(arrowColor, Offset(6f,9f) * unit, mid, unit * 2f, StrokeCap.Round)
                    drawLine(arrowColor, mid, Offset(18f,9f) * unit, unit * 2f, StrokeCap.Round)
                }
            }
        }
        StreamReveal(disclosure.amount) {
            val capped = list.maxValue != Int.MAX_VALUE && list.maxValue > 0
            val size = when {
                following && reserveHeight -> Modifier.height(maxHeight)
                following && !reduce -> Modifier.heightIn(max = maxHeight).smoothContentSize()
                else -> Modifier.heightIn(max = maxHeight)
            }
            Box(Modifier.fillMaxWidth().then(size).testTag("stream-viewport")
                .streamEdges(capped, following).verticalScroll(list, enabled = !following && open)
                .padding(end = space.extraSmall)) {
                Column(Modifier.fillMaxWidth().streamContentMotion(list, following).testTag("stream-list")
                    .padding(vertical = space.small),
                    verticalArrangement = Arrangement.spacedBy(space.tiny)) {
                    if (content != null) content(source)
                    else {
                        val body = formatted(source, markdown, onLink)
                        val rows = remember(body) { body.streamRows() }
                        val style = Aurora.typography.label.copy(fontWeight = FontWeight.Normal, color = colors.textTertiary)
                        SelectionContainer(state = LocalStreamSelection.current ?: rememberSelectionState()) {
                            Column(verticalArrangement = Arrangement.spacedBy(space.tiny)) {
                                rows.forEachIndexed { index, line ->
                                    key(index) {
                                        BasicText(line, Modifier.fillMaxWidth().streamRow(streaming)
                                            .testTag("stream-row-$index")
                                            .padding(horizontal = 6.dp, vertical = space.extraSmall), style = style)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun formatted(text: String, markdown: Boolean, onLink: ((String) -> Unit)?): AnnotatedString {
    val ink = markdownInk()
    return remember(text, markdown, ink, onLink) {
        if (markdown) streamMarkup(text, ink, onLink) else AnnotatedString(text)
    }
}

@Composable
private fun streamSummary(duration: Duration): String {
    if (duration <= Duration.ZERO || !duration.isFinite()) return S.StreamingTextDone.text
    val seconds = (duration + 500.milliseconds).inWholeSeconds
    val time = listOfNotNull(
        if (seconds >= 60) S.StreamingTextMinutes.text.replace("{m}", (seconds / 60).toString()) else null,
        if (seconds < 60 || seconds % 60 != 0L) S.StreamingTextSeconds.text.replace("{s}", (seconds % 60).toString()) else null,
    ).joinToString(" ")
    return S.StreamingTextSummary.text.replace("{time}", time)
}
