package ru.aequicor.uikit.pages.ai_chat.items.model_option

import androidx.compose.foundation.layout.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import ru.aequicor.uikit.components.ai_chat.items.AuroraModelOption
import ru.aequicor.uikit.gallery.*
import ru.aequicor.uikit.gallery.motion.rememberExampleValue
import ru.aequicor.uikit.pages.motion.aiChatModelOptionMotion
import ru.aequicor.uikit.tokens.AuroraStrings as S

internal val page = Page(
    section = aiChatItems.section,
    group = aiChatItems,
    stage = Stage.Component,
    addedAt = kotlin.time.Instant.parse("2026-12-31T07:18:19Z"),
    title = S.AiModelOptionTitle,
    codeName = "AuroraModelOption",
    description = S.AiModelOptionDescription,
    searchAliases = S.AiModelOptionKeywords,
    content = { Preview() },
    preview = { ModelOptionExample() },
    related = listOf("model-picker"),
    spec = Specification(
        anatomy = S.AiModelOptionAnatomy,
        variants = S.AiModelOptionVariants,
        states = S.AiModelOptionStates,
        behavior = S.AiModelOptionBehavior,
        accessibility = S.AiModelOptionAccessibility,
        keyboard = S.AiModelOptionKeyboard,
        sizing = ComponentSizing(S.AiModelOptionWidth, S.AiModelOptionHeight, S.AiModelOptionPadding),
        motion = aiChatModelOptionMotion,
        api = listOf(
            ApiParameter("name: String", S.AiModelOptionApiLabel),
            ApiParameter("selected: Boolean", S.AiModelOptionApiSelected),
            ApiParameter("onChoose: () → Unit", S.ApiOnClick),
            ApiParameter("modifier: Modifier = Modifier", S.ApiModifier, inOverview = false),
            ApiParameter("enabled: Boolean = true", S.ApiEnabled),
            ApiParameter("accessibleLabel: String = name", S.AiModelOptionApiAccessible),
        ),
        tokens = listOf(Token.LabelText, Token.Text, Token.Inset, Token.Small, Token.Gap),
        requirements = listOf(
            WidgetRequirement("MOP-01", S.AiModelOptionTitle, S.AiModelOptionBehavior),
            WidgetRequirement("MOP-02", S.AiModelOptionAlternative, S.AiModelOptionAccessibility),
        ),
        usage = listOf(
            UsageTopic(S.AiModelOptionTitle, S.AiModelOptionBehavior, UsageExamples.ModelOptionExample),
            UsageTopic(S.AiModelOptionAlternative, S.AiModelOptionVariants, UsageExamples.ModelOptionAlternativeExample),
        ),
    ),
)

@Composable
private fun Preview() {
    var selected by rememberExampleValue("state", false)
    var enabled by rememberExampleValue("enabled", true)
    var edited by rememberExampleValue<String?>("name", null)
    val label = edited ?: S.AiModelOptionSample.text
    StatePreview(
        selected, listOf(false to S.AiModelOptionDefault, true to S.AiModelOptionAlternative), { selected = it },
        properties = {
            PropertyText("name", label) { edited = it }
            PropertyToggle("enabled", enabled) { enabled = it }
        },
        code = {
            """var selected by remember { mutableStateOf($selected) }
AuroraModelOption(name = ${label.kotlinLiteral()}, selected = selected, onChoose = { selected = !selected }, enabled = $enabled)"""
        },
    ) {
        Box(Modifier.widthIn(max = 320.dp).fillMaxWidth().heightIn(min = 56.dp)) {
            AuroraModelOption(name = label, selected = selected, onChoose = { selected = !selected }, enabled = enabled)
        }
    }
}
