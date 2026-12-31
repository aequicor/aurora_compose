package ru.aequicor.uikit.pages.text_fields.filled.filled_text_field

import ru.aequicor.uikit.icons.AuroraIcons
import ru.aequicor.uikit.components.text_fields.filled.AuroraFilledTextField
import ru.aequicor.uikit.gallery.*
import ru.aequicor.uikit.tokens.AuroraStrings

internal val page = fieldPage(
    addedAt = kotlin.time.Instant.parse("2026-12-29T06:53:27.473490Z"),
    title = AuroraStrings.FilledField,
    style = FieldStyle.Filled,
    name = "AuroraFilledTextField",
    description = AuroraStrings.FilledTextFieldDescription,
    multiline = false,
    optionalApi = listOf(
        ApiParameter("leadingIcon: ImageVector? = null", AuroraStrings.ApiFieldLeading),
        ApiParameter("clearable: Boolean = true", AuroraStrings.ApiFieldClear),
    ),
    usage = listOf(
        UsageTopic(AuroraStrings.FilledClearTitle, AuroraStrings.FilledClearGuide, UsageExamples.FilledClearExample),
        UsageTopic(AuroraStrings.RequiredGuideTitle, AuroraStrings.RequiredGuideBody, UsageExamples.FilledTextFieldRequiredGuideExample),
    ),
    field = { value, change, label, modifier, hint, error, enabled ->
        AuroraFilledTextField(value, change, label, modifier, hint, error, enabled,
            leadingIcon = if (leadingIcon) AuroraIcons.Location else null, clearable = clearable)
    },
)
