@file:OptIn(androidx.compose.ui.ExperimentalComposeUiApi::class)

package ru.aequicor.uikit.components.ai_chat

import ru.aequicor.uikit.chat.*
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.text.selection.SelectionState
import androidx.compose.foundation.text.selection.rememberSelectionState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalClipboard
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.*
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.launch
import ru.aequicor.uikit.motion.chatDecisionPanelSize
import ru.aequicor.uikit.motion.copyFeedback
import ru.aequicor.uikit.theme.Aurora
import ru.aequicor.uikit.tokens.AuroraStrings as S

/** A selectable code or diff block with a fixed header and scrollable body. */
@Composable
fun AuroraChatCode(
    source: String,
    modifier: Modifier = Modifier,
    language: String = "",
    maxHeight: Dp = 280.dp,
    onCopy: (suspend (String) -> Unit)? = null,
) {
    val clipboard = LocalClipboard.current
    val scope = rememberCoroutineScope()
    var copies by remember(source) { mutableIntStateOf(0) }
    var failed by remember(source) { mutableStateOf(false) }
    var copying by remember(source) { mutableStateOf(false) }
    val currentSource by rememberUpdatedState(source)
    Column(modifier.chatDecisionPanelSize()) {
        ChatCodeFrame(
            label = language.ifBlank { S.CodeTab.text },
            modifier = Modifier.testTag("chat-code"),
            maxHeight = maxHeight,
            actions = {
                ChatCodeCopyButton(source, copies, enabled = !copying) {
                    copying = true
                    failed = false
                    scope.launch(start = CoroutineStart.UNDISPATCHED) {
                        try {
                            if (onCopy != null) onCopy(source)
                            else writeMessageClip(
                                clipboard, MessageClip(source, source, AnnotatedString(source).clipboardHtml()),
                            )
                            if (source == currentSource) copies++
                        } catch (cancelled: CancellationException) {
                            throw cancelled
                        } catch (_: Exception) {
                            if (source == currentSource) failed = true
                        } finally {
                            if (source == currentSource) copying = false
                        }
                    }
                }
            },
        ) {
            HighlightedCode(source, language, Modifier.padding(Aurora.spacing.small))
        }
        if (failed) Text(
            S.ChatClipboardFailed.text, Modifier.padding(Aurora.spacing.small)
                .semantics { liveRegion = LiveRegionMode.Polite },
            style = Aurora.typography.caption, color = Aurora.colors.danger,
        )
    }
}

@Composable
internal fun ChatCodeFrame(
    label: String,
    modifier: Modifier,
    maxHeight: Dp,
    actions: @Composable RowScope.() -> Unit,
    body: @Composable () -> Unit,
) {
    val colors = Aurora.colors
    val space = Aurora.spacing
    val shape = Aurora.shapes.small
    Column(
        modifier.fillMaxWidth().clip(shape)
            .background(colors.surfaceInset).border(1.dp, colors.border, shape),
    ) {
        Row(
            Modifier.fillMaxWidth().padding(horizontal = space.extraSmall),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(label, Modifier.weight(1f).padding(start = space.extraSmall),
                style = Aurora.typography.caption, fontWeight = FontWeight.Medium, color = colors.textTertiary)
            actions()
        }
        Box(Modifier.fillMaxWidth().heightIn(max = maxHeight).verticalScroll(rememberScrollState())) {
            body()
        }
    }
}

@Composable
internal fun ChatCodeCopyButton(
    source: String,
    copies: Int,
    enabled: Boolean = true,
    onClick: () -> Unit,
) {
    TranscriptAction(
        TranscriptIcons.Copy, S.Copy.text, Modifier.testTag("copy-code"),
        enabled = enabled && source.isNotBlank(), completed = copyFeedback(copies), onClick = onClick,
    )
}

internal fun String.isDiffLanguage(): Boolean = equals("diff", ignoreCase = true) || equals("patch", ignoreCase = true)

private val diffLine = Regex("[^\r\n]+")

private val syntax = Regex("""//[^\n]*|#[^\n]*|"(?:\\.|[^"\\])*"|'[^'\n]*'|\b(?:val|var|return|data|fun|class|if|else|let|const|function|import|def|private|public|suspend|true|false|null|in|for|when|while|as|is|int|string|new)\b|\b\d+(?:\.\d+)?\b""")

@Composable
internal fun codePreview(source: String, language: String): AnnotatedString {
    val colors = Aurora.colors
    return remember(source, language, colors) {
        buildAnnotatedString {
            append(source)
            if (language.isDiffLanguage()) {
                for (match in diffLine.findAll(source)) {
                    val marker = match.value.first()
                    val ink = when (marker) {
                        '+' -> colors.diffAdded
                        '-' -> colors.diffRemoved
                        '@' -> colors.info
                        else -> null
                    }
                    val fill = when (marker) {
                        '+' -> colors.diffAddedSurface
                        '-' -> colors.diffRemovedSurface
                        else -> colors.surfaceInset
                    }
                    if (ink != null) addStyle(SpanStyle(color = ink, background = fill), match.range.first, match.range.last + 1)
                }
            } else {
                for (match in syntax.findAll(source)) {
                    val color = when (match.value.first()) {
                        '\'', '"' -> colors.success
                        '/', '#' -> colors.textTertiary
                        in '0'..'9' -> colors.warning
                        else -> colors.brandViolet
                    }
                    addStyle(SpanStyle(color = color, fontWeight = FontWeight.Medium),
                        match.range.first, match.range.last + 1)
                }
            }
        }
    }
}

@Composable
internal fun HighlightedCode(
    source: String, language: String = "", modifier: Modifier = Modifier,
    selection: SelectionState = rememberSelectionState(), region: MessageRegion? = null,
) {
    val colors = Aurora.colors
    val display = codePreview(source, language)
    SelectionContainer(state = selection) {
        Text(display, modifier.testTag("chat-code-body").horizontalScroll(rememberScrollState()).onGloballyPositioned { region?.textCoordinates = it },
            onTextLayout = { region?.textLayout = it },
            style = Aurora.typography.code, color = colors.textPrimary, softWrap = false)
    }
}

