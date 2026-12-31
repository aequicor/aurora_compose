package ru.aequicor.specimens

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.foundation.layout.width
import androidx.compose.ui.unit.dp
import ru.aequicor.uikit.components.ai_chat.*
import ru.aequicor.uikit.chat.*
import ru.aequicor.uikit.components.AuroraButton
import ru.aequicor.uikit.motion.smoothContentSize

@Composable
fun TextAttachmentExample() {
    val file = remember { ChatFile("log", "build.log", "text/plain", "OK".encodeToByteArray()) }
    var open by remember { mutableStateOf(false) }
    Column(Modifier.smoothContentSize()) {
        AuroraChatAttachment(file, onOpen = { open = !open })
        if (open) BasicText(file.bytes?.decodeToString().orEmpty())
    }
}

@Composable
fun DraftAttachmentExample() {
    var file by remember { mutableStateOf(ChatFile("image", "scan.jpg", "image/png", size = 8192)) }
    var present by remember { mutableStateOf(true) }
    Column(Modifier.width(320.dp).smoothContentSize()) {
        if (present) {
            AuroraChatAttachment(
                file = file,
                onOpen = { file = it.copy(name = "scan.png") },
                capabilities = ChatCapabilities(maxFileBytes = 16384),
                onRemove = { present = false },
            )
        } else {
            AuroraButton("Вернуть скан", { present = true })
        }
    }
}

@Composable
fun ResultAttachmentExample() {
    val file = ChatFile("report", "report.pdf", "application/pdf", size = 4096)
    var action by remember { mutableStateOf("") }
    Column(Modifier.smoothContentSize()) {
        AuroraChatAttachment(
            file = file,
            onOpen = { action = "Просмотр " + it.name },
            result = true,
            onAttachAgain = { action = "Прикрепить " + it.name },
            onSave = { action = "Сохранить " + it.name },
            onOpenExternal = { action = "Открыть " + it.name },
        )
        BasicText(action)
    }
}

@Composable
fun RetryAttachmentExample() {
    var file by remember {
        mutableStateOf(ChatFile("data", "data.csv", "text/csv", size = 3072,
            error = "Нет связи", retryAllowed = true))
    }
    AuroraChatAttachment(
        file = file,
        onOpen = { file = it.copy(progress = null) },
        onRetry = { file = it.copy(error = null, progress = .75f) },
    )
}
