package ru.aequicor.uikit.pages.text_fields.underlined.underlined_text_area

import androidx.compose.foundation.layout.*
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import ru.aequicor.uikit.components.text_fields.underlined.AuroraUnderlinedTextArea
import ru.aequicor.uikit.components.text_fields.underlined.AuroraUnderlinedTextField
import ru.aequicor.uikit.gallery.forCode
import ru.aequicor.uikit.theme.Aurora
import ru.aequicor.uikit.tokens.AuroraStrings

@Composable
internal fun UnderlineAreaExample() {
    var answer by remember { mutableStateOf("") }.forCode("answer")
    var job by remember { mutableStateOf("") }.forCode("job")
    Column(verticalArrangement = Arrangement.spacedBy(Aurora.spacing.medium)) {
        AuroraUnderlinedTextArea(answer, { answer = it }, label = AuroraStrings.AnswerPrompt.text)
        AuroraUnderlinedTextField(job, { job = it }, label = AuroraStrings.FieldJob.text)
    }
}

@Composable
internal fun UnderlinedAreaLimitExample() {
    var draft by remember { mutableStateOf("") }.forCode("draft")
    val limit = 500
    Column(verticalArrangement = Arrangement.spacedBy(Aurora.spacing.small)) {
        AuroraUnderlinedTextArea(
            value = draft,
            onValueChange = { draft = it },
            label = AuroraStrings.Detail.text,
            placeholder = AuroraStrings.DescriptionHint.text,
            errorText = if (draft.length > limit) AuroraStrings.AreaLimitMessage.text else null,
        )
        Text(draft.length.toString() + " / " + limit)
    }
}
