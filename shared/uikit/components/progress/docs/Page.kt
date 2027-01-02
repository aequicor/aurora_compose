package ru.aequicor.uikit.pages.progress

import androidx.compose.runtime.*
import ru.aequicor.uikit.components.*
import ru.aequicor.uikit.gallery.*
import ru.aequicor.uikit.gallery.motion.rememberExampleValue
import ru.aequicor.uikit.tokens.AuroraStrings as S

internal val page = Page(
    addedAt = kotlin.time.Instant.parse("2027-01-01T19:22:48.533449Z"),
    section = GallerySection.Components,
    title = S.MeterTitle,
    codeName = "AuroraProgress",
    description = S.MeterIntro,
    searchAliases = S.MeterKeys,
    content = { ProgressDemo() },
    preview = { ProgressPreview() },
    related = listOf("status-dot", "transfer-row"),
    spec = Specification(
        anatomy = S.MeterParts,
        variants = S.MeterUnknown,
        states = S.MeterValue,
        sizing = ComponentSizing(S.FeedbackWidth, S.MeterParts, S.FeedbackGap),
        behavior = S.MeterGuide,
        accessibility = S.MeterAccess,
        keyboard = S.FeedbackPassive,
        usage = listOf(
            UsageTopic(S.MeterTitle, S.MeterParts, UsageExamples.ProgressBasicExample),
            UsageTopic(S.MeterUnknown, S.MeterGuide, UsageExamples.ProgressVariantExample),
        ),
        motion = MotionProfile(S.Transition, S.FeedbackMotion, listOf("press"),
            "ControlMotion.timer(value)"),
        api = listOf(
            ApiParameter("label: String", S.FeedbackLabel),
            ApiParameter("progress: Float?", S.MeterValue),
            ApiParameter("modifier: Modifier = Modifier", S.ApiModifier, inOverview = false),
            ApiParameter("showPercentage: Boolean = true", S.MeterPercent),
        ),
        tokens = listOf(Token.Primary, Token.Text, Token.LabelText, Token.Gap, Token.Fast),
    ),
)

@Composable
private fun ProgressDemo() {
    var state by rememberExampleValue("state", 65)
    var custom by rememberExampleValue<String?>("label", null)
    val label = custom ?: S.Loading.text
    var showPercentage by rememberExampleValue("showPercentage", true)
    StatePreview(state, listOf(0 to S.Idle, 65 to S.Loading, 100 to S.Done, -1 to S.MeterUnknown), { state = it },
        properties = {
            PropertyText("label", label) { custom = it }
            PropertyToggle("showPercentage", showPercentage) { showPercentage = it }
        },
        code = {
            """AuroraProgress(${label.kotlinLiteral()}, ${if (state < 0) "null" else "$state / 100f"}, showPercentage = $showPercentage)"""
        },
    ) {
        AuroraProgress(label, state.takeIf { it >= 0 }?.div(100f), showPercentage = showPercentage)
    }
}

@Composable
private fun ProgressPreview() {
    AuroraProgress(S.Loading.text, .65f)
}
