package ru.aequicor.uikit.pages.badge

import ru.aequicor.uikit.gallery.*
import ru.aequicor.uikit.gallery.demos.BadgeDemo
import ru.aequicor.uikit.gallery.demos.badgeWidth
import ru.aequicor.uikit.tokens.AuroraStrings

internal val page = Page(
    addedAt = kotlin.time.Instant.parse("2026-12-28T16:10:14.021326Z"),
    spec = Specification(
        usage = listOf(
            UsageTopic(AuroraStrings.BadgeMeaningTitle, AuroraStrings.BadgeMeaningGuide, UsageExamples.BadgeMeaningExample),
            UsageTopic(AuroraStrings.BadgeContrastTitle, AuroraStrings.BadgeContrastGuide, UsageExamples.BadgeContrastExample),
        ),
        anatomy = AuroraStrings.BadgeAnatomy,
        variants = AuroraStrings.BadgeVariants,
        states = AuroraStrings.BadgeStates,
        sizing = ComponentSizing(
            width = AuroraStrings.BadgeLayoutWidth,
            height = AuroraStrings.BadgeLayoutHeight,
            padding = AuroraStrings.BadgeLayoutPadding,
        ),
        behavior = AuroraStrings.BadgeBehavior,
        accessibility = AuroraStrings.BadgeAccessibility,
        api = listOf(
            ApiParameter("text: String", AuroraStrings.ApiBadgeText),
            ApiParameter("modifier: Modifier = Modifier", AuroraStrings.ApiModifier, inOverview = false),
            ApiParameter("containerColor: Color = Aurora.colors.surfaceInset", AuroraStrings.ApiBadgeContainer),
            ApiParameter("contentColor: Color = Aurora.colors.textTertiary", AuroraStrings.ApiBadgeContent),
        ),
        tokens = listOf(Token.Pill, Token.Inset, Token.Caption),
    ),
    related = listOf("card"),
    preview = { ru.aequicor.uikit.components.AuroraBadge(AuroraStrings.Done.text, badgeWidth(AuroraStrings.Done), containerColor = ru.aequicor.uikit.theme.Aurora.colors.primaryContainer) },
    section = GallerySection.Components,
    title = AuroraStrings.Badge,
    codeName = "AuroraBadge",
    searchAliases = AuroraStrings.BadgeKeywords,
    description = AuroraStrings.BadgeDescription,
    content = { BadgeDemo() },
)
