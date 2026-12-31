package ru.aequicor.uikit.pages.text_fields.plain.plain_text_area

import ru.aequicor.uikit.components.text_fields.plain.AuroraPlainTextArea
import ru.aequicor.uikit.gallery.FieldStyle
import ru.aequicor.uikit.gallery.UsageExamples
import ru.aequicor.uikit.gallery.UsageTopic
import ru.aequicor.uikit.gallery.fieldPage
import ru.aequicor.uikit.tokens.AuroraStrings

internal val page = fieldPage(
    addedAt = kotlin.time.Instant.parse("2026-12-28T16:12:05.774243Z"),
    title = AuroraStrings.PlainArea,
    style = FieldStyle.Plain,
    name = "AuroraPlainTextArea",
    description = AuroraStrings.PlainAreaDescription,
    multiline = true,
    usage = listOf(
        UsageTopic(AuroraStrings.PlainNoteTitle, AuroraStrings.PlainNoteGuide, UsageExamples.PlainNoteExample),
        UsageTopic(AuroraStrings.AreaLimitTitle, AuroraStrings.AreaLimitGuide, UsageExamples.PlainAreaLimitExample),
    ),
    field = { value, change, label, modifier, hint, error, enabled ->
        AuroraPlainTextArea(value, change, label, modifier, hint, error, enabled)
    },
)
