package ru.aequicor.uikit.pages.select

import androidx.compose.runtime.*
import ru.aequicor.uikit.components.dropdown.AuroraSelect
import ru.aequicor.uikit.gallery.*
import ru.aequicor.uikit.gallery.motion.rememberExampleValue
import ru.aequicor.uikit.tokens.AuroraStrings as S

internal val page = Page(
    addedAt = kotlin.time.Instant.parse("2027-01-01T17:29:56.567096Z"),
    section = GallerySection.Components,
    stage = Stage.Popup,
    includes = listOf("dropdown-menu"),
    title = S.PickerTitle,
    codeName = "AuroraSelect",
    description = S.PickerDescription,
    searchAliases = S.PickerKeywords,
    content = { SelectDemo() },
    preview = { SelectExample() },
    related = listOf("dropdown-menu", "radio-group"),
    spec = Specification(
        anatomy = S.PickerAnatomy,
        variants = S.ChoiceSkip,
        states = S.ChoiceStates,
        sizing = ComponentSizing(S.PickerWidth, S.PickerHeight, S.MenuLayoutPadding),
        behavior = S.PickerBehavior,
        accessibility = S.ChoiceAccess,
        keyboard = S.PickerKeyboard,
        placement = S.PickerPlacement,
        motion = MotionProfile(S.Open, S.PickerMotion, listOf("open"),
            "AuroraDropdownMenu { AuroraDropdownMenuTrigger(text) }"),
        usage = listOf(
            UsageTopic(S.PickerTitle, S.PickerBehavior, UsageExamples.SelectExample),
            UsageTopic(S.ChoiceLocked, S.ChoiceSkip, UsageExamples.SelectAlternativeExample),
        ),
        api = listOf(
            ApiParameter("options: List<String>", S.ChoiceOptions),
            ApiParameter("selectedIndex: Int?", S.ChoiceIndex),
            ApiParameter("onSelect: (Int) → Unit", S.ChoiceChange),
            ApiParameter("placeholder: String", S.PickerHint),
            ApiParameter("modifier: Modifier = Modifier", S.ApiModifier, inOverview = false),
            ApiParameter("enabled: Boolean = true", S.ChoiceAvailable),
            ApiParameter("disabledIndices: Set<Int> = emptySet()", S.ChoiceDisabled),
        ),
        tokens = listOf(Token.Primary, Token.LabelText, Token.Gap, Token.Menu),
    ),
)

@Composable
private fun SelectDemo() {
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
            PropertyText("placeholder", label) { custom = it }
            PropertyToggle("enabled", enabled) { enabled = it }
            PropertyChoice("disabledIndices", locked, listOf(false to "∅", true to "1 · SVG")) { locked = it }
        },
        code = {
            """var selected by remember { mutableStateOf<Int?>($selected) }
val options = ${options.kotlinList()}
AuroraSelect(options, selected, { selected = it }, ${label.kotlinLiteral()},
    enabled = $enabled, disabledIndices = ${if (locked) "setOf(1)" else "emptySet()"})"""
        },
    ) {
        AuroraSelect(options, selected, { selected = it }, label, enabled = enabled, disabledIndices = disabled)
    }
}
