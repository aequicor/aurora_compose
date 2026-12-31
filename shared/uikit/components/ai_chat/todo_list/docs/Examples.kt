package ru.aequicor.uikit.pages.ai_chat.todo_list

import androidx.compose.foundation.layout.*
import androidx.compose.runtime.*
import ru.aequicor.uikit.components.AuroraButton
import ru.aequicor.uikit.components.ai_chat.*
import ru.aequicor.uikit.gallery.forCode
import ru.aequicor.uikit.theme.Aurora
import ru.aequicor.uikit.tokens.AuroraStrings

@Composable
internal fun TodoStatusExample() {
    var complete by remember { mutableStateOf(false) }.forCode("complete")
    Column(verticalArrangement = Arrangement.spacedBy(Aurora.spacing.small)) {
        AuroraButton(if (complete) AuroraStrings.Replay.text else AuroraStrings.Done.text, { complete = !complete })
        TodoList(
            title = AuroraStrings.Plan.text,
            items = listOf(
                TodoItem("inspect", AuroraStrings.Inspect.text, TodoStatus.Completed),
                TodoItem("test", AuroraStrings.Verify.text, if (complete) TodoStatus.Completed else TodoStatus.InProgress),
            ),
            collapseOnComplete = true,
        )
    }
}

@Composable
internal fun TodoCancelExample() {
    var cancelled by remember { mutableStateOf(true) }.forCode("cancelled")
    Column(verticalArrangement = Arrangement.spacedBy(Aurora.spacing.small)) {
        AuroraButton(if (cancelled) AuroraStrings.Done.text else AuroraStrings.TodoListCancelled.text, { cancelled = !cancelled })
        TodoList(
            title = AuroraStrings.Plan.text,
            items = listOf(
                TodoItem("inspect", AuroraStrings.Inspect.text, TodoStatus.Completed),
                TodoItem("deploy", AuroraStrings.Deploy.text, if (cancelled) TodoStatus.Cancelled else TodoStatus.Completed),
            ),
            collapseOnComplete = false,
        )
    }
}
