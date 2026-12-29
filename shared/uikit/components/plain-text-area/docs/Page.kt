package ru.aequicor.uikit.pages.plain_text_area

import ru.aequicor.uikit.components.AuroraPlainTextArea
import ru.aequicor.uikit.gallery.Label
import ru.aequicor.uikit.gallery.fieldPage

internal val page = fieldPage(
    title = Label("Текстовая область без рамки", "Plain Text Area"),
    name = "AuroraPlainTextArea",
    description = Label("Свободный ввод без рамки и фоновой заливки. Фокус отмечен цветом подписи и курсором.", "Borderless input on the page surface. Label and cursor indicate focus."),
    multiline = true,
    field = { value, change, label, modifier, hint, error, enabled ->
        AuroraPlainTextArea(value, change, label, modifier, hint, error, enabled)
    },
)
