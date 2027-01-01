@file:OptIn(androidx.compose.ui.test.ExperimentalTestApi::class)

package ru.aequicor.chat

import androidx.compose.foundation.layout.*
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.asSkiaBitmap
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.*
import androidx.compose.ui.test.v2.runDesktopComposeUiTest
import androidx.compose.ui.unit.Density
import java.io.File
import kotlin.math.abs
import kotlin.test.*
import kotlin.time.Duration
import org.jetbrains.skia.Image
import ru.aequicor.uikit.chat.*
import ru.aequicor.uikit.theme.*
import ru.aequicor.uikit.tokens.AuroraMotion

/** Use actual pointer releases. Once the pointer reaches the trigger it remains stationary.
 * Compare the physical top/left before and after EVERY frame, not just the settled position. */
class DisclosureAnchorTest {
    private val dir = File("build/visual-gate/streaming-text").apply { mkdirs() }
    private val pass = System.getenv("AURORA_STREAM_CAPTURE")
    private val log = File(dir, "anchors-${pass ?: "test"}.csv")
    private val issues = mutableListOf<String>()

    private fun DesktopComposeUiTest.frame(name: String) {
        if (pass == null) return
        Image.makeFromBitmap(captureToImage().asSkiaBitmap()).use { image ->
            checkNotNull(image.encodeToData()).use { dir.resolve("anchor-$pass-$name.png").writeBytes(it.bytes) }
        }
    }

    @Test fun controlsStayUnderPointer() {
        log.writeText("case,action,frame,x,y,dx,dy,inside\n")
        for (kind in listOf("short", "tail", "middle")) {
            runDesktopComposeUiTest(width = 780, height = 696) {
                val step = WorkStep("one", "Подготовка", WorkStatus.Completed, events = listOf(
                    ToolEvent("first", "Читаю", WorkStatus.Completed,
                        content = listOf(ToolContent.Text((1..24).joinToString("\n") { "Вывод $it" }))),
                    ToolEvent("other", "Проверяю", WorkStatus.Completed),
                ))
                val reply = AgentMessage("pin", "Проверки завершены.\n\nВсе проверки пройдены.\n\nПодробности выше.",
                    "10:25", steps = listOf(step))
                val length = if (kind == "short") 1 else 25
                val history = List(length) { AgentMessage("prev-$it","Строка $it.", "10:24") } + reply +
                    List(if (kind == "middle") 9 else 0) { AgentMessage("next-$it", "Дальше $it.", "10:26") }
                val state = AgentChatState(ChatSnapshot("test", history))
                setContent {
                    AuroraTheme(ThemeMode.AuroraLight, palette = AuroraPalette.Monochrome) {
                        AuroraAgentChat(state, {}, Modifier.fillMaxSize())
                    }
                }
                waitForIdle()
                val feed = onNodeWithTag("chat-feed")
                if (kind == "middle") feed.performScrollToIndex(6)
                val bubble = onNodeWithTag("message-pin")
                bubble.performMouseInput { moveTo(center) }
                mainClock.advanceTimeBy(960)
                waitForIdle()
                fun flip(tag: String, step: String, expect: String, showing: Boolean): Boolean {
                    val item = onNodeWithTag(tag)
                    if (onAllNodesWithTag(tag).fetchSemanticsNodes().isEmpty()) {
                        issues += "$kind $step missing trigger"
                        return false
                    }
                    item.performMouseInput { moveTo(Offset(18f, height / 2f)) }
                    mainClock.advanceTimeBy(400)
                    waitForIdle()
                    val box = onAllNodesWithTag(tag).fetchSemanticsNodes().singleOrNull()?.boundsInRoot
                    if (box == null || box.height < 5) {
                        issues += "$kind $step not visible"
                        return false
                    }
                    val point = Offset(box.left + 18f, box.center.y)
                    if (kind == "tail") frame("$kind-$step-before")
                    mainClock.autoAdvance = false
                    onNode(isRoot() and hasAnyDescendant(hasTestTag("agent-chat"))).performMouseInput { moveTo(point); press() }
                    mainClock.advanceTimeBy(48)
                    onNode(isRoot() and hasAnyDescendant(hasTestTag("agent-chat"))).performMouseInput { release() }
                    var bad = 0
                    repeat(34) { tick ->
                        mainClock.advanceTimeByFrame()
                        waitForIdle()
                        val b = onAllNodesWithTag(tag).fetchSemanticsNodes().singleOrNull()?.boundsInRoot
                        val dx = (b?.left ?: -1f) - box.left
                        val dy = (b?.top ?: -1f) - box.top
                        val inside = b?.contains(point) == true
                        log.appendText("$kind,$step,$tick,${box.left},${box.top},$dx,$dy,$inside\n")
                        if (abs(dy) > 1f || abs(dx) > 1f || !inside) bad++
                        if (kind == "tail" && tick in listOf(0, 5, 33)) frame("$kind-$step-$tick")
                    }
                    if (bad > 0) issues += "$kind $step: $bad frames"
                    mainClock.autoAdvance = true
                    waitForIdle()
                    val found = if (expect == "output-first") {
                        onAllNodesWithText("Вывод 24", substring = true).fetchSemanticsNodes().isNotEmpty()
                    } else onAllNodesWithTag(expect).fetchSemanticsNodes().isNotEmpty()
                    if (found != showing) {
                        issues += "$kind $step did not toggle $expect"
                        return false
                    }
                    return true
                }
                if (!flip("toggle-work-pin","expand","step-one",true)) return@runDesktopComposeUiTest
                if (!flip("step-one","step-open","tool-first",true)) return@runDesktopComposeUiTest
                if (!flip("tool-first","event-open","output-first",true)) return@runDesktopComposeUiTest
                if (!flip("tool-first","event-close","output-first",false)) return@runDesktopComposeUiTest
                if (!flip("step-one","step-close","tool-first",false)) return@runDesktopComposeUiTest
                flip("toggle-work-pin","collapse","step-one",false)
            }
        }
        assertTrue(issues.isEmpty(), issues.joinToString())
    }

