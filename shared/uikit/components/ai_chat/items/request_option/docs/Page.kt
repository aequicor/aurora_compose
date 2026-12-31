package ru.aequicor.uikit.pages.ai_chat.items.request_option

import androidx.compose.foundation.layout.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import ru.aequicor.uikit.components.ai_chat.items.AuroraRequestOption
import ru.aequicor.uikit.gallery.*
import ru.aequicor.uikit.gallery.motion.rememberExampleValue
import ru.aequicor.uikit.pages.motion.aiChatRequestOptionMotion
import ru.aequicor.uikit.tokens.AuroraStrings as S

internal val page = Page(
    section = aiChatItems.section,
    group = aiChatItems,
    stage = Stage.Component,
    addedAt = kotlin.time.Instant.parse("2026-12-31T07:18:19Z"),
    title = S.AiRequestOptionTitle,
    codeName = "AuroraRequestOption",
    description = S.AiRequestOptionDescription,
    searchAliases = S.AiRequestOptionKeywords,
    content = { Preview() },
    preview = { RequestOptionExample() },
    related = listOf("agent-request"),
    spec = Specification(
        anatomy = S.AiRequestOptionAnatomy,
        variants = S.AiRequestOptionVariants,
        states = S.AiRequestOptionStates,
        behavior = S.AiRequestOptionBehavior,
        accessibility = S.AiRequestOptionAccessibility,
        keyboard = S.AiRequestOptionKeyboard,
        sizing = ComponentSizing(S.AiRequestOptionWidth, S.AiRequestOptionHeight, S.AiRequestOptionPadding),
        motion = aiChatRequestOptionMotion,
        api = listOf(
            ApiParameter("label: String", S.AiRequestOptionApiLabel),
            ApiParameter("selected: Boolean", S.AiRequestOptionApiSelected),
            ApiParameter("onSelect: () → Unit", S.ApiOnClick),
            ApiParameter("modifier: Modifier = Modifier", S.ApiModifier, inOverview = false),
            ApiParameter("multiple: Boolean = false", S.AiRequestOptionApiMultiple),
            ApiParameter("enabled: Boolean = true", S.ApiEnabled),
        ),
        tokens = listOf(Token.LabelText, Token.Text, Token.Inset, Token.Small, Token.Gap),
        requirements = listOf(
            WidgetRequirement("ROP-01", S.AiRequestOptionTitle, S.AiRequestOptionBehavior),
            WidgetRequirement("ROP-02", S.AiRequestOptionAlternative, S.AiRequestOptionAccessibility),
        ),
        usage = listOf(
            UsageTopic(S.AiRequestOptionTitle, S.AiRequestOptionBehavior, UsageExamples.RequestOptionExample),
            UsageTopic(S.AiRequestOptionAlternative, S.AiRequestOptionVariants, UsageExamples.RequestOptionAlternativeExample),
        ),
    ),
)

@Composable
private fun Preview() {
    var selected by rememberExampleValue("state", false)
    var multiple by rememberExampleValue("multiple", false)
    var enabled by rememberExampleValue("enabled", true)
    var edited by rememberExampleValue<String?>("label", null)
    val label = edited ?: S.AiRequestOptionSample.text
    StatePreview(
        selected, listOf(false to S.AiRequestOptionDefault, true to S.AiRequestOptionAlternative), { selected = it },
        properties = {
            PropertyText("label", label) { edited = it }
            PropertyToggle("multiple", multiple) { multiple = it }
            PropertyToggle("enabled", enabled) { enabled = it }
        },
        code = {
            """var selected by remember { mutableStateOf($selected) }
AuroraRequestOption(
    label = ${label.kotlinLiteral()},
    selected = selected,
    onSelect = { selected = !selected },
    multiple = $multiple,
    enabled = $enabled,
)"""
        },
    ) {
        Box(Modifier.widthIn(max = 320.dp).fillMaxWidth().heightIn(min = 56.dp)) {
            AuroraRequestOption(
                label = label,
                selected = selected,
                onSelect = { selected = !selected },
                multiple = multiple,
                enabled = enabled,
            )
        }
    }
}
