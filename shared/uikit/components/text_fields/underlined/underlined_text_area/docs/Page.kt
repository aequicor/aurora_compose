package ru.aequicor.uikit.pages.text_fields.underlined.underlined_text_area

import ru.aequicor.uikit.components.text_fields.underlined.AuroraUnderlinedTextArea
import ru.aequicor.uikit.gallery.FieldStyle
import ru.aequicor.uikit.gallery.UsageExamples
import ru.aequicor.uikit.gallery.UsageTopic
import ru.aequicor.uikit.gallery.fieldPage
import ru.aequicor.uikit.tokens.AuroraStrings

internal val page = fieldPage(
    addedAt = kotlin.time.Instant.parse("2026-12-29T06:40:19.920775Z"),
    title = AuroraStrings.UnderlinedArea,
    style = FieldStyle.Underlined,
    name = "AuroraUnderlinedTextArea",
    description = AuroraStrings.UnderlinedAreaDescription,
    multiline = true,
    usage = listOf(
        UsageTopic(AuroraStrings.UnderlineAreaTitle, AuroraStrings.UnderlineAreaGuide, UsageExamples.UnderlineAreaExample),
        UsageTopic(AuroraStrings.AreaLimitTitle, AuroraStrings.AreaLimitGuide, UsageExamples.UnderlinedAreaLimitExample),
    ),
    field = { value, change, label, modifier, hint, error, enabled ->
        AuroraUnderlinedTextArea(value, change, label, modifier, hint, error, enabled)
    },
)