    @Test fun reversalAtTrailingEdgeAndExplicitScrollTakePriority() {
        for (density in listOf(1f, 1.5f)) runDesktopComposeUiTest(1140, 930) {
            val task = WorkStep("first", "Проверить изменения", WorkStatus.Completed, events = listOf(
                ToolEvent("run", "Сборка", WorkStatus.Completed, content = listOf(ToolContent.Text("Вывод теста"))),
                ToolEvent("scan", "Проверка", WorkStatus.Completed),
            ))
            val messages = List(40) { AgentMessage("earlier-$it","Сообщение $it", "10:00") } +
                AgentMessage("a","Готово.", "10:01", steps = listOf(task))
            val state = AgentChatState(ChatSnapshot("rapid", messages))
            setContent {
                CompositionLocalProvider(LocalDensity provides Density(density, 1f)) {
                    AuroraTheme(ThemeMode.AuroraDark) {
                        AuroraAgentChat(state, {}, Modifier.fillMaxSize())
                    }
                }
            }
            val feed = onNodeWithTag("chat-feed")
            val header = onNodeWithTag("toggle-work-a")
            val bubble = onNodeWithTag("message-a")
            bubble.performMouseInput { moveTo(center) }
            mainClock.advanceTimeBy(970)
            waitForIdle()
            val box = header.fetchSemanticsNode().boundsInRoot
            val point = Offset(box.right-12*density, box.center.y)
            mainClock.autoAdvance = false
            repeat(4) { index ->
                onNode(isRoot() and hasAnyDescendant(hasTestTag("agent-chat"))).performMouseInput { moveTo(point); press(); release() }
                repeat(if (index==3) 40 else 6) {
                    mainClock.advanceTimeByFrame()
                    waitForIdle()
                    val rect = header.fetchSemanticsNode().boundsInRoot
                    assertTrue(abs(box.top-rect.top)<=1f && abs(box.left-rect.left)<=1f && rect.contains(point),
                        "$box → $rect on click $index")
                }
            }
            mainClock.autoAdvance=true
            waitForIdle()
            onNodeWithTag("step-first").assertDoesNotExist()
            header.performMouseInput { click() }
            mainClock.advanceTimeBy(650)
            onNodeWithTag("step-first").assertIsDisplayed()
            val pinned = header.fetchSemanticsNode().boundsInRoot.top
            feed.performMouseInput { moveTo(center); scroll(-1f) }
            mainClock.advanceTimeBy(610)
            waitForIdle()
            val changed = header.fetchSemanticsNode().boundsInRoot.top
            assertTrue(changed > pinned+1f, "The user's scroll must release the anchor: $pinned → $changed")
            onNodeWithTag("chat-tail").performClick()
            mainClock.advanceTimeBy(600)
            onNodeWithTag("chat-tail").assertDoesNotExist()
        }
    }

