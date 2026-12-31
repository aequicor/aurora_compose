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
        source = "@@ -1,2 +1,2 @@\n-val retries = 2\n+val retries = 3\n fun ready(value: Int) = value <= retries",
        language = "diff",
        maxHeight = 100.dp,
    )
}
