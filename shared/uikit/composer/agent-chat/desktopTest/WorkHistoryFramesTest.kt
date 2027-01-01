@file:OptIn(androidx.compose.ui.test.ExperimentalTestApi::class)

package ru.aequicor.chat

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asSkiaBitmap
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.test.*
import androidx.compose.ui.test.v2.runDesktopComposeUiTest
import java.io.File
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlin.test.*
import org.jetbrains.skia.Image
import ru.aequicor.uikit.chat.*
import ru.aequicor.uikit.gallery.GalleryCatalog
import ru.aequicor.uikit.theme.*
import ru.aequicor.uikit.tokens.AuroraMotion
import kotlin.time.Duration

/** Test the actual composited pixels. Stationary semantics alone cannot detect a
 * blank frame, an opaque backing strip or a mask that appeared in a single frame. */
class WorkHistoryFramesTest {
    @Test fun clickingTheHistoryTitleKeepsTheLabelAndFillSteady() {
        for (mode in ThemeMode.entries) runDesktopComposeUiTest(402, 406) {
            val entry = GalleryCatalog.requireById("agent-chat")
            val motion = mutableStateOf(AuroraMotion(normal = Duration.ZERO))
            setContent { AuroraTheme(mode, motion = motion.value) { entry.content() } }
            scenario(22)
            runOnIdle { motion.value = AuroraMotion() }
            val message = onNodeWithTag("message-result")
            message.performMouseInput { moveTo(center) }
            mainClock.advanceTimeBy(900)
            val header = onNodeWithTag("toggle-work-result")
            val at = header.fetchSemanticsNode().boundsInRoot
            val root = onNode(isRoot() and hasAnyDescendant(hasTestTag("agent-chat")))
            root.performMouseInput { moveTo(Offset(at.left + 72, at.center.y)) }
            mainClock.advanceTimeBy(400)
            mainClock.autoAdvance = false
            val baseline = captureToImage().toPixelMap()
            chatCapture("header-$mode-hover")
            val changes = mutableListOf<String>()
            fun frame(name: String) {
                mainClock.advanceTimeByFrame()
                waitForIdle()
                assertEquals(at.topLeft, header.fetchSemanticsNode().boundsInRoot.topLeft, name)
                val pixels = captureToImage().toPixelMap()
                var changed = 0
                // Only the chevron is animated. Include the label and the empty area next to it.
                for (dy in 4..27) for (dx in 30..240) {
                    val x = at.left.roundToInt() + dx
                    val y = at.top.roundToInt() + dy
                    if (pixels[x, y] != baseline[x, y]) changed++
                }
                if (changed != 0) changes += "$name=$changed"
            }
            for ((index, frames) in listOf(3, 3, 18, 18, 18, 18).withIndex()) {
                root.performMouseInput { press() }
                repeat(3) { frame("$index-down-$it") }
                if (index == 1) chatCapture("header-$mode-pressed")
                root.performMouseInput { release() }
                repeat(frames) { frame("$index-up-$it") }
                if (index >= 2) {
                    if (index % 2 == 0) onNodeWithTag("work-result").assertIsDisplayed()
                    else onNodeWithTag("work-result").assertDoesNotExist()
                }
            }
            assertTrue(changes.isEmpty(), "$mode changed header pixels: $changes")
        }
    }

    @Test fun openingLastStepKeepsPreviousMessageBehindToolbar() {
        for (mode in ThemeMode.entries) runDesktopComposeUiTest(854, 504) {
            val step = WorkStep("build", "Проверка сборки", WorkStatus.Completed,
                events = List(4) { ToolEvent("call-$it", "Проверка $it", WorkStatus.Completed) })
            val state = AgentChatState(ChatSnapshot("toolbar", listOf(
                AgentMessage("previous", (1..22).joinToString("\n") { "Длинное сообщение над этапом проверки сборки, строка $it" }),
                UserMessage("question", ChatDraft("f"), "10:26"),
                AgentMessage("result", "Сообщение получено. Это локальный пример чата.\nПопробуйте процитировать ответ.",
                    "10:26", steps = listOf(step)),
            )))
            setContent {
                AuroraTheme(mode) {
                    AuroraAgentChat(state, {}, Modifier.fillMaxSize(), header = ChatHeader("Heartbeat-v2", "План релиза", 20))
                }
            }
            onNodeWithTag("message-result").performMouseInput { moveTo(center) }
            mainClock.advanceTimeBy(900)
            onNodeWithTag("toggle-work-result").performClick()
            mainClock.advanceTimeBy(750)
            val button = onNodeWithTag("step-build")
            button.performMouseInput { moveTo(center) }
            mainClock.advanceTimeBy(650)
            val initial = button.fetchSemanticsNode().boundsInRoot
            val previous = onNodeWithTag("message-previous").fetchSemanticsNode().boundsInRoot
            assertTrue(previous.top <= 1f && previous.bottom > 44f, "Missing message behind toolbar: $previous")
            val x = previous.center.x.roundToInt()
            val baseline = captureToImage().toPixelMap()
            chatCapture("toolbar-$mode-before")
            mainClock.autoAdvance = false
            var largest = 0f
            repeat(4) { phase ->
                button.performMouseInput { click() }
                repeat(22) { frame ->
                    mainClock.advanceTimeByFrame()
                    waitForIdle()
                    assertTrue(abs(button.fetchSemanticsNode().boundsInRoot.top - initial.top) <= 1f)
                    val pixels = captureToImage().toPixelMap()
                    var delta = 0f
                    for (dy in 0 until 44) for (dx in x - 32..x + 32) {
                        val a = baseline[dx, dy]
                        val b = pixels[dx, dy]
                        delta = maxOf(delta, abs(a.red - b.red), abs(a.green - b.green), abs(a.blue - b.blue))
                    }
                    if (delta > largest || phase == 0 && frame == 6) chatCapture("toolbar-$mode-transition")
                    largest = maxOf(largest, delta)
                }
            }
            assertTrue(largest * 255 < 4, "Previous message changed under toolbar by ${largest * 255}/255")
        }
    }

