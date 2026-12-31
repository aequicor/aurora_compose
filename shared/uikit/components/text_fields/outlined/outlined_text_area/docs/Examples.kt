package ru.aequicor.uikit.pages.text_fields.outlined.outlined_text_area

import androidx.compose.foundation.layout.*
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import ru.aequicor.uikit.components.text_fields.outlined.AuroraOutlinedTextArea
import ru.aequicor.uikit.gallery.forCode
import ru.aequicor.uikit.theme.Aurora
import ru.aequicor.uikit.tokens.AuroraStrings

@Composable
internal fun OutlineAreaExample() {
    var steps by remember { mutableStateOf("") }.forCode("steps")
    AuroraOutlinedTextArea(
        value = steps,
        onValueChange = { steps = it },
        label = AuroraStrings.StepsLabel.text,
        placeholder = AuroraStrings.FirstStep.text,
    )
}

@Composable
internal fun OutlinedAreaLimitExample() {
    var draft by remember { mutableStateOf("") }.forCode("draft")
    val limit = 500
    Column(verticalArrangement = Arrangement.spacedBy(Aurora.spacing.small)) {
        AuroraOutlinedTextArea(
            value = draft,
            onValueChange = { draft = it },
            label = AuroraStrings.Detail.text,
            placeholder = AuroraStrings.DescriptionHint.text,
            errorText = if (draft.length > limit) AuroraStrings.AreaLimitMessage.text else null,
        )
        Text(draft.length.toString() + " / " + limit)
    }
}
