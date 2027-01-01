package ru.aequicor.uikit.pages.ai_chat.streaming_text

import androidx.compose.foundation.layout.Column
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import ru.aequicor.uikit.chat.*
import ru.aequicor.uikit.components.ai_chat.*
import ru.aequicor.uikit.gallery.forCode
import ru.aequicor.uikit.tokens.AuroraStrings

@Composable
internal fun StreamingMarkupExample() {
    val note = AuroraStrings.StreamingTextDemoB.text
    val details = AuroraStrings.StreamingTextDemoF.text
    var destination by remember { mutableStateOf("") }.forCode("destination")
    Column {
        AuroraStreamingText(
            text = note + "\n\n" + details,
            streaming = false,
            presentation = StreamingTextPresentation.Response,
            markdown = true,
            onLink = { destination = it },
        )
        if (destination.isNotEmpty()) Text(destination)
    }
}

@Composable
internal fun StreamingDisclosureExample() {
    val first = AuroraStrings.StreamingTextDemoA.text
    val second = AuroraStrings.StreamingTextDemoD.text
    var expanded by remember { mutableStateOf(true) }.forCode("expanded")
    AuroraStreamingText(
        text = first + "\n" + second,
        streaming = false,
        expanded = expanded,
        onExpandedChange = { expanded = it },
    )
}

@Composable
internal fun StreamingHistoryExample() {
    val done = WorkStatus.Completed
    val events = listOf(
        ToolEvent("plan", AuroraStrings.ChatToolReason.text, done, ToolKind.Think,
            content = listOf(ToolContent.Markdown(AuroraStrings.ThinkingDemoPlan.text))),
        ToolEvent("image", "read_image", done, ToolKind.Other),
        ToolEvent("search", "grep", done, ToolKind.Other),
        ToolEvent("files", "glob", done, ToolKind.Other),
        ToolEvent("review", AuroraStrings.ChatToolReason.text, done, ToolKind.Think,
            content = listOf(ToolContent.Markdown(AuroraStrings.ThinkingDemoReview.text))),
        ToolEvent("command", "pwsh", done, ToolKind.Execute),
    )
    val title = AuroraStrings.StreamingRequestTitle.text
    val message = workMessage("request", events.map { WorkEntry.Item(it, title) })
    var open by remember { mutableStateOf(true) }.forCode("open")
    Column {
        AuroraWorkHistory(message.steps, expanded = open, onExpandedChange = { open = it })
        AuroraStreamingText(
            text = AuroraStrings.ChatDemoReady.text,
            streaming = false,
            presentation = StreamingTextPresentation.Response,
        )
    }
}
