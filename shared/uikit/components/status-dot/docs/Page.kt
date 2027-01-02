package ru.aequicor.uikit.pages.status_dot

import androidx.compose.runtime.*
import ru.aequicor.uikit.components.*
import ru.aequicor.uikit.gallery.*
import ru.aequicor.uikit.gallery.motion.rememberExampleValue
import ru.aequicor.uikit.tokens.AuroraStrings as S

internal val page = Page(
    addedAt = kotlin.time.Instant.parse("2027-01-01T19:22:48.434850Z"),
    section = GallerySection.Components,
    title = S.SignalTitle,
    codeName = "AuroraStatusDot",
    description = S.SignalIntro,
    searchAliases = S.SignalKeys,
    content = { StatusDotDemo() },
    preview = { StatusDotPreview() },
    related = listOf("alert", "transfer-row"),
    spec = Specification(
        anatomy = S.SignalParts,
        variants = S.SignalHidden,
        states = S.SignalTone,
        sizing = ComponentSizing(S.SignalParts, S.SignalParts, S.FeedbackGap),
        behavior = S.SignalGuide,
        accessibility = S.SignalGuide,
        keyboard = S.FeedbackPassive,
        usage = listOf(
            UsageTopic(S.SignalTitle, S.SignalParts, UsageExamples.StatusDotBasicExample),
            UsageTopic(S.SignalHidden, S.SignalGuide, UsageExamples.StatusDotVariantExample),
        ),
        motion = MotionProfile(S.Transition, S.FeedbackMotion, listOf("press"),
            "ControlMotion.tint(color)"),
        api = listOf(
            ApiParameter("label: String", S.FeedbackLabel),
            ApiParameter("tone: AuroraStatusTone", S.SignalTone),
            ApiParameter("modifier: Modifier = Modifier", S.ApiModifier, inOverview = false),
            ApiParameter("showLabel: Boolean = true", S.SignalText),
        ),
        tokens = listOf(Token.Primary, Token.Text, Token.LabelText, Token.Gap, Token.Fast),
    ),
)

@Composable
private fun StatusDotDemo() {
    var state by rememberExampleValue("state", AuroraStatusTone.Success)
    var custom by rememberExampleValue<String?>("label", null)
    val label = custom ?: when (state) {
        AuroraStatusTone.Info -> S.Loading
        AuroraStatusTone.Success -> S.Done
        AuroraStatusTone.Warning -> S.Warning
        AuroraStatusTone.Error -> S.TransferNetwork
    }.text
    var showLabel by rememberExampleValue("showLabel", true)
    StatePreview(state, listOf(
        AuroraStatusTone.Info to S.Info, AuroraStatusTone.Success to S.Success,
        AuroraStatusTone.Warning to S.Warning, AuroraStatusTone.Error to S.Error,
    ), { state = it },
        properties = {
            PropertyText("label", label) { custom = it }
            PropertyToggle("showLabel", showLabel) { showLabel = it }
        },
        code = {
            """AuroraStatusDot(${label.kotlinLiteral()}, AuroraStatusTone.$state, showLabel = $showLabel)"""
        },
    ) {
        AuroraStatusDot(label, state, showLabel = showLabel)
    }
}

@Composable
private fun StatusDotPreview() {
    AuroraStatusDot(S.Done.text, AuroraStatusTone.Success)
}
