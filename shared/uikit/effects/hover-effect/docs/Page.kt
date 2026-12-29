package ru.aequicor.uikit.pages.hover_effect

import ru.aequicor.uikit.gallery.*
import ru.aequicor.uikit.icons.AuroraIcons
import ru.aequicor.uikit.pages.motion.hoverTint

internal val page = Page(
    section = GallerySection.Effects,
    title = Label("Подсветка при наведении", "Hover effect"),
    description = Label(
        "Наведите указатель на фигуры или выберите одну из них. Подсветка повторяет контур, а выбор сохраняется после ухода указателя.",
        "Hover over a shape or select it. The highlight follows its outline and selection persists after the pointer leaves.",
    ),
    keywords = "hover-effect highlight наведение подсветка форма контур",
    thumbnail = { MiniLabel("Hover", AuroraIcons.Sparkles) },
    content = { HoverDemo() },
    snippet = { """
        val interactions = remember { MutableInteractionSource() }
        Modifier
            .hoverEffect(Aurora.shapes.medium, interactions,
                Aurora.colors.surfaceInset, Aurora.colors.primaryContainer)
            .clickable(interactionSource = interactions,
                indication = null, onClick = onClick)
    """.trimIndent() },
    related = listOf("icons", "icon-button", "shapes"),
    spec = Specification(
        anatomy = Label("Форма, обычный фон, цвет наведения и источник взаимодействий.", "Shape, resting and hovered colors, and a shared interaction source."),
        variants = Label("Круг, скруглённая плитка и капсула используют один эффект.", "Circle, rounded tile and pill share the same effect."),
        states = Label("В покое виден базовый цвет. При переходе от прозрачного фона меняется только непрозрачность подсветки.", "When the resting surface is transparent, only the opacity of the highlight changes."),
        behavior = Label("Для простого действия используйте hoverAction. Для собственного selectable или clickable передайте общий источник в hoverEffect и отключите стандартную подсветку.", "Use hoverAction for a simple action. With clickable or selectable, share the interaction source with hoverEffect and disable the default indication."),
        accessibility = Label("Выбор доступен нажатием и касанием. Наведение не меняет фокус.", "Click or tap to select. Hover never moves focus."),
        keyboard = Label("Tab переводит фокус, Enter или пробел подтверждают выбор.", "Tab moves focus. Enter or Space selects."),
        api = "shape: Shape · interactionSource: InteractionSource · backgroundColor: Color · hoverColor: Color",
        tokens = listOf(Token.Primary, Token.Inset, Token.Medium, Token.Pill, Token.Fast),
        motion = hoverTint,
    ),
)
