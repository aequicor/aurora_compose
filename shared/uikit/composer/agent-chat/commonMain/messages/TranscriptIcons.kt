package ru.aequicor.uikit.chat

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.unit.dp

// Adapted from the Tabler and Lucide resources used by Heartbeat-v2.
// See docs/LICENSE-TABLER-ICONS.txt and docs/LICENSE-LUCIDE-ICONS.txt.
internal object TranscriptIcons {
    private fun glyph(name: String, vararg paths: String): ImageVector {
        val builder = ImageVector.Builder(name, 24.dp, 24.dp, 24f, 24f)
        for (path in paths) builder.addPath(
            pathData = PathParser().parsePathString(path).toNodes(),
            stroke = SolidColor(Color.Black), strokeLineWidth = 2f,
            strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round,
        )
        return builder.build()
    }

    val Search by lazy { glyph("Search",
        "M10 10m-7 0a7 7 0 1 0 14 0a7 7 0 1 0 -14 0",
        "M21 21l-6 -6",
    ) }

    val Terminal by lazy {
        ImageVector.Builder("Terminal", 14.dp, 16.dp, 14f, 16f).addPath(
            pathData = PathParser().parsePathString(
                "M1.9 2.667h10a1.333 1.333 0 0 1 1.333 1.333v8a1.333 1.333 0 0 1-1.333 1.333h-10" +
                    "A1.333 1.333 0 0 1 .567 12V4A1.333 1.333 0 0 1 1.9 2.667Z" +
                    "M3.233 6l2 2-2 2M6.9 10h3.333",
            ).toNodes(),
            stroke = SolidColor(Color.Black), strokeLineWidth = 1.133f,
            strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round,
        ).build()
    }

    val Read by lazy { glyph("Read",
        "M6 22a2 2 0 0 1-2-2V4a2 2 0 0 1 2-2h8a2.4 2.4 0 0 1 1.704.706l3.588 3.588A2.4 2.4 0 0 1 20 8v12a2 2 0 0 1-2 2z",
        "M14 2v5a1 1 0 0 0 1 1h5",
        "M10 9H8",
        "M16 13H8",
        "M16 17H8",
    ) }

    val Think by lazy { glyph("Think",
        "M12 18V5",
        "M15 13a4.17 4.17 0 0 1-3-4 4.17 4.17 0 0 1-3 4",
        "M17.598 6.5A3 3 0 1 0 12 5a3 3 0 1 0-5.598 1.5",
        "M17.997 5.125a4 4 0 0 1 2.526 5.77",
        "M18 18a4 4 0 0 0 2-7.464",
        "M19.967 17.483A4 4 0 1 1 12 18a4 4 0 1 1-7.967-.517",
        "M6 18a4 4 0 0 1-2-7.464",
        "M6.003 5.125a4 4 0 0 0-2.526 5.77",
    ) }

    val Edit by lazy { glyph("Edit",
        "M21.174 6.812a1 1 0 0 0-3.986-3.987L3.842 16.174a2 2 0 0 0-.5.83l-1.321 4.352a.5.5 0 0 0 .623.622l4.353-1.32a2 2 0 0 0 .83-.497z",
        "M15 5l4 4",
    ) }

    val Check by lazy { glyph("Check", "M5 12l5 5l10 -10") }

    val Expand by lazy { glyph("Expand",
        "M6 9l6 6l6 -6",
    ) }

    val Copy by lazy { glyph("Copy",
        "M10 8H20a2 2 0 0 1 2 2v10a2 2 0 0 1-2 2H10a2 2 0 0 1-2-2V10a2 2 0 0 1 2-2z",
        "M4 16c-1.1 0-2-.9-2-2V4c0-1.1.9-2 2-2h10c1.1 0 2 .9 2 2",
    ) }

    val Send by lazy { glyph("Send",
        "m5 12 7-7 7 7",
        "M12 19V5",
    ) }

    val Attach by lazy { glyph("Attach",
        "M12 5l0 14",
        "M5 12l14 0",
    ) }
}
