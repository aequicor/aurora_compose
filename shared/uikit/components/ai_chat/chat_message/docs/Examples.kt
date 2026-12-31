package ru.aequicor.uikit.pages.ai_chat.chat_message

import androidx.compose.foundation.layout.Column
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import ru.aequicor.uikit.components.ai_chat.*
import ru.aequicor.uikit.chat.*
import ru.aequicor.uikit.components.AuroraButton
import ru.aequicor.uikit.gallery.forCode
import ru.aequicor.uikit.theme.Aurora
import ru.aequicor.uikit.tokens.AuroraStrings

@Composable
internal fun ChatMessageDeliveryExample() {
    var failed by remember { mutableStateOf(true) }.forCode("failed")
    val text = AuroraStrings.ChatMessageQuestion.text
    val label = if (failed) AuroraStrings.ChatRetry.text else AuroraStrings.ChatMessageFail.text
    val delivery = if (failed) Delivery.Failed else Delivery.Delivered
    AuroraChatMessage(
        UserMessage("delivery", ChatDraft(text), "14:06", delivery),
        actions = listOf(MessageAction(label) { failed = !failed }),
    )
}

@Composable
internal fun ChatMessageSlotExample() {
    var details by remember { mutableStateOf(false) }.forCode("details")
    val answer = AuroraStrings.ChatMessageAnswer.text
    val label = if (details) AuroraStrings.Close.text else AuroraStrings.ChatMessageSlotTitle.text
    AuroraChatMessage(AgentMessage("report", answer, "14:07")) { message ->
        Column {
            Text(message.text, color = Aurora.colors.chatInk)
            AuroraButton(label, { details = !details })
            if (details) Text(AuroraStrings.ChatMessageDetails.text, color = Aurora.colors.chatInk)
        }
    }
}
