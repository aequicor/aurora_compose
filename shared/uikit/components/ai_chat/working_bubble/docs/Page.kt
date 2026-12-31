package ru.aequicor.uikit.pages.ai_chat.working_bubble

import androidx.compose.foundation.layout.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import ru.aequicor.uikit.components.ai_chat.AuroraWorkingBubble
import ru.aequicor.uikit.gallery.*
import ru.aequicor.uikit.gallery.motion.rememberExampleValue
import ru.aequicor.uikit.pages.motion.workingBubbleProfile
import ru.aequicor.uikit.tokens.AuroraStrings as S

internal val page = Page(
    addedAt = kotlin.time.Instant.parse("2026-12-31T10:43:21.444248Z"),
    section = aiChat.section,
    group = aiChat,
    title = S.BubbleTitle,
    codeName = "AuroraWorkingBubble",
    description = S.BubbleDescription,
    searchAliases = S.BubbleKeywords,
    content = { WorkingBubblePreview() },
    preview = { WorkingBubbleModeExample() },
    related = listOf("agent-chat", "prompt-composer"),
    spec = Specification(
        anatomy = S.BubbleAnatomy,
        variants = S.BubbleVariants,
        states = S.BubbleStates,
        behavior = S.BubbleBehavior,
        keyboard = S.BubbleKeyboard,
        accessibility = S.BubbleAccessibility,
        sizing = ComponentSizing(S.BubbleWidth, S.BubbleHeight, S.BubblePadding),
        motion = workingBubbleProfile,
        usage = listOf(
            UsageTopic(S.BubbleDots, S.BubbleModeGuide, UsageExamples.WorkingBubbleModeExample),
            UsageTopic(S.BubbleArrow, S.BubbleJumpGuide, UsageExamples.WorkingBubbleJumpExample),
        ),
        requirements = listOf(
            WidgetRequirement("BUB-01", S.BubbleDots, S.BubbleStates),
            WidgetRequirement("BUB-02", S.BubbleArrow, S.BubbleBehavior),
        ),
        api = listOf(
            ApiParameter("onClick: () → Unit", S.BubbleClick),
            ApiParameter("modifier: Modifier = Modifier", S.ApiModifier, inOverview = false),
            ApiParameter("label: String = S.ChatToTail.text", S.BubbleAccessibility),
            ApiParameter("showArrow: Boolean = false", S.BubbleVariants),
            ApiParameter("enabled: Boolean = true", S.BubbleEnabled),
        ),
        tokens = listOf(Token.Pill, Token.Text, Token.Secondary, Token.Fast),
    ),
)

@Composable
private fun WorkingBubblePreview() {
    var arrow by rememberExampleValue("showArrow", false)
    var enabled by rememberExampleValue("enabled", true)
    var name by rememberExampleValue<String?>("label", null)
    val label = name ?: S.ChatToTail.text
    StatePreview(
        arrow, listOf(false to S.BubbleDots, true to S.BubbleArrow), { arrow = it },
        properties = {
            PropertyText("label", label) { name = it }
            PropertyToggle("showArrow", arrow) { arrow = it }
            PropertyToggle("enabled", enabled) { enabled = it }
        },
        code = {
            """var arrow by remember { mutableStateOf($arrow) }
AuroraWorkingBubble(
    onClick = { arrow = !arrow },
    label = ${label.kotlinLiteral()},
    showArrow = arrow,
    enabled = $enabled,
)"""
        },
    ) {
        Box(Modifier.fillMaxWidth().height(104.dp), contentAlignment = Alignment.Center) {
            AuroraWorkingBubble({ arrow = !arrow }, label = label, showArrow = arrow, enabled = enabled)
        }
    }
}
