@file:OptIn(androidx.compose.ui.test.ExperimentalTestApi::class)

package ru.aequicor.chat

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asSkiaBitmap
import androidx.compose.ui.test.*
import androidx.compose.ui.test.v2.runDesktopComposeUiTest
import androidx.compose.ui.unit.dp
import java.io.File
import kotlin.test.*
import org.jetbrains.skia.Image
import ru.aequicor.uikit.chat.*
import ru.aequicor.uikit.components.ai_chat.auroraToolResult
import ru.aequicor.uikit.theme.*

class ToolResultVisualTest {
    @Test fun allActionsAndTwoIndependentDisclosures() {
        val events = listOf(
            ToolEvent("read", "shared/uikit/components/ai_chat/tool_result/commonMain/AuroraToolResult.kt",
                WorkStatus.Completed, ToolKind.Read, listOf(ToolContent.Code("val attempts = 3", "kotlin"))),
            ToolEvent("search", "maxAttempts", WorkStatus.Completed, ToolKind.Search,
                listOf(ToolContent.Code("Settings.kt:18   val maxAttempts = 3"))),
            ToolEvent("think", "Анализ конфигурации", WorkStatus.Completed, ToolKind.Think,
                listOf(ToolContent.Markdown("Нашёл лимит повторных запросов.\nПроверю его в тестах.\nНастройка общая."))),
            ToolEvent("edit", "Settings.kt", WorkStatus.Completed, ToolKind.Edit,
                listOf(ToolContent.Diff("@@ -18,1 +18,1 @@\n- val maxAttempts = 3\n+ val maxAttempts = 5",
                    "src/config/Settings.kt"))),
            ToolEvent("delete", "cache.tmp", WorkStatus.Completed, ToolKind.Delete),
            ToolEvent("move", "old.kt → Retry.kt", WorkStatus.Completed, ToolKind.Move),
            ToolEvent("fetch", "docs.gradle.org", WorkStatus.Completed, ToolKind.Fetch),
            ToolEvent("mode", "Планирование → Выполнение", WorkStatus.Completed, ToolKind.SwitchMode),
            ToolEvent("other", "Проверка окружения", WorkStatus.Completed, ToolKind.Other),
            ToolEvent("run", "Тесты", WorkStatus.Running, ToolKind.Execute,
                listOf(ToolContent.Console("./gradlew check", "> Task :shared:jvmTest\n> Task :desktopApp:test", "/project"))),
        )
        for (theme in ThemeMode.entries) for (width in listOf(320, 620)) runDesktopComposeUiTest(width, 710) {
            val expanded = mutableStateMapOf<String, Boolean>()
            setContent {
                AuroraTheme(theme) {
                    LazyColumn(Modifier.fillMaxSize().background(Aurora.colors.surfaceContainer)
                        .padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        events.forEach { event ->
                            auroraToolResult(event, expanded[event.id] == true, { expanded[event.id] = it })
                        }
                    }
                }
            }
            val edit = onNodeWithTag("tool-edit")
            val initial = edit.fetchSemanticsNode().boundsInRoot
            edit.performClick()
            mainClock.advanceTimeBy(600)
            assertEquals(initial, edit.fetchSemanticsNode().boundsInRoot)
            onNodeWithTag("tool-run").performClick()
            onNodeWithTag("tool-read").performMouseInput { moveTo(center) }
            mainClock.advanceTimeBy(600)
            waitForIdle()
            onNodeWithTag("tool-preview-think").assertIsDisplayed()
            onNodeWithTag("tool-output-edit").assertIsDisplayed()
            onNodeWithTag("tool-output-run").assertIsDisplayed()
            onNodeWithTag("tool-status-read", useUnmergedTree = true).assertIsDisplayed()
            val dir = File("build/visual-check").apply { mkdirs() }
            Image.makeFromBitmap(captureToImage().asSkiaBitmap()).use { image ->
                checkNotNull(image.encodeToData()).use { data ->
                    dir.resolve("actions-$theme-$width.png").writeBytes(data.bytes)
                }
            }
            edit.performClick()
            mainClock.advanceTimeBy(600)
            onNodeWithTag("tool-output-edit").assertDoesNotExist()
            onNodeWithTag("tool-output-run").assertIsDisplayed()
        }
    }
}
