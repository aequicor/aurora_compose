package ru.aequicor.uikit.pages.badge

import androidx.compose.runtime.Composable
import ru.aequicor.uikit.gallery.*
import ru.aequicor.uikit.gallery.demos.BadgeDemo
import ru.aequicor.uikit.tokens.AuroraStrings

internal val page = Page(
    spec = Specification(
        anatomy = Label("Короткая текстовая подпись на цветной подложке.", "A short label over a colored surface."),
        variants = Label("Счётчик, маркер статуса или категории.", "Count, status or category."),
        states = Label("Информационная метка без состояния нажатия.", "Informational only, with no pressed state."),
        behavior = Label("Значение задаётся данными родительского компонента.", "The parent supplies the value."),
        accessibility = Label("Передавайте смысл текстом, цвет служит дополнительной подсказкой.", "Describe status in text as well as color."),
        api = "text: String · containerColor: Color · contentColor: Color",
        tokens = listOf(Token.Pill, Token.Inset, Token.Caption),
    ),
    related = listOf("card"),
    thumbnail = { ru.aequicor.uikit.components.AuroraBadge(AuroraStrings.Done.text, containerColor = ru.aequicor.uikit.theme.Aurora.colors.primaryContainer) },
    section = GallerySection.Components,
    title = label(AuroraStrings.Badge),
    description = label(AuroraStrings.BadgeDescription),
    content = { BadgeDemo() },
    snippet = { snippet },
)

private val snippet: String @Composable get() = """
        AuroraBadge(text = "${AuroraStrings.New.text}")
        AuroraBadge(
            text = "${AuroraStrings.Done.text}",
            containerColor = Aurora.colors.success.copy(alpha = 0.15f),
            contentColor = Aurora.colors.success,
        )
    """.trimIndent()
