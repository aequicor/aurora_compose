package ru.aequicor.uikit.pages.text_fields.material_classic.material_text_field

import ru.aequicor.uikit.components.text_fields.material_classic.AuroraMaterialTextField
import ru.aequicor.uikit.gallery.FieldStyle
import ru.aequicor.uikit.gallery.UsageExamples
import ru.aequicor.uikit.gallery.UsageTopic
import ru.aequicor.uikit.gallery.fieldPage
import ru.aequicor.uikit.tokens.AuroraStrings

internal val page = fieldPage(
    addedAt = kotlin.time.Instant.parse("2026-12-28T16:31:22.031332Z"),
    title = AuroraStrings.MaterialField,
    style = FieldStyle.Material,
    name = "AuroraMaterialTextField",
    description = AuroraStrings.MaterialDescription,
    multiline = false,
    motion = ru.aequicor.uikit.pages.motion.floatingLabel,
    usage = listOf(
        UsageTopic(AuroraStrings.MaterialLabelTitle, AuroraStrings.MaterialLabelGuide, UsageExamples.MaterialLabelExample),
        UsageTopic(AuroraStrings.RequiredGuideTitle, AuroraStrings.RequiredGuideBody, UsageExamples.MaterialTextFieldRequiredGuideExample),
    ),
    field = { value, change, label, modifier, hint, error, enabled ->
        AuroraMaterialTextField(value, change, label, modifier, hint, error, enabled)
    },
)
