package ru.aequicor.uikit.pages.ai_chat.items.tool_output

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Canvas
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Paint
import ru.aequicor.uikit.chat.*
import ru.aequicor.uikit.gallery.kotlinLiteral
import ru.aequicor.uikit.theme.Aurora
import ru.aequicor.uikit.tokens.AuroraStrings as S

@Composable
internal fun resultChart(): ToolContent.Image {
    val colors = Aurora.colors
    val name = S.ChatDemoChart.text
    return remember(colors, name) {
        val bitmap = ImageBitmap(320, 136)
        val canvas = Canvas(bitmap)
        val paint = Paint().apply { color = colors.surfaceContainer }
        canvas.drawRect(0f, 0f, 320f, 136f, paint)
        paint.color = colors.primary
        listOf(48, 76, 58, 92, 80, 106).forEachIndexed { index, height ->
            val x = 18f + 49f * index
            canvas.drawRect(x, 120f - height, x + 38f, 120f, paint)
        }
        ToolContent.Image(ChatFile("chart", "Results.png", "image/png", description = name, preview = bitmap))
    }
}

internal fun ToolEvent.sampleSource(): String {
    fun path(value: String?) = value?.let { ", path = ${it.kotlinLiteral()}" }.orEmpty()
    val blocks = content.joinToString(",\n        ") { block ->
        when (block) {
            is ToolContent.Text -> "ToolContent.Text(${block.text.kotlinLiteral()}${path(block.path)})"
            is ToolContent.Markdown -> "ToolContent.Markdown(${block.text.kotlinLiteral()}${path(block.path)})"
            is ToolContent.Code -> "ToolContent.Code(${block.text.kotlinLiteral()}, ${block.language.kotlinLiteral()}${path(block.path)})"
            is ToolContent.Diff -> "ToolContent.Diff(${block.text.kotlinLiteral()}, ${block.path?.kotlinLiteral()})"
            is ToolContent.Console -> "ToolContent.Console(${block.command.kotlinLiteral()}, ${block.output.kotlinLiteral()}, " +
                "${block.workingDirectory?.kotlinLiteral()}, ${block.exitCode})"
            is ToolContent.File -> with(block.file) {
                "ToolContent.File(ChatFile(${id.kotlinLiteral()}, ${name.kotlinLiteral()}, ${mime.kotlinLiteral()}, size = $size))"
            }
            is ToolContent.Image -> with(block.file) {
                "ToolContent.Image(ChatFile(${id.kotlinLiteral()}, ${name.kotlinLiteral()}, ${mime.kotlinLiteral()}, " +
                    "description = ${description.kotlinLiteral()}, preview = chart))"
            }
        }
    }
    val image = if (content.none { it is ToolContent.Image }) "" else """
val colors = Aurora.colors
val chart = remember(colors) {
    val bitmap = androidx.compose.ui.graphics.ImageBitmap(320, 136)
    val canvas = androidx.compose.ui.graphics.Canvas(bitmap)
    val paint = androidx.compose.ui.graphics.Paint().apply { color = colors.surfaceContainer }
    canvas.drawRect(0f, 0f, 320f, 136f, paint)
    paint.color = colors.primary
    listOf(48, 76, 58, 92, 80, 106).forEachIndexed { index, height ->
        val x = 18f + 49f * index
        canvas.drawRect(x, 120f - height, x + 38f, 120f, paint)
    }
    bitmap
}
""".trimStart()
    val contentSource = if (blocks.isEmpty()) "emptyList()" else "listOf(\n        $blocks,\n    )"
    return image + """val event = ToolEvent(
    id = ${id.kotlinLiteral()},
    title = ${title.kotlinLiteral()},
    status = WorkStatus.$status,
    kind = ToolKind.$kind,
    content = $contentSource,
)"""
}
