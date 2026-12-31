package ru.aequicor.uikit.pages.ai_chat.items.thinking

import androidx.compose.runtime.*
import androidx.compose.foundation.layout.Column
import ru.aequicor.uikit.components.AuroraButton
import ru.aequicor.uikit.chat.*
import ru.aequicor.uikit.components.ai_chat.items.AuroraThinking
import ru.aequicor.uikit.gallery.forCode
import ru.aequicor.uikit.tokens.AuroraStrings

@Composable
internal fun ThinkingActionExample() {
    var expanded by remember { mutableStateOf(false) }.forCode("expanded")
    AuroraThinking(
        text = AuroraStrings.ThinkingDemoPlan.text,
        title = AuroraStrings.ThinkingDemoHeading.text,
        expanded = expanded,
        onExpandedChange = { expanded = it },
    )
}

@Composable
internal fun ThinkingDetailExample() {
    val text = AuroraStrings.ThinkingDemoReview.text
    var streaming by remember { mutableStateOf(true) }.forCode("streaming")
    Column {
        AuroraThinking(
            text = if (streaming) text.substringBefore('.') else text,
            title = AuroraStrings.ThinkingDemoReviewHeading.text,
            streaming = streaming,
        )
        AuroraButton(
            if (streaming) AuroraStrings.Done.text else AuroraStrings.Replay.text,
            { streaming = !streaming },
        )
    }
}
