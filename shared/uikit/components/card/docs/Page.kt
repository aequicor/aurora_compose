package ru.aequicor.uikit.pages.card

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.heightIn
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import ru.aequicor.uikit.gallery.*
import ru.aequicor.uikit.gallery.demos.CardDemo
import ru.aequicor.uikit.pages.motion.cardMotion
import ru.aequicor.uikit.tokens.AuroraStrings

internal val page = Page(
    spec = Specification(
        anatomy = Label("Поверхность с границей и внутренним отступом 12 dp.", "Bordered surface with 12 dp content padding."),
        variants = Label("Статическая и интерактивная.", "Static and interactive."),
        states = Label("У интерактивной карточки есть наведение и нажатие.", "Interactive cards respond to hover and press."),
        behavior = Label("Нажмите, чтобы скрыть или показать подробности. Размер меняется плавно и у карточки без обработчика.", "Press to toggle details. Content resizing also works on non-clickable cards."),
        accessibility = Label("Не дублируйте действие карточки во вложенной кнопке.", "Avoid duplicating the card action in a child button."),
        motion = cardMotion,
        api = "onClick: (() → Unit)? = null · contentPadding: PaddingValues · content: ColumnScope.() → Unit",
        tokens = listOf(Token.Surface, Token.Border, Token.Large, Token.Fast, Token.Spring),
    ),
    related = listOf("badge"),
    thumbnail = { MiniPanel() },
    section = GallerySection.Components,
    title = label(AuroraStrings.Card),
    description = label(AuroraStrings.CardDescription),
    content = {
        // Keep the header under the pointer while the details expand downwards.
        Box(Modifier.heightIn(min = 148.dp)) { CardDemo() }
    },
    snippet = { snippet },
)

private val snippet: String @Composable get() = """
        var expanded by remember { mutableStateOf(false) }
        AuroraCard(onClick = { expanded = !expanded }) {
            Text("${AuroraStrings.CardTitle.text}", style = Aurora.typography.titleSmall)
            FadeDetails(expanded) {
                Text("${AuroraStrings.CardExample.text}", style = Aurora.typography.bodySmall)
            }
        }
    """.trimIndent()
