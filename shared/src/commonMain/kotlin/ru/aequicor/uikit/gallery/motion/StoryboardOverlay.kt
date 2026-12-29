package ru.aequicor.uikit.gallery.motion

import androidx.compose.foundation.background
import androidx.compose.foundation.focusGroup
import androidx.compose.foundation.focusable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.hoverable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.key.*
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import ru.aequicor.uikit.components.AuroraIconButton
import ru.aequicor.uikit.gallery.GalleryPreferences
import ru.aequicor.uikit.icons.AuroraIcons
import ru.aequicor.uikit.primitives.CanvasOverlay
import ru.aequicor.uikit.primitives.keyboardFocusRing
import ru.aequicor.uikit.motion.smoothContentSize
import ru.aequicor.uikit.theme.Aurora
import ru.aequicor.uikit.tokens.AuroraStrings

internal expect fun Modifier.horizontalResizeCursor(): Modifier

internal class StoryboardWindow(val preferences: GalleryPreferences?) {
    var layer by mutableStateOf<(@Composable () -> Unit)?>(null)
}

internal val LocalStoryboardWindow = staticCompositionLocalOf<StoryboardWindow?> { null }

/** Like Heartbeat's ComposeWindowOverlay, the layer sits above both the rail and the toolbar. */
@Composable
internal fun StoryboardHost(preferences: GalleryPreferences? = null, content: @Composable () -> Unit) {
    val host = remember(preferences) { StoryboardWindow(preferences) }
    val layer = host.layer
    CompositionLocalProvider(LocalStoryboardWindow provides host) {
        Box(Modifier.fillMaxSize()) {
            val covered = if (layer == null) Modifier else Modifier.clearAndSetSemantics { hideFromAccessibility() }
                .focusProperties { canFocus = false }
            Box(Modifier.fillMaxSize().then(covered)) { content() }
            layer?.invoke()
        }
    }
}

@Composable
internal expect fun StoryboardSurface(
    title: String,
    onDismiss: () -> Unit,
    content: @Composable () -> Unit,
)

@Composable
internal fun StoryboardOverlay(
    title: String,
    onDismiss: () -> Unit,
    content: @Composable () -> Unit,
) {
    val heading = AuroraStrings.Storyboard.text
    CanvasOverlay()
    val caption = "$heading · $title"
    StoryboardSurface(caption, onDismiss) {
        StoryboardPanel(caption, onDismiss, content)
    }
}

@Composable
private fun StoryboardPanel(
    caption: String,
    onDismiss: () -> Unit,
    content: @Composable () -> Unit,
) {
    val focus = remember { FocusRequester() }
    val close = AuroraStrings.CloseStoryboard.text
    var width by rememberStoryboardSize("storyboard.width", 1240f)
    BoxWithConstraints(
        Modifier.fillMaxSize().background(Color.Black.copy(alpha = .44f)).testTag("storyboard-overlay")
            .onPreviewKeyEvent {
                if (it.key == Key.Escape && it.type == KeyEventType.KeyDown) {
                    onDismiss()
                    true
                } else false
            }.focusGroup(),
        contentAlignment = Alignment.Center,
    ) {
        val compact = maxWidth < 760.dp
        val available = if (compact) maxWidth else maxWidth - 48.dp
        val range = minOf(760f, available.value)..available.value
        val panelWidth = width.coerceIn(range)
        Box(Modifier.fillMaxSize().pointerInput(Unit) { detectTapGestures { onDismiss() } })
        val shape = if (compact) androidx.compose.ui.graphics.RectangleShape else Aurora.shapes.large
        Box(Modifier.padding(vertical = if (compact) 0.dp else 24.dp).width(panelWidth.dp)
            .fillMaxHeight().testTag("storyboard-panel").clip(shape).background(Aurora.colors.background)
            .semantics { dialog(); paneTitle = caption }.pointerInput(Unit) { detectTapGestures { } }) {
            Column(Modifier.fillMaxSize()) {
                Row(Modifier.fillMaxWidth().padding(horizontal = if (compact) 16.dp else 24.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically) {
                    Text(caption, Modifier.weight(1f).padding(end = 8.dp).semantics { heading() }.smoothContentSize(),
                        style = Aurora.typography.titleLarge.copy(fontWeight = FontWeight.SemiBold))
                    AuroraIconButton(AuroraIcons.Close, close, onDismiss,
                        Modifier.testTag("storyboard-close").focusRequester(focus))
                    LaunchedEffect(focus) { focus.requestFocus() }
                }
                Box(Modifier.fillMaxWidth().height(1.dp).background(Aurora.colors.border))
                Box(Modifier.weight(1f).padding(if (compact) 12.dp else 24.dp)) { content() }
            }
            if (range.start < range.endInclusive) {
                for (left in listOf(true, false)) {
                    val label = if (left) AuroraStrings.LeftEdge else AuroraStrings.RightEdge
                    WidthHandle(label.text, panelWidth, range, if (left) -1 else 1,
                        Modifier.align(if (left) Alignment.CenterStart else Alignment.CenterEnd)) {
                        width = it.coerceIn(range)
                    }
                }
            }
        }
    }
}

@Composable
private fun WidthHandle(
    label: String, width: Float, range: ClosedFloatingPointRange<Float>, direction: Int,
    modifier: Modifier, resize: (Float) -> Unit,
) {
    val current by rememberUpdatedState(width)
    val change by rememberUpdatedState(resize)
    Box(modifier.width(12.dp).fillMaxHeight().horizontalResizeCursor().testTag("storyboard-edge-$direction")
        .keyboardFocusRing(Aurora.shapes.small)
        .semantics {
            contentDescription = label
            progressBarRangeInfo = ProgressBarRangeInfo(width, range)
            setProgress { resize(it); true }
        }.onPreviewKeyEvent {
            if (it.type != KeyEventType.KeyDown) return@onPreviewKeyEvent false
            when (it.key) {
                Key.DirectionLeft -> resize(width - direction * 32f)
                Key.DirectionRight -> resize(width + direction * 32f)
                else -> return@onPreviewKeyEvent false
            }
            true
        }.focusable().pointerInput(direction) {
            var target = current
            detectHorizontalDragGestures(onDragStart = { target = current }) { event, dx ->
                event.consume()
                target += direction * dx.toDp().value * 2f
                change(target)
            }
        }, contentAlignment = Alignment.Center) {
        Box(Modifier.width(3.dp).height(44.dp).background(Aurora.colors.borderStrong, Aurora.shapes.pill))
    }
}

@Composable
internal fun StoryboardWorkspace(
    preview: @Composable () -> Unit,
    controls: @Composable () -> Unit,
    frames: @Composable () -> Unit,
) {
    var fraction by rememberStoryboardSize("storyboard.previewFraction", DefaultPreviewFraction, max = 1f)
    BoxWithConstraints(Modifier.fillMaxSize()) {
        val gap = Aurora.spacing.extraLarge
        if (maxWidth >= 760.dp) {
            val available = (maxWidth - gap).value
            val range = minOf(360f, available / 2)..maxOf(available - 320f, available / 2)
            val width = (available * fraction).coerceIn(range)
            val ratio = width / available
            Row(Modifier.fillMaxSize()) {
                Column(Modifier.weight(ratio).verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(16.dp)) {
                    controls()
                    preview()
                }
                StoryboardDivider(width, range, available * DefaultPreviewFraction, Modifier.width(gap)) {
                    fraction = it.coerceIn(range) / available
                }
                Column(Modifier.weight(1f - ratio).verticalScroll(rememberScrollState())) { frames() }
            }
        } else {
            // Keep the scrubber fixed when a live example expands. The frame list scrolls
            // independently so a large phone thumbnail never pushes the preview off screen.
            Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Column(Modifier.fillMaxWidth().heightIn(max = this@BoxWithConstraints.maxHeight * .72f).verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    controls()
                    preview()
                }
                Column(Modifier.weight(1f).verticalScroll(rememberScrollState())) { frames() }
            }
        }
    }
}

