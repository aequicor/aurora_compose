package ru.aequicor.uikit.components.todo

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import ru.aequicor.uikit.theme.Aurora
import ru.aequicor.uikit.theme.AuroraTheme
import ru.aequicor.uikit.theme.ThemeMode
import ru.aequicor.uikit.tokens.AuroraStrings
import ru.aequicor.uikit.tokens.toMillisInt

@Composable
fun TodoList(
    title: String,
    items: List<TodoItem>,
    modifier: Modifier = Modifier,
    initiallyOpen: Boolean = true,
    collapseOnComplete: Boolean = true,
    maxHeight: Dp = 248.dp,
) {
    val colors = Aurora.colors
    val shapes = Aurora.shapes
    val motion = Aurora.motion
    val completedCount = items.count { it.status == TodoStatus.Completed }
    val isAllComplete = items.isNotEmpty() && completedCount == items.size
    var isOpen by remember { mutableStateOf(initiallyOpen) }
    var collapsedByCompletion by remember { mutableStateOf(false) }

    LaunchedEffect(isAllComplete, collapseOnComplete) {
        if (collapseOnComplete && isAllComplete) {
            isOpen = false
            collapsedByCompletion = true
        } else if (collapsedByCompletion && !isAllComplete) {
            isOpen = true
            collapsedByCompletion = false
        }
    }

    Column(
        modifier = modifier
            .background(colors.surfaceContainer, shapes.large)
            .border(1.dp, colors.border, shapes.large)
            .clip(shapes.large),
    ) {
        TodoListHeader(
            title = title,
            completedCount = completedCount,
            totalCount = items.size,
            isAllComplete = isAllComplete,
            isOpen = isOpen,
            onToggle = {
                collapsedByCompletion = false
                isOpen = !isOpen
            },
        )
        AnimatedVisibility(
            visible = isOpen,
            enter = expandVertically(
                animationSpec = tween(motion.slow.toMillisInt(), easing = motion.enterEasing),
            ) + fadeIn(tween(motion.normal.toMillisInt())),
            exit = shrinkVertically(
                animationSpec = tween(motion.normal.toMillisInt(), easing = motion.exitEasing),
            ) + fadeOut(tween(motion.fast.toMillisInt())),
        ) {
            Column(
                modifier = Modifier
                    .heightIn(max = maxHeight)
                    .verticalScroll(rememberScrollState())
                    .padding(start = 8.dp, end = 8.dp, bottom = 8.dp),
            ) {
                if (items.isEmpty()) {
                    Text(
                        text = AuroraStrings.NoTasks.text,
                        style = Aurora.typography.bodySmall,
                        color = colors.textTertiary,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 8.dp),
                    )
                } else {
                    items.forEach { item ->
                        key(item.id) {
                            TodoListItemRow(item = item)
                        }
                    }
                }
            }
        }
    }
}

@Preview
@Composable
private fun TodoListPreview() {
    AuroraTheme(themeMode = ThemeMode.AuroraLight) {
        Box(
            modifier = Modifier
                .background(Aurora.colors.background)
                .padding(24.dp),
        ) {
            TodoList(
                title = AuroraStrings.Plan.text,
                items = listOf(
                    TodoItem(
                        id = "inspect",
                        title = AuroraStrings.Inspect.text,
                        status = TodoStatus.InProgress,
                        progress = 0.4f,
                        detail = "40%",
                    ),
                    TodoItem(id = "tokens", title = AuroraStrings.Design.text),
                    TodoItem(
                        id = "build",
                        title = AuroraStrings.Build.text,
                        status = TodoStatus.Completed,
                    ),
                    TodoItem(
                        id = "deploy",
                        title = AuroraStrings.Deploy.text,
                        status = TodoStatus.Cancelled,
                    ),
                ),
            )
        }
    }
}
