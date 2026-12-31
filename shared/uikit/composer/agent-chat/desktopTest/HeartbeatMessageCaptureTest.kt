@file:OptIn(androidx.compose.ui.test.ExperimentalTestApi::class)

package ru.aequicor.chat

import androidx.compose.foundation.layout.*
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asSkiaBitmap
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.*
import androidx.compose.ui.test.v2.runDesktopComposeUiTest
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.Density
import java.io.File
import kotlin.test.Test
import org.jetbrains.skia.Image
import ru.aequicor.uikit.chat.*
import ru.aequicor.uikit.theme.AuroraTheme
import ru.aequicor.uikit.theme.LocalAuroraTypography
import ru.aequicor.uikit.theme.ThemeMode
import ru.aequicor.uikit.tokens.AuroraTypography

/** The same strings and timestamps as Heartbeat-v2/AuroraPencilConversation.kt and the layout fixtures. */
class HeartbeatMessageCaptureTest {
    private val wrapped = "Повторный запрос можно отправить после подтверждения остановки. " +
        "Иначе оба запроса могут выполняться одновременно.\n\n" +
        "Дождитесь статуса «Остановлено», затем отправьте запрос снова."
    private val recovery = "Сначала запрашиваем состояние текущего хода. Пока сервер не ответил, " +
        "показываем «Проверяем состояние» и сохраняем черновик. Если ход ещё выполняется, " +
        "повторяем остановку с тем же идентификатором. Новый запрос отправляем только после подтверждения."
    private val steps = listOf(WorkStep("verify", "Проверка повторной отправки", WorkStatus.Completed, listOf(
        ToolEvent("read", "Читаю контракт сессии", WorkStatus.Completed, ToolKind.Read,
            content = listOf(ToolContent.Text("session-contract.md"), ToolContent.Text("Отмена: running → stopping → stopped\n" +
            "Повторная отправка доступна до running"))),
        ToolEvent("search", "Ищу обработчик остановки", WorkStatus.Completed, ToolKind.Search),
        ToolEvent("think", "Размышления", WorkStatus.Completed, ToolKind.Think,
            content = listOf(ToolContent.Text("Сопоставляю состояние отмены с повторной отправкой…"))),
    ), "Повторная отправка доступна до подтверждения остановки."))
    private val cases = linkedMapOf(
        "short" to listOf(AgentMessage("one", "Да. Черновик сохранён.", "14:04")),
        "wrapped" to listOf(AgentMessage("one", wrapped, "14:06")),
        "user" to listOf(UserMessage("one", ChatDraft("Проверь контракты сессий и сценарий отмены"), "14:02")),
        "spacing" to listOf(
            AgentMessage("a", "Результат предыдущей задачи.", "13:59"),
            AgentMessage("b", "Первый результат проверки.", "14:02", promptId = "follow-up"),
            AgentMessage("one", "Итог проверки сценариев.", "14:03", promptId = "follow-up"),
        ),
        "history" to listOf(AgentMessage("one", recovery, "14:06", steps = steps)),
        "agenttrigger" to listOf(AgentMessage("one", wrapped, "14:03")),
        "expanded" to listOf(AgentMessage("one", "Итог.", steps = steps)),
    )

    @Test fun capture() {
        val pass = System.getenv("AURORA_CHAT_CAPTURE") ?: return
        val output = File("build/visual-gate/agent-chat").apply { mkdirs() }
        for ((name, messages) in cases) {
            val width = if (name == "spacing") 600 else 976
            runDesktopComposeUiTest(width = width, height = 628) {
                val state = AgentChatState(ChatSnapshot("reference", messages))
                // Heartbeat's old screenshot fixtures (AuroraTestFonts.kt) use the system face.
                // The desktop app and our main comparison both use the bundled Golos Text.
                val legacyFont = System.getenv("AURORA_CHAT_HOST_FONT") == "system"
                setContent {
                    CompositionLocalProvider(LocalDensity provides Density(1f, 1f)) {
                        AuroraTheme(ThemeMode.AuroraLight) {
                            val fonts = if (legacyFont) AuroraTypography.heartbeat(FontFamily.Default, touch = false)
                                else LocalAuroraTypography.current
                            CompositionLocalProvider(LocalAuroraTypography provides fonts) {
                                AuroraAgentChat(state, {}, Modifier.fillMaxSize(), backdropColor = Color.Magenta)
                            }
                        }
                    }
                }
                waitForIdle()
                val message = onNodeWithTag("message-one")
                message.assertIsDisplayed()
                if (name in listOf("agenttrigger", "user", "expanded")) {
                    message.performMouseInput { moveTo(center) }
                    mainClock.advanceTimeBy(950)
                    waitForIdle()
                } else onRoot().performMouseInput { moveTo(Offset(1f, 1f)) }
                if (name == "expanded") {
                    onNodeWithTag("toggle-work-one").performClick()
                    onNodeWithTag("step-verify").performClick()
                    onNodeWithTag("tool-read").performClick()
                    onRoot().performMouseInput { moveTo(Offset(1f, 1f)) }
                }
                mainClock.advanceTimeBy(650)
                waitForIdle()
                val feed = onNodeWithTag("chat-feed").fetchSemanticsNode().boundsInRoot
                val bounds = message.fetchSemanticsNode().boundsInRoot
                File(output, "pass-$pass-$name.txt").writeText("$feed\n$bounds\n")
                Image.makeFromBitmap(captureToImage().asSkiaBitmap()).use { image ->
                    checkNotNull(image.encodeToData()).use { data ->
                        File(output, "pass-$pass-$name.png").writeBytes(data.bytes)
                    }
                }
            }
        }
    }
}
