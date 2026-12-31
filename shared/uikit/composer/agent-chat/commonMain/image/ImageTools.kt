package ru.aequicor.uikit.chat

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.IntSize

internal enum class ImageEditorTool { Crop, Text, Brush, Shapes, Mark }
internal data class ImageEditorToolSettings(
    val color: Color,
    val aspect: ImageCropAspect = ImageCropAspect.Free,
    val shape: ImageEditAnnotation.Shape.Kind = ImageEditAnnotation.Shape.Kind.Rectangle,
    val width: Int = 4,
    val fill: Color? = null,
    val textSize: Int = 24,
    val mono: Boolean = false,
) {
    fun brush(points: List<Offset>) = ImageEditAnnotation.Brush(points, color, width.toFloat())
    fun shape(from: Offset, to: Offset) = ImageEditAnnotation.Shape(shape, from, to, color, width.toFloat(), fill)
}

internal data class ImageDescription(val marks: List<ImageMark>) {
    fun crop(left: Int, top: Int, width: Int, height: Int) = ImageDescription(marks.mapNotNull { mark ->
        val x = mark.x - left
        val y = mark.y - top
        if (x in 0 until width && y in 0 until height) mark.copy(x = x, y = y) else null
    })
    fun rotateRight(height: Int) = ImageDescription(marks.map { it.copy(x = height - 1 - it.y, y = it.x) })
    fun resized(from: IntSize, to: IntSize) = marks.map {
        it.copy(
            x = ((it.x + .5) * to.width / from.width).toInt().coerceIn(0, to.width - 1),
            y = ((it.y + .5) * to.height / from.height).toInt().coerceIn(0, to.height - 1),
        )
    }
}
