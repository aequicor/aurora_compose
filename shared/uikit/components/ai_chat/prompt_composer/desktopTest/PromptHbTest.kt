@file:OptIn(androidx.compose.ui.test.ExperimentalTestApi::class)

package ru.aequicor.chat

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asSkiaBitmap
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.test.*
import androidx.compose.ui.test.v2.runDesktopComposeUiTest
import java.io.File
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import org.jetbrains.skia.Image
import ru.aequicor.uikit.chat.*
import ru.aequicor.uikit.theme.*

class PromptHbTest {
    @Test fun historyUnderGlass() = runDesktopComposeUiTest(1116, 520) {
        val dir = File("build/visual-gate/prompt").apply { mkdirs() }
        val messages = List(40) { AgentMessage("item-$it", "Проверка изменений в **README**. Сверить результаты тестов. ".repeat(3)) }
        val settings = ChatSettings(ChatConfiguration("local", "review"),
            listOf(ChatEngine("local", "Aurora", listOf(ChatModel("review", "Review")))))
        val state = AgentChatState(ChatSnapshot("hb", messages, ChatDraft("dsfdsfds"), settings = settings))
        val services = ChatServices(files = ChatFileAccess(pick = { emptyList() }))
        setContent { AuroraTheme(ThemeMode.AuroraLight) { AuroraAgentChat(state, {}, Modifier.fillMaxSize(), services) } }
        fun shot(name: String, height: Float) {
            mainClock.advanceTimeBy(700)
            waitForIdle()
            val panel = onNodeWithTag("chat-composer").fetchSemanticsNode().boundsInRoot
            val send = onNodeWithTag("chat-send").fetchSemanticsNode().boundsInRoot
            assertEquals(760f, panel.width)
            assertEquals(height, panel.height)
            assertEquals(9f, panel.right - send.right)
            assertEquals(9f, panel.bottom - send.bottom)
            assertEquals(508f, panel.bottom)
            val bitmap = captureToImage()
            val pixels = bitmap.toPixelMap()
            // Fog painted over the controls would wash out their darkest glyphs.
            onNodeWithTag("chat-format").assertDoesNotExist()
            for (tag in listOf("chat-settings", "chat-attach", "chat-input")) {
                val box = onNodeWithTag(tag).fetchSemanticsNode().boundsInRoot
                val darkest = (box.left.toInt() until box.right.toInt()).minOf { x ->
                    (box.top.toInt() until box.bottom.toInt()).minOf { y -> pixels[x, y].green }
                }
                assertTrue(darkest < .28f, "$tag covered by fog: $darkest")
            }
            Image.makeFromBitmap(bitmap.asSkiaBitmap()).use { image ->
                checkNotNull(image.encodeToData()).use { dir.resolve("hb-$name.png").writeBytes(it.bytes) }
            }
        }
        onNodeWithTag("chat-feed").performScrollToIndex(12)
        onNodeWithTag("chat-feed").performMouseInput { scroll(-2f) }
        shot("one", 50f)
        onNodeWithTag("chat-input").performTextReplacement("dsfdsfds\nвываыв\nвыаваы\nыавыаыв")
        shot("four", 116f)
        val input = onNodeWithTag("chat-input")
        input.performClick().performTextReplacement("Подготовь краткий отчёт\nПроверь список изменений")
        input.performTextInputSelection(androidx.compose.ui.text.TextRange(10, 17))
        fun captureSelection(name: String) {
            mainClock.advanceTimeBy(450)
            waitForIdle()
            Image.makeFromBitmap(captureToImage().asSkiaBitmap()).use { image ->
                checkNotNull(image.encodeToData()).use { dir.resolve("format-$name.png").writeBytes(it.bytes) }
            }
        }
        val trigger = onNodeWithTag("chat-format")
        trigger.assertIsDisplayed()
        captureSelection("selection")
        trigger.performTouchInput { click() }
        onNodeWithTag("chat-action-menu").assertIsDisplayed()
        captureSelection("menu")
    }
}
