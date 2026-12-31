package ru.aequicor.uikit.pages.ai_chat.items.tool_call

import androidx.compose.runtime.*
import androidx.compose.foundation.layout.Column
import ru.aequicor.uikit.components.AuroraButton
import ru.aequicor.uikit.chat.*
import ru.aequicor.uikit.components.ai_chat.items.AuroraToolCall
import ru.aequicor.uikit.gallery.forCode
import ru.aequicor.uikit.tokens.AuroraStrings

@Composable
internal fun ToolCallActionExample() {
    val event = ToolEvent("layout", AuroraStrings.ChatDemoEvent.text, WorkStatus.Completed, tool = ToolKind.Search)
    var expanded by remember { mutableStateOf(false) }.forCode("expanded")
    AuroraToolCall(event, expanded, { expanded = it })
}

@Composable
internal fun ToolCallDetailExample() {
    var enabled by remember { mutableStateOf(false) }.forCode("enabled")
    var expanded by remember { mutableStateOf(false) }.forCode("expanded")
    val event = ToolEvent("read", "NotesList.tsx", WorkStatus.Failed, tool = ToolKind.Read)
    Column {
        AuroraToolCall(event, expanded, { expanded = it }, enabled = enabled)
        AuroraButton(
            if (enabled) AuroraStrings.ToolCallDisable.text else AuroraStrings.ToolCallEnable.text,
            { enabled = !enabled },
        )
    }
}
