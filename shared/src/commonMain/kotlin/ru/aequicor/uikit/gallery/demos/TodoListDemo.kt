package ru.aequicor.uikit.gallery.demos

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.widthIn
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay
import ru.aequicor.uikit.components.AuroraButton
import ru.aequicor.uikit.components.AuroraButtonStyle
import ru.aequicor.uikit.components.todo.TodoItem
import ru.aequicor.uikit.components.todo.TodoList
import ru.aequicor.uikit.components.todo.TodoStatus
import ru.aequicor.uikit.icons.AuroraIcons
import ru.aequicor.uikit.theme.Aurora
import ru.aequicor.uikit.tokens.AuroraStrings

private val planSteps: List<List<TodoItem>> = listOf(
    listOf(
        TodoItem(id = "inspect", title = "Inspect the current data flow"),
        TodoItem(id = "tokens", title = "Design the token set"),
        TodoItem(id = "build", title = "Build the component library"),
        TodoItem(id = "verify", title = "Verify on device"),
    ),
    listOf(
        TodoItem(
            id = "inspect",
            title = "Inspect the current data flow",
            status = TodoStatus.InProgress,
            progress = 0.25f,
            detail = "25%",
        ),
        TodoItem(id = "tokens", title = "Design the token set"),
        TodoItem(id = "build", title = "Build the component library"),
        TodoItem(id = "verify", title = "Verify on device"),
    ),
    listOf(
        TodoItem(
            id = "inspect",
            title = "Inspect the current data flow",
            status = TodoStatus.Completed,
        ),
        TodoItem(
            id = "tokens",
            title = "Design the token set",
            status = TodoStatus.InProgress,
            progress = 0.6f,
            detail = "60%",
        ),
        TodoItem(id = "build", title = "Build the component library"),
        TodoItem(id = "verify", title = "Verify on device"),
    ),
    listOf(
        TodoItem(
            id = "inspect",
            title = "Inspect the current data flow",
            status = TodoStatus.Completed,
        ),
        TodoItem(
            id = "tokens",
            title = "Design the token set",
            status = TodoStatus.Completed,
        ),
        TodoItem(
            id = "build",
            title = "Build the component library",
            status = TodoStatus.InProgress,
            detail = "Building",
        ),
        TodoItem(id = "verify", title = "Verify on device"),
    ),
    listOf(
        TodoItem(
            id = "inspect",
            title = "Inspect the current data flow",
            status = TodoStatus.Completed,
        ),
        TodoItem(
            id = "tokens",
            title = "Design the token set",
            status = TodoStatus.Completed,
        ),
        TodoItem(
            id = "build",
            title = "Build the component library",
            status = TodoStatus.Completed,
        ),
        TodoItem(
            id = "verify",
            title = "Verify on device",
            status = TodoStatus.InProgress,
            progress = 0.9f,
            detail = "90%",
        ),
    ),
    listOf(
        TodoItem(
            id = "inspect",
            title = "Inspect the current data flow",
            status = TodoStatus.Completed,
        ),
        TodoItem(
            id = "tokens",
            title = "Design the token set",
            status = TodoStatus.Completed,
        ),
        TodoItem(
            id = "build",
            title = "Build the component library",
            status = TodoStatus.Completed,
        ),
        TodoItem(
            id = "verify",
            title = "Verify on device",
            status = TodoStatus.Completed,
        ),
    ),
)

@Composable
fun TodoListDemo(modifier: Modifier = Modifier) {
    var restartTrigger by remember { mutableIntStateOf(0) }
    var stepIndex by remember { mutableIntStateOf(0) }
    LaunchedEffect(restartTrigger) {
        while (true) {
            stepIndex = 0
            while (stepIndex < planSteps.lastIndex) {
                delay(1400)
                stepIndex++
            }
            delay(2600)
        }
    }
    BoxWithConstraints(modifier = modifier) {
        val isCompact = maxHeight < 260.dp
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(Aurora.spacing.large),
        ) {
            TodoList(
                title = "Implementation plan",
                items = planSteps[stepIndex],
                modifier = Modifier
                    .widthIn(max = 340.dp)
                    .fillMaxWidth(),
                maxHeight = if (isCompact) 120.dp else 248.dp,
            )
            if (!isCompact) {
                AuroraButton(
                    text = AuroraStrings.replay,
                    onClick = { restartTrigger++ },
                    style = AuroraButtonStyle.Secondary,
                    leadingIcon = AuroraIcons.Replay,
                )
            }
        }
    }
}
