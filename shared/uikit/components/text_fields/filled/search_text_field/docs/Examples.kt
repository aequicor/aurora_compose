package ru.aequicor.uikit.pages.text_fields.filled.search_text_field

import androidx.compose.foundation.layout.*
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import ru.aequicor.uikit.components.text_fields.filled.AuroraSearchTextField
import ru.aequicor.uikit.gallery.forCode
import ru.aequicor.uikit.theme.Aurora
import ru.aequicor.uikit.tokens.AuroraStrings

@Composable
internal fun SearchListExample() {
    var query by remember { mutableStateOf("") }.forCode("query")
    AuroraSearchTextField(
        value = query,
        onValueChange = { query = it },
        label = AuroraStrings.FieldFind.text,
        placeholder = AuroraStrings.FieldFind.text,
        suggestions = listOf(
            AuroraStrings.FieldMobile.text, AuroraStrings.FieldStudio.text,
            AuroraStrings.DesignSystem.text, AuroraStrings.FieldSummer.text,
        ),
    )
}

@Composable
internal fun SearchChoiceExample() {
    Column(verticalArrangement = Arrangement.spacedBy(Aurora.spacing.small)) {
        var query by remember { mutableStateOf("") }.forCode("query")
        var project by remember { mutableStateOf<String?>(null) }.forCode("project")
        AuroraSearchTextField(
            value = query,
            label = AuroraStrings.FieldFind.text,
            placeholder = AuroraStrings.FieldFind.text,
            suggestions = listOf(
                AuroraStrings.FieldMobile.text, AuroraStrings.FieldStudio.text,
                AuroraStrings.DesignSystem.text, AuroraStrings.FieldSummer.text,
            ),
            onValueChange = {
                query = it
                project = null
            },
            onSelect = {
                query = it
                project = it
            },
        )
        project?.let { Text(AuroraStrings.ChosenProject.text + " · " + it) }
    }
}
