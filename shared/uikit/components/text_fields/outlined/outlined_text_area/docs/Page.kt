package ru.aequicor.uikit.pages.text_fields.outlined.outlined_text_area

import ru.aequicor.uikit.components.text_fields.outlined.AuroraOutlinedTextArea
import ru.aequicor.uikit.gallery.FieldStyle
import ru.aequicor.uikit.gallery.UsageExamples
import ru.aequicor.uikit.gallery.UsageTopic
import ru.aequicor.uikit.gallery.fieldPage
import ru.aequicor.uikit.tokens.AuroraStrings

internal val page = fieldPage(
    addedAt = kotlin.time.Instant.parse("2026-12-28T16:12:05.773251Z"),
    title = AuroraStrings.OutlinedArea,
    style = FieldStyle.Outlined,
    name = "AuroraOutlinedTextArea",
    description = AuroraStrings.OutlinedAreaDescription,
    multiline = true,
    usage = listOf(
        UsageTopic(AuroraStrings.OutlineAreaTitle, AuroraStrings.OutlineAreaGuide, UsageExamples.OutlineAreaExample),
        UsageTopic(AuroraStrings.AreaLimitTitle, AuroraStrings.AreaLimitGuide, UsageExamples.OutlinedAreaLimitExample),
    ),
    field = { value, change, label, modifier, hint, error, enabled ->
        AuroraOutlinedTextArea(value, change, label, modifier, hint, error, enabled)
    },
)
