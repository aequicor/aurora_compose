package ru.aequicor.uikit.pages.paged_choice

import androidx.compose.runtime.*
import ru.aequicor.uikit.composer.AuroraPagedChoice
import ru.aequicor.uikit.gallery.*
import ru.aequicor.uikit.gallery.motion.rememberExampleValue
import ru.aequicor.uikit.tokens.AuroraStrings as S

internal val page = Page(
    section = GallerySection.Composer,
    includes = listOf("radio-group", "pagination"),
    title = S.PagedTitle,
    codeName = "AuroraPagedChoice",
    description = S.PagedDescription,
    searchAliases = S.PagedKeywords,
    content = { PagedChoiceDemo() },
    snippet = { """
        var page by remember { mutableStateOf(1) }
        var selected by remember { mutableStateOf<Int?>(0) }
        AuroraPagedChoice(${S.ChoicePrompt.text.kotlinLiteral()}, listOf("PDF", "SVG", "PNG", "WEBP", "JPEG", "TIFF"),
            selected, { selected = it }, page, { page = it }, pageSize = 3)
    """.trimIndent() },
    related = listOf("pagination", "radio-group"),
    spec = Specification(
        anatomy = S.PagedAnatomy,
        variants = S.PagedVariants,
        states = S.ChoiceStates,
        sizing = ComponentSizing(S.RadioSetWidth, S.PagedHeight, S.PagedPadding),
        behavior = S.PagedBehavior,
        accessibility = S.ChoiceAccess,
        keyboard = S.RadioSetKeyboard,
        requirements = listOf(WidgetRequirement("PAGED-01", S.PagedTitle, S.PagedBehavior)),
        api = listOf(
            ApiParameter("label: String", S.PagedLabel),
            ApiParameter("options: List<String>", S.ChoiceOptions),
            ApiParameter("selectedIndex: Int?", S.ChoiceIndex),
            ApiParameter("onSelect: (Int) → Unit", S.ChoiceChange),
            ApiParameter("page: Int", S.PagerIndex),
            ApiParameter("onPageChange: (Int) → Unit", S.PagerChange),
            ApiParameter("modifier: Modifier = Modifier", S.ApiModifier, inOverview = false),
            ApiParameter("pageSize: Int = 4", S.PagedSize),
            ApiParameter("enabled: Boolean = true", S.ChoiceAvailable),
        ),
        tokens = listOf(Token.Primary, Token.LabelText, Token.Gap, Token.Fast),
    ),
)

@Composable
private fun PagedChoiceDemo() {
    var page by rememberExampleValue("page", 1)
    var selected by rememberExampleValue<Int?>("selected", 0)
    AuroraPagedChoice(S.ChoicePrompt.text, listOf("PDF", "SVG", "PNG", "WEBP", "JPEG", "TIFF"),
        selected, { selected = it }, page, { page = it }, pageSize = 3)
}
