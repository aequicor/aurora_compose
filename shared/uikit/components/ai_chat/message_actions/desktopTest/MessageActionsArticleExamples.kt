package ru.aequicor.specimens

import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.*
import ru.aequicor.uikit.components.ai_chat.*
import ru.aequicor.uikit.chat.*
import ru.aequicor.uikit.icons.AuroraIcons

@Composable
fun SaveReply() {
    var saved by remember { mutableStateOf(false) }
    val action = MessageAction(if (saved) "Убрать" else "Сохранить", AuroraIcons.Star, saved) {
        saved = !saved
    }
    Row {
        BasicText(if (saved) "Сохранено" else "Ответ")
        AuroraMessageActions(listOf(action))
    }
}

@Composable
fun RevokeReplyExample() {
    var saved by remember { mutableStateOf(false) }
    val action = MessageAction(if (saved) "Убрать" else "Сохранить", AuroraIcons.Star, saved) {
        saved = !saved
    }
    Row {
        BasicText(if (saved) "Сохранено" else "Ответ")
        AuroraMessageActions(if (saved) emptyList() else listOf(action))
    }
}

@Composable
fun ReplyCommandsExample() {
    var saved by remember { mutableStateOf(false) }
    Row {
        BasicText(if (saved) "Сохранено" else "Ответ")
        AuroraMessageActions(
            actions = listOf(
                MessageAction("Сохранить") { saved = true },
                MessageAction("Убрать", destructive = true) { saved = false },
            ),
            outgoing = true,
            title = "Действия с ответом",
        )
    }
}
