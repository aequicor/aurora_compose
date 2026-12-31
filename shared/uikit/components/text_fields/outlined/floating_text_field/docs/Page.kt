package ru.aequicor.uikit.pages.text_fields.outlined.floating_text_field

import ru.aequicor.uikit.components.text_fields.outlined.AuroraFloatingTextField
import ru.aequicor.uikit.gallery.*
import ru.aequicor.uikit.tokens.AuroraStrings

internal val page = fieldPage(
    addedAt = kotlin.time.Instant.parse("2026-12-29T06:53:27.506351Z"),
    title = AuroraStrings.FloatingTextFieldTitle,
    style = FieldStyle.Floating,
    name = "AuroraFloatingTextField",
    description = AuroraStrings.FloatingTextFieldDescription,
    multiline = false,
    motion = ru.aequicor.uikit.pages.motion.floatingLabel.copy(
        description = AuroraStrings.FieldLiftDescription,
        usage = "AuroraFloatingTextField(value, onValueChange, label)",
    ),
    usage = listOf(
        UsageTopic(AuroraStrings.FloatingFocusTitle, AuroraStrings.FloatingFocusGuide, UsageExamples.FloatingFocusExample),
        UsageTopic(AuroraStrings.RequiredGuideTitle, AuroraStrings.RequiredGuideBody, UsageExamples.FloatingTextFieldRequiredGuideExample),
    ),
    field = { value, change, label, modifier, hint, error, enabled ->
        AuroraFloatingTextField(value, change, label, modifier, hint, error, enabled)
    },
)
