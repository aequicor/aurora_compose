package ru.aequicor.uikit.pages.motion

import ru.aequicor.uikit.gallery.*
import ru.aequicor.uikit.gallery.demos.MotionDemo
import ru.aequicor.uikit.tokens.AuroraStrings

internal val page = Page(
    section = GallerySection.Motion,
    title = Label("Принципы движения", "Motion principles"),
    order = -1,
    description = label(AuroraStrings.MotionDescription),
    content = { MotionDemo() },
    snippet = { snippet },
)

private val snippet: String = """
    val scale = Press.Standard.scale(isPressed)
    val surface = surfaceTint(if (isHovered) colors.surfaceInset else colors.background)
    Box(Modifier.scale(scale).background(surface)) { content() }
""".trimIndent()