    private val tags = listOf("toggle-work-result", "message-result", "message-question",
        "message-text-question", "message-text-result", "agent-chat", "chat-settings", "chat-composer")

    private fun DesktopComposeUiTest.conversation(kind: String) {
        if (kind != "tail" && kind != "middle") {
            showChat()
            return
        }
        val steps = List(5) {
            WorkStep("s$it", "Проверяю статус $it", WorkStatus.Completed, events = listOf(
                ToolEvent("scan$it", "Результат", WorkStatus.Completed,
                    content = listOf(ToolContent.Text("Данные".repeat(10)))),
                ToolEvent("check$it", "Проверка", WorkStatus.Completed),
            ))
        }
        val messages = List(19) { AgentMessage("line$it", "Проверка №$it", "10:22") } +
            UserMessage("question", ChatDraft("Проверь план релиза. Что осталось сделать?"), "10:24") +
            AgentMessage("result", "Готовы **два из трёх** этапов релиза. Сборка и тесты прошли.\n\n" +
                "Осталось проверить интерфейс и приложить снимки к отчёту.", "10:25", steps = steps) +
            List(if (kind == "middle") 7 else 0) { AgentMessage("after$it", "Дальше $it", "10:27") }
        val state = AgentChatState(ChatSnapshot("chat", messages))
        setContent {
            AuroraTheme(ThemeMode.AuroraLight) {
                AuroraAgentChat(state, {}, Modifier.fillMaxSize())
            }
        }
        if (kind == "middle") onNodeWithTag("chat-feed").performScrollToIndex(5)
    }

