package ru.aequicor.uikit.components.ai_chat

import ru.aequicor.uikit.chat.*
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CornerBasedShape
import androidx.compose.foundation.shape.CornerSize
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawOutline
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.layout.*
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.style.ResolvedTextDirection
import androidx.compose.ui.unit.*
import kotlin.math.ceil
import kotlin.math.roundToInt
import ru.aequicor.uikit.motion.ChatDisclosureMotion
import ru.aequicor.uikit.motion.MessageReveal
import ru.aequicor.uikit.motion.timestampMotion
import ru.aequicor.uikit.motion.rememberDeliveryMotion
import ru.aequicor.uikit.theme.Aurora
import ru.aequicor.uikit.tokens.AuroraDepth

/** Observe text during measurement. Changing a font grade can change glyph
 * advances while a wrapped paragraph keeps exactly the same outer dimensions.
 * The bubble must then resize immediately, before a hover or click remeasures it. */
private class TextTail {
    var layout by mutableStateOf<TextLayoutResult?>(null)

    // Embedded Markdown cards occupy a measured paragraph of their own. Its
    // placeholder glyph represents the source for selection, never the card width.
    val hasBlockParagraphs get() = layout?.layoutInput?.text?.paragraphStyles?.isNotEmpty() == true

    fun occupiedWidth(): Int? = layout?.let { result ->
        ceil((0 until result.lineCount).maxOfOrNull(result::getLineRight) ?: 0f).toInt()
    }

    fun inlineOrigin(stamp: Placeable, gap: Int, height: Int): IntOffset? {
        val text = layout ?: return null
        val line = text.lineCount - 1
        if (line < 0 || text.layoutInput.text.endsWith('\n')) return null
        val first = text.getLineStart(line)
        val end = text.getLineEnd(line, visibleEnd = true)
        if (first >= end || text.layoutInput.text.text.substring(first, end).isBlank() ||
            text.getParagraphDirection(first) != ResolvedTextDirection.Ltr ||
            (first until end).any { text.getBidiRunDirection(it) != ResolvedTextDirection.Ltr }) return null
        val left = ceil(text.getLineRight(line)).toInt() + gap
        val baseline = stamp[FirstBaseline]
        if (baseline == AlignmentLine.Unspecified || baseline != stamp[LastBaseline]) return null
        val y = height - text.size.height + text.lastBaseline.roundToInt() - baseline
        if (y < height - text.size.height + text.getLineTop(line).roundToInt() || y + stamp.height > height) return null
        return IntOffset(left, y)
    }
}

