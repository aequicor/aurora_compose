package ru.aequicor.uikit.pages.avatar

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import ru.aequicor.uikit.components.*
import ru.aequicor.uikit.gallery.*
import ru.aequicor.uikit.gallery.motion.rememberExampleValue
import ru.aequicor.uikit.tokens.AuroraStrings as S

internal val page = Page(
    addedAt = kotlin.time.Instant.parse("2027-01-01T19:22:48.490314Z"),
    section = GallerySection.Components,
    title = S.PortraitTitle,
    codeName = "AuroraAvatar",
    description = S.PortraitIntro,
    searchAliases = S.PortraitKeys,
    content = { AvatarDemo() },
    preview = { AvatarPreview() },
    related = listOf("avatar-group", "tooltip"),
    spec = Specification(
        anatomy = S.PortraitParts,
        variants = S.PortraitImage,
        states = S.PortraitParts,
        sizing = ComponentSizing(S.PortraitSize, S.PortraitSize, S.FeedbackNone),
        behavior = S.PortraitGuide,
        accessibility = S.PortraitAccess,
        keyboard = S.FeedbackPassive,
        usage = listOf(
            UsageTopic(S.PortraitTitle, S.PortraitParts, UsageExamples.AvatarBasicExample),
            UsageTopic(S.Profile, S.PortraitGuide, UsageExamples.AvatarVariantExample),
        ),
        motion = MotionProfile(S.Transition, S.FeedbackMotion, listOf("press"), "ControlMotion.thumb(size)"),
        api = listOf(
            ApiParameter("label: String", S.FeedbackLabel),
            ApiParameter("modifier: Modifier = Modifier", S.ApiModifier, inOverview = false),
            ApiParameter("image: Painter? = null", S.PortraitImage),
            ApiParameter("size: Dp = 40.dp", S.PortraitSize),
        ),
        tokens = listOf(Token.Primary, Token.Text, Token.LabelText, Token.Gap, Token.Fast),
    ),
)

@Composable
private fun AvatarDemo() {
    var state by rememberExampleValue("state", 40)
    var custom by rememberExampleValue<String?>("label", null)
    val label = custom ?: S.PortraitSample.text
    StatePreview(state, listOf(28 to S.PortraitSmall, 40 to S.DefaultColumn, 56 to S.PortraitLarge), { state = it },
        properties = {
            PropertyText("label", label) { custom = it }
        },
        code = {
            """AuroraAvatar(${label.kotlinLiteral()}, size = ${state}.dp)"""
        },
    ) {
        Box(Modifier.size(56.dp), contentAlignment = Alignment.Center) {
            AuroraAvatar(label, size = state.dp)
        }
    }
}

@Composable
private fun AvatarPreview() {
    AuroraAvatar(S.PortraitSample.text)
}
