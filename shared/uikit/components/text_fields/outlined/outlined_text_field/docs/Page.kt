package ru.aequicor.uikit.pages.text_fields.outlined.outlined_text_field

import ru.aequicor.uikit.components.text_fields.outlined.AuroraOutlinedTextField
import ru.aequicor.uikit.gallery.FieldStyle
import ru.aequicor.uikit.gallery.UsageExamples
import ru.aequicor.uikit.gallery.UsageTopic
import ru.aequicor.uikit.gallery.fieldPage
import ru.aequicor.uikit.tokens.AuroraStrings

internal val page = fieldPage(
    addedAt = kotlin.time.Instant.parse("2026-12-28T16:12:05.772927Z"),
    title = AuroraStrings.OutlinedField,
    style = FieldStyle.Outlined,
    name = "AuroraOutlinedTextField",
    description = AuroraStrings.OutlinedDescription,
    multiline = false,
    usage = listOf(
        UsageTopic(AuroraStrings.OutlinedNameTitle, AuroraStrings.OutlinedNameGuide, UsageExamples.OutlinedNameExample),
        UsageTopic(AuroraStrings.RequiredGuideTitle, AuroraStrings.RequiredGuideBody, UsageExamples.OutlinedTextFieldRequiredGuideExample),
    ),
    field = { value, change, label, modifier, hint, error, enabled ->
        AuroraOutlinedTextField(value, change, label, modifier, hint, error, enabled)
    },
)
