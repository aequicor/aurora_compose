package ru.aequicor.chat

import androidx.compose.runtime.Composable
import ru.aequicor.uikit.chat.*
import ru.aequicor.uikit.components.ai_chat.items.AuroraToolOutput

@Composable
fun SettingsToolOutput() {
    AuroraToolOutput(ToolEvent(
        id = "settings",
        title = "Settings.kt",
        status = WorkStatus.Completed,
        kind = ToolKind.Edit,
        content = listOf(ToolContent.Diff("-val retries = 2\n+val retries = 3", "Settings.kt")),
    ))
}

@Composable
fun ReportToolOutput(onAction: (ChatAction) -> Unit) {
    AuroraToolOutput(
        event = ToolEvent(
            id = "report",
            title = "Отчёт о проверке",
            status = WorkStatus.Completed,
            content = listOf(
                ToolContent.Markdown("**Проверки пройдены.** [Отчёт](https://example.com/report)"),
                ToolContent.File(ChatFile("report-file", "report.md", "text/markdown", size = 96)),
            ),
        ),
        onAction = onAction,
    )
}
