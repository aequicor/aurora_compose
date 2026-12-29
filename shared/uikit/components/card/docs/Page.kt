package ru.aequicor.uikit.pages.card

import ru.aequicor.uikit.gallery.motion.rememberExampleValue
import androidx.compose.runtime.*
import ru.aequicor.uikit.gallery.*
import ru.aequicor.uikit.gallery.demos.CardDemo
import ru.aequicor.uikit.gallery.motion.LocalPlayback
import ru.aequicor.uikit.pages.motion.cardMotion
import ru.aequicor.uikit.tokens.AuroraStrings

internal val page = Page(
    preview = { CardDemo(compact = true) },
    expandedPreview = { CardDemo(compact = true, initiallyExpanded = true) },
    addedAt = kotlin.time.Instant.parse("2026-12-28T16:10:14.020988Z"),
    spec = Specification(
        usage = listOf(
            UsageTopic(AuroraStrings.CardActionTitle, AuroraStrings.CardActionGuide, UsageExamples.CardActionExample),
            UsageTopic(AuroraStrings.CardDetailsTitle, AuroraStrings.CardDetailsGuide, UsageExamples.CardDetailsExample),
        ),
        anatomy = AuroraStrings.CardAnatomy,
        variants = AuroraStrings.CardVariants,
        states = AuroraStrings.CardStates,
        sizing = ComponentSizing(
            width = AuroraStrings.CardLayoutWidth,
            height = AuroraStrings.CardLayoutHeight,
            padding = AuroraStrings.CardLayoutPadding,
        ),
        behavior = AuroraStrings.CardBehavior,
        accessibility = AuroraStrings.CardAccessibility,
        motion = cardMotion,
        api = listOf(
            ApiParameter("modifier: Modifier = Modifier", AuroraStrings.ApiModifier, inOverview = false),
            ApiParameter("onClick: (() → Unit)? = null", AuroraStrings.ApiCardClick),
            ApiParameter("contentPadding: PaddingValues = PaddingValues(12.dp)", AuroraStrings.ApiCardPadding),
            ApiParameter("interactionSource: MutableInteractionSource = remember { MutableInteractionSource() }", AuroraStrings.ApiInteractions, inOverview = false),
            ApiParameter("content: @Composable ColumnScope.() → Unit", AuroraStrings.ApiCardContent),
        ),
        tokens = listOf(Token.Surface, Token.Border, Token.Large, Token.Fast, Token.Spring),
    ),
    related = listOf("badge"),
    section = GallerySection.Components,
    title = AuroraStrings.Card,
    codeName = "AuroraCard",
    searchAliases = AuroraStrings.CardKeywords,
    description = AuroraStrings.CardDescription,
    content = {
        var padding by rememberExampleValue("contentPadding", 16)
        var clickable by rememberExampleValue("onClick", true)
        var title by rememberExampleValue("content", "AuroraCard")
        var expanded by rememberExampleValue("expanded", false)
        val frame = LocalPlayback.current?.frame
        val shown = frame?.let { it.progress >= .5f } ?: expanded
        if (frame != null) SideEffect { expanded = shown }
        StatePreview(
            shown,
            listOf(false to AuroraStrings.Collapsed, true to AuroraStrings.Expanded),
            { expanded = it },
            code = {
                val click = if (clickable) "{ expanded = !expanded }" else "null"
                """
                    var expanded by remember { mutableStateOf($shown) }
                    AuroraCard(
                        modifier = Modifier.fillMaxWidth(),
                        contentPadding = PaddingValues($padding.dp),
                        onClick = $click,
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                Modifier.size(34.dp).background(Aurora.colors.primaryContainer, Aurora.shapes.small),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(AuroraIcons.Sparkles, null, Modifier.size(18.dp), tint = Aurora.colors.onPrimaryContainer)
                            }
                            Spacer(Modifier.width(Aurora.spacing.medium))
                            Column {
                                Text(${title.kotlinLiteral()}, style = Aurora.typography.titleSmall)
                                Text(
                                    if (expanded) ${AuroraStrings.Collapse.text.kotlinLiteral()} else ${AuroraStrings.Expand.text.kotlinLiteral()},
                                    style = Aurora.typography.caption, color = Aurora.colors.textTertiary,
                                )
                            }
                        }
                        if (expanded) {
                            Spacer(Modifier.height(Aurora.spacing.medium))
                            Text(${AuroraStrings.CardBody.text.kotlinLiteral()}, style = Aurora.typography.bodySmall)
                            Spacer(Modifier.height(Aurora.spacing.medium))
                            AuroraBadge(
                                text = ${AuroraStrings.Stable.text.kotlinLiteral()},
                                containerColor = Aurora.colors.success.copy(alpha = 0.15f),
                                contentColor = Aurora.colors.success,
                            )
                        }
                    }
                """.trimIndent()
            },
            properties = {
                PropertyText("content", title) { title = it }
                PropertyChoice("contentPadding", padding, listOf(0, 8, 12, 16, 24, 32).map { it to "$it dp" }) { padding = it }
                PropertyToggle("onClick", clickable) { clickable = it }
            },
        ) {
            CardDemo(previewExpanded = shown, onExpandedChange = { expanded = it },
                title = title, padding = padding, clickable = clickable)
        }
    },
)
