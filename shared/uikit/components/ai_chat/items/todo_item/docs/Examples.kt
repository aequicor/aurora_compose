package ru.aequicor.uikit.pages.ai_chat.items.todo_item

import androidx.compose.runtime.*
import ru.aequicor.uikit.components.ai_chat.*
import ru.aequicor.uikit.components.ai_chat.items.AuroraTodoItem
import ru.aequicor.uikit.gallery.forCode
import ru.aequicor.uikit.tokens.AuroraStrings

@Composable
internal fun TodoItemActionExample() {
    var done by remember { mutableStateOf(false) }.forCode("done")
    AuroraTodoItem(
        TodoItem("check", AuroraStrings.Verify.text,
            status = if (done) TodoStatus.Completed else TodoStatus.Pending),
        onClick = { done = !done },
    )
}

@Composable
internal fun TodoItemDetailExample() {
    var known by remember { mutableStateOf(true) }.forCode("known")
    val label = AuroraStrings.TodoItemUnknown.text
    AuroraTodoItem(
        TodoItem("build", AuroraStrings.Build.text, TodoStatus.InProgress,
            progress = if (known) .7f else null, detail = if (known) "70%" else label),
        onClick = { known = !known },
    )
}
