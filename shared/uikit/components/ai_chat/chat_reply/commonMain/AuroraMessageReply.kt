package ru.aequicor.uikit.components.ai_chat

import androidx.compose.foundation.Image
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.selection.DisableSelection
import androidx.compose.material3.Icon
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.input.pointer.PointerIcon
import androidx.compose.ui.input.pointer.pointerHoverIcon
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import ru.aequicor.getPlatform
import ru.aequicor.uikit.chat.*
import ru.aequicor.uikit.motion.sentReplyIndication
import ru.aequicor.uikit.primitives.auroraClickable
import ru.aequicor.uikit.primitives.markdown.MarkdownProjection
import ru.aequicor.uikit.primitives.markdown.markdownInk
import ru.aequicor.uikit.primitives.rememberFocusVisibility
import ru.aequicor.uikit.theme.Aurora
import ru.aequicor.uikit.i18n.ai_chat.AuroraStrings as S

/**
 * A sent reply has one target. Neither the image nor any styled link in
 * the excerpt can take over its click or become part of the answer's text.
 */
@Composable
fun AuroraMessageReply(
    reference: MessageReference,
    modifier: Modifier = Modifier,
    fromUser: Boolean = false,
    thumbnail: ChatFile? = null,
    onFollow: ((MessageReference) -> Unit)? = null,
) {
    val colors = Aurora.colors
    val spacing = Aurora.spacing
    val accent = if (fromUser) colors.chatQuoteUserAccent else colors.chatQuoteReplyAccent
    val role = if (fromUser) S.ChatYou.text else S.ChatAgent.text
    val description = reference.author?.takeIf { it.isNotBlank() } ?: role
    val open = S.ChatReplyOpen.text
    val ink = markdownInk()
    val excerpt = remember(reference.text, reference.format, ink) {
        val short = reference.text.replyExcerpt()
        if (reference.format == OutputKind.Markdown) {
            val label = MarkdownProjection(parseDocument(short), ink).rendered
            AnnotatedString(label.text, spanStyles = label.spanStyles)
        } else AnnotatedString(short)
    }
    val caption = if (excerpt.isBlank()) AnnotatedString(thumbnail?.name ?: S.ChatUnavailable.text) else excerpt
    val touch = getPlatform().usesTouchLayout
    val input = remember { MutableInteractionSource() }
    val focus = rememberFocusVisibility()
    val link = if (onFollow == null) Modifier else Modifier.then(focus.observer)
        .pointerHoverIcon(PointerIcon.Hand)
        .semantics { onClick(label = open, action = null) }
        .auroraClickable(RectangleShape, input) { onFollow(reference) }

    DisableSelection {
        Row(
            modifier.fillMaxWidth().testTag("message-reply")
                .semantics(mergeDescendants = true) {
                    contentDescription = if (onFollow != null) "$open. $description. ${caption.text}"
                        else "$description. ${caption.text}"
                }
                .then(link)
                .drawBehind {
                    val width = 2.dp.toPx()
                    val start = if (layoutDirection == LayoutDirection.Ltr) 0f else size.width - width
                    drawRect(accent, Offset(start, 0f), Size(width, size.height))
                }
                .padding(start = spacing.medium)
                .then(if (onFollow != null) Modifier.sentReplyIndication(input, focus.visible) else Modifier)
                .heightIn(min = if (touch && onFollow != null) 48.dp else 0.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(spacing.small),
        ) {
            if (thumbnail?.image == true && (thumbnail.preview != null || thumbnail.bytes != null)) {
                val bitmap = rememberImage(thumbnail)
                Box(Modifier.size(32.dp).clip(Aurora.shapes.extraSmall).testTag("reply-thumbnail")) {
                    if (bitmap != null) Image(bitmap, null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
                }
            }
            BasicText(caption, Modifier.weight(1f).testTag("message-reply-text"), style = messageStyle(),
                maxLines = 1, overflow = TextOverflow.Ellipsis)
            Icon(ChatIcons.ReferenceQuote, null,
                Modifier.align(if (touch) Alignment.CenterVertically else Alignment.Top)
                    .padding(top = 2.dp, end = spacing.extraSmall).size(14.dp), tint = accent)
        }
    }
}
