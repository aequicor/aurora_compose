package ru.aequicor.uikit.pages.ai_chat.tool_result

import androidx.compose.runtime.*
import ru.aequicor.uikit.components.ai_chat.*
import ru.aequicor.uikit.chat.*
import ru.aequicor.uikit.gallery.forCode
import ru.aequicor.uikit.tokens.AuroraStrings

@Composable
internal fun ToolResultShowExample() {
    var open by remember { mutableStateOf(false) }.forCode("open")
    val event = ToolEvent("compile", AuroraStrings.ChatDemoStepOne.text, WorkStatus.Completed,
        details = AuroraStrings.ChatDemoReady.text, command = "gradle check", tool = ToolKind.Command)
    AuroraToolResult(event = event, expanded = open, onExpandedChange = { open = it })
}

@Composable
internal fun ToolResultFormatExample() {
    var open by remember { mutableStateOf(true) }.forCode("open")
    val change = ToolEvent("change", "Main.kt", WorkStatus.Completed,
        details = "- val size = 16\n+ val size = 24", kind = OutputKind.Diff, tool = ToolKind.Edit)
    AuroraToolResult(event = change, expanded = open, onExpandedChange = { open = it })
}
