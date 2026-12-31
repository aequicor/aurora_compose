package ru.aequicor.uikit.pages.ai_chat.message_actions

import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.heightIn
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import ru.aequicor.uikit.components.ai_chat.*
import ru.aequicor.uikit.chat.*
import ru.aequicor.uikit.components.AuroraButton
import ru.aequicor.uikit.gallery.forCode
import ru.aequicor.uikit.icons.AuroraIcons
import ru.aequicor.uikit.motion.smoothContentSize
import ru.aequicor.uikit.tokens.AuroraStrings

@Composable
internal fun MessageActionsToggleExample() {
    var saved by remember { mutableStateOf(false) }.forCode("saved")
    val label = if (saved) AuroraStrings.MessageActionsRemove.text else AuroraStrings.Save.text
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(if (saved) AuroraStrings.MessageActionsSaved.text else AuroraStrings.MessageActionsIdle.text,
            Modifier.weight(1f).smoothContentSize())
        AuroraMessageActions(listOf(
            MessageAction(label, AuroraIcons.Star, destructive = saved) { saved = !saved },
        ), outgoing = true)
    }
}

@Composable
internal fun MessageActionsRevokeExample() {
    var available by remember { mutableStateOf(true) }.forCode("available")
    val save = MessageAction(AuroraStrings.Save.text) { available = false }
    Row(Modifier.heightIn(min = 52.dp), verticalAlignment = Alignment.CenterVertically) {
        if (!available) AuroraButton(AuroraStrings.Replay.text, { available = true })
        AuroraMessageActions(if (available) listOf(save) else emptyList())
    }
}
