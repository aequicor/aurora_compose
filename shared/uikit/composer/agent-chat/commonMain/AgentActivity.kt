package ru.aequicor.uikit.chat

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.text.selection.rememberSelectionState
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.*
import androidx.compose.ui.unit.*
import ru.aequicor.uikit.components.ai_chat.*

@Composable
internal fun ActivityStream(message: AgentMessage, ui: ChatUi, modifier: Modifier = Modifier) {
    val selected = rememberSelectionState()
    val selecting = selected.selectedTexts.isNotEmpty()
    val held = remember(selecting) { message.interim.takeIf { selecting } }
    val payload = held ?: message.interim.orEmpty()
    val region = rememberMessageRegion(MessageTarget(MessagePart.Interim))
    val work = ui.disclosure(message.id, message.status == ReplyStatus.Running)
    CompositionLocalProvider(LocalStreamSelection provides selected) {
        AuroraStreamingText(
            text = payload,
            streaming = message.status == ReplyStatus.Running,
            modifier = modifier.testTag("activity-${message.id}").messageRegion(region, payload, selected),
            expanded = work.interimOpen,
            onExpandedChange = { work.interimOpen = it },
            maxHeight = 180.dp,
            reserveHeight = false,
            onLink = { ui.emit(ChatAction.OpenLink(it)) },
        )
    }
}

internal fun String.sanitizedText() = replace(QuoteMarker, '\uFFFD')
