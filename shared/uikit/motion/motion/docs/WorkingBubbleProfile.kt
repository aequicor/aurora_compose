package ru.aequicor.uikit.pages.motion

import ru.aequicor.uikit.gallery.MotionProfile
import ru.aequicor.uikit.tokens.AuroraStrings as S

internal val workingBubbleProfile = MotionProfile(
    title = S.BubbleTitle,
    description = S.BubbleStates,
    scenarios = listOf("hover"),
    usage = "AuroraWorkingBubble(onClick = onJumpToLatest)",
)
