package ru.aequicor.uikit.pages.icon_button

import androidx.compose.runtime.*
import ru.aequicor.uikit.components.AuroraIconButton
import ru.aequicor.uikit.gallery.*
import ru.aequicor.uikit.icons.AuroraIcons
import ru.aequicor.uikit.pages.motion.compactPress

internal val page = Page(
    spec = Specification(
        anatomy = Label("Кнопка 32 dp и иконка 16 dp.", "32 dp button with a 16 dp icon."),
        variants = Label("Обычная или выбранная.", "Default or selected."),
        states = Label("Наведение, нажатие, клавиатурный фокус и выбор.", "Hover, pressed, keyboard focus and selection."),
        behavior = Label("Нажмите на звезду, чтобы переключить выбор.", "Press the star to toggle selection."),
        accessibility = Label("Задайте описание действия для вспомогательных технологий.", "Supply a meaningful action label."),
        keyboard = Label("Tab показывает рамку фокуса. Enter активирует кнопку.", "Tab reveals focus. Enter activates the button."),
        motion = compactPress,
        api = "icon: ImageVector · contentDescription: String? · onClick: () → Unit · selected: Boolean = false · shape: Shape?",
        tokens = listOf(Token.Secondary, Token.Small, Token.Spring),
    ),
    related = listOf("button", "icons", "hover-effect"),
    thumbnail = { androidx.compose.material3.Icon(AuroraIcons.Star, null, tint = ru.aequicor.uikit.theme.Aurora.colors.primary) },
    section = GallerySection.Components,
    title = Label("Кнопка-иконка", "Icon Button"),
    description = Label("Одно действие с графической подписью.", "A single action represented by an icon."),
    content = {
        var saved by remember { mutableStateOf(false) }
        AuroraIconButton(AuroraIcons.Star, Label("В избранное", "Favorite").text, { saved = !saved }, selected = saved)
    },
    snippet = { """AuroraIconButton(AuroraIcons.Star, "Favorite", { saved = !saved }, selected = saved)""" },
)
