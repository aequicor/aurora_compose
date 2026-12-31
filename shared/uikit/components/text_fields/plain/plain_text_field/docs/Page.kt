package ru.aequicor.uikit.pages.text_fields.plain.plain_text_field

import ru.aequicor.uikit.components.text_fields.plain.AuroraPlainTextField
import ru.aequicor.uikit.gallery.FieldStyle
import ru.aequicor.uikit.gallery.UsageExamples
import ru.aequicor.uikit.gallery.UsageTopic
import ru.aequicor.uikit.gallery.fieldPage
import ru.aequicor.uikit.tokens.AuroraStrings

internal val page = fieldPage(
    addedAt = kotlin.time.Instant.parse("2026-12-28T16:12:05.774006Z"),
    title = AuroraStrings.PlainField,
    style = FieldStyle.Plain,
    name = "AuroraPlainTextField",
    description = AuroraStrings.PlainDescription,
    multiline = false,
    usage = listOf(
        UsageTopic(AuroraStrings.PlainEditTitle, AuroraStrings.PlainEditGuide, UsageExamples.PlainEditExample),
        UsageTopic(AuroraStrings.RequiredGuideTitle, AuroraStrings.RequiredGuideBody, UsageExamples.PlainTextFieldRequiredGuideExample),
    ),
    field = { value, change, label, modifier, hint, error, enabled ->
        AuroraPlainTextField(value, change, label, modifier, hint, error, enabled)
    },
)
