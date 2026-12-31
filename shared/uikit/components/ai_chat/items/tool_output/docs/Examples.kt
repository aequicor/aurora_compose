package ru.aequicor.uikit.pages.ai_chat.items.tool_output

import androidx.compose.runtime.Composable
import ru.aequicor.uikit.chat.*
import ru.aequicor.uikit.components.ai_chat.items.AuroraToolOutput
import ru.aequicor.uikit.tokens.AuroraStrings

@Composable
internal fun ToolOutputDiffExample() {
    AuroraToolOutput(ToolEvent(
        "settings", "Settings.kt", WorkStatus.Completed,
        ToolKind.Edit, listOf(ToolContent.Diff("-val retries = 2\n+val retries = 3", "Settings.kt")),
    ))
}

@Composable
internal fun ToolOutputFileExample() {
    val title = AuroraStrings.AiToolOutputSampleTitle.text
    AuroraToolOutput(ToolEvent(
        "report", title, WorkStatus.Completed,
        content = listOf(ToolContent.File(ChatFile("report-file", "report.md", "text/markdown", size = 96))),
    ))
}
