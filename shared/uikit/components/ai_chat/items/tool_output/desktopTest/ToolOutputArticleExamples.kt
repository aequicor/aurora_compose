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
        details = "-val retries = 2\n+val retries = 3",
        kind = OutputKind.Diff,
        tool = ToolKind.Edit,
    ))
}

@Composable
fun ReportToolOutput(onAction: (ChatAction) -> Unit) {
    AuroraToolOutput(
        event = ToolEvent(
            id = "report",
            title = "Отчёт о проверке",
            status = WorkStatus.Completed,
            details = "**Проверки пройдены.** [Отчёт](https://example.com/report)",
            kind = OutputKind.Markdown,
            files = listOf(ChatFile("report-file", "report.md", "text/markdown", size = 96)),
        ),
        onAction = onAction,
    )
}
