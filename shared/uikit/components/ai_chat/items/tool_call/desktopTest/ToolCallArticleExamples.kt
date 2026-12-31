package ru.aequicor.specimens

import androidx.compose.runtime.*
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.text.BasicText
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import ru.aequicor.uikit.chat.ToolEvent
import ru.aequicor.uikit.chat.ToolKind
import ru.aequicor.uikit.chat.WorkStatus
import ru.aequicor.uikit.components.ai_chat.items.AuroraToolCall

@Composable
fun StandaloneCallRow() {
    var open by remember { mutableStateOf(false) }
    val event = ToolEvent("call", "Проверить ширину 320 dp", WorkStatus.Completed)
    AuroraToolCall(event, open, { open = it })
}

@Composable
fun CallWithCustomResult() {
    val event = ToolEvent("read", "NotesList.tsx", WorkStatus.Completed,
        details = "Загружено 5 заметок", tool = ToolKind.Read)
    var open by remember { mutableStateOf(false) }
    Column {
        AuroraToolCall(event, open, onExpandedChange = { open = it })
        if (open) BasicText(event.details)
    }
}

@Composable
fun DisabledCallRow() {
    val event = ToolEvent("check", "Проверить переносы в панели при ширине 320 dp",
        WorkStatus.Failed, tool = ToolKind.Search)
    AuroraToolCall(event, false, {}, Modifier.width(320.dp), enabled = false)
}
