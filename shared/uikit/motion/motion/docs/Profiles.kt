package ru.aequicor.uikit.pages.motion

import ru.aequicor.uikit.gallery.MotionProfile
import ru.aequicor.uikit.tokens.AuroraStrings

// Component pages reference these profiles. Parameters and transitions live in Motion.

internal val streamingTextMotion = MotionProfile(
    title = AuroraStrings.StreamingTextMotion,
    description = AuroraStrings.StreamingTextMotionInfo,
    scenarios = listOf("streaming-text"),
    usage = "AuroraStreamingText(text, streaming, expanded = open, onExpandedChange = { open = it })",
)

internal val chatHistory = MotionProfile(
    title = AuroraStrings.ChatMotion,
    description = AuroraStrings.ChatMotionDetails,
    scenarios = listOf("chat-history", "chat-badge", "chat-menu", "chat-tool",
        ru.aequicor.uikit.motion.StageHandoffScenario),
    usage = "val motion = chatDisclosure(expanded, interactions)\nChatHistoryReveal(motion) { history() }",
)

internal val buttonPress = MotionProfile(
    title = AuroraStrings.Press,
    description = AuroraStrings.ButtonPressMotion,
    scenarios = listOf("press", "hover"),
    usage = "val scale = Press.Standard.scale(pressed)",
)

internal val compactPress = MotionProfile(
    title = AuroraStrings.Press,
    description = AuroraStrings.CompactPressMotion,
    scenarios = listOf("press"),
    usage = "val scale = Press.Compact.scale(pressed)",
)

internal val cardMotion = MotionProfile(
    title = AuroraStrings.PressExpand,
    description = AuroraStrings.CardMotion,
    scenarios = listOf("press-expand"),
    usage = "Modifier.auroraClickable(Aurora.shapes.large, interactions, onClick = onClick)\n    .surfacePress(interactions)\n    .smoothContentSize()",
)

internal val completion = MotionProfile(
    title = AuroraStrings.Completion,
    description = AuroraStrings.CompletionMotion,
    scenarios = listOf("complete"),
    usage = "val progress = strikeThrough(isCompleted)",
)

internal val popup = MotionProfile(
    title = AuroraStrings.Expansion,
    description = AuroraStrings.PopupMotion,
    scenarios = listOf("open", "close", "glide", "reopen", "reduced"),
    usage = "val transition = popupTransition(open, instant, reduceMotion, onPrepare)",
)

internal val floatingLabel = MotionProfile(
    title = AuroraStrings.Focus,
    description = AuroraStrings.FloatingLabelMotion,
    scenarios = listOf("focus"),
    usage = "AuroraMaterialTextField(value, onValueChange, label)",
)

internal val hoverTint = MotionProfile(
    title = AuroraStrings.SurfaceTint,
    description = AuroraStrings.HoverMotion,
    scenarios = listOf("hover"),
    usage = "Modifier.hoverEffect(shape, interactions, backgroundColor, hoverColor)",
)

internal val collapsingItems = MotionProfile(
    title = AuroraStrings.Cascade,
    description = AuroraStrings.CascadeMotion,
    scenarios = listOf("cascade"),
    usage = """
        CollapsingGroup(expanded, reduced) {
            labels.forEachIndexed { index, label ->
                Text(label, modifier = item(index, labels.size))
            }
        }
    """.trimIndent(),
)