    @Test fun renderedFrames() {
        val pass = System.getenv("AURORA_HISTORY_CAPTURE")
        val artifacts = mutableListOf<String>()
        for ((kind, height) in listOf("short" to 730, "standard" to 540, "crossing" to 444,
            "tail" to 672, "middle" to 672)) {
            val dir = pass?.let { File("build/visual-gate/chat-flicker/$it/$kind").apply { mkdirs() } }
            val metrics = StringBuilder("name,header,message,question,text,answer,chat,settings,composer\n")
            runDesktopComposeUiTest(936, height) {
                conversation(kind)
                val header = onNodeWithTag("toggle-work-result")
                val bubble = onNodeWithTag("message-result")
                val question = onNodeWithTag("message-question")
                mainClock.advanceTimeBy(680)
                waitForIdle()
                val original = question.fetchSemanticsNode().boundsInRoot
                val bodyTop = bubble.fetchSemanticsNode().boundsInRoot.top
                // The reference moves the preceding row by one measured header
                // during disclosure. Compare ink in the row's own coordinates.
                val stableInk = mutableListOf<Color>()
                var lastTop = original.top
                var heading: androidx.compose.ui.geometry.Rect? = null
                assertEquals(12f, bodyTop - original.bottom, "$kind closed gap")
                var previous: Color? = null
                fun capture(name: String) {
                    waitForIdle()
                    val bounds = question.fetchSemanticsNode().boundsInRoot
                    assertEquals(original.size, bounds.size, "$kind $name resized the preceding message")
                    assertEquals(original.left, bounds.left, "$kind $name horizontal drift")
                    assertTrue(original.top - bounds.top in -1f..33f, "$kind $name invalid header clearance $bounds")
                    assertTrue(abs(lastTop - bounds.top) <= 8f, "$kind $name jumped from $lastTop to ${bounds.top}")
                    lastTop = bounds.top
                    val row = bubble.fetchSemanticsNode().boundsInRoot
                    assertEquals(bodyTop, row.top, "$kind $name moved the top of the answer")
                    val bitmap = captureToImage()
                    val raster = bitmap.toPixelMap()
                    var index = 0
                    val visible = heading
                    for (dy in 0 until bounds.height.roundToInt() step 2) {
                        for (dx in 0 until bounds.width.roundToInt() step 3) {
                            val x = bounds.left.roundToInt() + dx
                            val y = bounds.top.roundToInt() + dy
                            // Rounded corners expose different wallpaper as the row moves.
                            val cx = (16 - minOf(dx, bounds.width.toInt() - 1 - dx)).coerceAtLeast(0)
                            val cy = (16 - minOf(dy, bounds.height.toInt() - 1 - dy)).coerceAtLeast(0)
                            if (cx * cx + cy * cy > 16 * 16) continue
                            val color = raster[x, y]
                            if (name == "before") stableInk.add(color)
                            else if (visible == null || !visible.contains(Offset(x.toFloat(), y.toFloat()))) {
                                val first = stableInk[index]
                                val delta = maxOf(abs(first.red - color.red), abs(first.green - color.green),
                                    abs(first.blue - color.blue)) * 255
                                if (delta > 3.01f && artifacts.size < 12) {
                                    artifacts.add("$kind $name at $dx,$dy changed by ${delta.roundToInt()}/255")
                                }
                            }
                            index++
                        }
                    }
                    if (name.startsWith("leave")) {
                        val sample = raster[row.left.roundToInt() + 220, bodyTop.roundToInt() - 23]
                        previous?.let { last ->
                            val delta = maxOf(abs(last.red - sample.red), abs(last.green - sample.green),
                                abs(last.blue - sample.blue)) * 255
                            assertTrue(delta <= 36, "$kind $name header surface flashed by $delta/255")
                        }
                        previous = sample
                    }
                    if (dir == null) return
                    metrics.appendLine(name + "," + tags.joinToString(",") { tag ->
                        val node = onAllNodesWithTag(tag, useUnmergedTree = true).fetchSemanticsNodes().firstOrNull()
                        node?.let { "${it.positionInRoot.x}:${it.positionInRoot.y}:${it.size.width}:${it.size.height}" } ?: "?"
                    })
                    Image.makeFromBitmap(bitmap.asSkiaBitmap()).use { i ->
                        checkNotNull(i.encodeToData()).use { dir.resolve("$name.png").writeBytes(it.bytes) }
                    }
                }
                capture("before")
                bubble.performMouseInput { moveTo(center) }
                mainClock.advanceTimeBy(950)
                val bounds = header.fetchSemanticsNode().boundsInRoot
                heading = bounds
                capture("hover")
                assertEquals(bodyTop, bounds.bottom, "$kind detached header")
                val text = onNodeWithTag("message-text-question", useUnmergedTree = true)
                    .fetchSemanticsNode().boundsInRoot
                assertTrue(text.bottom <= bounds.top, "$kind header covers the preceding text")
                val time = onNodeWithText("10:24", useUnmergedTree = true).fetchSemanticsNode().boundsInRoot
                assertFalse(time.overlaps(bounds), "$kind header covers the preceding time")
                val point = Offset(bounds.left + 20, bounds.center.y)
                onNode(isRoot() and hasAnyDescendant(hasTestTag("agent-chat"))).performMouseInput { moveTo(point) }
                mainClock.advanceTimeBy(400)
                mainClock.autoAdvance = false
                for (phase in listOf("open", "close", "again", "back")) {
                    onNode(isRoot() and hasAnyDescendant(hasTestTag("agent-chat"))).performMouseInput { press() }
                    mainClock.advanceTimeBy(65)
                    capture("$phase-press")
                    onNode(isRoot() and hasAnyDescendant(hasTestTag("agent-chat"))).performMouseInput { release() }
                    repeat(26) { tick ->
                        mainClock.advanceTimeByFrame()
                        capture("$phase-${tick.toString().padStart(2, '0')}")
                        assertEquals(bounds, header.fetchSemanticsNode().boundsInRoot, "$kind $phase $tick")
                    }
                    val opening = phase == "open" || phase == "again"
                    assertEquals(if (opening) original.top - bounds.height else original.top,
                        lastTop, "$kind $phase clearance")
                    val details = onNodeWithTag("work-result")
                    if (phase == "open" || phase == "again") details.assertExists() else details.assertDoesNotExist()
                }
                onNode(isRoot() and hasAnyDescendant(hasTestTag("agent-chat"))).performMouseInput { moveTo(Offset(3f, 3f)) }
                repeat(55) { tick ->
                    mainClock.advanceTimeByFrame()
                    capture("leave-${tick.toString().padStart(2, '0')}")
                }
                header.assertDoesNotExist()
                mainClock.autoAdvance = true
                dir?.resolve("rects.csv")?.writeText(metrics.toString())
            }
        }
        assertTrue(artifacts.isEmpty(), artifacts.joinToString())
    }
}
