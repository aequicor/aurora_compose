package ru.aequicor.uikit.chat

import androidx.compose.foundation.gestures.scrollBy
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
import ru.aequicor.uikit.motion.DisclosureViewport
import ru.aequicor.uikit.theme.Aurora
import ru.aequicor.uikit.tokens.AuroraStrings as S

/** Identity distinguishes consecutive clicks on the same source. */
internal class ReferenceJump(val id: String, val target: MessageTarget)

internal class ReferenceNavigation : NestedScrollConnection {
    val rows = mutableMapOf<String, MessageInteraction>()
    val fragments = mutableSetOf<MessageInteraction>()
    private var heading: ReferenceJump? = null
    private var headingOffset: Int? = null

    fun holdHeading(id: String, target: MessageTarget, offset: Int?) {
        heading = ReferenceJump(id, target)
        headingOffset = offset
    }

    fun applyHeading(projection: TranscriptRows, list: LazyListState) {
        val request = heading ?: return
        heading = null
        val index = projection.position(request.id, request.target) ?: return
        // Offsets are measured from the bottom in the reversed conversation.
        list.requestScrollToItem(index, -(headingOffset ?: 0))
    }

    private var frame: LayoutCoordinates? = null
    var pending by mutableStateOf<ReferenceJump?>(null)
    var marked by mutableStateOf<ReferenceJump?>(null)
    val modifier = Modifier.nestedScroll(this).onPlaced { frame = it }

    fun cancel() {
        pending = null
        marked = null
    }

    override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
        if (source == NestedScrollSource.UserInput && available.y != 0f) pending = null
        return Offset.Zero
    }

    /** Use unclipped coordinates. A long tool output may start above the viewport. */
    private fun position(region: MessageRegion): Pair<Float,Float>? {
        val list = frame?.takeIf { it.isAttached } ?: return null
        val box = region.coordinates?.takeIf { it.isAttached } ?: return null
        val text = region.textCoordinates?.takeIf { it.isAttached }
        val layout = region.textLayout
        val range = pending?.target?.range
        if (range != null && text != null && layout != null && !range.collapsed &&
            range.min >= 0 && range.max <= layout.layoutInput.text.length) {
            val top = list.localPositionOf(text, Offset.Zero).y
            return top + layout.getBoundingBox(range.min).top to top + layout.getBoundingBox(range.max - 1).bottom
        }
        val top = list.localPositionOf(box, Offset.Zero).y
        return top to top + box.size.height
    }

    @Composable
    fun Follow(
        ui: ChatUi, list: LazyListState, anchor: DisclosureViewport,
        header: Int, footer: Int, height: Int, projection: TranscriptRows,
    ) {
        val request = pending ?: return
        val gap = with(LocalDensity.current) { Aurora.spacing.medium.roundToPx() }
        val duration = Aurora.motion.slow.inWholeNanoseconds
        LaunchedEffect(request, header, footer, height, list, projection) {
            val index = projection.position(request.id, request.target)
            if (index == null) {
                pending = null
                ui.notice = S.ChatUnavailable
                return@LaunchedEffect
            }
            anchor.release()
            if (list.layoutInfo.visibleItemsInfo.none { it.index == index }) {
                list.scrollToItem(index)
            }
            val low = (header + gap).toFloat()
            val high = (height - footer - gap).toFloat().coerceAtLeast(low)
            val start = withFrameNanos { it }
            var elapsed = 0L
            var quiet = 0
            var target: MessageRegion? = null
            val location = request.target.copy(range = null)
            // An expanded history and a nested tool may both be changing height.
            // Let them finish before deciding that a stored source has disappeared.
            while (pending === request && (elapsed <= duration || quiet < 3)) {
                elapsed = withFrameNanos { it } - start
                if (list.isScrollInProgress || pending !== request) break
                val areas = rows[request.id]?.regions.orEmpty() + fragments.filter { it.id == request.id }.flatMap { it.regions }
                target = areas.firstOrNull { it.target == location && it.coordinates?.isAttached == true }
                val region = target ?: areas.firstOrNull { it.target.part == MessagePart.Body }
                val rect = region?.let(::position)
                val delta = when {
                    rect == null -> 0f
                    rect.first < low || rect.second - rect.first > high - low -> low - rect.first
                    rect.second > high -> high - rect.second
                    else -> 0f
                }
                val moved = if (kotlin.math.abs(delta) > .5f) list.scrollBy(delta) else 0f
                if (kotlin.math.abs(moved) < .5f) quiet++ else quiet = 0
                if (elapsed > duration * 3 && elapsed > 500_000_000L) break
            }
            if (pending === request) {
                marked = if (target != null) request else {
                    ui.notice = S.ChatUnavailable
                    ReferenceJump(request.id, MessageTarget())
                }
                pending = null
            }
        }
    }
}
