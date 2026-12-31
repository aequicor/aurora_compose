package ru.aequicor.uikit.pages.selection.switch

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.widthIn
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import ru.aequicor.uikit.components.selection.AuroraSwitch
import ru.aequicor.uikit.gallery.*
import ru.aequicor.uikit.gallery.motion.rememberExampleValue
import ru.aequicor.uikit.theme.Aurora
import ru.aequicor.uikit.tokens.AuroraStrings as S

internal val page = Page(
    addedAt = kotlin.time.Instant.parse("2026-12-31T20:19:20.364985Z"),
    section = selectionControls.section,
    group = selectionControls,
    title = S.SwitchTitle,
    codeName = "AuroraSwitch",
    description = S.SwitchDescription,
    searchAliases = S.SwitchKeywords,
    content = { SwitchPreview() },
    preview = { SwitchSettingExample() },
    spec = Specification(
        anatomy = S.SwitchAnatomy,
        variants = S.SwitchVariants,
        states = S.SwitchStates,
        sizing = ComponentSizing(S.SwitchLayoutWidth, S.SwitchLayoutHeight, S.SwitchLayoutPadding),
        behavior = S.SwitchBehavior,
        accessibility = S.SwitchAccessibility,
        keyboard = S.SwitchKeyboard,
        motion = MotionProfile(S.SwitchMotionTitle, S.SwitchMotion, listOf("press", "hover"),
            "ControlMotion.thumb(position)\nControlMotion.tint(trackColor)"),
        api = listOf(
            ApiParameter("label: String", S.SwitchApiLabel),
            ApiParameter("checked: Boolean", S.SwitchApiChecked),
            ApiParameter("onCheckedChange: (Boolean) → Unit", S.SwitchApiChange),
            ApiParameter("modifier: Modifier = Modifier", S.ApiModifier, inOverview = false),
            ApiParameter("enabled: Boolean = true", S.ApiEnabled),
            ApiParameter("targetSize: Dp = if (LocalAuroraPreferences.current.touchLayout ?: getPlatform().usesTouchLayout) 48.dp else 32.dp", S.SwitchApiTarget),
        ),
        usage = listOf(
            UsageTopic(S.SwitchTitle, S.SwitchBehavior, UsageExamples.SwitchSettingExample),
            UsageTopic(S.SwitchUnnamedTitle, S.SwitchAccessibility, UsageExamples.SwitchUnnamedExample),
        ),
        requirements = listOf(
            WidgetRequirement("SWT-01", S.SwitchTitle, S.SwitchBehavior),
            WidgetRequirement("SWT-02", S.SwitchUnnamedTitle, S.SwitchAccessibility),
        ),
        tokens = listOf(Token.Primary, Token.Text, Token.Small, Token.Gap, Token.Fast),
    ),
)

@Composable
private fun SwitchPreview() {
    var checked by rememberExampleValue("state", false)
    var enabled by rememberExampleValue("enabled", true)
    var custom by rememberExampleValue<String?>("label", null)
    val label = custom ?: S.SwitchSample.text
    StatePreview(checked, listOf(false to S.SwitchOff, true to S.SwitchOn), { checked = it },
        properties = {
            PropertyText("label", label) { custom = it }
            PropertyToggle("enabled", enabled) { enabled = it }
        },
        code = {
            """var checked by remember { mutableStateOf($checked) }
AuroraSwitch(label = ${label.kotlinLiteral()}, checked = checked,
    onCheckedChange = { checked = it }, enabled = $enabled)"""
        },
    ) {
        val minimum = 36.dp + Aurora.spacing.small + S.SwitchSample.widestLabel(Aurora.typography.label)
        Box(Modifier.widthIn(min = minimum, max = 320.dp).heightIn(min = 64.dp)) {
            AuroraSwitch(label, checked, { checked = it }, enabled = enabled)
        }
    }
}
