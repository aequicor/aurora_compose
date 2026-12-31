package ru.aequicor.uikit.pages.agent_chat

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Canvas
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.drawscope.CanvasDrawScope
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.*
import ru.aequicor.uikit.chat.DiagramRenderer
import ru.aequicor.uikit.theme.Aurora

/** A tiny host example that accepts just one left-to-right edge, not a bundled diagram engine. */
@Composable
internal fun sampleDiagramRenderer(): DiagramRenderer {
    val colors = Aurora.colors
    val text = rememberTextMeasurer()
    val style = Aurora.typography.label.copy(color = colors.onPrimaryContainer, fontSize = 18.sp)
    return remember(colors, style, text) {
        DiagramRenderer { language, source ->
            val lines = source.lines().filter { it.isNotBlank() }
            val edge = when (language) {
                "mermaid" -> lines.singleOrNull { "-->" in it }.takeIf { lines.firstOrNull() == "graph LR" && lines.size == 2 }
                "plantuml" -> lines.singleOrNull { "-->" in it }.takeIf { lines.firstOrNull() == "@startuml" && lines.lastOrNull() == "@enduml" }
                else -> null
            }
            val labels = requireNotNull(edge).split("-->").map { it.trim().removeSurrounding("[", "]") }
            require(labels.size == 2 && labels.all { it.isNotBlank() && it.length <= 12 })
            val bitmap = ImageBitmap(440, 96)
            CanvasDrawScope().draw(Density(1f), LayoutDirection.Ltr, Canvas(bitmap), Size(440f, 96f)) {
                for ((index, label) in labels.withIndex()) {
                    val x = 12f + 256f * index
                    drawRoundRect(colors.primaryContainer, Offset(x, 18f), Size(160f, 60f), CornerRadius(12f))
                    val layout = text.measure(label, style, density = Density(1f))
                    drawText(layout, topLeft = Offset(x + 80f - layout.size.width / 2f, 48f - layout.size.height / 2f))
                }
                drawLine(colors.primary, Offset(174f, 48f), Offset(262f, 48f), 3f)
                for (dy in listOf(-10f, 10f)) drawLine(colors.primary, Offset(250f, 48f + dy), Offset(262f, 48f), 3f)
            }
            bitmap
        }
    }
}
