package ru.aequicor.uikit.pages.divider

import androidx.compose.runtime.*
import ru.aequicor.uikit.components.*
import ru.aequicor.uikit.gallery.*
import ru.aequicor.uikit.gallery.motion.rememberExampleValue
import ru.aequicor.uikit.tokens.AuroraStrings as S

internal val page = Page(
    addedAt = kotlin.time.Instant.parse("2027-01-01T19:22:48.390051Z"),
    section = GallerySection.Components,
    title = S.RuleTitle,
    codeName = "AuroraDivider",
    description = S.RuleIntro,
    searchAliases = S.RuleKeys,
    content = { DividerDemo() },
    preview = { DividerPreview() },
    related = listOf("card", "text"),
    spec = Specification(
        anatomy = S.RuleParts,
        variants = S.RuleDashed,
        states = S.RuleParts,
        sizing = ComponentSizing(S.FeedbackWidth, S.FeedbackWrapping, S.FeedbackGap),
        behavior = S.RuleGuide,
        accessibility = S.RuleAccess,
        keyboard = S.FeedbackPassive,
        usage = listOf(
            UsageTopic(S.RuleTitle, S.RuleParts, UsageExamples.DividerBasicExample),
            UsageTopic(S.RuleDashed, S.RuleGuide, UsageExamples.DividerVariantExample),
        ),
        api = listOf(
            ApiParameter("label: String = \"\"", S.FeedbackLabel),
            ApiParameter("modifier: Modifier = Modifier", S.ApiModifier, inOverview = false),
            ApiParameter("dashed: Boolean = false", S.RuleGuide),
        ),
        tokens = listOf(Token.Primary, Token.Text, Token.LabelText, Token.Gap, Token.Fast),
    ),
)

@Composable
private fun DividerDemo() {
    var state by rememberExampleValue("state", false)
    var custom by rememberExampleValue<String?>("label", null)
    val label = custom ?: S.RuleSample.text
    StatePreview(state, listOf(false to S.RuleSolid, true to S.RuleDashed), { state = it },
        properties = {
            PropertyText("label", label) { custom = it }
        },
        code = {
            """AuroraDivider(${label.kotlinLiteral()}, dashed = $state)"""
        },
    ) {
        AuroraDivider(label, dashed = state)
    }
}

@Composable
private fun DividerPreview() {
    AuroraDivider(S.RuleSample.text)
}
