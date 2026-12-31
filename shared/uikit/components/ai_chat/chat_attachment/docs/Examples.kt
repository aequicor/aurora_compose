package ru.aequicor.uikit.pages.ai_chat.chat_attachment

import androidx.compose.foundation.layout.Column
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import ru.aequicor.uikit.components.ai_chat.*
import ru.aequicor.uikit.chat.*
import ru.aequicor.uikit.gallery.forCode
import ru.aequicor.uikit.motion.smoothContentSize
import androidx.compose.ui.Modifier
import ru.aequicor.uikit.tokens.AuroraStrings

@Composable
internal fun AttachmentPreviewExample() {
    val file = ChatFile("doc", "Aurora.md", "text/markdown", "# Aurora".encodeToByteArray())
    var open by remember { mutableStateOf(false) }.forCode("open")
    Column(Modifier.smoothContentSize()) {
        AuroraChatAttachment(file, onOpen = { open = !open })
        if (open) Text(file.bytes?.decodeToString().orEmpty())
    }
}

@Composable
internal fun AttachmentRetryExample() {
    val error = AuroraStrings.ChatFileError.text
    var failed by remember { mutableStateOf(true) }.forCode("failed")
    AuroraChatAttachment(
        file = ChatFile("log", "build.log", "text/plain", size = 8192,
            error = if (failed) error else null, retryAllowed = true),
        onOpen = { failed = true },
        onRetry = { failed = false },
    )
}
