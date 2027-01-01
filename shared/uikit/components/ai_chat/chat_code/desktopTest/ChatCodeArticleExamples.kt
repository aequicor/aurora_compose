package ru.aequicor.chat

import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp
import ru.aequicor.uikit.components.ai_chat.*

@Composable
fun RetrySample() {
    AuroraChatCode(
        source = "val retries = 3\nfun ready(value: Int) = value <= retries",
        language = "kotlin",
    )
}

@Composable
fun RetryDiff(patch: String) {
    AuroraChatCode(source = patch, path = "src/config/Settings.kt", language = "diff", maxHeight = 120.dp)
}

@Composable
fun CustomCode(copy: suspend (String) -> Unit) {
    AuroraChatCode(
        source = "val retries = 3",
        language = "kotlin",
        onCopy = { original -> copy(original) },
    )
}
