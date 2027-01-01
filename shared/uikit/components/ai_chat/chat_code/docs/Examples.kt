package ru.aequicor.uikit.pages.ai_chat.chat_code

import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp
import ru.aequicor.uikit.components.ai_chat.*

@Composable
internal fun KotlinChatCodeExample() {
    AuroraChatCode(
        source = "val retries = 3\nfun ready(value: Int) = value <= retries\nprintln(ready(1))",
        language = "kotlin",
        maxHeight = 112.dp,
    )
}

@Composable
internal fun DiffChatCodeExample() {
    AuroraChatCode(
        source = "@@ -18,2 +18,3 @@\n val timeout = 15\n- val retries = 1\n+ val retries = 3\n+ val retryDelay = 250",
        path = "src/config/Settings.kt",
        language = "diff",
        maxHeight = 120.dp,
    )
}
