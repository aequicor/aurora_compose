package ru.aequicor.uikit.components.ai_chat

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.text.selection.SelectionState
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds
import ru.aequicor.uikit.chat.ChatAction
import ru.aequicor.uikit.chat.ChatServices
import ru.aequicor.uikit.components.ai_chat.items.StandaloneThinking
import ru.aequicor.uikit.motion.*
import ru.aequicor.uikit.primitives.markdown.markdownInk
import ru.aequicor.uikit.theme.Aurora
import ru.aequicor.uikit.i18n.ai_chat.AuroraStrings as S

enum class StreamingTextPresentation { Activity, Response }

/** A document host can paint words at their final layout coordinates. Plain
 * custom slots continue to receive incremental strings as promised by the API. */
internal val LocalResponseWordLayout = staticCompositionLocalOf { false }

/** An embedding transcript can share its selection with the activity's popup actions. */
internal val LocalStreamSelection = staticCompositionLocalOf<SelectionState?> { null }

/**
 * Supply the accumulated string. Activity shares the timeline's Thinking disclosure.
 * Response is an uncapped, inline part of a transcript.
 * A custom [content] renders the open document or the inline response.
 * [maxHeight] and [reserveHeight] remain source compatible with the former scrolling log.
 * The two-line preview and full document both use their measured height.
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
    if (presentation == StreamingTextPresentation.Activity) {
        require(maxHeight.value.isFinite() && maxHeight >= 0.dp)
        // A manual choice survives the final packet. A new run starts folded.
        var manual by remember { mutableStateOf<Boolean?>(null) }
        var previous by remember { mutableStateOf(streaming) }
        val open = expanded ?: manual ?: (!streaming && !collapseOnComplete)
        LaunchedEffect(streaming) {
            if (previous != streaming && expanded == null) {
                if (streaming) manual = null
                else if (manual == null) onExpandedChange?.invoke(open)
            }
            previous = streaming
        }
        val heading = activeLabel ?: S.ChatToolReason.text
        val title = when {
            streaming -> heading
            summary != null -> summary
            duration.isPositive() && duration.isFinite() -> streamSummary(duration)
            else -> heading
        }
        StandaloneThinking(
            text, modifier.testTag("streaming-text"), title, streaming, markdown, open,
            onExpandedChange = {
                if (expanded == null) manual = it
                onExpandedChange?.invoke(it)
            },
            services = ChatServices(),
            onAction = { if (it is ChatAction.OpenLink) onLink?.invoke(it.url) },
            activity = true, content = content,
        )
        return
    }
    val paintWords = content == null || LocalResponseWordLayout.current
    val source = streamSource(text, streaming, markdown, paintWords)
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
}

@Composable
internal fun streamSource(text: String, streaming: Boolean, markdown: Boolean, paintWords: Boolean = false): String {
    // A transport can split a UTF-16 pair between two revisions.
    val input = if (streaming && text.lastOrNull()?.isHighSurrogate() == true) text.dropLast(1) else text
    val displayed = if (paintWords) input else streamedPrefix(input, streaming)
    return remember(displayed, streaming, markdown) {
        if (streaming && markdown) streamingMarkdownPreview(displayed) else displayed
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
    val seconds = (duration + 500.milliseconds).inWholeSeconds
    val time = listOfNotNull(
        if (seconds >= 60) S.StreamingTextMinutes.text.replace("{m}", (seconds / 60).toString()) else null,
        if (seconds < 60 || seconds % 60 != 0L) S.StreamingTextSeconds.text.replace("{s}", (seconds % 60).toString()) else null,
    ).joinToString(" ")
    return S.StreamingTextSummary.text.replace("{time}", time)
}
