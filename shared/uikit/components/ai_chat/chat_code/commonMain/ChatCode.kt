@file:OptIn(androidx.compose.ui.ExperimentalComposeUiApi::class)

package ru.aequicor.uikit.components.ai_chat

import ru.aequicor.uikit.chat.*
import ru.aequicor.uikit.components.ai_chat.items.StandaloneCode
import ru.aequicor.uikit.components.ai_chat.items.ToolOutputFragment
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
import androidx.compose.ui.graphics.Color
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
import ru.aequicor.uikit.i18n.ai_chat.AuroraStrings as S

/** A selectable code or diff block with a fixed header and scrollable body. */
@Composable
fun AuroraChatCode(
    source: String,
    modifier: Modifier = Modifier,
    language: String = "",
    maxHeight: Dp = 280.dp,
    onCopy: (suspend (String) -> Unit)? = null,
) {
    AuroraChatCode(source, path = "", modifier, language, maxHeight, onCopy)
}

/** A named file uses the same panel as the expanded Edit result. */
@Composable
fun AuroraChatCode(
    source: String,
    path: String,
    modifier: Modifier = Modifier,
    language: String = "",
    maxHeight: Dp = 280.dp,
    onCopy: (suspend (String) -> Unit)? = null,
) {
    val label = language.ifBlank { S.CodeTab.text }
    val event = remember(source, path, language, label) {
        val file = path.takeIf { it.isNotBlank() }
        val block = if (language.isDiffLanguage()) ToolContent.Diff(source, file)
            else ToolContent.Code(source, language, file)
        ToolEvent("chat-code", label, WorkStatus.Completed, ToolKind.Other, listOf(block))
    }
    val ui = rememberStandaloneChatUi(remember { AgentChatState("chat-code") }, {}, ChatServices())
    val clipboard = LocalClipboard.current
    val scope = rememberCoroutineScope()
    var copies by remember(source) { mutableIntStateOf(0) }
    var failed by remember(source) { mutableStateOf(false) }
    var copying by remember(source) { mutableStateOf(false) }
    val currentSource by rememberUpdatedState(source)
    Column(modifier.chatDecisionPanelSize()) {
        Box(Modifier.testTag("chat-code")) {
            val code = StandaloneCode(maxHeight) {
                ChatCodeCopyButton(source, copies, enabled = !copying, size = 24.dp) {
                    copying = true
                    failed = false
                    scope.launch(start = CoroutineStart.UNDISPATCHED) {
                        try {
                            if (onCopy != null) onCopy(source)
                            else writeMessageClip(clipboard, MessageClip.Source(source))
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
            }
            ToolOutputFragment(
                event, event.content.single(), source, first = true, last = true, ui = ui,
                target = MessageTarget(MessagePart.Code), fold = null, inset = 0.dp, endInset = 0.dp,
                code = code,
            )
            ChatNotice(ui)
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
    size: Dp = 32.dp,
    onClick: () -> Unit,
) {
    TranscriptAction(
        TranscriptIcons.Copy, S.Copy.text, Modifier.testTag("copy-code"),
        size = size, enabled = enabled && source.isNotBlank(), completed = copyFeedback(copies), onClick = onClick,
    )
}

internal fun String.isDiffLanguage(): Boolean = equals("diff", ignoreCase = true) || equals("patch", ignoreCase = true)

private val diffLine = Regex("[^\r\n]+")

private val syntax = Regex("""//[^\n]*|#[^\n]*|"(?:\\.|[^"\\])*"|'[^'\n]*'|\b(?:val|var|return|data|fun|class|if|else|let|const|function|import|def|private|public|suspend|true|false|null|in|for|when|while|as|is|int|string|new)\b|\b\d+(?:\.\d+)?\b""")

@Composable
internal fun codePreview(source: String, language: String, rowBackground: Boolean = false): AnnotatedString {
    val colors = Aurora.colors
    return remember(source, language, colors, rowBackground) {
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
                    val fill = if (rowBackground && marker != '@') Color.Unspecified else when (marker) {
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