@Composable
internal fun TimestampLayout(
    message: ChatMessage,
    touch: Boolean,
    modifier: Modifier = Modifier,
    expandedWidth: Dp? = null,
    motion: ChatDisclosureMotion = ChatDisclosureMotion.Closed,
    status: @Composable () -> Unit,
    content: @Composable ((TextLayoutResult) -> Unit) -> Unit,
) {
    val user = message as? UserMessage
    val agent = message as? AgentMessage
    val complete = agent?.status == ReplyStatus.Completed || user?.delivery == Delivery.Delivered || message is RequestRecord
    // The user's files precede the text. Agent files follow it, so the measured paragraph
    // is not the last row of the body and a timestamp there would cover a thumbnail.
    val hasFiles = message.files.isNotEmpty()
    val withFiles = hasFiles && !touch
    val inline = complete && message.text.isNotBlank() && (user != null || !hasFiles) &&
        user?.error == null && agent?.error == null
    val compact = !touch && (user?.delivery == Delivery.Failed || agent != null && complete && !withFiles)
    val space = Aurora.spacing
    val top = when {
        withFiles -> 10.dp
        user != null && !touch && !compact -> space.medium
        else -> space.small
    }
    val horizontal = if (withFiles) 10.dp else space.medium
    val bottom = when {
        compact -> 6.dp
        withFiles -> 10.dp
        touch && user != null -> null
        else -> space.medium
    }
    val row = LocalMessageInteraction.current
    val sending = user?.delivery == Delivery.Sending
    val delivery = if (user != null && user.delivery != Delivery.Failed) key(user.id, user.text) {
        rememberDeliveryMotion(sending)
    } else null
    val text = remember(message.id, message.text) { TextTail() }
    val timeStyle = Aurora.typography.caption.copy(color = Aurora.colors.chatMetadata, platformStyle = null)
    Layout(
        contents = listOf(
            { Box { content { text.layout = it } } },
            status,
            {
                if (message.time.isNotBlank() && agent?.status != ReplyStatus.Running) {
                    if (row == null) BasicText(message.time, style = timeStyle)
                    else BasicText(message.time, style = timeStyle, softWrap = false, maxLines = 1)
                }
            },
        ),
        modifier = modifier.padding(start = horizontal, end = horizontal, top = top),
    ) { (bodySlot, statusSlot, timeSlot), constraints ->
        val loose = constraints.copy(minWidth = 0, minHeight = 0)
        val body = bodySlot.single().measure(loose)
        val action = statusSlot.singleOrNull()?.measure(loose)
        val time = timeSlot.singleOrNull()?.measure(loose)
        val gap = space.small.roundToPx()
        val rowGap = space.extraSmall.roundToPx()
        val stampWidth = time?.width ?: 0
        val statusWidth = action?.let { it.width + if (time != null) gap else 0 } ?: 0
        val canShareLine = inline && !text.hasBlockParagraphs
        val tight = canShareLine && !hasFiles && user?.content?.replyTo == null && message !is RequestRecord &&
            agent?.interim.isNullOrBlank()
        val textWidth = if (tight) text.occupiedWidth() ?: body.width else body.width
        // The work title's minimum width can already accommodate the time, even
        // if the answer itself is very short. Use the actual width for both.
        val closed = constraints.constrainWidth(maxOf(textWidth, stampWidth + statusWidth))
        val open = expandedWidth?.let {
            constraints.constrainWidth(it.roundToPx() - horizontal.roundToPx() * 2).coerceAtLeast(closed)
        } ?: closed
        val origin = if (canShareLine && time != null && action == null) {
            text.inlineOrigin(time, ceil(space.small.toPx()).toInt(), body.height)
        } else null
        val placement = timestampMotion(closed, open, origin?.let { it.x + stampWidth }, motion.progress)
        val stampX = placement.width - stampWidth
        val separate = time != null && action != null && statusWidth > stampX
        val actionTop = body.height + rowGap
        val footerTop = actionTop + if (separate) requireNotNull(action).height + rowGap else 0
        val timeTop = placement.top(footerTop, origin?.y ?: footerTop)
        val footer = maxOf(
            action?.let { actionTop + it.height - body.height } ?: 0,
            time?.let { placement.footerHeight(footerTop + it.height - body.height) } ?: 0,
        )
        val inset = bottom?.roundToPx() ?: if (footer == 0) gap else rowGap
        val padding = horizontal.roundToPx()
        row?.closedWidth = closed + 2 * padding
        if (user != null) {
            val timeAlone = time != null && action == null && placement.lift == 0f && !hasFiles && user.error == null
            row?.trailingInk = if (timeAlone) padding + stampWidth else closed + 2 * padding
        }
        val height = body.height + footer + inset
        if (sending) delivery?.sentFrom(placement.width, height, timeTop)
        val transition = delivery.takeUnless { sending }
        val width = transition?.width(placement.width)?.let { constraints.constrainWidth(it) } ?: placement.width
        val measuredHeight = transition?.height(height)?.let { constraints.constrainHeight(it) } ?: height
        layout(width, measuredHeight) {
            body.placeRelative(0, 0)
            action?.placeRelative(0, actionTop)
            time?.placeRelative(width - stampWidth, transition?.stampTop(timeTop) ?: timeTop)
        }
    }
}

internal val LocalReadingWidth = androidx.compose.runtime.staticCompositionLocalOf { 760.dp }
internal val MessageRail: Dp
    @Composable get() = (LocalReadingWidth.current - 80.dp).coerceAtLeast(1.dp)
internal val MessageTouchTarget = 48.dp
@Composable
internal fun agentMessageWidth(touch: Boolean) =
    (MessageRail - (if (touch) 48.dp else 80.dp)).coerceAtLeast(1.dp)

