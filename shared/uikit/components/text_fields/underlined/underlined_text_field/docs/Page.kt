package ru.aequicor.uikit.pages.text_fields.underlined.underlined_text_field

import ru.aequicor.uikit.components.text_fields.underlined.AuroraUnderlinedTextField
import ru.aequicor.uikit.gallery.FieldStyle
import ru.aequicor.uikit.gallery.UsageExamples
import ru.aequicor.uikit.gallery.UsageTopic
import ru.aequicor.uikit.gallery.fieldPage
import ru.aequicor.uikit.tokens.AuroraStrings

internal val page = fieldPage(
    addedAt = kotlin.time.Instant.parse("2026-12-29T06:40:19.955951Z"),
    title = AuroraStrings.UnderlinedField,
    style = FieldStyle.Underlined,
    name = "AuroraUnderlinedTextField",
    description = AuroraStrings.UnderlinedDescription,
    multiline = false,
    usage = listOf(
        UsageTopic(AuroraStrings.UnderlineProfileTitle, AuroraStrings.UnderlineProfileGuide, UsageExamples.UnderlineProfileExample),
        UsageTopic(AuroraStrings.RequiredGuideTitle, AuroraStrings.RequiredGuideBody, UsageExamples.UnderlinedTextFieldRequiredGuideExample),
    ),
    field = { value, change, label, modifier, hint, error, enabled ->
        AuroraUnderlinedTextField(value, change, label, modifier, hint, error, enabled)
    },
)
