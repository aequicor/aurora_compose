package ru.aequicor.uikit.pages.pagination

import androidx.compose.runtime.*
import ru.aequicor.uikit.components.AuroraPagination
import ru.aequicor.uikit.gallery.*
import ru.aequicor.uikit.gallery.motion.rememberExampleValue
import ru.aequicor.uikit.tokens.AuroraStrings as S

internal val page = Page(
    addedAt = kotlin.time.Instant.parse("2027-01-01T17:29:56.418925Z"),
    section = GallerySection.Components,
    title = S.PagerTitle,
    codeName = "AuroraPagination",
    description = S.PagerDescription,
    searchAliases = S.PagerKeywords,
    content = { PaginationDemo() },
    preview = { PaginationExample() },
    related = listOf("paged-choice", "button"),
    spec = Specification(
        anatomy = S.PagerAnatomy,
        variants = S.PagerVariants,
        states = S.PagerStates,
        sizing = ComponentSizing(S.PagerWidth, S.PagerHeight, S.PagerPadding),
        behavior = S.PagerBehavior,
        accessibility = S.PagerAccess,
        keyboard = S.PagerKeyboard,
        motion = MotionProfile(S.Highlight, S.PagerMotion, listOf("press"),
            "ControlMotion.thumb(position)"),
        usage = listOf(
            UsageTopic(S.PagerTitle, S.PagerBehavior, UsageExamples.PaginationExample),
            UsageTopic(S.PagerShort, S.PagerStates, UsageExamples.PaginationAlternativeExample),
        ),
        api = listOf(
            ApiParameter("page: Int", S.PagerIndex),
            ApiParameter("pageCount: Int", S.PagerCount),
            ApiParameter("onPageChange: (Int) → Unit", S.PagerChange),
            ApiParameter("modifier: Modifier = Modifier", S.ApiModifier, inOverview = false),
            ApiParameter("enabled: Boolean = true", S.ChoiceAvailable),
        ),
        tokens = listOf(Token.Primary, Token.LabelText, Token.Gap, Token.Fast),
    ),
)

@Composable
private fun PaginationDemo() {
    var page by rememberExampleValue("page", 3)
    var enabled by rememberExampleValue("enabled", true)
    var count by rememberExampleValue("pageCount", 24)
    StatePreview(page, (1..count).map { n -> n to Label { "${S.PagerPage.resolve(it)} $n" } }, { page = it },
        properties = {
            PropertyToggle("enabled", enabled) { enabled = it }
            PropertyChoice("pageCount", count, listOf(3 to "3", 8 to "8", 24 to "24")) {
                count = it
                page = page.coerceAtMost(it)
            }
        },
        code = {
            """var page by remember { mutableStateOf($page) }
AuroraPagination(page, $count, { page = it }, enabled = $enabled)"""
        },
    ) {
        AuroraPagination(page, count, { page = it }, enabled = enabled)
    }
}
