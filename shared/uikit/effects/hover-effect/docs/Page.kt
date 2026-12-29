package ru.aequicor.uikit.pages.hover_effect

import ru.aequicor.uikit.gallery.*
import ru.aequicor.uikit.icons.AuroraIcons
import ru.aequicor.uikit.pages.motion.hoverTint
import ru.aequicor.uikit.tokens.AuroraStrings

internal val page = Page(
    preview = { HoverDemo(compact = true) },
    section = GallerySection.Effects,
    title = AuroraStrings.HoverEffect,
    description = AuroraStrings.HoverDescription,
    keywords = "hoverEffect hoverAction",
    searchAliases = AuroraStrings.HoverKeywords,
    content = { HoverDemo() },
    snippet = { """
        val interactions = remember { MutableInteractionSource() }
        Modifier
            .hoverEffect(Aurora.shapes.medium, interactions,
                Aurora.colors.surfaceInset, Aurora.colors.primaryContainer)
            .auroraClickable(Aurora.shapes.medium, interactions, onClick = onClick)
    """.trimIndent() },
    related = listOf("icons", "icon-button", "shapes"),
    spec = Specification(
        anatomy = AuroraStrings.HoverAnatomy,
        variants = AuroraStrings.HoverVariants,
        states = AuroraStrings.HoverStates,
        behavior = AuroraStrings.HoverBehavior,
        accessibility = AuroraStrings.HoverAccessibility,
        keyboard = AuroraStrings.HoverKeyboard,
        api = listOf(
            ApiParameter("shape: Shape", AuroraStrings.ApiHoverShape),
            ApiParameter("interactionSource: InteractionSource", AuroraStrings.ApiHoverSource),
            ApiParameter("backgroundColor: Color = Color.Transparent", AuroraStrings.ApiHoverBackground),
            ApiParameter("hoverColor: Color = Aurora.colors.surfaceInset", AuroraStrings.ApiHoverColor),
        ),
        tokens = listOf(Token.Primary, Token.Inset, Token.Medium, Token.Pill, Token.Fast),
        motion = hoverTint,
    ),
)
