package ru.aequicor.uikit.pages.ai_chat.working_bubble

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import ru.aequicor.uikit.components.ai_chat.AuroraWorkingBubble
import ru.aequicor.uikit.gallery.forCode

@Composable
internal fun WorkingBubbleModeExample() {
    var arrow by remember { mutableStateOf(false) }.forCode("arrow")
    AuroraWorkingBubble(onClick = { arrow = !arrow }, showArrow = arrow)
}

@Composable
internal fun WorkingBubbleJumpExample() {
    var away by remember { mutableStateOf(true) }.forCode("away")
    Box(Modifier.height(48.dp)) {
        if (away) AuroraWorkingBubble(onClick = { away = false }, showArrow = true)
    }
}
