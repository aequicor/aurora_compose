package ru.aequicor.uikit.pages.motion

import ru.aequicor.uikit.gallery.MotionProfile
import ru.aequicor.uikit.tokens.AuroraStrings as S

internal val alertMotion = MotionProfile(
    title = S.Transition,
    description = S.NoticeMotion,
    scenarios = listOf("close", "open"),
    usage = "AlertTransition(visible, modifier, surface) { content() }",
)
