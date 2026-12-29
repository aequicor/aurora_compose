package ru.aequicor.uikit.pages.plain_text_field

import ru.aequicor.uikit.components.AuroraPlainTextField
import ru.aequicor.uikit.gallery.Label
import ru.aequicor.uikit.gallery.fieldPage

internal val page = fieldPage(
    title = Label("Поле без рамки", "Plain Text Field"),
    name = "AuroraPlainTextField",
    description = Label("Свободный ввод без рамки и фоновой заливки. Фокус отмечен цветом подписи и курсором.", "Borderless input on the page surface. Label and cursor indicate focus."),
    multiline = false,
    field = { value, change, label, modifier, hint, error, enabled ->
        AuroraPlainTextField(value, change, label, modifier, hint, error, enabled)
    },
)
