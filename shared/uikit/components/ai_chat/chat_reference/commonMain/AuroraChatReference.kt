package ru.aequicor.uikit.components.ai_chat

import ru.aequicor.uikit.chat.*
import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.text.selection.LocalTextSelectionColors
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import ru.aequicor.uikit.icons.AuroraIcons
import ru.aequicor.uikit.motion.rememberDisclosureTarget
import ru.aequicor.uikit.motion.smoothContentSize
import ru.aequicor.uikit.primitives.auroraClickable
import ru.aequicor.uikit.primitives.markdown.*
import ru.aequicor.uikit.primitives.rememberFocusVisibility
import ru.aequicor.uikit.theme.Aurora
import ru.aequicor.uikit.i18n.ai_chat.AuroraStrings as S

// Bound work even for a single-line log. Never leave half a UTF-16 pair before the ellipsis.
private fun collapsedQuote(source: String): String? {
    val prefix = source.take(128)
    val lines = prefix.lines()
    if (source.length == prefix.length && lines.size <= 3) return null
    val text = lines.take(3).joinToString("\n")
    return (if (text.lastOrNull()?.isHighSurrogate() == true) text.dropLast(1) else text) + "…"
}

/** A quoted source. Only the host can resolve the source or edit the document. */
@Composable
fun AuroraChatReference(
    reference: MessageReference,
    modifier: Modifier = Modifier,
    outgoing: Boolean = false,
    selected: Boolean = false,
    expanded: Boolean? = null,
    onExpandedChange: ((Boolean) -> Unit)? = null,
    onFollow: ((MessageReference) -> Unit)? = null,
    onRemove: (() -> Unit)? = null,
) {
    ReferenceSurface(reference, modifier.testTag("quote-card"), outgoing, selected, expanded,
        onExpandedChange, onFollow, onRemove)
}

/** The document owns focus, line offsets and the single selection. Both representations
 * share disclosure, formatting and follow/remove controls. */
@Composable
internal fun ReferenceSurface(
    reference: MessageReference,
    modifier: Modifier,
    outgoing: Boolean,
    selected: Boolean,
    expanded: Boolean? = null,
    onExpandedChange: ((Boolean) -> Unit)? = null,
    onFollow: ((MessageReference) -> Unit)? = null,
    onRemove: (() -> Unit)? = null,
    inText: Boolean = false,
) {
    val colors = Aurora.colors
    val space = Aurora.spacing
    val anchor = rememberDisclosureTarget()
    val input = remember { MutableInteractionSource() }
    val over by input.collectIsHoveredAsState()
    val focus = rememberFocusVisibility()
    val fill = when {
        outgoing && focus.visible -> colors.chatQuoteUserFocus
        outgoing && over -> colors.chatQuoteUserHover
        outgoing -> colors.chatQuoteUser
        focus.visible -> colors.chatQuoteReplyFocus
        over -> colors.chatQuoteReplyHover
        else -> colors.chatQuoteReply
    }
    val surface = when {
        // Inline references share the exact highlight already painted by the editor.
        inText && selected -> Color.Transparent
        selected -> LocalTextSelectionColors.current.backgroundColor.compositeOver(fill)
        else -> fill
    }
    val accent = if (outgoing) colors.chatQuoteUserAccent else colors.chatQuoteReplyAccent
    val shape = Aurora.shapes.extraSmall
    val collapsed = remember(reference) {
        collapsedQuote(reference.text) ?: reference.text.takeIf {
            reference.fragments.size > 2 || reference.files.size > 2
        }
    }
    var localExpanded by remember(reference) { mutableStateOf(false) }
    val open = expanded ?: localExpanded
    val text = if (open) reference.text else collapsed ?: reference.text
    val link = if (onFollow == null) Modifier else Modifier.testTag("quote-follow")
        .then(focus.observer).auroraClickable(shape, input) { onFollow(reference) }
    Row(
        modifier.fillMaxWidth().clip(shape)
            .background(surface)
            .smoothContentSize().height(IntrinsicSize.Min)
            .semantics {
                this.selected = selected
                if (inText) reference.author?.let { stateDescription = it }
            },
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.width(2.dp).fillMaxHeight().testTag("quote-accent").background(accent))
        // Replacing a draft quote cancels any pending follow, toggle or removal.
        key(reference) {
            Column(Modifier.weight(1f).then(link)
                .padding(
                    horizontal = if (inText) space.extraSmall else space.small,
                    vertical = if (inText) (space.extraSmall + space.tiny) / 2 else space.extraSmall,
                )) {
                if (!inText) reference.author?.let { Text(it, style = Aurora.typography.caption, color = accent,
                    fontWeight = FontWeight.SemiBold) }
                if (collapsed != null && !open) {
                    ReferenceText(text, reference.format, inText, selected)
                } else {
                    if (reference.fragments.isEmpty() && text.isNotEmpty()) {
                        ReferenceText(text, reference.format, inText, selected)
                    }
                    for (part in reference.fragments) ReferenceText(part.text, part.format, inText, selected)
                    for (file in reference.files) {
                        if (reference.fragments.isNotEmpty() || !text.contains(file.name)) {
                            Row(verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(space.extraSmall)) {
                                Icon(ChatIcons.Attach, null, Modifier.size(14.dp), tint = accent)
                                Text(file.name, style = Aurora.typography.caption, color = colors.chatInk)
                            }
                        }
                    }
                }
            }
            if (collapsed != null && (expanded == null || onExpandedChange != null)) ChatIcon(if (open) AuroraIcons.ChevronDown else ChatIcons.Quote,
                if (open) S.ChatCollapse.text else S.ChatExpand.text,
                anchor.modifier.align(if (onRemove == null) Alignment.Top else Alignment.Bottom)
                    .testTag("quote-toggle"), size = 26.dp) {
                anchor.hold()
                val next = !(expanded ?: localExpanded)
                if (expanded == null) localExpanded = next
                onExpandedChange?.invoke(next)
            }
            else Icon(ChatIcons.ReferenceQuote, null, Modifier.align(Alignment.Top).padding(top = 2.dp, end = 4.dp)
                .size(16.dp), tint = accent)
            if (onRemove != null) ChatIcon(AuroraIcons.Close, S.ChatRemoveQuote.text,
                Modifier.testTag("quote-remove"), size = 26.dp, onClick = onRemove)
        }
    }
}

@Composable
private fun ReferenceText(text: String, format: OutputKind, inText: Boolean, selected: Boolean) {
    val colors = Aurora.colors
    val ink = markdownInk()
    val preview = when (format) {
        OutputKind.Markdown -> remember(text, ink) { MarkdownProjection(parseDocument(text), ink).rendered }
        OutputKind.Text -> AnnotatedString(text)
        OutputKind.Diff -> codePreview(text, "diff")
        OutputKind.Code -> codePreview(text, "")
    }
    val style = when {
        format == OutputKind.Code || format == OutputKind.Diff -> Aurora.typography.code
        inText -> messageStyle()
        else -> Aurora.typography.bodySmall
    }
    val label = if (inText && selected) remember(preview) {
        preview.mapAnnotations { range ->
            val span = range.item as? SpanStyle
            if (span == null) range else AnnotatedString.Range(
                span.copy(background = Color.Unspecified), range.start, range.end, range.tag,
            )
        }
    } else preview
    Text(label, style = style, color = if (inText) colors.chatInk else colors.textSecondary)
}
