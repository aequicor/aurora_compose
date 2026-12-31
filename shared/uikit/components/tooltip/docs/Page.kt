package ru.aequicor.uikit.pages.tooltip

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.ui.Modifier
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import ru.aequicor.uikit.gallery.*
import ru.aequicor.uikit.gallery.motion.rememberExampleValue
import ru.aequicor.uikit.theme.Aurora
import ru.aequicor.uikit.tokens.AuroraStrings

internal val page = Page(
    addedAt = kotlin.time.Instant.parse("2026-12-29T06:22:07.882820Z"),
    section = GallerySection.Components,
    stage = Stage.Popup,
    title = AuroraStrings.TooltipTitle,
    codeName = "AuroraTooltip",
    related = listOf("colors", "hover-effect"),
    searchAliases = AuroraStrings.TooltipKeywords,
    description = AuroraStrings.TooltipDescription,
    content = {
        var hint by rememberExampleValue<String?>("text", null)
        var leading by rememberExampleValue("leading", true)
        var visible by rememberExampleValue<Boolean?>("visible", null)
        StatePreview(
            visible,
            listOf(null to AuroraStrings.TooltipAuto, true to AuroraStrings.TooltipShown, false to AuroraStrings.Hidden),
            { visible = it },
            code = {
                val sample = if (leading) {
                    "{ Box(Modifier.size(18.dp).background(Aurora.colors.primary, Aurora.shapes.pill)) }"
                } else "null"
                """
                    AuroraTooltip(
                        text = ${(hint ?: Aurora.colors.primary.hexValue()).kotlinLiteral()},
                        visible = $visible,
                        leading = $sample,
                    ) {
                        Text("colors.primary", style = Aurora.typography.code)
                    }
                """.trimIndent()
            },
            properties = {
                PropertyText("text", hint ?: Aurora.colors.primary.hexValue()) { hint = it }
                PropertyToggle("leading", leading) { leading = it }
                PropertyChoice("visible", visible, listOf(null to "null", true to "true", false to "false")) {
                    visible = it
                }
            },
        ) {
            Box(Modifier.padding(vertical = Aurora.spacing.extraLarge)) {
                TokenLink(Token.Primary, LocalOpenToken.current, visible, hint = hint, showSample = leading)
            }
        }
    },
    preview = { TokenLink(Token.Primary, LocalOpenToken.current) },
    spec = Specification(
        usage = listOf(
            UsageTopic(AuroraStrings.HintAnchorTitle, AuroraStrings.HintAnchorGuide, UsageExamples.HintAnchorExample),
            UsageTopic(AuroraStrings.HintDisplayTitle, AuroraStrings.HintDisplayGuide, UsageExamples.HintDisplayExample),
        ),
        anatomy = AuroraStrings.TooltipAnatomy,
        variants = AuroraStrings.TooltipVariants,
        states = AuroraStrings.TooltipStates,
        sizing = ComponentSizing(
            width = AuroraStrings.TooltipLayoutWidth,
            height = AuroraStrings.TooltipLayoutHeight,
            padding = AuroraStrings.TooltipLayoutPadding,
        ),
        behavior = AuroraStrings.TooltipBehavior,
        accessibility = AuroraStrings.TooltipAccessibility,
        keyboard = AuroraStrings.TooltipKeyboard,
        placement = AuroraStrings.TooltipPlacement,
        api = listOf(
            ApiParameter("text: String", AuroraStrings.ApiTooltipText),
            ApiParameter("modifier: Modifier = Modifier", AuroraStrings.ApiModifier, inOverview = false),
            ApiParameter("visible: Boolean? = null", AuroraStrings.ApiTooltipVisible),
            ApiParameter("leading: (@Composable () → Unit)? = null", AuroraStrings.ApiTooltipLeading),
            ApiParameter("content: @Composable () → Unit", AuroraStrings.ApiTooltipContent),
        ),
        overloads = listOf(
            ApiOverload("AuroraTooltip", listOf(
                ApiParameter("text: String", AuroraStrings.ApiTooltipText),
                ApiParameter("enabled: Boolean", AuroraStrings.ApiHintEnabled),
                ApiParameter("modifier: Modifier = Modifier", AuroraStrings.ApiModifier, inOverview = false),
                ApiParameter("label: @Composable (String) → Unit", AuroraStrings.ApiHintLabel),
                ApiParameter("content: @Composable () → Unit", AuroraStrings.ApiTooltipContent),
            )),
        ),
        tokens = listOf(Token.Text, Token.Small, Token.Caption, Token.Gap),
    ),
)
