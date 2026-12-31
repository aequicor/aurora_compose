package ru.aequicor.uikit.pages.selection.checkbox

import androidx.compose.foundation.layout.Column
import androidx.compose.runtime.*
import androidx.compose.ui.unit.dp
import ru.aequicor.uikit.components.selection.AuroraCheckbox
import ru.aequicor.uikit.gallery.forCode
import ru.aequicor.uikit.tokens.AuroraStrings

@Composable
internal fun CheckboxOptionExample() {
    var includeFiles by remember { mutableStateOf(false) }.forCode("includeFiles")
    AuroraCheckbox(AuroraStrings.CheckboxFiles.text, includeFiles, { includeFiles = it })
}

@Composable
internal fun CheckboxGroupExample() {
    var images by remember { mutableStateOf(true) }.forCode("images")
    var documents by remember { mutableStateOf(false) }.forCode("documents")
    Column {
        AuroraCheckbox(
            label = AuroraStrings.CheckboxAll.text,
            checked = images && documents,
            onCheckedChange = {
                images = it
                documents = it
            },
            indeterminate = images != documents,
        )
        AuroraCheckbox(AuroraStrings.CheckboxImages.text, images, { images = it })
        AuroraCheckbox(AuroraStrings.CheckboxDocuments.text, documents, { documents = it })
    }
}

@Composable
internal fun CheckboxLockExample() {
    var includeFiles by remember { mutableStateOf(false) }.forCode("includeFiles")
    var images by remember { mutableStateOf(true) }.forCode("images")
    Column {
        AuroraCheckbox(AuroraStrings.CheckboxFiles.text, includeFiles, { includeFiles = it }, targetSize = 48.dp)
        AuroraCheckbox(
            label = AuroraStrings.CheckboxImages.text,
            checked = images,
            onCheckedChange = { images = it },
            enabled = includeFiles,
            targetSize = 48.dp,
        )
    }
}
