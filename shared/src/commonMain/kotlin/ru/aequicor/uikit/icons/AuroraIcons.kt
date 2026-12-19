package ru.aequicor.uikit.icons

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.unit.dp

object AuroraIcons {

    private fun vector(name: String, pathData: String, stroke: Boolean = false): ImageVector {
        val nodes = PathParser().parsePathString(pathData).toNodes()
        return ImageVector.Builder(
            name = name,
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f,
        ).addPath(
            pathData = nodes,
            fill = if (stroke) null else SolidColor(Color.Black),
            stroke = if (stroke) SolidColor(Color.Black) else null,
            strokeLineWidth = if (stroke) 1.8f else 0f,
            strokeLineCap = StrokeCap.Round,
            strokeLineJoin = StrokeJoin.Round,
        ).build()
    }

    val Home: ImageVector by lazy {
        vector("Home", "M10,20v-6h4v6h5v-8h3L12,3 2,12h3v8z")
    }

    val Sparkles: ImageVector by lazy {
        vector(
            "Sparkles",
            "M19,9l1.25,-2.75L23,5l-2.75,-1.25L19,1l-1.25,2.75L15,5l2.75,1.25L19,9z" +
                "M11.5,9.5L9,4 6.5,9.5 1,12l5.5,2.5L9,20l2.5,-5.5L17,12l-5.5,-2.5z" +
                "M19,15l-1.25,2.75L15,19l2.75,1.25L19,23l1.25,-2.75L23,19l-2.75,-1.25L19,15z",
        )
    }

    val Sun: ImageVector by lazy {
        vector(
            "Sun",
            "M12,7.8C14.32,7.8 16.2,9.68 16.2,12C16.2,14.32 14.32,16.2 12,16.2" +
                "C9.68,16.2 7.8,14.32 7.8,12C7.8,9.68 9.68,7.8 12,7.8Z" +
                "M12,2.5L12,5M12,19L12,21.5M2.5,12L5,12M19,12L21.5,12" +
                "M4.93,4.93L6.7,6.7M17.3,17.3L19.07,19.07M4.93,19.07L6.7,17.3M17.3,6.7L19.07,4.93",
            stroke = true,
        )
    }

    val Moon: ImageVector by lazy {
        vector(
            "Moon",
            "M12,3c-4.97,0 -9,4.03 -9,9s4.03,9 9,9 9,-4.03 9,-9c0,-0.46 -0.04,-0.92 -0.1,-1.36" +
                " -0.98,1.37 -2.58,2.26 -4.4,2.26 -2.98,0 -5.4,-2.42 -5.4,-5.4 0,-1.81 0.89,-3.42" +
                " 2.26,-4.4 -0.44,-0.06 -0.9,-0.1 -1.36,-0.1z",
        )
    }

    val Aurora: ImageVector by lazy {
        vector(
            "Aurora",
            "M7,20C5.8,17 8.2,14.5 7,11.5C6,9 8,6.5 7,4" +
                "M12,20.5C10.8,17.5 13.2,15 12,12C11,9.5 13,7 12,4.5" +
                "M17,20C15.8,17 18.2,14.5 17,11.5C16,9 18,6.5 17,4",
            stroke = true,
        )
    }

    val Menu: ImageVector by lazy {
        vector("Menu", "M3,18h18v-2H3v2zM3,13h18v-2H3v2zM3,6v2h18V6H3z")
    }

    val ChevronDown: ImageVector by lazy {
        vector("ChevronDown", "M7.41,8.59L12,13.17l4.59,-4.58L18,10l-6,6 -6,-6 1.41,-1.41z")
    }

    val ChevronRight: ImageVector by lazy {
        vector("ChevronRight", "M8.59,16.59L13.17,12 8.59,7.41 10,6l6,6 -6,6 -1.41,-1.41z")
    }

    val ChevronLeft: ImageVector by lazy {
        vector("ChevronLeft", "M15.41,16.59L10.83,12l4.58,-4.59L14,6l-6,6 6,6 1.41,-1.41z")
    }

    val Check: ImageVector by lazy {
        vector("Check", "M9,16.17L4.83,12l-1.42,1.41L9,19 21,7l-1.41,-1.41z")
    }

    val Close: ImageVector by lazy {
        vector("Close", "M19,6.41L17.59,5 12,10.59 6.41,5 5,6.41 10.59,12 5,17.59 6.41,19 12,13.41 17.59,19 19,17.59 13.41,12z")
    }

    val Replay: ImageVector by lazy {
        vector("Replay", "M12,5V1L7,6l5,5V7c3.31,0 6,2.69 6,6s-2.69,6 -6,6 -6,-2.69 -6,-6H4c0,4.42 3.58,8 8,8s8,-3.58 8,-8 -3.58,-8 -8,-8z")
    }

