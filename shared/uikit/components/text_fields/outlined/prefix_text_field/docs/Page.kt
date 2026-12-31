package ru.aequicor.uikit.pages.text_fields.outlined.prefix_text_field

import ru.aequicor.uikit.components.text_fields.outlined.AuroraPrefixTextField
import ru.aequicor.uikit.gallery.*
import ru.aequicor.uikit.tokens.AuroraStrings

internal val page = fieldPage(
    addedAt = kotlin.time.Instant.parse("2026-12-29T06:53:27.568966Z"),
    title = AuroraStrings.PrefixTextFieldTitle,
    style = FieldStyle.Prefix,
    name = "AuroraPrefixTextField",
    description = AuroraStrings.PrefixTextFieldDescription,
    multiline = false,
    optionalApi = listOf(
        ApiParameter("prefix: String = \"https://\"", AuroraStrings.ApiFieldPrefix),
    ),
    usage = listOf(
        UsageTopic(AuroraStrings.PrefixPasteTitle, AuroraStrings.PrefixPasteGuide, UsageExamples.PrefixPasteExample),
        UsageTopic(AuroraStrings.PrefixSaveTitle, AuroraStrings.PrefixSaveGuide, UsageExamples.PrefixSaveExample),
    ),
    field = { value, change, label, modifier, hint, error, enabled ->
        AuroraPrefixTextField(value, change, label, modifier, hint, error, enabled, prefix = prefix)
    },
)
