package ru.aequicor.uikit.pages.text_fields.plain.plain_text_area

import androidx.compose.foundation.layout.*
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import ru.aequicor.uikit.components.*
import ru.aequicor.uikit.components.text_fields.plain.AuroraPlainTextArea
import ru.aequicor.uikit.gallery.forCode
import ru.aequicor.uikit.theme.Aurora
import ru.aequicor.uikit.tokens.AuroraStrings

@Composable
internal fun PlainNoteExample() {
    var draft by remember { mutableStateOf("") }.forCode("draft")
    var saved by remember { mutableStateOf("") }.forCode("saved")
    AuroraCard {
        AuroraPlainTextArea(draft, { draft = it }, label = AuroraStrings.NoteLabel.text)
        Spacer(Modifier.height(Aurora.spacing.small))
        AuroraButton(AuroraStrings.Save.text, onClick = { saved = draft })
        if (saved.isNotEmpty()) Text(saved)
    }
}

@Composable
internal fun PlainAreaLimitExample() {
    var draft by remember { mutableStateOf("") }.forCode("draft")
    val limit = 500
    Column(verticalArrangement = Arrangement.spacedBy(Aurora.spacing.small)) {
        AuroraPlainTextArea(
            value = draft,
            onValueChange = { draft = it },
            label = AuroraStrings.Detail.text,
            placeholder = AuroraStrings.DescriptionHint.text,
            errorText = if (draft.length > limit) AuroraStrings.AreaLimitMessage.text else null,
        )
        Text(draft.length.toString() + " / " + limit)
    }
}
