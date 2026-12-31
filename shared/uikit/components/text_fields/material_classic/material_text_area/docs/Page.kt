package ru.aequicor.uikit.pages.text_fields.material_classic.material_text_area

import ru.aequicor.uikit.components.text_fields.material_classic.AuroraMaterialTextArea
import ru.aequicor.uikit.gallery.FieldStyle
import ru.aequicor.uikit.gallery.UsageExamples
import ru.aequicor.uikit.gallery.UsageTopic
import ru.aequicor.uikit.gallery.fieldPage
import ru.aequicor.uikit.tokens.AuroraStrings

internal val page = fieldPage(
    addedAt = kotlin.time.Instant.parse("2026-12-28T16:31:22.030923Z"),
    title = AuroraStrings.MaterialArea,
    style = FieldStyle.Material,
    name = "AuroraMaterialTextArea",
    description = AuroraStrings.MaterialAreaDescription,
    multiline = true,
    motion = ru.aequicor.uikit.pages.motion.floatingLabel,
    usage = listOf(
        UsageTopic(AuroraStrings.MaterialBioTitle, AuroraStrings.MaterialBioGuide, UsageExamples.MaterialBioExample),
        UsageTopic(AuroraStrings.AreaLimitTitle, AuroraStrings.AreaLimitGuide, UsageExamples.MaterialAreaLimitExample),
    ),
    field = { value, change, label, modifier, hint, error, enabled ->
        AuroraMaterialTextArea(value, change, label, modifier, hint, error, enabled)
    },
)
