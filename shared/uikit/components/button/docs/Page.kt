package ru.aequicor.uikit.pages.button

import androidx.compose.foundation.layout.width
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import ru.aequicor.uikit.components.AuroraButton
import ru.aequicor.uikit.gallery.*
import ru.aequicor.uikit.gallery.demos.ButtonDemo
import ru.aequicor.uikit.pages.motion.buttonPress
import ru.aequicor.uikit.theme.Aurora
import ru.aequicor.uikit.tokens.AuroraStrings

internal val page = Page(
    preview = {
        var done by remember { mutableStateOf(false) }
        val style = Aurora.typography.buttonLabel
        val width = maxOf(AuroraStrings.Button.widestLabel(style), AuroraStrings.Done.widestLabel(style)) + 32.dp
        AuroraButton(if (done) AuroraStrings.Done.text else AuroraStrings.Button.text, { done = !done }, Modifier.width(width))
    },
    addedAt = kotlin.time.Instant.parse("2026-12-28T16:10:14.020724Z"),
    spec = Specification(
        usage = listOf(
            UsageTopic(AuroraStrings.ButtonBusy, AuroraStrings.ApiActionBusy, UsageExamples.ButtonBusyExample),
            UsageTopic(AuroraStrings.ButtonPriorityTitle, AuroraStrings.ButtonPriorityGuide, UsageExamples.ButtonPriorityExample),
            UsageTopic(AuroraStrings.ButtonLabelTitle, AuroraStrings.ButtonLabelGuide, UsageExamples.ButtonLabelExample),
        ),
        anatomy = AuroraStrings.ButtonAnatomy,
        variants = AuroraStrings.ButtonVariants,
        states = AuroraStrings.ButtonStates,
        sizing = ComponentSizing(
            width = AuroraStrings.ButtonLayoutWidth,
            height = AuroraStrings.ButtonLayoutHeight,
            padding = AuroraStrings.ButtonLayoutPadding,
        ),
        behavior = AuroraStrings.ButtonBehavior,
        accessibility = AuroraStrings.ButtonAccessibility,
        keyboard = AuroraStrings.ButtonKeyboard,
        motion = buttonPress,
        api = listOf(
            ApiParameter("text: String", AuroraStrings.ApiButtonText),
            ApiParameter("onClick: () → Unit", AuroraStrings.ApiOnClick),
            ApiParameter("modifier: Modifier = Modifier", AuroraStrings.ApiModifier, inOverview = false),
            ApiParameter("style: AuroraButtonStyle = AuroraButtonStyle.Primary", AuroraStrings.ApiButtonStyle),
            ApiParameter("leadingIcon: ImageVector? = null", AuroraStrings.ApiLeadingIcon),
            ApiParameter("interactionSource: MutableInteractionSource = remember { MutableInteractionSource() }", AuroraStrings.ApiInteractions, inOverview = false),
        ),
        overloads = listOf(
            ApiOverload("AuroraButton", listOf(
                ApiParameter("text: String", AuroraStrings.ApiButtonText),
                ApiParameter("onClick: () → Unit", AuroraStrings.ApiOnClick),
                ApiParameter("enabled: Boolean", AuroraStrings.ApiActionEnabled),
                ApiParameter("modifier: Modifier = Modifier", AuroraStrings.ApiModifier),
                ApiParameter("style: AuroraButtonStyle = AuroraButtonStyle.Primary", AuroraStrings.ApiButtonStyle),
                ApiParameter("busy: Boolean = false", AuroraStrings.ApiActionBusy),
                ApiParameter("busyLabel: String? = null", AuroraStrings.ApiActionBusyLabel),
                ApiParameter("destructive: Boolean = false", AuroraStrings.ApiActionIntent),
                ApiParameter("minHeight: Dp = 36.dp", AuroraStrings.ApiActionHeight),
                ApiParameter("shape: Shape = Aurora.shapes.pill", AuroraStrings.ApiActionShape),
                ApiParameter("interactionSource: MutableInteractionSource = remember { MutableInteractionSource() }", AuroraStrings.ApiInteractions),
            )),
        ),
        tokens = listOf(Token.Primary, Token.Pill, Token.ButtonLabel, Token.Fast, Token.Spring),
    ),
    related = listOf("icon-button"),
    section = GallerySection.Components,
    title = AuroraStrings.Button,
    codeName = "AuroraButton",
    searchAliases = AuroraStrings.ButtonKeywords,
    description = AuroraStrings.ButtonDescription,
    content = { ButtonDemo() },
)