/** The conversation rail is 680 dp at the preferred 760 dp reading width. Badges occupy no line. */
@Composable
internal fun MessageRow(
    outgoing: Boolean, touch: Boolean, modifier: Modifier, body: @Composable () -> Unit, badge: @Composable () -> Unit,
    badgeAtTop: Boolean = false,
) {
    val space = Aurora.spacing
    val row = LocalMessageInteraction.current
    val rail = MessageRail
    Layout(contents = listOf(body, badge), modifier = modifier.fillMaxWidth()) { (content, controls), constraints ->
        val gutter = if (touch || constraints.maxWidth <= 480.dp.roundToPx()) space.large else space.extraLarge
        val width = if (constraints.hasBoundedWidth) constraints.maxWidth else
            constraints.constrainWidth(rail.roundToPx() + gutter.roundToPx() * 2)
        val max = minOf(rail.roundToPx(), (width - gutter.roundToPx() * 2).coerceAtLeast(1))
        row?.railWidth = max
        val left = (width - max) / 2
        val item = content.single().measure(constraints.copy(minWidth = 0, minHeight = 0, maxWidth = max))
        val bodyX = if (outgoing) left + max - item.width else left
        val target = if (touch) MessageTouchTarget.roundToPx() else 32.dp.roundToPx()
        val button = controls.singleOrNull()?.measure(Constraints.fixed(target, target))
        layout(width, item.height) {
            item.placeRelative(bodyX, 0)
            if (button != null) {
                val gap = space.extraSmall.roundToPx()
                val offset = space.small.roundToPx()
                val x = if (touch) {
                    // Anchor outside the reading rail. On phones only a hold opens this popup.
                    val edge = if (outgoing) bodyX + item.width + gap else bodyX - gap - target
                    edge.coerceIn(0, (width - target).coerceAtLeast(0))
                } else {
                    val center = if (outgoing) bodyX - offset else bodyX + item.width + offset
                    val radius = 12.dp.roundToPx()
                    center.coerceIn(radius, (width - radius).coerceAtLeast(radius)) - target / 2
                }
                val y = if (badgeAtTop) 0 else item.height - if (touch) target + offset else target / 2 + 12.dp.roundToPx()
                button.placeRelative(x, y.coerceAtLeast(0), 2f)
            }
        }
    }
}

/** A one-pixel inset outline, including at fractional densities. No press-dependent shape. */
internal fun Modifier.messageSurface(
    base: Shape, fill: Color, stroke: Color?, header: MessageReveal = MessageReveal.Hidden,
    joinBottom: Boolean = false,
): Modifier {
    if (stroke == null) return background(fill, base)
    return drawWithCache {
        val joined = header.opacity
        val cap = base.joiningHeader(joined)
        val shape = if (joinBottom && cap is CornerBasedShape)
            cap.copy(bottomStart = CornerSize(0.dp), bottomEnd = CornerSize(0.dp)) else cap
        val border = AuroraDepth.hairline.toPx()
        val outer = shape.createOutline(size, layoutDirection, this)
        val top = border * (1f - joined)
        val bottom = if (joinBottom) 0f else border
        val bounds = Size((size.width - border * 2).coerceAtLeast(0f), (size.height - bottom - top).coerceAtLeast(0f))
        val inner = if (shape is CornerBasedShape) {
            fun inset(radius: CornerSize) = CornerSize((radius.toPx(size, this) - border).coerceAtLeast(0f))
            shape.copy(inset(shape.topStart), inset(shape.topEnd), inset(shape.bottomEnd), inset(shape.bottomStart))
        } else shape
        val inset = inner.createOutline(bounds, layoutDirection, this)
        onDrawBehind {
            drawOutline(outer, stroke)
            translate(border, top) { drawOutline(inset, fill) }
        }
    }
}

/** The moving top corners meet the independently painted disclosure. */
internal fun Shape.joiningHeader(fraction: Float): Shape {
    if (this !is CornerBasedShape || fraction <= 0f) return this
    val radius = 1f - fraction
    return copy(topStart = JoiningCorner(topStart, radius), topEnd = JoiningCorner(topEnd, radius))
}

private data class JoiningCorner(val original: CornerSize, val fraction: Float) : CornerSize {
    override fun toPx(shapeSize: Size, density: Density): Float = original.toPx(shapeSize, density) * fraction
}
