package ru.aequicor.uikit.pages.motion

import androidx.compose.runtime.*
import ru.aequicor.uikit.gallery.*
import ru.aequicor.uikit.gallery.demos.MotionDemo
import ru.aequicor.uikit.gallery.demos.SpringTrack
import ru.aequicor.uikit.tokens.AuroraStrings

internal val page = Page(
    preview = {
        var right by remember { mutableStateOf(false) }
        SpringTrack(right) { right = !right }
    },
    section = GallerySection.Motion,
    title = AuroraStrings.MotionPrinciples,
    searchAliases = AuroraStrings.MotionKeywords,
    order = -1,
    description = AuroraStrings.MotionDescription,
    content = { MotionDemo() },
    snippet = { snippet },
)

private val snippet: String = """
    val scale = Press.Standard.scale(isPressed)
    val surface = surfaceTint(if (isHovered) colors.surfaceInset else colors.background)
    Box(Modifier.scale(scale).background(surface)) { content() }
""".trimIndent()