    val Play: ImageVector by lazy {
        vector("Play", "M8,5v14l11,-7z")
    }

    val Star: ImageVector by lazy {
        vector("Star", "M12,17.27L18.18,21l-1.64,-7.03L22,9.24l-7.19,-0.61L12,2 9.19,8.63 2,9.24l5.46,4.73L5.82,21z")
    }

    val GridView: ImageVector by lazy {
        vector("GridView", "M3,3h8v8H3V3zM13,3h8v8h-8V3zM3,13h8v8H3v-8zM13,13h8v8h-8v-8z")
    }

    val Widgets: ImageVector by lazy {
        vector("Widgets", "M13,13v8h8v-8H13zM3,21h8v-8H3V21zM3,3v8h8V3H3zM16.66,1.69L11,7.34L16.66,13l5.66,-5.66L16.66,1.69z")
    }

    val Image: ImageVector by lazy {
        vector("Image", "M21,19V5c0,-1.1 -0.9,-2 -2,-2H5c-1.1,0 -2,0.9 -2,2v14c0,1.1 0.9,2 2,2h14c1.1,0 2,-0.9 2,-2zM8.5,13.5l2.5,3.01L14.5,12l4.5,6H5l3.5,-4.5z")
    }

    val Palette: ImageVector by lazy {
        vector(
            "Palette",
            "M12,3c-4.97,0 -9,4.03 -9,9s4.03,9 9,9c0.83,0 1.5,-0.67 1.5,-1.5 0,-0.39 -0.15,-0.74" +
                " -0.39,-1.01 -0.23,-0.26 -0.38,-0.61 -0.38,-0.99 0,-0.83 0.67,-1.5 1.5,-1.5L16,16" +
                "c2.76,0 5,-2.24 5,-5 0,-4.42 -4.03,-8 -9,-8zM6.5,12c-0.83,0 -1.5,-0.67 -1.5,-1.5" +
                "S5.67,9 6.5,9 8,9.67 8,10.5 7.33,12 6.5,12zM9.5,8C8.67,8 8,7.33 8,6.5S8.67,5 9.5,5" +
                "s1.5,0.67 1.5,1.5S10.33,8 9.5,8zM14.5,8c-0.83,0 -1.5,-0.67 -1.5,-1.5S13.67,5 14.5,5" +
                "s1.5,0.67 1.5,1.5S15.33,8 14.5,8zM17.5,12c-0.83,0 -1.5,-0.67 -1.5,-1.5S16.67,9 17.5,9" +
                "s1.5,0.67 1.5,1.5 -0.67,1.5 -1.5,1.5z",
        )
    }

    val Type: ImageVector by lazy {
        vector("Type", "M5,4v3h5.5v12h3V7H19V4H5z")
    }

    val Code: ImageVector by lazy {
        vector("Code", "M9.4,16.6L4.8,12l4.6,-4.6L8,6l-6,6 6,6 1.4,-1.4zM14.6,16.6l4.6,-4.6 -4.6,-4.6L16,6l6,6 -6,6 -1.4,-1.4z")
    }

    val Copy: ImageVector by lazy {
        vector("Copy", "M16,1H4C2.9,1 2,1.9 2,3v14h2V3h14V1zM19,5H8C6.9,5 6,5.9 6,7v14c0,1.1 0.9,2 2,2h11c1.1,0 2,-0.9 2,-2V7c0,-1.1 -0.9,-2 -2,-2zM19,21H8V7h11v14z")
    }

    val Search: ImageVector by lazy {
        vector("Search", "M15.5,14h-0.79l-0.28,-0.27C15.41,12.59 16,11.11 16,9.5 16,5.91 13.09,3 9.5,3S3,5.91 3,9.5 5.91,16 9.5,16c1.61,0 3.09,-0.59 4.23,-1.57l0.27,0.28v0.79l5,4.99L20.49,19l-4.99,-5zM9.5,14C7.01,14 5,11.99 5,9.5S7.01,5 9.5,5 14,7.01 14,9.5 11.99,14 9.5,14z")
    }

    val Add: ImageVector by lazy {
        vector("Add", "M19,13h-6v6h-2v-6H5v-2h6V5h2v6h6v2z")
    }

    val Tasks: ImageVector by lazy {
        vector(
            "Tasks",
            "M4.5,4.5L19.5,4.5L19.5,19.5L4.5,19.5ZM8,9.5L16,9.5M8,14.5L11,14.5M12.8,15.2L14.5,16.9L18,13.4",
            stroke = true,
        )
    }
}
