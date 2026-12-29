package ru.aequicor.uikit.pages.material_text_area

import ru.aequicor.uikit.components.AuroraMaterialTextArea
import ru.aequicor.uikit.gallery.Label
import ru.aequicor.uikit.gallery.fieldPage

internal val page = fieldPage(
    title = Label("Текстовая область Material", "Material Text Area"),
    name = "AuroraMaterialTextArea",
    description = Label("Поле с заливкой, плавающей подписью и индикатором Material.", "Filled Material input with a floating label and an active indicator."),
    multiline = true,
    motion = ru.aequicor.uikit.pages.motion.floatingLabel,
    field = { value, change, label, modifier, hint, error, enabled ->
        AuroraMaterialTextArea(value, change, label, modifier, hint, error, enabled)
    },
)
