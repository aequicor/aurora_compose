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
class PairedMotionCaptureTest {
    private val steps = listOf(WorkStep("verify", "Проверка повторной отправки", WorkStatus.Completed, listOf(
        ToolEvent("read", "Читаю контракт сессии", WorkStatus.Completed, ToolKind.Read,
            content = listOf(ToolContent.Text("session-contract.md"), ToolContent.Text("Отмена: running → stopping → stopped\n" +
            "Повторная отправка доступна до running"))),
        ToolEvent("search", "Ищу обработчик остановки", WorkStatus.Completed, ToolKind.Search),
        ToolEvent("think", "Размышления", WorkStatus.Completed, ToolKind.Think,
            content = listOf(ToolContent.Text("Сопоставляю состояние отмены с повторной отправкой…"))),
    ), "Повторная отправка доступна до подтверждения остановки."))


    @Test fun pairs() {
        val pass = System.getenv("AURORA_PAIR_CAPTURE") ?: return
        val dir = File("build/visual-gate/chat-motion/$pass").apply { mkdirs() }
        for (kind in listOf("short", "wide", "tail", "markdown")) runDesktopComposeUiTest(976, 720) {
            val trace = StringBuilder()
            val narrow = kind == "short" || kind == "tail"
            val question = if (narrow) "Готово?" else "Проверь план релиза. Что осталось сделать?"
            val answer = if (narrow) "Итог." else "Проверки прошли. Осталось сверить интерфейс на узком экране и приложить снимки."
            val fixtureSteps = if (kind != "markdown") steps else steps.map { step ->
                step.copy(events = step.events.map {
                    if (it.id == "think") {
                        val source = it.content.single() as ToolContent.Text
                        it.copy(content = listOf(ToolContent.Markdown(source.text)))
                    } else it
                })
            }
            val rows = List(if (kind == "tail") 20 else 0) { AgentMessage("older$it", "Строка ${19 - it}") } +
                listOf(UserMessage("ask", ChatDraft(question), "14:02"),
                    AgentMessage("one", answer, "14:06", steps = fixtureSteps, promptId = "ask"))
            val options = ChatSettings(ChatConfiguration("studio", "core", "Обычный"),
                listOf(ChatEngine("studio", "AI Studio", listOf(ChatModel("core", "Aurora", listOf("Обычный"))))))
            val state = AgentChatState(ChatSnapshot("fixture", rows, settings = options))
            setContent {
                CompositionLocalProvider(LocalDensity provides Density(1f, 1f)) {
                    AuroraTheme(ThemeMode.AuroraLight) {
                        Box(Modifier.fillMaxSize().testTag("scene")) {
                            AuroraAgentChat(state, {}, Modifier.fillMaxSize(), backdropColor = Color(0xffe6f3d9))
                        }
                    }
                }
            }

            fun node(text: String) = onAllNodes(hasText(text, substring = true), useUnmergedTree = true)
                .fetchSemanticsNodes().firstOrNull { it.boundsInWindow.width > 0f }?.boundsInWindow
            fun root() = onNodeWithTag("scene")
            fun move(at: Offset) { root().performMouseInput { moveTo(at, delayMillis = 0) } }
            fun frame(n: Int) {
                repeat(n) { mainClock.advanceTimeByFrame() }
                waitForIdle()
            }
            fun trigger() = onAllNodes(hasTestTag("message-menu-one"), useUnmergedTree = true)
                .fetchSemanticsNodes().maxByOrNull { it.boundsInWindow.bottom }?.boundsInWindow
            fun sample(name: String) {
                if (kind == "markdown" && !name.startsWith("thought-") && !name.startsWith("unthink-")) return
                waitForIdle()
                val tag = "$kind-$name"
                val line = listOf(node("14:02"), node("14:06"), node("Ход работы"),
                    node("Проверка повторной"), node("Читаю контракт"), node("Размышления"), trigger())
                trace.appendLine(tag + "\t" + mainClock.currentTime + "\t" + line.joinToString("\t") {
                    if (it == null) "-" else "${it.left},${it.top},${it.width},${it.height}"
                })
                Image.makeFromBitmap(captureToImage().asSkiaBitmap()).use { pic ->
                    checkNotNull(pic.encodeToData()).use { data -> dir.resolve("$tag.png").writeBytes(data.bytes) }
                }
            }
            fun series(name: String, n: Int) {
                repeat(n) { i ->
                    frame(1)
                    sample(name + "-" + i.toString().padStart(2, '0'))
                }
            }
            fun click(at: Offset) {
                root().performMouseInput { moveTo(at); press(); release() }
            }
            fun act(text: String, name: String, n: Int = 19) {
                val p = checkNotNull(node(text)) { "$kind, $name, missing $text\n" + root().printToString() }
                click(p.center)
                series(name, n)
            }
            mainClock.advanceTimeBy(1200)
            waitForIdle()
            mainClock.autoAdvance = false
            try {
                move(Offset(4f, 530f))
                frame(4)
                sample("rest")
                val at = checkNotNull(node(if (narrow) "Итог." else "Проверки прошли")) { root().printToString() }
                val center = Offset(at.left + 16f, at.top + 9f)
                move(center)
                if (kind == "short") {
                    frame(28)
                    series("enter", 24)
                } else frame(52)
                sample("hover")
                val header = checkNotNull(node("Ход работы")) { root().printToString() }
                val point = Offset(header.left + 12f, header.center.y)
                move(point)
                frame(17)
                sample("title")
                click(point)
                series("open", 20)
                if (!narrow) {
                    act("Проверка повторной", "step")
                    act("Читаю контракт", "tool")
                    act("Размышления", "thought")
                    act("Размышления", "unthink")
                    act("Читаю контракт", "fold")
                    act("Проверка повторной", "hide")
                }
                click(point)
                series("close", 20)
                if (kind == "short") {
                    click(point)
                    series("forward", 6)
                    click(point)
                    series("reverse", 5)
                    click(point)
                    series("resume", 19)
                    click(point)
                    series("back", 20)
                }
                move(Offset(6f, 520f))
                frame(56)
                sample("restored")
                if (kind == "short") {
                    move(center)
                    frame(56)
                    val icon = checkNotNull(trigger())
                    move(icon.center - Offset(23f, 0f))
                    frame(3)
                    sample("badge")
                    move(icon.center)
                    series("menu", 16)
                    val item = checkNotNull(node("Копировать"))
                    move(item.center)
                    frame(6)
                    sample("visited")
                    move(Offset(30f, 494f))
                    series("exit", 24)
                    frame(35)
                    sample("done")
                }
            } finally {
                dir.resolve("$kind.tsv").writeText(trace.toString())
                mainClock.autoAdvance = true
            }
        }
    }
}
