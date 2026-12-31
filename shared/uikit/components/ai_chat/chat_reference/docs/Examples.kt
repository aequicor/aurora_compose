package ru.aequicor.uikit.pages.ai_chat.chat_reference

import androidx.compose.foundation.layout.Column
import androidx.compose.runtime.*
import ru.aequicor.uikit.components.ai_chat.*
import ru.aequicor.uikit.chat.*
import ru.aequicor.uikit.components.AuroraButton
import ru.aequicor.uikit.gallery.forCode
import ru.aequicor.uikit.tokens.AuroraStrings

@Composable
internal fun ChatReferenceFollowExample() {
    var viewing by remember { mutableStateOf(false) }.forCode("viewing")
    val reply = AgentMessage("result", AuroraStrings.ChatMessageAnswer.text, "14:07")
    val quote = MessageReference(reply.id, reply.text, AuroraStrings.ChatAgent.text)
    Column {
        if (viewing) {
            AuroraChatMessage(reply)
            AuroraButton(AuroraStrings.ChatPrevious.text, { viewing = false })
        } else AuroraChatReference(quote, onFollow = { viewing = it.sourceId == reply.id })
    }
}

@Composable
internal fun ChatReferenceRemoveExample() {
    var present by remember { mutableStateOf(true) }.forCode("present")
    val quote = MessageReference(null, AuroraStrings.ChatMessageQuestion.text, AuroraStrings.ChatYou.text)
    if (present) AuroraChatReference(quote, outgoing = true, onRemove = { present = false })
    else AuroraButton(AuroraStrings.Reset.text, { present = true })
}
