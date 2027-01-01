package ru.aequicor.uikit.pages.ai_chat.work_history

import androidx.compose.runtime.*
import ru.aequicor.uikit.components.ai_chat.*
import ru.aequicor.uikit.chat.*
import ru.aequicor.uikit.gallery.forCode
import ru.aequicor.uikit.tokens.AuroraStrings

@Composable
internal fun WorkHistoryRevealExample() {
    var open by remember { mutableStateOf(false) }.forCode("open")
    val message = workMessage("history", listOf(
        WorkEntry.Item(ToolEvent("review", AuroraStrings.ChatDemoReview.text, WorkStatus.Completed,
            content = listOf(ToolContent.Text(AuroraStrings.ChatDemoDetails.text)))),
    ))
    AuroraWorkHistory(
        steps = message.steps,
        expanded = open,
        onExpandedChange = { open = it },
    )
}

@Composable
internal fun WorkHistorySummaryExample() {
    val check = ToolEvent("check", AuroraStrings.ChatDemoEvent.text, WorkStatus.Completed,
        content = listOf(ToolContent.Text(AuroraStrings.ChatDemoDetails.text)))
    val message = workMessage("history", listOf(
        WorkEntry.Item(check, AuroraStrings.ChatDemoStepTwo.text),
        WorkEntry.Item(ToolEvent("review", AuroraStrings.ChatDemoReview.text, WorkStatus.Completed)),
        WorkEntry.Text("summary", AuroraStrings.ChatDemoAfter.text),
        WorkEntry.Text("answer", AuroraStrings.ChatDemoReady.text),
    ))
    AuroraWorkHistoryWithAnswer(message, expanded = true)
}
