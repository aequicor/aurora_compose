@file:OptIn(androidx.compose.ui.test.ExperimentalTestApi::class)

package ru.aequicor.chat

import androidx.compose.foundation.layout.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asSkiaBitmap
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.test.*
import androidx.compose.ui.test.v2.runDesktopComposeUiTest
import java.io.File
import kotlin.test.*
import org.jetbrains.skia.Image
import ru.aequicor.uikit.chat.*
import ru.aequicor.uikit.gallery.GalleryCatalog
import ru.aequicor.uikit.theme.AuroraTheme
import ru.aequicor.uikit.theme.ThemeMode

internal fun DesktopComposeUiTest.chatCapture(key: String) {
    val out = File("build/visual-check/agent-chat").apply { mkdirs() }
    val bitmap = captureToImage()
    Image.makeFromBitmap(bitmap.asSkiaBitmap()).use { image ->
        checkNotNull(image.encodeToData()).use { out.resolve("$key.png").writeBytes(it.bytes) }
    }
}

class AgentChatUiTest {
    @Test fun sendStopAndPrepareNextDraft() = runDesktopComposeUiTest(width = 680, height = 620) {
        val state = AgentChatState("ui")
        val effects = mutableListOf<ChatAction>()
        setContent {
            AuroraTheme(ThemeMode.AuroraLight) {
                AuroraAgentChat(state, { effects += it }, Modifier.fillMaxSize())
            }
        }
        val field = onNodeWithTag("chat-input")
        onNodeWithTag("chat-send").assertIsNotEnabled()
        field.performClick().performTextInput("Проверь релиз")
        field.performKeyInput { pressKey(Key.Enter) }
        waitForIdle()
        val command = assertIs<ChatAction.Send>(effects.single())
        assertEquals("Проверь релиз", command.content.text)
        val turn = command.turn
        runOnIdle {
            state.delivery(turn.attempt)
            state.receive(turn.attempt, 0, AgentMessage(turn.replyId, "Готовлю", status = ReplyStatus.Running))
        }
        field.performTextInput("второй")
        onNodeWithTag("chat-stop").performClick()
        waitForIdle()
        assertIs<ChatAction.Stop>(effects.last())
        assertEquals(ChatActivity.Stopping, state.snapshot.activity)
        runOnIdle {
            state.receive(turn.attempt, 1, AgentMessage(turn.replyId, status = ReplyStatus.Stopped))
        }
        onNodeWithTag("chat-send").assertIsEnabled()
        assertEquals("второй", state.draft.text)
        assertEquals(2, effects.size)
    }

    @Test fun renderCatalogChat() {
        for (width in listOf(320, 800)) for (theme in ThemeMode.entries) {
            runDesktopComposeUiTest(width = width, height = 540) {
                val item = GalleryCatalog.requireById("agent-chat")
                setContent {
                    AuroraTheme(theme) { item.content() }
                }
                waitForIdle()
                onNodeWithTag("chat-input").assertIsDisplayed()
                onNodeWithTag("preview-state").assertIsDisplayed()
                chatCapture("catalog-$width-$theme")
            }
        }
    }
}
