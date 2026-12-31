package ru.aequicor.uikit.pages.text_fields.material_classic.material_text_area

import androidx.compose.foundation.layout.*
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import ru.aequicor.uikit.components.text_fields.material_classic.AuroraMaterialTextArea
import ru.aequicor.uikit.gallery.forCode
import ru.aequicor.uikit.theme.Aurora
import ru.aequicor.uikit.tokens.AuroraStrings

@Composable
internal fun MaterialBioExample() {
    val initial = AuroraStrings.BioExample.text
    var bio by remember { mutableStateOf<String?>(null) }.forCode("bio")
    AuroraMaterialTextArea(bio ?: initial, { bio = it }, label = AuroraStrings.BioLabel.text)
}

@Composable
internal fun MaterialAreaLimitExample() {
    var draft by remember { mutableStateOf("") }.forCode("draft")
    val limit = 500
    Column(verticalArrangement = Arrangement.spacedBy(Aurora.spacing.small)) {
        AuroraMaterialTextArea(
            value = draft,
            onValueChange = { draft = it },
            label = AuroraStrings.Detail.text,
            placeholder = AuroraStrings.DescriptionHint.text,
            errorText = if (draft.length > limit) AuroraStrings.AreaLimitMessage.text else null,
        )
        Text(draft.length.toString() + " / " + limit)
    }
}
