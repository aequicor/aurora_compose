package ru.aequicor.uikit.pages.icon_button

import ru.aequicor.uikit.gallery.motion.rememberExampleValue
import androidx.compose.runtime.*
import ru.aequicor.uikit.components.AuroraIconButton
import ru.aequicor.uikit.gallery.*
import ru.aequicor.uikit.icons.AuroraIcons
import ru.aequicor.uikit.pages.motion.compactPress
import ru.aequicor.uikit.tokens.AuroraStrings

internal val page = Page(
    preview = {
        var saved by remember { mutableStateOf(false) }
        AuroraIconButton(AuroraIcons.Star, AuroraStrings.Favorite.text, { saved = !saved }, selected = saved)
    },
    addedAt = kotlin.time.Instant.parse("2026-12-28T16:10:19.081245Z"),
    spec = Specification(
        usage = listOf(
            UsageTopic(AuroraStrings.IconToggleTitle, AuroraStrings.IconToggleGuide, UsageExamples.IconToggleExample),
            UsageTopic(AuroraStrings.IconNameTitle, AuroraStrings.IconNameGuide, UsageExamples.IconNameExample),
        ),
        anatomy = AuroraStrings.IconButtonAnatomy,
        variants = AuroraStrings.IconButtonVariants,
        states = AuroraStrings.IconButtonStates,
        sizing = ComponentSizing(
            width = AuroraStrings.IconButtonLayoutWidth,
            height = AuroraStrings.IconButtonLayoutHeight,
            padding = AuroraStrings.IconButtonLayoutPadding,
        ),
        behavior = AuroraStrings.IconButtonBehavior,
        accessibility = AuroraStrings.IconButtonAccessibility,
        keyboard = AuroraStrings.IconButtonKeyboard,
        motion = compactPress,
        api = listOf(
            ApiParameter("icon: ImageVector", AuroraStrings.ApiButtonIcon),
            ApiParameter("contentDescription: String?", AuroraStrings.ApiContentDescription),
            ApiParameter("onClick: () → Unit", AuroraStrings.ApiOnClick),
            ApiParameter("modifier: Modifier = Modifier", AuroraStrings.ApiModifier, inOverview = false),
            ApiParameter("selected: Boolean = false", AuroraStrings.ApiIconSelected),
            ApiParameter("shape: Shape? = null", AuroraStrings.ApiIconShape),
            ApiParameter("interactionSource: MutableInteractionSource = remember { MutableInteractionSource() }", AuroraStrings.ApiInteractions, inOverview = false),
        ),
        overloads = listOf(
            ApiOverload("AuroraIconButton", listOf(
                ApiParameter("contentDescription: String", AuroraStrings.ApiContentDescription),
                ApiParameter("onClick: () → Unit", AuroraStrings.ApiOnClick),
                ApiParameter("modifier: Modifier = Modifier", AuroraStrings.ApiModifier),
                ApiParameter("enabled: Boolean = true", AuroraStrings.ApiActionEnabled),
                ApiParameter("targetSize: Dp = 32.dp", AuroraStrings.ApiActionHeight),
                ApiParameter("content: @Composable () → Unit", AuroraStrings.ApiActionContent),
            )),
        ),
        tokens = listOf(Token.Secondary, Token.Small, Token.Spring),
    ),
    related = listOf("button", "icons", "hover-effect"),
    section = GallerySection.Components,
    title = AuroraStrings.IconButton,
    codeName = "AuroraIconButton",
    searchAliases = AuroraStrings.IconButtonKeywords,
    description = AuroraStrings.IconButtonDescription,
    content = {
        var icon by rememberExampleValue("icon", "Star")
        var description by rememberExampleValue<String?>("contentDescription", null)
        val icons = mapOf("Star" to AuroraIcons.Star, "Check" to AuroraIcons.Check,
            "Search" to AuroraIcons.Search, "Play" to AuroraIcons.Play)
        val label = description ?: AuroraStrings.Favorite.text
        var saved by rememberExampleValue("saved", false)
        StatePreview(
            saved,
            listOf(false to AuroraStrings.IconButtonDefault, true to AuroraStrings.IconButtonSelected),
            { saved = it },
            code = {
                """
                    var selected by remember { mutableStateOf($saved) }
                    AuroraIconButton(
                        icon = AuroraIcons.$icon,
                        contentDescription = ${label.kotlinLiteral()},
                        onClick = { selected = !selected },
                        selected = selected,
                    )
                """.trimIndent()
            },
            properties = {
                PropertyChoice("icon", icon, icons.keys.map { it to it }) { icon = it }
                PropertyText("contentDescription", label) { description = it }
                PropertyToggle("selected", saved) { saved = it }
            },
        ) {
            AuroraIconButton(icons.getValue(icon), label, { saved = !saved }, selected = saved)
        }
    },
)
