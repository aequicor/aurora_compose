package ru.aequicor.uikit.pages.material_text_field

import ru.aequicor.uikit.components.AuroraMaterialTextField
import ru.aequicor.uikit.gallery.Label
import ru.aequicor.uikit.gallery.fieldPage

internal val page = fieldPage(
    title = Label("Поле Material", "Material Text Field"),
    name = "AuroraMaterialTextField",
    description = Label("Поле с заливкой, плавающей подписью и индикатором Material.", "Filled Material input with a floating label and an active indicator."),
    multiline = false,
    motion = ru.aequicor.uikit.pages.motion.floatingLabel,
    field = { value, change, label, modifier, hint, error, enabled ->
        AuroraMaterialTextField(value, change, label, modifier, hint, error, enabled)
    },
)
