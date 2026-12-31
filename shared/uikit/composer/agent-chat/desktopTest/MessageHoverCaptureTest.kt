@file:OptIn(androidx.compose.ui.test.ExperimentalTestApi::class)

package ru.aequicor.chat

import androidx.compose.foundation.layout.*
import androidx.compose.runtime.*
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asSkiaBitmap
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.*
import androidx.compose.ui.test.v2.runDesktopComposeUiTest
import androidx.compose.ui.unit.Density
import java.io.File
import kotlin.test.Test
import org.jetbrains.skia.Image
import ru.aequicor.uikit.chat.*
import ru.aequicor.uikit.theme.AuroraTheme
import ru.aequicor.uikit.theme.ThemeMode

/** The same strings and timestamps as Heartbeat-v2/AuroraPencilConversation.kt and the layout fixtures. */
class MessageHoverCaptureTest {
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

    @Test fun render() {
        val pass = System.getenv("AURORA_HOVER_CAPTURE") ?: return
        val dir = File("build/visual-gate/chat-hover/$pass").apply { mkdirs() }
        for (kind in listOf("compact", "regular", "user", "tools", "link", "context")) runDesktopComposeUiTest(976, 680) {
            val trace = StringBuilder()
            var start: Long? = null
            val row = when (kind) {
                "user" -> UserMessage("one", ChatDraft("Проверь контракты сессий и сценарий отмены"), "14:02")
                "link" -> AgentMessage("one", "Открой [отчёт](https://example.org/r) и проверь данные.", "14:06", steps = steps)
                "regular" -> AgentMessage("one", recovery, "14:06", steps = steps)
                "tools" -> AgentMessage("one", "Итог.", steps = steps)
                else -> AgentMessage("one", "Итог.", "14:06", steps = steps)
            }
            val state = AgentChatState(ChatSnapshot("fixture", listOf(row)))
            setContent {
                CompositionLocalProvider(LocalDensity provides Density(1f, 1f)) {
                    AuroraTheme(ThemeMode.AuroraLight) {
                        Box(Modifier.fillMaxSize().testTag("scene")) {
                            AuroraAgentChat(state, {}, Modifier.fillMaxSize(), backdropColor = Color(0xffe6f3d9))
                        }
                    }
                }
            }
            if (kind == "tools") {
                onNodeWithTag("message-one").performMouseInput { moveTo(center) }
                mainClock.advanceTimeBy(960)
                onNodeWithTag("toggle-work-one").performClick()
                onNodeWithTag("step-verify").performClick()
                onNodeWithTag("tool-read").performClick()
                onNodeWithTag("scene").performMouseInput { moveTo(Offset(8f,360f)) }
            }
            fun root() = onNodeWithTag("scene")
            fun move(x: Float, y: Float) {
                root().performMouseInput { moveTo(Offset(x, y), delayMillis = 0) }
            }
            fun step(amount: Int) {
                repeat(amount) { mainClock.advanceTimeByFrame() }
                waitForIdle()
            }
            fun badge() = onNodeWithTag("message-menu-one", useUnmergedTree = true)
                .fetchSemanticsNode().boundsInWindow
            fun record(name: String) {
                waitForIdle()
                val prefix = "$kind-$name"
                val position = badge()
                val labels = onAllNodes(hasText("Копировать", substring = true), useUnmergedTree = true)
                    .fetchSemanticsNodes().map { it.boundsInWindow }
                val now = mainClock.currentTime
                val first = start ?: now.also { start = it }
                trace.appendLine("$prefix\t${now - first}\t$position\t$labels")
                Image.makeFromBitmap(captureToImage().asSkiaBitmap()).use { pic ->
                    checkNotNull(pic.encodeToData()).use { data -> dir.resolve("$prefix.png").writeBytes(data.bytes) }
                }
            }
            fun track(group: String, vararg frames: Int) {
                var last = 0
                for (n in frames) {
                    step(n-last)
                    record("$group-$n")
                    last = n
                }
            }
            if (kind == "link") {
                // The native reader prepares Markdown asynchronously. Do not
                // treat its temporary loading label as a resting message.
                waitUntil(timeoutMillis = 8000) {
                    onAllNodesWithText("Открой отчёт", substring = true, useUnmergedTree = true)
                        .fetchSemanticsNodes().isNotEmpty()
                }
            }
            mainClock.advanceTimeBy(1300)
            waitForIdle()
            mainClock.autoAdvance = false
            try {
                move(8f,360f)
                step(4)
                record("rest")
                if (kind == "tools") {
                    move(184f,64f)
                    step(56)
                    record("stage")
                    move(219f,96f)
                    track("event",1,5,9,12,16,20,40)
                    move(180f,64f)
                    track("eventout",1,6,14,22)
                    move(252f,204f)
                    step(18)
                    record("search")
                    move(261f,242f)
                    step(18)
                    record("think")
                    move(606f,124f)
                    step(18)
                    record("copy")
                    return@runDesktopComposeUiTest
                }
                if (kind == "link") {
                    move(176f,62f)
                    step(2)
                    move(236f,62f)
                    track("over", 1, 8, 20, 48)
                    move(285f,62f)
                    step(2)
                    record("off")
                    return@runDesktopComposeUiTest
                }
                if (kind == "context") {
                    move(170f,61f)
                    step(56)
                    root().performMouseInput { rightClick(Offset(170f,61f)) }
                    track("popup", 1, 3, 5, 7, 9, 12, 15, 22)
                    move(245f,110f)
                    step(9)
                    record("hover")
                    return@runDesktopComposeUiTest
                }
                val over = if (kind == "user") 615f else 183f
                val line = if (kind == "user") 33f else 59f
                move(over,line)
                if (kind == "compact") {
                    track("enter",1,20,30,31,32,33,35,37,40,43,46,50,55)
                    move(226f,27f)
                    track("header",1,5,17)
                    move(183f,59f)
                    step(12)
                    record("return")
                    move(14f,362f)
                    track("leave",1,4,8,14,19,29,31,32,33,35,37,40,43,46,52)
                    move(over,line)
                    step(55)
                } else {
                    step(55)
                    record("enter-55")
                }
                val icon = badge()
                val point = icon.center
                val near = if (kind == "user") point.x + 23f else point.x - 23f
                move(near,point.y)
                step(3)
                move(point.x,point.y)
                track("menu",0,1,2,3,4,5,6,7,8,9,10,11,12,15,24)
                val sub = onAllNodes(hasText("Копировать"), useUnmergedTree = true)
                    .fetchSemanticsNodes().lastOrNull()?.boundsInWindow
                if (sub != null) {
                    move(sub.center.x,sub.center.y)
                    track("item",1,12)
                    move(sub.center.x,sub.center.y+32f)
                    track("next",1,12)
                    move(32f,452f)
                    track("exit",0,1,2,3,4,5,7,9,11,15,26,54)
                }
                if (kind == "compact") {
                    move(over,line)
                    step(54)
                    move(188f,26f)
                    step(4)
                    root().performMouseInput { click(Offset(188f,26f)) }
                    track("widen",1,3,5,7,10,14,18,26)
                    root().performMouseInput { click(Offset(188f,26f)) }
                    track("narrow",1,3,5,7,10,14,18,26)
                }
            } finally {
                mainClock.autoAdvance = true
                dir.resolve("$kind.tsv").writeText(trace.toString())
            }
        }
    }
}
