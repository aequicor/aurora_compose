// Adapted from Heartbeat-v2 AI Studio, da87a37b (imageeditor/ImageEditorCanvas.kt).
package ru.aequicor.uikit.chat

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculateCentroid
import androidx.compose.foundation.gestures.calculatePan
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.ClipOp
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.PointerType
import androidx.compose.ui.input.pointer.isCtrlPressed
import androidx.compose.ui.input.pointer.isSecondaryPressed
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntRect
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.roundToInt
import ru.aequicor.uikit.primitives.auroraClickable
import ru.aequicor.uikit.theme.Aurora
import ru.aequicor.uikit.tokens.AuroraColors
import ru.aequicor.uikit.i18n.ai_chat.AuroraStrings as S

@Composable
internal fun ImageEditorCanvas(
    original: ImageBitmap,
    document: ImageEditDocument,
    tool: ImageEditorTool?,
    settings: ImageEditorToolSettings,
    crop: IntRect?,
    viewport: ImageEditorViewport,
    onViewport: (ImageEditorViewport) -> Unit,
    onPan: (Offset) -> Unit,
    onCrop: (IntRect) -> Unit,
    onAnnotation: (ImageEditAnnotation) -> Unit,
    onPoint: (Offset) -> Unit,
    onMark: (Int) -> Unit,
    onZoomAnchor: (Offset) -> Unit,
    modifier: Modifier = Modifier,
    overlay: @Composable BoxScope.(Rect, IntSize) -> Unit = { _, _ -> },
) {
    val colors = Aurora.colors
    val canvasLabel = S.ChatCanvas.text
    var canvasSize by remember { mutableStateOf(IntSize.Zero) }
    var pending by remember { mutableStateOf<ImageEditAnnotation?>(null) }
    var cropPreview by remember { mutableStateOf<IntRect?>(null) }
    val density = LocalDensity.current.density
    val viewportState by rememberUpdatedState(viewport)
    val settingsState by rememberUpdatedState(settings)
    val cropState by rememberUpdatedState(crop)
    val viewportChange by rememberUpdatedState(onViewport)
    val panChange by rememberUpdatedState(onPan)
    val cropChange by rememberUpdatedState(onCrop)
    val annotationChange by rememberUpdatedState(onAnnotation)
    val pointChange by rememberUpdatedState(onPoint)
    val zoomAnchorChange by rememberUpdatedState(onZoomAnchor)
    val imageBounds = viewport.bounds(canvasSize, document.size, density)
    Box(
        modifier.clipToBounds().onSizeChanged { canvasSize = it }
            .pointerInput(document.size, density) {
                awaitPointerEventScope {
                    while (true) {
                        val event = awaitPointerEvent(PointerEventPass.Main)
                        val pointer = event.changes.firstOrNull() ?: continue
                        when (event.type) {
                            PointerEventType.Scroll, PointerEventType.PanMove -> {
                                if (pointer.isConsumed) continue
                                if (event.keyboardModifiers.isCtrlPressed) {
                                    val factor = if (pointer.scrollDelta.y < 0) 1.12f else .89f
                                    viewportChange(viewportState.zoomAt(factor, pointer.position, size))
                                    pointer.consume()
                                    continue
                                }
                                val delta = if (event.type == PointerEventType.Scroll) {
                                    pointer.scrollDelta * 10.dp.toPx()
                                } else pointer.panOffset
                                if (delta == Offset.Zero) continue
                                panChange(-delta)
                                pointer.consume()
                            }
                            PointerEventType.Move, PointerEventType.Enter, PointerEventType.Press -> {
                                if (pointer.type != PointerType.Mouse) continue
                                if (viewportState.bounds(size, document.size, density).contains(pointer.position)) {
                                    zoomAnchorChange(pointer.position - Offset(size.width / 2f, size.height / 2f))
                                }
                            }
                        }
                    }
                }
            },
    ) {
        Canvas(
            Modifier.fillMaxSize().testTag("chat-canvas").semantics { contentDescription = canvasLabel }
                .pointerInput(tool, document.size, density) {
                    awaitEachGesture {
                        val down = awaitFirstDown()
                        if (currentEvent.buttons.isSecondaryPressed) return@awaitEachGesture
                        val initialViewport = viewportState
                        val bounds = initialViewport.bounds(size, document.size, density)
                        if (bounds.width <= 0f) return@awaitEachGesture
                        val inside = bounds.contains(down.position)
                        val start = bounds.toImage(down.position, document.size)
                        val initialCrop = cropState
                        val screenCrop = initialCrop?.let { bounds.toCanvas(it, document.size) }
                        val handle = screenCrop?.let { target ->
                            cropHandles.minBy { (target.at(it) - down.position).getDistance() }
                                .takeIf { (target.at(it) - down.position).getDistance() <= 12.dp.toPx() }
                        }
                        val moveCrop = initialCrop != null && screenCrop?.contains(down.position) == true
                        val points = mutableListOf(start)
                        var localViewport = initialViewport
                        var editedCrop: IntRect? = null
                        var moved = false
                        var pinch = false
                        var last = start
                        val activeSettings = settingsState
                        down.consume()
                        try {
                            while (true) {
                                val event = awaitPointerEvent()
                                if (event.type == PointerEventType.Scroll || event.type == PointerEventType.PanMove) continue
                                val change = event.changes.firstOrNull { it.id == down.id }
                                val multiple = event.changes.count { it.pressed || it.previousPressed } > 1
                                if (multiple) {
                                    pinch = true
                                    pending = null
                                    cropPreview = null
                                    val anchor = event.calculateCentroid(useCurrent = false)
                                    if (anchor != Offset.Unspecified) {
                                        localViewport = localViewport.zoomAt(event.calculateZoom(), anchor, size, event.calculatePan())
                                        viewportChange(localViewport)
                                    }
                                    event.changes.forEach { it.consume() }
                                }
                                if (change == null || change.isConsumed && !pinch) return@awaitEachGesture
                                if (!change.pressed) break
                                if (pinch || change.position == change.previousPosition) continue
                                moved = moved || (change.position - down.position).getDistance() > viewConfiguration.touchSlop
                                val currentBounds = viewportState.bounds(size, document.size, density)
                                last = currentBounds.toImage(change.position, document.size)
                                if (!inside && handle == null || tool == null) {
                                    localViewport = localViewport.copy(pan = localViewport.pan + change.position - change.previousPosition)
                                    viewportChange(localViewport)
                                } else when (tool) {
                                    ImageEditorTool.Crop -> {
                                        editedCrop = when {
                                            initialCrop != null && handle != null ->
                                                activeSettings.aspect.resize(initialCrop, handle, last - start, document.size)
                                            initialCrop != null && moveCrop -> initialCrop.moveBy(last - start, document.size)
                                            else -> activeSettings.aspect.fromDrag(start, last, document.size)
                                        }
                                        cropPreview = editedCrop
                                    }
                                    ImageEditorTool.Brush -> {
                                        points += last
                                        pending = activeSettings.brush(points.toList())
                                    }
                                    ImageEditorTool.Shapes -> pending = activeSettings.shape(start, last)
                                    else -> Unit
                                }
                                change.consume()
                            }
                            if (pinch || !inside && handle == null) return@awaitEachGesture
                            when (tool) {
                                ImageEditorTool.Crop -> editedCrop?.let(cropChange)
                                ImageEditorTool.Brush -> annotationChange(activeSettings.brush(points.toList()))
                                ImageEditorTool.Shapes -> if ((last - start).getDistance() >= 1f) {
                                    annotationChange(activeSettings.shape(start, last))
                                }
                                ImageEditorTool.Mark, ImageEditorTool.Text -> if (!moved) pointChange(start)
                                null -> Unit
                            }
                        } finally {
                            pending = null
                            cropPreview = null
                        }
                    }
                },
        ) {
            if (imageBounds.width > 0f) {
                drawImageEdit(original, document, imageBounds.topLeft, imageBounds.width / document.size.width, pending)
                (cropPreview ?: crop)?.let { drawCrop(imageBounds, imageBounds.toCanvas(it, document.size), colors) }
            }
        }
        if (imageBounds.width > 0f) {
            document.description.marks.forEachIndexed { index, mark ->
                val at = imageBounds.pixelCenter(mark.x, mark.y, document.size)
                ImageMarkBadge(mark, index + 1, at, onClick = { onMark(index) })
            }
            overlay(imageBounds, canvasSize)
        }
    }
}

