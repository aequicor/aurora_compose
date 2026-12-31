package ru.aequicor.uikit.chat

import ru.aequicor.uikit.tokens.AuroraInternalApi
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.unit.dp

@AuroraInternalApi
object ChatIcons {
    private fun icon(name: String, path: String, fill: Boolean = false) =
        ImageVector.Builder(name, 24.dp, 24.dp, 24f, 24f).addPath(
            pathData = PathParser().parsePathString(path).toNodes(),
            fill = if (fill) SolidColor(Color.Black) else null,
            stroke = if (fill) null else SolidColor(Color.Black),
            strokeLineWidth = 1.8f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round,
        ).build()

    val ZoomOut = icon("ZoomOut", "M17 10.5a6.5 6.5 0 1 1 -13 0a6.5 6.5 0 1 1 13 0M15 15L21 21M8 10.5H13")
    val Stop = icon("Stop", "M7 5H17Q19 5 19 7V17Q19 19 17 19H7Q5 19 5 17V7Q5 5 7 5", true)
    val Attach = icon("Attach", "M20 11L12 19A6 6 0 0 1 3.5 10.5L12 2a4 4 0 0 1 5.65 5.65l-8.5 8.5a2 2 0 0 1-2.82-2.82L14 5.7")
    val Quote = icon("Quote", "M10 6H4V12H9Q9 16 5 18M20 6H14V12H19Q19 16 15 18")
    val Reply = icon("Reply", "M4 10H13C16.314 10 19 12.686 19 16V18M9 15L4 10L9 5")
    val ReferenceCopy = icon("ReferenceCopy",
        "M10 8H18a2 2 0 0 1 2 2V18a2 2 0 0 1-2 2H10a2 2 0 0 1-2-2V10a2 2 0 0 1 2-2Z" +
            "M6 4H14a2 2 0 0 1 2 2V14a2 2 0 0 1-2 2H6a2 2 0 0 1-2-2V6a2 2 0 0 1 2-2Z")
    val ReferenceQuote = icon("ReferenceQuote",
        "M10 12V6H4V12H10ZM10 12C10 16 8 18 5 19M20 12V6H14V12H20ZM20 12C20 16 18 18 15 19")
    val Edit = icon("Edit", "M15 5L19 9M4 16L3 21L8 20L21 7L17 3Z")
    val Minus = icon("Minus", "M5 12H19")
    val More = icon("More", "M4 11a1 1 0 1 1 0 2a1 1 0 1 1 0 -2M12 11a1 1 0 1 1 0 2a1 1 0 1 1 0 -2M20 11a1 1 0 1 1 0 2a1 1 0 1 1 0 -2")
    val File = icon("File", "M5 3H14L19 8V21H5ZM14 3V8H19M8 12H16M8 16H13")
    val Save = icon("Save", "M12 3V15M7 10L12 15L17 10M4 16V20H20V16")
    val Rotate = icon("Rotate", "M20 10A8 8 0 1 0 19 16M20 4V10H14")
    val Folder = icon("Folder", "M3 6H10L12 8H21V19H3ZM3 10H21")
    val Crop = icon("Crop", "M6 3V18H21M3 6H18V21")
    val Brush = icon("Brush", "M9 14L18 3Q21 1 21 5L11 16M10 15Q6 12 5 17L3 20Q12 22 10 15Z")
    val Square = icon("Square", "M4 4H20V20H4Z")
    val Circle = icon("Circle", "M21 12a9 9 0 1 1 -18 0a9 9 0 1 1 18 0Z")
    val Arrow = icon("Arrow", "M4 20L20 4M9 4H20V15")
}
