package ru.aequicor.uikit.components.ai_chat.items

import androidx.compose.foundation.background
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.text.selection.rememberSelectionState
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.key.*
import androidx.compose.ui.input.pointer.PointerIcon
import androidx.compose.ui.input.pointer.pointerHoverIcon
import androidx.compose.ui.layout.onPlaced
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import ru.aequicor.uikit.chat.*
import ru.aequicor.uikit.theme.Aurora

/** Resolve a display path without turning it into a navigation action. */
internal fun ToolEvent.filePath(block: ToolContent, operation: String, index: Int): String? {
    val explicit = when (block) {
        is ToolContent.Diff -> block.path?.takeIf { it.isNotBlank() } ?: block.changes.file
        is ToolContent.Code -> block.path
        is ToolContent.Text -> block.path
        is ToolContent.Markdown -> block.path
        is ToolContent.File -> block.file.originalUri ?: block.file.name
        is ToolContent.Image -> block.file.originalUri ?: block.file.name
        is ToolContent.Console -> null
    }
    if (!explicit.isNullOrBlank()) return explicit
    if (index != 0 || (kind != ToolKind.Read && kind != ToolKind.Edit)) return null
    return labelWithoutOperation(title, operation, kind).takeIf { it.isNotBlank() }
}

@Composable
internal fun ToolFileHeader(
    event: ToolEvent, path: String?, changes: ToolDiff?, target: MessageTarget, ui: ChatUi,
    fallbackLabel: String? = null,
) {
    val colors = Aurora.colors
    val type = Aurora.typography
    val style = type.caption.copy(fontFamily = type.code.fontFamily, fontFeatureSettings = "tnum")
    val suffix = if (target.blockIndex == 0) event.id else "${event.id}-${target.blockIndex}"
    Row(Modifier.fillMaxWidth().heightIn(min = 36.dp).testTag("file-header-$suffix"),
        verticalAlignment = Alignment.CenterVertically) {
        if (path != null) {
            val selection = key(path) { rememberSelectionState() }
            val region = rememberMessageRegion(target.copy(part = MessagePart.Attachment, fileId = path))
            val copy = rememberMessageCopy(ui)
            Box(Modifier.weight(1f).testTag("file-path-$suffix")
                .messageRegion(region, path, selection, format = OutputKind.Text)
                .semantics(mergeDescendants = true) {}
                .pointerHoverIcon(PointerIcon.Text)
                .onPreviewKeyEvent { key ->
                    if (key.key != Key.C || !(key.isCtrlPressed || key.isMetaPressed)) false
                    else {
                        if (key.type == KeyEventType.KeyDown) {
                            val selected = selection.selectedTexts.joinToString("") { it.text }
                            copy.source(selected.ifEmpty { path })
                        }
                        true
                    }
                }.focusable()) {
                // Include the whitespace in native mouse selection, but keep the counters outside.
                SelectionContainer(state = selection) {
                    Box(Modifier.fillMaxWidth().heightIn(min = 36.dp).padding(horizontal = Aurora.spacing.small),
                        contentAlignment = Alignment.CenterStart) {
                        BasicText(path, Modifier.onPlaced { region.textCoordinates = it },
                            style = style.copy(color = colors.chatInk),
                            onTextLayout = { region.textLayout = it })
                    }
                }
            }
        } else if (fallbackLabel != null) {
            BasicText(fallbackLabel, Modifier.weight(1f).padding(end = Aurora.spacing.small),
                style = style.copy(color = colors.chatInk))
        } else Spacer(Modifier.weight(1f))
        if (changes != null) {
            Row(verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(Aurora.spacing.small)) {
                BasicText("+${changes.added}", Modifier.testTag("added-$suffix"),
                    style = style.copy(color = colors.diffAdded))
                BasicText("−${changes.removed}", Modifier.testTag("removed-$suffix"),
                    style = style.copy(color = colors.diffRemoved))
                Row(Modifier.testTag("ratio-$suffix"), horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                    repeat(5) { index ->
                        val ink = when {
                            changes.added == 0 && changes.removed == 0 -> colors.chatDivider
                            index < changes.green -> colors.diffAdded
                            else -> colors.diffRemoved
                        }
                        Spacer(Modifier.size(6.dp).background(ink, RoundedCornerShape(2.dp)))
                    }
                }
            }
        }
    }
}