    @Test fun aSingleKeyboardReleaseAndAQuoteStayStillWithoutAnimation() = runDesktopComposeUiTest(320, 690) {
        val history = List(20) { AgentMessage("old-$it","Ответ $it") }
        val body = ChatDraft("$QuoteMarker\nПо этому поводу",
            quotes = listOf(MessageReference("old-3", "Длинная цитата. ".repeat(27))))
        val messages = history + UserMessage("quote", body, "12:00") + AgentMessage(
            "a", "Результат", "12:01", steps = listOf(WorkStep("s","Сборка", WorkStatus.Completed)),
        )
        val state = AgentChatState(ChatSnapshot("touch", messages))
        setContent {
            AuroraTheme(ThemeMode.AuroraLight, motion = AuroraMotion(fast=Duration.ZERO, normal=Duration.ZERO,
                slow=Duration.ZERO)) {
                AuroraAgentChat(state, {}, Modifier.fillMaxSize())
            }
        }
        val quote=onNodeWithTag("quote-toggle")
        val start=quote.fetchSemanticsNode().boundsInRoot
        repeat(2) {
            quote.performTouchInput { click() }
            waitForIdle()
            assertEquals(start,quote.fetchSemanticsNode().boundsInRoot)
        }
        onNodeWithTag("message-a").performMouseInput { moveTo(center) }
        mainClock.advanceTimeBy(610)
        val header=onNodeWithTag("toggle-work-a")
        header.requestFocus()
        val box=header.fetchSemanticsNode().boundsInRoot
        for (key in listOf(Key.Enter,Key.Spacebar)) {
            header.performKeyInput { pressKey(key) }
            waitForIdle()
            val current=header.fetchSemanticsNode().boundsInRoot
            assertTrue(abs(box.top-current.top)<=1f, "$box → $current")
        }
    }

    @Test fun crossingFromAShortConversationIntoScrollableContent() {
        for (height in listOf(464, 498, 514, 540)) runDesktopComposeUiTest(930,height) {
            showChat()
            onNodeWithTag("message-result").performMouseInput { moveTo(center) }
            mainClock.advanceTimeBy(960)
            waitForIdle()
            for (name in listOf("toggle-work-result", "step-compile", "tool-test", "tool-test", "step-compile", "toggle-work-result")) {
                val node = onNodeWithTag(name)
                node.performMouseInput { moveTo(Offset(22f, center.y)) }
                mainClock.advanceTimeBy(330)
                val start = node.fetchSemanticsNode().boundsInRoot
                mainClock.autoAdvance = false
                node.performMouseInput { click(Offset(22f, center.y)) }
                repeat(36) { frame ->
                    mainClock.advanceTimeByFrame()
                    waitForIdle()
                    val current = node.fetchSemanticsNode().boundsInRoot
                    assertTrue(abs(start.top-current.top)<=1f,
                        "$name moved on frame $frame at $height: $start → $current")
                }
                mainClock.autoAdvance = true
                waitForIdle()
            }
            onNodeWithTag("step-compile").assertDoesNotExist()
        }
    }
}
