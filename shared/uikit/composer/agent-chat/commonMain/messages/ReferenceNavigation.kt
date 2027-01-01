package ru.aequicor.uikit.chat

import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onPlaced
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextRange
import kotlin.math.abs
import ru.aequicor.uikit.motion.ReferenceGlow
import ru.aequicor.uikit.motion.ReplyJumpScenario
import ru.aequicor.uikit.motion.observeMotion
import ru.aequicor.uikit.motion.revealReference
import ru.aequicor.uikit.motion.DisclosureViewport
import ru.aequicor.uikit.theme.Aurora
import ru.aequicor.uikit.i18n.ai_chat.AuroraStrings as S

/** Identity distinguishes consecutive clicks on the same source. */
internal class ReferenceJump(val id: String, val target: MessageTarget) {
    val glow = ReferenceGlow()
}

internal class ReferenceNavigation : NestedScrollConnection {
    val rows = mutableMapOf<String, MessageInteraction>()
    val fragments = mutableSetOf<MessageInteraction>()
    private var heading: ReferenceJump? = null
    private var headingOffset: Int? = null

    fun holdHeading(id: String, target: MessageTarget, offset: Int?) {
        cancel()
        heading = ReferenceJump(id, target)
        headingOffset = offset
    }

    fun applyHeading(projection: TranscriptRows, list: LazyListState) {
        val request = heading ?: return
        heading = null
        val index = projection.position(request.id, request.target) ?: return
        // In a reversed list the lower edge of the preceding row is the
        // heading's top. It stays fixed when the first output slice grows.
        val top = headingOffset
        if (top != null && index + 1 < projection.size) list.requestScrollToItem(index + 1, -top)
        else list.requestScrollToItem(index)
    }

    private var frame: LayoutCoordinates? = null
    var pending by mutableStateOf<ReferenceJump?>(null)
    var marked by mutableStateOf<ReferenceJump?>(null)
        private set
    val modifier = Modifier.nestedScroll(this).onPlaced { frame = it }

    fun cancel() {
        heading = null
        pending = null
        marked = null
    }

    override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
        if (source == NestedScrollSource.UserInput && available.y != 0f) cancel()
        return Offset.Zero
    }

    private fun find(id: String, address: MessageTarget): MessageRegion? {
        fun MessageInteraction.match() = regions.firstOrNull {
            it.target == address && it.coordinates?.isAttached == true
        }
        rows[id]?.match()?.let { return it }
        for (owner in fragments) if (owner.id == id) owner.match()?.let { return it }
        return null
    }

    /** Coordinates are relative to the feed and intentionally not clipped by its edges. */
    private fun bounds(region: MessageRegion, range: TextRange?): Pair<Float, Float>? {
        val viewport = frame?.takeIf { it.isAttached } ?: return null
        val box = region.coordinates?.takeIf { it.isAttached && it.size.height > 0 } ?: return null
        val text = region.textCoordinates?.takeIf { it.isAttached }
        val layout = region.textLayout
        if (range != null && text != null && layout != null && !range.collapsed &&
            range.min >= 0 && range.max <= layout.layoutInput.text.length) {
            val top = viewport.localPositionOf(text, Offset.Zero).y
            return top + layout.getBoundingBox(range.min).top to top + layout.getBoundingBox(range.max - 1).bottom
        }
        val top = viewport.localPositionOf(box, Offset.Zero).y
        return top to top + box.size.height
    }

    @Composable
    fun Follow(
        ui: ChatUi, list: LazyListState, anchor: DisclosureViewport,
        header: Int, footer: Int, height: Int, projection: TranscriptRows,
    ) {
        observeMotion(ReplyJumpScenario) {
            mapOf("alpha" to (marked?.glow?.alpha ?: 0f))
        }
        val request = pending ?: return
        val gap = with(LocalDensity.current) { Aurora.spacing.medium.roundToPx() }
        val top by rememberUpdatedState((header + gap).toFloat())
        val bottom by rememberUpdatedState((height - footer - gap).toFloat().coerceAtLeast(top))
        val motion = Aurora.motion
        // A new streaming chunk can change many row indices, but must not
        // restart the trip or its highlight clock.
        val rowsNow by rememberUpdatedState(projection)
        LaunchedEffect(request, list) {
            fun currentIndex(target: MessageTarget): Int? =
                if (pending === request) rowsNow.position(request.id, target) else null

            suspend fun approach(target: MessageTarget): Boolean {
                val address = target.copy(range = null)
                fun rect() = find(request.id, address)?.let { bounds(it, target.range) }
                fun delta(): Float? {
                    val (start, end) = rect() ?: return null
                    if (end - start >= bottom - top) return top - start
                    return (top + bottom - start - end) * .5f
                }
                fun visible(): Boolean {
                    val (start, end) = rect() ?: return false
                    return if (end - start > bottom - top) abs(start - top) <= 1f
                    else start >= top - 1f && end <= bottom + 1f
                }
                if (currentIndex(target) == null) return false
                if (!visible()) {
                    list.revealReference(motion, { currentIndex(target) }, ::delta)
                }
                if (pending !== request) return false
                // Nested disclosure animations can insert a target after the
                // first layout. Allow the last measurement to settle before marking.
                if (rect() == null && currentIndex(target) != null) {
                    val start = withFrameNanos { it }
                    while (pending === request && rect() == null &&
                        withFrameNanos { it } - start < motion.slow.inWholeNanoseconds) {
                        if (currentIndex(target) == null) break
                    }
                }
                if (pending !== request || currentIndex(target) == null) return false
                if (!visible() && rect() != null) {
                    list.revealReference(motion, { currentIndex(target) }, ::delta)
                }
                val (start, end) = rect() ?: return false
                return pending === request && start < bottom && end > top
            }

            try {
                anchor.release()
                val reached = approach(request.target)
                if (pending !== request) return@LaunchedEffect
                val destination = when {
                    reached -> request
                    else -> {
                        ui.notice = S.ChatUnavailable
                        if (request.target.part == MessagePart.Body || !approach(MessageTarget())) return@LaunchedEffect
                        ReferenceJump(request.id, MessageTarget())
                    }
                }
                if (pending === request) {
                    marked = destination
                    destination.glow.show(motion)
                }
            } finally {
                if (pending === request) cancel()
            }
        }
    }
}
