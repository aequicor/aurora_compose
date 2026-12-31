package ru.aequicor.specimens

import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.foundation.layout.width
import androidx.compose.ui.unit.dp
import ru.aequicor.uikit.chat.ChatFile
import ru.aequicor.uikit.chat.CompletionAction
import ru.aequicor.uikit.chat.CompletionItem
import ru.aequicor.uikit.components.ai_chat.items.AuroraSuggestionItem

@Composable
fun CommandSuggestionRow() {
    val item = CompletionItem("review", "/review", "Команды", CompletionAction.Custom("review"))
    var selected by remember { mutableStateOf(false) }
    AuroraSuggestionItem(item, onChoose = { selected = !selected }, selected = selected)
}

@Composable
fun InsertSuggestionRow() {
    var result by remember { mutableStateOf("") }
    val item = CompletionItem("name", "Ада", "Люди", CompletionAction.Insert("Ада"), result.takeIf { it.isNotEmpty() })
    AuroraSuggestionItem(item, onChoose = { chosen ->
        val insert = chosen.action as? CompletionAction.Insert
        if (insert != null) result = "Выбрано имя " + insert.text
    })
}

@Composable
fun FileSuggestionRow() {
    val file = ChatFile("guide", "Руководство по настройке приложения.md", "text/markdown")
    var details by remember { mutableStateOf(true) }
    val item = CompletionItem(file.id, file.name, "Проект", CompletionAction.Attach(file),
        detail = if (details) "Документация для Android и Desktop" else null)
    AuroraSuggestionItem(item, { details = !details }, modifier = Modifier.width(240.dp))
}
