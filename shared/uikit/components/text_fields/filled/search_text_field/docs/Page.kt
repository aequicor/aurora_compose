package ru.aequicor.uikit.pages.text_fields.filled.search_text_field

import ru.aequicor.uikit.components.text_fields.filled.AuroraSearchTextField
import ru.aequicor.uikit.gallery.*
import ru.aequicor.uikit.tokens.AuroraStrings

internal val page = fieldPage(
    addedAt = kotlin.time.Instant.parse("2026-12-29T06:53:27.537613Z"),
    title = AuroraStrings.SearchTextFieldTitle,
    style = FieldStyle.Search,
    name = "AuroraSearchTextField",
    description = AuroraStrings.SearchTextFieldDescription,
    multiline = false,
    optionalApi = listOf(
        ApiParameter("suggestions: List<String> = emptyList()", AuroraStrings.ApiFieldSuggestions),
        ApiParameter("onSelect: (String) → Unit = onValueChange", AuroraStrings.ApiFieldAccept),
        ApiParameter("initiallyExpanded: Boolean = false", AuroraStrings.ApiFieldExpanded),
    ),
    usage = listOf(
        UsageTopic(AuroraStrings.SearchListTitle, AuroraStrings.SearchListGuide, UsageExamples.SearchListExample),
        UsageTopic(AuroraStrings.SearchChoiceTitle, AuroraStrings.SearchChoiceGuide, UsageExamples.SearchChoiceExample),
    ),
    field = { value, change, label, modifier, hint, error, enabled ->
        AuroraSearchTextField(value, change, label, modifier, hint, error, enabled,
            suggestions = fieldProjects())
    },
)
