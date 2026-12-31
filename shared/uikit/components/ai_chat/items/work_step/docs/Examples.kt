package ru.aequicor.uikit.pages.ai_chat.items.work_step

import androidx.compose.foundation.layout.Column
import androidx.compose.runtime.*
import ru.aequicor.uikit.chat.*
import ru.aequicor.uikit.components.AuroraButton
import ru.aequicor.uikit.components.ai_chat.items.AuroraWorkStep
import ru.aequicor.uikit.gallery.forCode
import ru.aequicor.uikit.tokens.AuroraStrings

@Composable
internal fun WorkStepEventsExample() {
    var open by remember { mutableStateOf(false) }.forCode("open")
    val check = ToolEvent("check", AuroraStrings.ChatDemoEvent.text, WorkStatus.Completed,
        content = listOf(ToolContent.Text(AuroraStrings.ChatDemoDetails.text)))
    val step = WorkStep("tests", AuroraStrings.ChatDemoStepTwo.text, WorkStatus.Completed, listOf(check))
    AuroraWorkStep(step, expanded = open, onExpandedChange = { open = it })
}

@Composable
internal fun WorkStepFinishExample() {
    var running by remember { mutableStateOf(true) }.forCode("running")
    val status = if (running) WorkStatus.Running else WorkStatus.Completed
    val call = ToolEvent("build", "gradle check", status, ToolKind.Execute,
        content = listOf(ToolContent.Console("gradle check", AuroraStrings.ChatDemoDetails.text)))
    val summary = if (running) null else AuroraStrings.ChatDemoReady.text
    Column {
        AuroraWorkStep(WorkStep("verify", AuroraStrings.ChatDemoStepOne.text, status, listOf(call), summary))
        AuroraButton(if (running) AuroraStrings.ChatDone.text else AuroraStrings.Replay.text, { running = !running })
    }
}

@Composable
internal fun WorkStepStreamExample() {
    var streaming by remember { mutableStateOf(true) }.forCode("streaming")
    val text = AuroraStrings.ThinkingDemoReview.text
    val thought = ToolEvent("plan", AuroraStrings.ThinkingDemoReviewHeading.text, if (streaming) WorkStatus.Running else WorkStatus.Completed, ToolKind.Think,
        content = listOf(ToolContent.Markdown(if (streaming) text.substringBefore('.') else text)))
    val check = ToolEvent("check", AuroraStrings.ChatDemoEvent.text, WorkStatus.Completed,
        content = listOf(ToolContent.Text(AuroraStrings.ChatDemoDetails.text)))
    Column {
        AuroraWorkStep(WorkStep("review", AuroraStrings.ChatDemoStepTwo.text, WorkStatus.Running, listOf(thought, check)))
        AuroraButton(if (streaming) AuroraStrings.Done.text else AuroraStrings.Replay.text, { streaming = !streaming })
    }
}
