package ru.aequicor.uikit.components.ai_chat

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import ru.aequicor.uikit.theme.Aurora
import ru.aequicor.uikit.theme.AuroraTheme
import ru.aequicor.uikit.theme.ThemeMode
import ru.aequicor.uikit.tokens.AuroraStrings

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
