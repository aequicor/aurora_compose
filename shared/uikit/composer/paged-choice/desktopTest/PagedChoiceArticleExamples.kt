package ru.aequicor.specimens

import androidx.compose.runtime.*
import ru.aequicor.uikit.composer.AuroraPagedChoice

@Composable
fun FormatChoice() {
    var page by remember { mutableStateOf(1) }
    var selected by remember { mutableStateOf<Int?>(0) }
    AuroraPagedChoice("Формат", listOf("PDF", "SVG", "PNG", "WEBP", "JPEG", "TIFF"),
        selected, { selected = it }, page, { page = it }, pageSize = 3)
}
