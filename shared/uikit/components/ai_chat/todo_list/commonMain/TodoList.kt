package ru.aequicor.uikit.components.ai_chat

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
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
import ru.aequicor.uikit.components.ai_chat.items.AuroraTodoItem
import ru.aequicor.uikit.motion.smoothContentSize
import ru.aequicor.uikit.motion.RevealDetails
import ru.aequicor.uikit.theme.Aurora
import ru.aequicor.uikit.theme.AuroraTheme
import ru.aequicor.uikit.theme.ThemeMode
import ru.aequicor.uikit.tokens.AuroraStrings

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
        RevealDetails(isOpen) {
            Column(
                modifier = Modifier
                    .heightIn(max = maxHeight)
                    .smoothContentSize()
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
                            AuroraTodoItem(item = item)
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
