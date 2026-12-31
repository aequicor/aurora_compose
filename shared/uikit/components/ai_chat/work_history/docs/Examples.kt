package ru.aequicor.uikit.pages.ai_chat.work_history

import androidx.compose.runtime.*
import ru.aequicor.uikit.components.ai_chat.*
import ru.aequicor.uikit.chat.*
import ru.aequicor.uikit.gallery.forCode
import ru.aequicor.uikit.tokens.AuroraStrings

@Composable
internal fun WorkHistoryRevealExample() {
    var open by remember { mutableStateOf(false) }.forCode("open")
    val step = WorkStep("review", AuroraStrings.ChatDemoReview.text, WorkStatus.Completed,
        summary = AuroraStrings.ChatDemoDetails.text)
    AuroraWorkHistory(
        steps = listOf(step),
        expanded = open,
        onExpandedChange = { open = it },
    )
}

@Composable
internal fun WorkHistorySummaryExample() {
    val check = ToolEvent("check", AuroraStrings.ChatDemoEvent.text, WorkStatus.Completed,
        content = listOf(ToolContent.Text(AuroraStrings.ChatDemoDetails.text)))
    val step = WorkStep("tests", AuroraStrings.ChatDemoStepTwo.text, WorkStatus.Completed,
        events = listOf(check, ToolEvent("review", AuroraStrings.ChatDemoReview.text, WorkStatus.Completed)),
        summary = AuroraStrings.ChatDemoReady.text)
    AuroraWorkHistory(steps = listOf(step), expanded = true)
}
