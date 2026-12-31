package ru.aequicor.uikit.pages.text_fields.outlined.tags_text_field

import androidx.compose.runtime.*
import ru.aequicor.uikit.gallery.motion.LocalExampleRevision
import ru.aequicor.uikit.components.text_fields.outlined.AuroraTagsTextField
import ru.aequicor.uikit.gallery.*
import ru.aequicor.uikit.tokens.AuroraStrings

internal val page = fieldPage(
    addedAt = kotlin.time.Instant.parse("2026-12-29T06:53:27.632790Z"),
    title = AuroraStrings.TagsTextFieldTitle,
    style = FieldStyle.Tags,
    name = "AuroraTagsTextField",
    description = AuroraStrings.TagsTextFieldDescription,
    multiline = false,
    requiredApi = listOf(
        ApiParameter("tags: List<String>", AuroraStrings.ApiFieldTags),
        ApiParameter("onTagsChange: (List<String>) → Unit", AuroraStrings.ApiFieldChangeTags),
    ),
    usage = listOf(
        UsageTopic(AuroraStrings.TagsDraftTitle, AuroraStrings.TagsDraftGuide, UsageExamples.TagsDraftExample),
        UsageTopic(AuroraStrings.TagsRepeatTitle, AuroraStrings.TagsRepeatGuide, UsageExamples.TagsRepeatExample),
    ),
    field = { value, change, label, modifier, hint, error, enabled ->
        val tags = tagState ?: remember(LocalExampleRevision.current) {
            mutableStateOf<List<String>>(listOf("UI", "UX"))
        }
        AuroraTagsTextField(value, change, label, tags.value, { tags.value = it }, modifier, hint, error, enabled)
    },
)
