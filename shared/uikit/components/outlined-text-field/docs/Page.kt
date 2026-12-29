package ru.aequicor.uikit.pages.outlined_text_field

import ru.aequicor.uikit.components.AuroraOutlinedTextField
import ru.aequicor.uikit.gallery.Label
import ru.aequicor.uikit.gallery.fieldPage

internal val page = fieldPage(
    title = Label("Поле с контуром", "Outlined Text Field"),
    name = "AuroraOutlinedTextField",
    description = Label("Скруглённая рамка выделяет границы поля. Контур усиливается только при навигации с клавиатуры.", "The rounded outline thickens only during keyboard navigation."),
    multiline = false,
    field = { value, change, label, modifier, hint, error, enabled ->
        AuroraOutlinedTextField(value, change, label, modifier, hint, error, enabled)
    },
)
