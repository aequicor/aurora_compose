package ru.aequicor.uikit.pages.ai_chat.tool_result

import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import ru.aequicor.uikit.components.ai_chat.*
import ru.aequicor.uikit.chat.*
import ru.aequicor.uikit.gallery.forCode
import ru.aequicor.uikit.tokens.AuroraStrings

@Composable
internal fun ToolResultShowExample() {
    var open by remember { mutableStateOf(false) }.forCode("open")
    val event = ToolEvent("compile", AuroraStrings.ChatDemoStepOne.text, WorkStatus.Completed,
        ToolKind.Execute, listOf(ToolContent.Console("gradle check", AuroraStrings.ChatDemoReady.text, exitCode = 0)))
    LazyColumn(Modifier.heightIn(max = 250.dp)) {
        auroraToolResult(event = event, expanded = open, onExpandedChange = { open = it })
    }
}

@Composable
internal fun ToolResultFormatExample() {
    var open by remember { mutableStateOf(true) }.forCode("open")
    val change = ToolEvent("change", "Main.kt", WorkStatus.Completed,
        ToolKind.Edit, listOf(ToolContent.Diff("- val size = 16\n+ val size = 24", "Main.kt")))
    LazyColumn(Modifier.heightIn(max = 250.dp)) {
        auroraToolResult(event = change, expanded = open, onExpandedChange = { open = it })
    }
}
