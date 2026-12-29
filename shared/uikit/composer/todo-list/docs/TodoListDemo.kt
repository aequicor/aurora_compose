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
import ru.aequicor.uikit.motion.LocalMotionFrame
import ru.aequicor.uikit.theme.Aurora
import ru.aequicor.uikit.tokens.AuroraStrings

@Composable
fun TodoListDemo(modifier: Modifier = Modifier) {
    val tasks = listOf(
        TodoItem("inspect", AuroraStrings.Inspect.text),
        TodoItem("tokens", AuroraStrings.Design.text),
        TodoItem("build", AuroraStrings.Build.text),
        TodoItem("verify", AuroraStrings.Verify.text),
    )
    var restartTrigger by remember { mutableIntStateOf(0) }
    var stepIndex by remember { mutableIntStateOf(0) }
    val frame = LocalMotionFrame.current
    LaunchedEffect(restartTrigger, frame != null) {
        if (frame != null) return@LaunchedEffect
        while (true) {
            stepIndex = 0
            while (stepIndex <= tasks.size) {
                delay(1400)
                stepIndex++
            }
            delay(2600)
        }
    }
    val items = tasks.mapIndexed { index, task ->
        when {
            frame != null -> if (index == 0 && frame.progress > 0f) task.copy(status = TodoStatus.Completed) else task
            index < stepIndex - 1 -> task.copy(status = TodoStatus.Completed)
            index == stepIndex - 1 -> {
                val progress = when (task.id) {
                    "inspect" -> 0.25f
                    "tokens" -> 0.6f
                    "verify" -> 0.9f
                    else -> null
                }
                task.copy(
                    status = TodoStatus.InProgress,
                    progress = progress,
                    detail = progress?.let { "${(it * 100).toInt()}%" } ?: AuroraStrings.Building.text,
                )
            }
            else -> task
        }
    }
    BoxWithConstraints(modifier = modifier) {
        val isCompact = maxHeight < 260.dp
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(Aurora.spacing.large),
        ) {
            TodoList(
                title = AuroraStrings.Plan.text,
                items = items,
                modifier = Modifier
                    .widthIn(max = 340.dp)
                    .fillMaxWidth(),
                maxHeight = if (isCompact) 120.dp else 248.dp,
            )
            if (!isCompact) {
                AuroraButton(
                    text = AuroraStrings.Replay.text,
                    onClick = { restartTrigger++ },
                    style = AuroraButtonStyle.Secondary,
                    leadingIcon = AuroraIcons.Replay,
                )
            }
        }
    }
}