@Composable
internal fun ImageMarkBadge(mark: ImageMark, number: Int, at: Offset, onClick: () -> Unit) {
    val colors = Aurora.colors
    val label = S.ChatMark.text
    val radius = with(LocalDensity.current) { (28.dp / 2).roundToPx() }
    Box(
        Modifier.offset { IntOffset(at.x.roundToInt() - radius, at.y.roundToInt() - radius) }
            .size(28.dp)
            .semantics { contentDescription = "$label $number · ${mark.name}" }
            .auroraClickable(CircleShape, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Box(
            Modifier.size(22.dp).background(colors.primary, CircleShape)
                .border(1.dp, colors.onPrimary, CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            BasicText(number.toString(), style = Aurora.typography.caption.copy(
                color = colors.onPrimary, fontSize = 13.sp, fontWeight = FontWeight.SemiBold,
            ), maxLines = 1)
        }
    }
}

internal fun Rect.pixelCenter(x: Int, y: Int, size: IntSize): Offset =
    Offset(left + (x + 0.5f) * width / size.width, top + (y + 0.5f) * height / size.height)


private fun Rect.toImage(point: Offset, image: IntSize): Offset = Offset(
    ((point.x - left) / width * image.width).coerceIn(0f, image.width.toFloat()),
    ((point.y - top) / height * image.height).coerceIn(0f, image.height.toFloat()),
)

private fun Rect.toCanvas(rect: IntRect, image: IntSize): Rect = Rect(
    left + rect.left * width / image.width, top + rect.top * height / image.height,
    left + rect.right * width / image.width, top + rect.bottom * height / image.height,
)

private fun IntRect.moveBy(delta: Offset, image: IntSize): IntRect {
    val x = (left + delta.x).roundToInt().coerceIn(0, image.width - width)
    val y = (top + delta.y).roundToInt().coerceIn(0, image.height - height)
    return IntRect(x, y, x + width, y + height)
}

private val cropHandles = listOf(
    Offset(0f, 0f), Offset(0.5f, 0f), Offset(1f, 0f), Offset(1f, 0.5f),
    Offset(1f, 1f), Offset(0.5f, 1f), Offset(0f, 1f), Offset(0f, 0.5f),
)

private fun Rect.at(fraction: Offset): Offset = Offset(left + width * fraction.x, top + height * fraction.y)

private fun DrawScope.drawCrop(image: Rect, crop: Rect, colors: AuroraColors) {
    clipRect(crop.left, crop.top, crop.right, crop.bottom, clipOp = ClipOp.Difference) {
        drawRect(Color.Black.copy(alpha = .65f), image.topLeft, image.size)
    }
    val guide = Color.White.copy(alpha = .62f)
    for (third in 1..2) {
        val x = crop.left + crop.width * third / 3
        val y = crop.top + crop.height * third / 3
        drawLine(guide, Offset(x, crop.top), Offset(x, crop.bottom), 1.dp.toPx())
        drawLine(guide, Offset(crop.left, y), Offset(crop.right, y), 1.dp.toPx())
    }
    drawRect(Color.White, crop.topLeft, crop.size, style = Stroke(1.dp.toPx()))
    val handle = 8.dp.toPx()
    for (position in cropHandles) {
        val at = crop.at(position) - Offset(handle / 2, handle / 2)
        drawRect(Color.White, at, Size(handle, handle))
        drawRect(colors.primary, at, Size(handle, handle), style = Stroke(1.dp.toPx()))
    }
}