private const val DefaultPreviewFraction = .42f

// Store the preferred size only after manual adjustment. Clamping on a smaller
// display must not overwrite the user's choice for a larger display.
@Composable
private fun rememberStoryboardSize(key: String, fallback: Float, max: Float = Float.MAX_VALUE): MutableFloatState {
    val preferences = LocalStoryboardWindow.current?.preferences
    val initial = remember(preferences, key) {
        runCatching { preferences?.read(key)?.toFloatOrNull() }.getOrNull()
            ?.takeIf { it.isFinite() && it > 0f && it < max } ?: fallback
    }
    val size = remember(preferences, key) { mutableFloatStateOf(initial) }
    DisposableEffect(preferences, key) {
        onDispose {
            if (size.floatValue != initial) {
                try {
                    preferences?.write(key, size.floatValue.toString())
                } catch (_: Exception) {
                    // The sandbox also works when persistent storage is unavailable.
                }
            }
        }
    }
    return size
}

@Composable
private fun StoryboardDivider(
    width: Float,
    range: ClosedFloatingPointRange<Float>,
    defaultWidth: Float,
    modifier: Modifier,
    resize: (Float) -> Unit,
) {
    val current by rememberUpdatedState(width)
    val change by rememberUpdatedState(resize)
    val interactions = remember { MutableInteractionSource() }
    val hovered by interactions.collectIsHoveredAsState()
    var dragging by remember { mutableStateOf(false) }
    val label = AuroraStrings.ResizePreview.text
    val reset = AuroraStrings.ResetWidth.text
    Box(
        modifier.fillMaxHeight().testTag("storyboard-splitter")
            .horizontalResizeCursor().hoverable(interactions)
            .keyboardFocusRing(Aurora.shapes.small)
            .semantics {
                contentDescription = label
                progressBarRangeInfo = ProgressBarRangeInfo(width, range)
                setProgress { resize(it); true }
                customActions = listOf(CustomAccessibilityAction(reset) { resize(defaultWidth); true })
            }
            .onPreviewKeyEvent {
                if (it.type != KeyEventType.KeyDown) return@onPreviewKeyEvent false
                when (it.key) {
                    Key.DirectionLeft -> resize(width - 16f)
                    Key.DirectionRight -> resize(width + 16f)
                    Key.MoveHome -> resize(defaultWidth)
                    else -> return@onPreviewKeyEvent false
                }
                true
            }.focusable().pointerInput(Unit) {
                awaitEachGesture {
                    val down = awaitFirstDown()
                    down.consume()
                    var target = current
                    dragging = true
                    try {
                        while (true) {
                            val event = awaitPointerEvent()
                            val pointer = event.changes.firstOrNull { it.id == down.id } ?: break
                            if (pointer.isConsumed) break
                            val dx = pointer.positionChange().x
                            if (dx != 0f) {
                                target += dx / density
                                change(target)
                            }
                            pointer.consume()
                            if (!pointer.pressed) break
                        }
                    } finally {
                        dragging = false
                    }
                }
            },
        contentAlignment = Alignment.Center,
    ) {
        Box(Modifier.width(1.dp).fillMaxHeight().background(Aurora.colors.border))
        Box(Modifier.width(4.dp).height(44.dp).background(
            if (dragging || hovered) Aurora.colors.primary else Aurora.colors.borderStrong, Aurora.shapes.pill,
        ))
    }
}
