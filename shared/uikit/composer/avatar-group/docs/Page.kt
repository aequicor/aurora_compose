package ru.aequicor.uikit.pages.avatar_group

import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import ru.aequicor.uikit.composer.AuroraAvatarGroup
import ru.aequicor.uikit.gallery.*
import ru.aequicor.uikit.gallery.motion.rememberExampleValue
import ru.aequicor.uikit.tokens.AuroraStrings as S

internal val page = Page(
    section = GallerySection.Composer,
    title = S.RosterTitle,
    codeName = "AuroraAvatarGroup",
    description = S.RosterIntro,
    searchAliases = S.RosterKeys,
    content = { AvatarGroupDemo() },
    includes = listOf("avatar", "tooltip"),
    snippet = { """
        var expanded by remember { mutableStateOf(false) }
        AuroraAvatarGroup(${S.RosterPeople.text.kotlinLiteral()},
            listOf("Mia Park", "Leo Rossi", "Aya Kim", "Sam Lee", "Alex Chen"),
            expanded, { expanded = it })
    """.trimIndent() },
    related = listOf("avatar", "tooltip"),
    spec = Specification(
        anatomy = S.RosterParts,
        variants = S.RosterLimit,
        states = S.RosterExpanded,
        sizing = ComponentSizing(S.RosterWidth, S.FeedbackWrapping, S.FeedbackGap),
        behavior = S.RosterGuide,
        accessibility = S.PortraitAccess,
        keyboard = S.FeedbackButtons,
        requirements = listOf(WidgetRequirement("ROSTER-01", S.RosterTitle, S.RosterGuide)),
        api = listOf(
            ApiParameter("label: String", S.RosterPeople),
            ApiParameter("names: List<String>", S.RosterNames),
            ApiParameter("expanded: Boolean", S.RosterExpanded),
            ApiParameter("onExpandedChange: (Boolean) → Unit", S.RosterChange),
            ApiParameter("modifier: Modifier = Modifier", S.ApiModifier, inOverview = false),
            ApiParameter("limit: Int = 3", S.RosterLimit),
        ),
        tokens = listOf(Token.Primary, Token.Text, Token.LabelText, Token.Gap, Token.Fast),
    ),
)

@Composable
private fun AvatarGroupDemo() {
    var expanded by rememberExampleValue("expanded", false)
    AuroraAvatarGroup(S.RosterPeople.text,
        listOf("Mia Park", "Leo Rossi", "Aya Kim", "Sam Lee", "Alex Chen"),
        expanded, { expanded = it })
}
