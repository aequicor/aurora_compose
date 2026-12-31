package ru.aequicor.uikit.pages.text_fields.outlined.password_text_field

import ru.aequicor.uikit.components.text_fields.outlined.AuroraPasswordTextField
import ru.aequicor.uikit.gallery.*
import ru.aequicor.uikit.tokens.AuroraStrings

internal val page = fieldPage(
    addedAt = kotlin.time.Instant.parse("2026-12-29T06:53:27.601090Z"),
    title = AuroraStrings.PasswordTextFieldTitle,
    style = FieldStyle.Password,
    name = "AuroraPasswordTextField",
    description = AuroraStrings.PasswordTextFieldDescription,
    multiline = false,
    usage = listOf(
        UsageTopic(AuroraStrings.PasswordMaskTitle, AuroraStrings.PasswordMaskGuide, UsageExamples.PasswordMaskExample),
        UsageTopic(AuroraStrings.RequiredGuideTitle, AuroraStrings.RequiredGuideBody, UsageExamples.PasswordTextFieldRequiredGuideExample),
    ),
    field = { value, change, label, modifier, hint, error, enabled ->
        AuroraPasswordTextField(value, change, label, modifier, hint, error, enabled)
    },
)
