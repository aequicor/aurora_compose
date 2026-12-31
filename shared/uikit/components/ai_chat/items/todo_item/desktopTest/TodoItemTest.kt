@file:OptIn(androidx.compose.ui.test.ExperimentalTestApi::class)

package ru.aequicor.chat

import androidx.compose.runtime.*
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.test.*
import androidx.compose.ui.test.v2.runDesktopComposeUiTest
import androidx.compose.ui.unit.dp
import kotlin.test.*
import kotlin.time.Duration
import ru.aequicor.uikit.components.ai_chat.*
import ru.aequicor.uikit.components.ai_chat.items.AuroraTodoItem
import ru.aequicor.uikit.theme.*
import ru.aequicor.uikit.tokens.AuroraMotion
import ru.aequicor.uikit.tokens.AuroraSpacing
import androidx.compose.ui.semantics.ProgressBarRangeInfo

class TodoItemTest {
    @Test fun readOnlyProgressAndLongDetail() = runDesktopComposeUiTest(320, 380) {
        val title = "Check the newest release on the smallest supported screen"
        val detail = "Release candidate for Android, Desktop and Web"
        var item by mutableStateOf(TodoItem("one", title, TodoStatus.InProgress, .4f, detail))
        setContent {
            AuroraTheme(ThemeMode.AuroraDark, spacing = AuroraSpacing(small = 12.dp),
                motion = AuroraMotion(normal = Duration.ZERO, fast = Duration.ZERO, slow = Duration.ZERO)) {
                AuroraTodoItem(item)
            }
        }
        val target = onNodeWithTag("todo-item-one")
        target.assert(!hasClickAction())
        fun progress() = target.fetchSemanticsNode().config[SemanticsProperties.ProgressBarRangeInfo]
        assertEquals(.4f, progress().current)
        val left = onNodeWithText(title).assertIsDisplayed().fetchSemanticsNode().boundsInRoot
        val right = onNodeWithText(detail).assertIsDisplayed().fetchSemanticsNode().boundsInRoot
        assertTrue(left.right <= right.left && left.width > 100 && right.height > 30)
        fun firstBaseline(text: String): Float {
            val node = onNodeWithText(text)
            val layouts = mutableListOf<TextLayoutResult>()
            node.performSemanticsAction(SemanticsActions.GetTextLayoutResult) { assertTrue(it(layouts)) }
            return node.fetchSemanticsNode().boundsInRoot.top + layouts.single().firstBaseline
        }
        assertEquals(firstBaseline(title), firstBaseline(detail), absoluteTolerance = 1f)
        runOnIdle { item = item.copy(progress = null) }
        assertEquals(ProgressBarRangeInfo.Indeterminate, progress())
        runOnIdle { item = item.copy(status = TodoStatus.Cancelled) }
        assertFalse(SemanticsProperties.ProgressBarRangeInfo in target.fetchSemanticsNode().config)
    }

    @Test fun activationPassesTheCurrentTaskAndDoesNotToggleIt() = runDesktopComposeUiTest(360, 210) {
        val original = TodoItem("two", "Build")
        var item by mutableStateOf(original)
        val clicks = mutableListOf<TodoItem>()
        setContent {
            AuroraTheme(ThemeMode.AuroraLight) { AuroraTodoItem(item, onClick = { clicks += it }) }
        }
        val target = onNodeWithTag("todo-item-two")
        target.performMouseInput { moveTo(center); press(); release(); exit() }
        target.requestFocus().performKeyInput { pressKey(Key.Enter) }
        runOnIdle {
            assertEquals(listOf(original, original), clicks)
            item = item.copy(status = TodoStatus.Completed)
        }
        target.performTouchInput { click() }
        waitForIdle()
        assertSame(item, clicks.last())
        assertEquals(3, clicks.size)
    }

    @Test fun listUsesThePassiveRow() = runDesktopComposeUiTest(360, 220) {
        setContent {
            AuroraTheme(ThemeMode.AuroraLight) {
                TodoList("Plan", listOf(TodoItem("child", "Build")))
            }
        }
        onNodeWithTag("todo-item-child").assertIsDisplayed().assert(!hasClickAction())
    }
}
