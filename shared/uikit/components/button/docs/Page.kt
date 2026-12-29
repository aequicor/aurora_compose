package ru.aequicor.uikit.pages.button

import androidx.compose.runtime.Composable
import ru.aequicor.uikit.gallery.*
import ru.aequicor.uikit.gallery.demos.ButtonDemo
import ru.aequicor.uikit.pages.motion.buttonPress
import ru.aequicor.uikit.tokens.AuroraStrings

internal val page = Page(
    spec = Specification(
        anatomy = Label("Контейнер, необязательная иконка слева и подпись.", "Container, optional leading icon and label."),
        variants = Label("Основная кнопка, вторичное действие, прозрачная кнопка и кнопка с иконкой.", "Primary, secondary, ghost and leading icon."),
        states = Label("Покой, наведение, фокус и нажатие.", "Idle, hover, focus and press."),
        behavior = Label("Действие срабатывает при отпускании внутри кнопки. Уход отменяет нажатие.", "Release inside to invoke. Dragging away cancels the press."),
        accessibility = Label("Подпись описывает действие. Иконка рядом с ней декоративная.", "The label names the action. The leading icon is decorative."),
        keyboard = Label("Tab выбирает кнопку, Enter или пробел запускают действие.", "Tab to focus, Enter or Space to activate."),
        motion = buttonPress,
        api = "text: String · onClick: () → Unit · style: AuroraButtonStyle = Primary · leadingIcon: ImageVector? = null",
        tokens = listOf(Token.Primary, Token.Pill, Token.LabelText, Token.Fast, Token.Spring),
    ),
    related = listOf("icon-button"),
    thumbnail = { MiniLabel(label(AuroraStrings.Button).text) },
    section = GallerySection.Components,
    title = label(AuroraStrings.Button),
    description = label(AuroraStrings.ButtonDescription),
    content = { ButtonDemo() },
    snippet = { snippet },
)

private val snippet: String @Composable get() = """
        AuroraButton(text = "${AuroraStrings.Primary.text}", onClick = { })
        AuroraButton(text = "${AuroraStrings.Secondary.text}", onClick = { }, style = AuroraButtonStyle.Secondary)
        AuroraButton(text = "${AuroraStrings.Ghost.text}", onClick = { }, style = AuroraButtonStyle.Ghost)
        AuroraButton(
            text = "${AuroraStrings.PlayDemo.text}",
            onClick = { },
            leadingIcon = AuroraIcons.Play,
        )
    """.trimIndent()
