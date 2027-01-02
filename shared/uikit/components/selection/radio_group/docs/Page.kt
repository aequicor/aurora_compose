package ru.aequicor.uikit.pages.selection.radio_group

import androidx.compose.runtime.*
import ru.aequicor.uikit.components.selection.AuroraRadioGroup
import ru.aequicor.uikit.gallery.*
import ru.aequicor.uikit.gallery.motion.rememberExampleValue
import ru.aequicor.uikit.tokens.AuroraStrings as S

internal val page = Page(
    addedAt = kotlin.time.Instant.parse("2027-01-01T17:29:56.502937Z"),
    section = GallerySection.Components,
    group = selectionControls,
    title = S.RadioSetTitle,
    codeName = "AuroraRadioGroup",
    description = S.RadioSetDescription,
    searchAliases = S.RadioSetKeywords,
    content = { RadioGroupDemo() },
    preview = { RadioGroupExample() },
    related = listOf("checkbox", "select"),
    spec = Specification(
        anatomy = S.RadioSetAnatomy,
        variants = S.ChoiceSkip,
        states = S.ChoiceStates,
        sizing = ComponentSizing(S.RadioSetWidth, S.RadioSetHeight, S.RadioSetPadding),
        behavior = S.RadioSetBehavior,
        accessibility = S.ChoiceAccess,
        keyboard = S.RadioSetKeyboard,
        motion = MotionProfile(S.Highlight, S.RadioSetMotion, listOf("press"),
            "ControlMotion.thumb(position)"),
        usage = listOf(
            UsageTopic(S.RadioSetTitle, S.RadioSetBehavior, UsageExamples.RadioGroupExample),
            UsageTopic(S.ChoiceLocked, S.ChoiceSkip, UsageExamples.RadioGroupAlternativeExample),
        ),
        api = listOf(
            ApiParameter("label: String", S.RadioSetLabel),
            ApiParameter("options: List<String>", S.ChoiceOptions),
            ApiParameter("selectedIndex: Int?", S.ChoiceIndex),
            ApiParameter("onSelect: (Int) → Unit", S.ChoiceChange),
            ApiParameter("modifier: Modifier = Modifier", S.ApiModifier, inOverview = false),
            ApiParameter("enabled: Boolean = true", S.ChoiceAvailable),
            ApiParameter("disabledIndices: Set<Int> = emptySet()", S.ChoiceDisabled),
        ),
        tokens = listOf(Token.Primary, Token.LabelText, Token.Gap, Token.Fast),
    ),
)

@Composable
private fun RadioGroupDemo() {
    var selected by rememberExampleValue<Int?>("selected", 0)
    var enabled by rememberExampleValue("enabled", true)
    var locked by rememberExampleValue("locked", false)
    var custom by rememberExampleValue<String?>("caption", null)
    val label = custom ?: S.ChoicePrompt.text
    val options = listOf("PDF", "SVG", "PNG")
    val disabled = if (locked) setOf(1) else emptySet()
    val states = listOf<Pair<Int?, Label>>(null to S.ChoiceNone) +
        options.mapIndexed { index, value -> index to Label { value } }
    StatePreview(selected, states, { selected = it },
        properties = {
            PropertyText("label", label) { custom = it }
            PropertyToggle("enabled", enabled) { enabled = it }
            PropertyChoice("disabledIndices", locked, listOf(false to "∅", true to "1 · SVG")) { locked = it }
        },
        code = {
            """var selected by remember { mutableStateOf<Int?>($selected) }
val options = ${options.kotlinList()}
AuroraRadioGroup(${label.kotlinLiteral()}, options, selected, { selected = it },
    enabled = $enabled, disabledIndices = ${if (locked) "setOf(1)" else "emptySet()"})"""
        },
    ) {
        AuroraRadioGroup(label, options, selected, { selected = it }, enabled = enabled, disabledIndices = disabled)
    }
}
