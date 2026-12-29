package ru.aequicor.uikit.pages.outlined_text_area

import ru.aequicor.uikit.components.AuroraOutlinedTextArea
import ru.aequicor.uikit.gallery.Label
import ru.aequicor.uikit.gallery.fieldPage

internal val page = fieldPage(
    title = Label("Текстовая область с контуром", "Outlined Text Area"),
    name = "AuroraOutlinedTextArea",
    description = Label("Скруглённая рамка выделяет границы поля. Контур усиливается только при навигации с клавиатуры.", "The rounded outline thickens only during keyboard navigation."),
    multiline = true,
    field = { value, change, label, modifier, hint, error, enabled ->
        AuroraOutlinedTextArea(value, change, label, modifier, hint, error, enabled)
    },
)
