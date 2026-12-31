package ru.aequicor.uikit.motion

import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.onPlaced
import androidx.compose.ui.unit.IntSize
import kotlin.math.roundToInt
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import ru.aequicor.uikit.theme.Aurora

/** Each scrollable presentation owns a separate anchor. Child actions opt in at their
 * actual hit target so the anchor follows a nested row, even if its parent is resizing. */
internal val LocalDisclosureViewport = staticCompositionLocalOf<DisclosureViewport?> { null }

@Stable
internal class DisclosureTarget(private val owner: DisclosureViewport?, private val transitionNanos: Long) {
    internal var position: LayoutCoordinates? = null
    val modifier: Modifier = if (owner == null) Modifier else Modifier
        .onPlaced { position = it; owner.placed(this) }
        .onGloballyPositioned { position = it; owner.placed(this) }

    fun hold() { owner?.begin(this, transitionNanos) }
}

@Composable
internal fun rememberDisclosureTarget(): DisclosureTarget {
    val owner = LocalDisclosureViewport.current
    val motion = Aurora.motion
    val duration = maxOf(motion.fast, motion.normal, motion.slow).inWholeNanoseconds
    return remember(owner, duration) { DisclosureTarget(owner, duration) }
}

/**
 * Reverse LazyColumn measures from the end. Keep the tapped row at its original viewport Y
 * and transfer the displacement to the real scroll position. Translation bridges the frame
 * between a changed measurement and the list consuming that displacement.
 */
@Stable
internal class DisclosureViewport(
    private val list: LazyListState,
    private val scope: CoroutineScope,
) : NestedScrollConnection {
    private var viewport: LayoutCoordinates? = null
    private var viewportSize = IntSize.Zero
    private var target: DisclosureTarget? = null
    val holding: Boolean get() = target != null
    private var pinnedY = 0
    private var shift by mutableIntStateOf(0)
    private var revision = 0
    private var settle: Job? = null
    private var scroll: Job? = null

    val modifier = Modifier.nestedScroll(this)
        .graphicsLayer { translationY = shift.toFloat() }
        .onPlaced {
            if (viewportSize != IntSize.Zero && viewportSize != it.size) release()
            viewportSize = it.size
            viewport = it
        }

    private fun y(of: DisclosureTarget): Int? {
        val container = viewport?.takeIf { it.isAttached } ?: return null
        val element = of.position?.takeIf { it.isAttached } ?: return null
        return container.localPositionOf(element, Offset.Zero).y.roundToInt()
    }

    fun begin(next: DisclosureTarget, transitionNanos: Long) {
        val position = y(next) ?: return
        pinnedY = position + shift
        target = next
        scroll?.cancel()
        settle?.cancel()
        settle = scope.launch {
            // A short list can initially grow without displacing the button. Releasing
            // based on its Y alone misses the later frame where the list starts scrolling.
            val started = withFrameNanos { it }
            var elapsed = 0L
            var layout = list.layoutInfo
            var previous = revision
            var still = 0
            while (target === next && (elapsed < transitionNanos || still < 4)) {
                elapsed = withFrameNanos { it } - started
                // Some platforms defer the global-position callback when overflow
                // disappears and the list stops scrolling. Recheck the last placement.
                placed(next)
                val measured = list.layoutInfo
                if (measured === layout && revision == previous) still++ else still = 0
                previous = revision
                layout = measured
            }
            if (target === next) target = null
        }
    }

    fun placed(element: DisclosureTarget) {
        if (element !== target || list.isScrollInProgress) return
        val now = y(element) ?: return
        val delta = pinnedY - now
        if (shift == delta) return
        revision++
        shift = delta
        if (delta == 0 || scroll?.isActive == true) return
        scroll = scope.launch {
            if (target === element && !list.isScrollInProgress) list.dispatchRawDelta(shift.toFloat())
        }
    }

    fun release() {
        target = null
        settle?.cancel()
        scroll?.cancel()
        shift = 0
    }

    override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
        if (source != NestedScrollSource.UserInput || available.y == 0f) return Offset.Zero
        target = null
        settle?.cancel()
        scroll?.cancel()
        val consumed = available.y.coerceIn(-shift.coerceAtLeast(0).toFloat(), -shift.coerceAtMost(0).toFloat())
        shift += consumed.roundToInt()
        return Offset(0f, consumed)
    }
}
