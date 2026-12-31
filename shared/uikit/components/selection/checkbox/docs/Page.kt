package ru.aequicor.uikit.pages.selection.checkbox

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.widthIn
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import ru.aequicor.uikit.components.selection.AuroraCheckbox
import ru.aequicor.uikit.gallery.*
import ru.aequicor.uikit.gallery.motion.rememberExampleValue
import ru.aequicor.uikit.theme.Aurora
import ru.aequicor.uikit.tokens.AuroraStrings

internal val page = Page(
    addedAt = kotlin.time.Instant.parse("2026-12-31T20:19:35.586224Z"),
    section = selectionControls.section,
    group = selectionControls,
    title = AuroraStrings.CheckboxTitle,
    codeName = "AuroraCheckbox",
    description = AuroraStrings.CheckboxDescription,
    searchAliases = AuroraStrings.CheckboxKeywords,
    preview = {
        var selected by remember { mutableStateOf(true) }
        CheckboxFrame {
            AuroraCheckbox(AuroraStrings.CheckboxFiles.text, selected, { selected = it })
        }
    },
    content = { CheckboxDemo() },
    related = listOf("switch", "focus"),
    spec = Specification(
        usage = listOf(
            UsageTopic(
                AuroraStrings.CheckboxOptionTitle,
                AuroraStrings.CheckboxOptionGuide,
                UsageExamples.CheckboxOptionExample,
            ),
            UsageTopic(
                AuroraStrings.CheckboxGroupTitle,
                AuroraStrings.CheckboxGroupGuide,
                UsageExamples.CheckboxGroupExample,
            ),
            UsageTopic(
                AuroraStrings.CheckboxLockTitle,
                AuroraStrings.CheckboxLockGuide,
                UsageExamples.CheckboxLockExample,
            ),
        ),
        anatomy = AuroraStrings.CheckboxAnatomy,
        variants = AuroraStrings.CheckboxVariants,
        states = AuroraStrings.CheckboxStates,
        sizing = ComponentSizing(
            width = AuroraStrings.CheckboxLayoutWidth,
            height = AuroraStrings.CheckboxLayoutHeight,
            padding = AuroraStrings.CheckboxLayoutPadding,
        ),
        behavior = AuroraStrings.CheckboxBehavior,
        accessibility = AuroraStrings.CheckboxAccessibility,
        keyboard = AuroraStrings.CheckboxKeyboard,
        motion = MotionProfile(
            AuroraStrings.CheckboxMotionTitle, AuroraStrings.CheckboxMotion, listOf("press", "hover"),
            "val scale = Press.Compact.scale(pressed)\nval tint by ControlMotion.tint(overlay)",
        ),
        api = listOf(
            ApiParameter("label: String", AuroraStrings.CheckboxApiLabel),
            ApiParameter("checked: Boolean", AuroraStrings.CheckboxApiChecked),
            ApiParameter("onCheckedChange: (Boolean) → Unit", AuroraStrings.CheckboxApiChange),
            ApiParameter("modifier: Modifier = Modifier", AuroraStrings.ApiModifier, inOverview = false),
            ApiParameter("indeterminate: Boolean = false", AuroraStrings.CheckboxApiMixed),
            ApiParameter("enabled: Boolean = true", AuroraStrings.ApiActionEnabled),
            ApiParameter(
                "targetSize: Dp = if (LocalAuroraPreferences.current.touchLayout ?: getPlatform().usesTouchLayout) 48.dp else 32.dp",
                AuroraStrings.ApiActionHeight,
            ),
        ),
        tokens = listOf(Token.Primary, Token.Text, Token.LabelText, Token.Small, Token.Gap, Token.FocusRing, Token.Fast, Token.Spring),
    ),
)

private enum class Choice { Off, On, Mixed, Disabled }

@Composable
private fun CheckboxDemo() {
    var labelOverride by rememberExampleValue<String?>("label", null)
    var checked by rememberExampleValue("checked", false)
    var mixed by rememberExampleValue("indeterminate", false)
    var enabled by rememberExampleValue("enabled", true)
    var target by rememberExampleValue<Int?>("targetSize", null)
    val label = labelOverride ?: AuroraStrings.CheckboxFiles.text
    val current = when {
        !enabled -> Choice.Disabled
        mixed -> Choice.Mixed
        checked -> Choice.On
        else -> Choice.Off
    }
    StatePreview(
        value = current,
        options = listOf(
            Choice.Off to AuroraStrings.CheckboxOff,
            Choice.On to AuroraStrings.CheckboxOn,
            Choice.Mixed to AuroraStrings.CheckboxMixed,
            Choice.Disabled to AuroraStrings.Disabled,
        ),
        onChange = { state ->
            enabled = state != Choice.Disabled
            if (enabled) {
                checked = state == Choice.On
                mixed = state == Choice.Mixed
            }
        },
        properties = {
            PropertyText("label", label) { labelOverride = it }
            PropertyToggle("checked", checked) { checked = it }
            PropertyToggle("indeterminate", mixed) { mixed = it }
            PropertyToggle("enabled", enabled) { enabled = it }
            PropertyChoice(
                "targetSize", target,
                listOf(null to AuroraStrings.CheckboxAuto.text, 32 to "32 dp", 40 to "40 dp", 48 to "48 dp"),
            ) { target = it }
        },
        code = {
            buildString {
                appendLine("var checked by remember { mutableStateOf($checked) }")
                appendLine("var mixed by remember { mutableStateOf($mixed) }")
                appendLine("AuroraCheckbox(")
                appendLine("    label = ${label.kotlinLiteral()},")
                appendLine("    checked = checked,")
                appendLine("    onCheckedChange = {")
                appendLine("        checked = it")
                appendLine("        mixed = false")
                appendLine("    },")
                appendLine("    indeterminate = mixed,")
                appendLine("    enabled = $enabled,")
                target?.let { appendLine("    targetSize = $it.dp,") }
                append(")")
            }
        },
    ) {
        val change: (Boolean) -> Unit = {
            checked = it
            mixed = false
        }
        CheckboxFrame {
            val height = target
            if (height == null) {
                AuroraCheckbox(label, checked, change, indeterminate = mixed, enabled = enabled)
            } else {
                AuroraCheckbox(label, checked, change, indeterminate = mixed, enabled = enabled, targetSize = height.dp)
            }
        }
    }
}

@Composable
private fun CheckboxFrame(content: @Composable () -> Unit) {
    val width = 18.dp + Aurora.spacing.small + AuroraStrings.CheckboxFiles.widestLabel()
    Box(Modifier.widthIn(min = width)) { content() }
}
