package ru.aequicor.uikit.components.ai_chat

import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.input.key.*
import androidx.compose.ui.input.pointer.PointerIcon
import androidx.compose.ui.input.pointer.pointerHoverIcon
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.*
import ru.aequicor.getPlatform
import ru.aequicor.uikit.chat.*
import ru.aequicor.uikit.components.AuroraTooltip
import ru.aequicor.uikit.effects.hoverEffect
import ru.aequicor.uikit.icons.AuroraIcons
import ru.aequicor.uikit.primitives.auroraClickable
import ru.aequicor.uikit.primitives.markdown.MarkdownProjection
import ru.aequicor.uikit.primitives.markdown.markdownInk
import ru.aequicor.uikit.primitives.rememberFocusVisibility
import ru.aequicor.uikit.theme.Aurora
import ru.aequicor.uikit.i18n.ai_chat.AuroraStrings as S

/**
 * Source pinned above the draft. Opening and dismissing it are independent
 * actions. It has no caret stop and does not participate in the input value.
 */
@Composable
fun AuroraChatReply(
    reference: MessageReference,
    modifier: Modifier = Modifier,
    editing: Boolean = false,
    onFollow: ((MessageReference) -> Unit)? = null,
    onRemove: (() -> Unit)? = null,
) {
    val touch = getPlatform().usesTouchLayout
    val colors = Aurora.colors
    val type = Aurora.typography
    val gap = Aurora.spacing.small
    val ink = markdownInk()
    val author = reference.author?.trim().orEmpty()
    val title = when {
        editing -> S.ChatReplyEditing.text
        author.isEmpty() -> S.ChatReplyAnonymous.text
        else -> S.ChatReplyToAuthor.text.replace("{author}", author)
    }
    val text = remember(reference.text, reference.format, ink) {
        val source = reference.text.replyExcerpt()
        if (reference.format == OutputKind.Markdown) {
            MarkdownProjection(parseDocument(source), ink).rendered.text
        } else source
    }.ifBlank { S.ChatUnavailable.text }
    val label = if (editing) S.ChatReplyCancelEdit.text else S.ChatReplyCancel.text
    val link = S.ChatReplyOpen.text
    val accent = colors.chatReplyAccent
    val source = remember { MutableInteractionSource() }
    val focus = rememberFocusVisibility()
    val shape = Aurora.shapes.extraSmall
    val action = if (onFollow == null) Modifier else Modifier
        .then(focus.observer)
        .pointerHoverIcon(PointerIcon.Hand)
        .hoverEffect(shape, source,
            if (focus.visible) colors.navigationSelected else Color.Transparent, colors.navigationHover)
        .semantics { onClick(label = link, action = null) }
        .auroraClickable(shape, source) { onFollow(reference) }
    val escape = if (onRemove == null) Modifier else Modifier.onPreviewKeyEvent { event ->
        val dismiss = event.type == KeyEventType.KeyDown && event.key == Key.Escape &&
            !event.isAltPressed && !event.isShiftPressed && !event.isMetaPressed && !event.isCtrlPressed
        if (dismiss) onRemove()
        dismiss
    }
    var titleClipped by remember(title) { mutableStateOf(false) }
    var textClipped by remember(text) { mutableStateOf(false) }
    val style = type.bodySmall.copy(lineHeight = type.caption.lineHeight)
    Row(
        modifier.fillMaxWidth().then(escape).testTag("chat-reply"),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Aurora.spacing.extraSmall),
    ) {
        AuroraTooltip("$title\n$text", modifier = Modifier.weight(1f),
            visible = if (!touch && (titleClipped || textClipped)) null else false) {
            Column(
                Modifier.fillMaxWidth().heightIn(min = if (touch) 48.dp else 38.dp)
                    .testTag("reply-follow")
                    .drawWithContent {
                        drawContent()
                        val line = 2.dp.toPx()
                        val left = if (layoutDirection == LayoutDirection.Ltr) 0f else size.width - line
                        clipRect(left = left, right = left + line) {
                            drawRoundRect(accent, cornerRadius = CornerRadius(3.dp.toPx()))
                        }
                    }
                    .then(action)
                    .padding(start = gap, end = Aurora.spacing.extraSmall, top = 2.dp, bottom = 3.dp),
                verticalArrangement = Arrangement.spacedBy(1.dp, Alignment.CenterVertically),
            ) {
                BasicText(title, Modifier.testTag("reply-author"), style.copy(color = accent),
                    maxLines = 1, overflow = TextOverflow.Ellipsis,
                    onTextLayout = { titleClipped = it.hasVisualOverflow || it.isLineEllipsized(0) })
                BasicText(text, Modifier.testTag("reply-preview"),
                    style.copy(color = colors.chatReplyText, fontSize = if (touch) style.fontSize else 12.5.sp,
                        letterSpacing = if (touch) style.letterSpacing else .25.sp),
                    maxLines = 1, overflow = TextOverflow.Ellipsis,
                    onTextLayout = { textClipped = it.hasVisualOverflow || it.isLineEllipsized(0) })
            }
        }
        if (onRemove != null) {
            ChatIcon(AuroraIcons.Close, label, Modifier.testTag("reply-remove"),
                iconSize = 18.dp, size = 24.dp, tint = colors.chatReplyText, onClick = onRemove)
        }
    }
}

/** Keep previews bounded even for tool output and protect the source object. */
internal fun String.replyExcerpt(): String {
    val limit = 512
    val end = if (length <= limit) length else if (this[limit - 1].isHighSurrogate()) limit - 1 else limit
    val flat = substring(0, end).lineSequence().map(String::trim).filter(String::isNotEmpty).joinToString(" ")
    return if (length > end) "$flat…" else flat
}
