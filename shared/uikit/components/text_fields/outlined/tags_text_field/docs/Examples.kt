package ru.aequicor.uikit.pages.text_fields.outlined.tags_text_field

import androidx.compose.runtime.*
import ru.aequicor.uikit.components.text_fields.outlined.AuroraTagsTextField
import ru.aequicor.uikit.gallery.forCode
import ru.aequicor.uikit.tokens.AuroraStrings

@Composable
internal fun TagsDraftExample() {
    var draft by remember { mutableStateOf("") }.forCode("draft")
    var skills by remember { mutableStateOf(listOf("UI", "UX")) }.forCode("skills")
    AuroraTagsTextField(
        value = draft,
        onValueChange = { draft = it },
        label = AuroraStrings.FieldSkills.text,
        tags = skills,
        onTagsChange = { skills = it },
    )
}

@Composable
internal fun TagsRepeatExample() {
    var draft by remember { mutableStateOf("ui") }.forCode("draft")
    var skills by remember { mutableStateOf(listOf("UI")) }.forCode("skills")
    AuroraTagsTextField(
        value = draft,
        onValueChange = { draft = it },
        label = AuroraStrings.FieldSkills.text,
        tags = skills,
        onTagsChange = { skills = it },
    )
}
