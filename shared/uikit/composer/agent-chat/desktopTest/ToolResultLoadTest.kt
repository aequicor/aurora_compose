@file:OptIn(androidx.compose.ui.test.ExperimentalTestApi::class)

package ru.aequicor.chat

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asSkiaBitmap
import androidx.compose.ui.layout.layout
import androidx.compose.ui.test.*
import androidx.compose.ui.test.v2.runDesktopComposeUiTest
import androidx.compose.ui.unit.dp
import java.io.File
import kotlin.test.*
import org.jetbrains.skia.Image
import ru.aequicor.uikit.chat.*
import ru.aequicor.uikit.components.ai_chat.auroraToolResult
import ru.aequicor.uikit.theme.*

/** Wall-clock samples include the desktop test harness. Heap samples cover the entire test JVM. */
class ToolResultLoadTest {
    @Test fun largeOutputOnlyLaysOutTheVisibleWindow() {
        val directory = File("build/visual-check").apply { mkdirs() }
        directory.resolve("tool-load.tsv").bufferedWriter().use { report ->
            report.appendLine("theme\tlines\tphase\tframe\twall_us\tphase_us\theap_bytes\theap_delta_bytes\t" +
                "composed_keys\tmeasured_keys\tplaced_keys\tvisible\ttotal\tfirst\tlast\tappend_us")
            for ((theme, name) in listOf(ThemeMode.AuroraLight to "light", ThemeMode.AuroraDark to "dark")) {
                for (count in listOf(100, 100_000)) {
                    val output = buildString {
                        for (line in 1..count) {
                            if (line > 1) append('\n')
                            append("PASS  Test #").append(line).append("   |   Aurora desktop")
                        }
                    }
                    runDesktopComposeUiTest(width = 740, height = 640) {
                        var console by mutableStateOf(ToolContent.Console("./gradlew :desktopApp:test", output))
                        var expanded by mutableStateOf(false)
                        val probe = RowProbe()
                        val state = LazyListState()
                        setContent {
                            AuroraTheme(theme) {
                                LazyColumn(
                                    Modifier.fillMaxSize().background(Aurora.colors.surfaceContainer).padding(20.dp),
                                    state = state,
                                ) {
                                    ProbeList(this, probe).auroraToolResult(
                                        ToolEvent("load", "Gradle tests", WorkStatus.Running, ToolKind.Execute, listOf(console)),
                                        expanded, { expanded = it },
                                    )
                                }
                            }
                        }
                        waitForIdle()
                        val header = onNodeWithTag("tool-load")
                        val origin = header.fetchSemanticsNode().boundsInRoot
                        val runtime = Runtime.getRuntime()
                        fun used() = runtime.totalMemory() - runtime.freeMemory()
                        val base = used()
                        val samples = StringBuilder()
                        var appendMicros = 0L
                        fun sample(phase: String, frames: Int, update: (Int) -> Unit) {
                            var elapsed = 0L
                            repeat(frames) { frame ->
                                probe.clear()
                                appendMicros = 0L
                                val started = System.nanoTime()
                                update(frame)
                                mainClock.advanceTimeByFrame()
                                waitForIdle()
                                val micros = (System.nanoTime() - started) / 1000
                                elapsed += micros
                                val layout = state.layoutInfo
                                val visible = layout.visibleItemsInfo
                                val heap = used()
                                samples.appendLine(listOf(name, count, phase, frame, micros, elapsed, heap, heap - base,
                                    probe.composed.size, probe.measured.size, probe.placed.size, visible.size,
                                    layout.totalItemsCount, visible.firstOrNull()?.index, visible.lastOrNull()?.index,
                                    appendMicros).joinToString("\t"))
                                // Allow nearby cached and prefetched items, but never an eager traversal.
                                if (count == 100_000) {
                                    assertTrue(probe.measured.size < 64, "$phase measured ${probe.measured.size} rows")
                                    assertTrue(probe.placed.size < 64, "$phase placed ${probe.placed.size} rows")
                                    assertTrue(visible.size < 64)
                                }
                            }
                        }
                        fun capture(stage: String) {
                            val target = directory.resolve("tool-load-$name-$count-$stage.png")
                            Image.makeFromBitmap(captureToImage().asSkiaBitmap()).use { image ->
                                checkNotNull(image.encodeToData()).use { target.writeBytes(it.bytes) }
                            }
                        }
                        mainClock.autoAdvance = false
                        sample("expand", 24) { if (it == 0) header.performClick() }
                        assertEquals(origin, header.fetchSemanticsNode().boundsInRoot)
                        assertTrue(probe.allPlaced.isNotEmpty())
                        if (count == 100_000) {
                            assertTrue(state.layoutInfo.totalItemsCount > 1000)
                            assertTrue(probe.allPlaced.size < 64)
                            assertTrue(probe.allMeasured.size < 64)
                        }
                        onNodeWithText("Test #1 ", substring = true, useUnmergedTree = true).assertIsDisplayed()
                        capture("open")
                        sample("scroll", 12) { runOnUiThread { state.dispatchRawDelta(90f) } }
                        sample("end", 2) { frame ->
                            if (frame == 0) runOnUiThread { state.requestScrollToItem(state.layoutInfo.totalItemsCount - 1) }
                        }
                        onNodeWithText("Test #$count ", substring = true, useUnmergedTree = true).assertIsDisplayed()
                        sample("append", 6) { frame ->
                            runOnUiThread {
                                val start = System.nanoTime()
                                console = console.appendOutput("\nPASS  Batch ${frame + 1}")
                                appendMicros = (System.nanoTime() - start) / 1000
                            }
                        }
                        sample("tail", 2) { frame ->
                            if (frame == 0) runOnUiThread { state.requestScrollToItem(state.layoutInfo.totalItemsCount - 1) }
                        }
                        onNodeWithText("PASS  Batch 6", substring = true, useUnmergedTree = true).assertIsDisplayed()
                        capture("tail")
                        mainClock.autoAdvance = true
                        report.append(samples)
                        report.flush()
                    }
                }
            }
        }
    }
}

private class RowProbe {
    val composed = mutableSetOf<Any>()
    val measured = mutableSetOf<Any>()
    val placed = mutableSetOf<Any>()
    val allPlaced = mutableSetOf<Any>()
    val allMeasured = mutableSetOf<Any>()

    fun clear() {
        composed.clear()
        measured.clear()
        placed.clear()
    }

    @Composable
    fun Track(id: Any, content: @Composable () -> Unit) {
        SideEffect { composed.add(id) }
        Box(Modifier.layout { measurable, constraints ->
            measured.add(id)
            allMeasured.add(id)
            val row = measurable.measure(constraints)
            layout(row.width, row.height) {
                placed.add(id)
                allPlaced.add(id)
                row.placeRelative(0, 0)
            }
        }) { content() }
    }
}

/** Intercept the real DSL without adding counters or hooks to the production renderer. */
private class ProbeList(
    private val list: LazyListScope,
    private val probe: RowProbe,
) : LazyListScope by list {
    override fun item(key: Any?, contentType: Any?, content: @Composable LazyItemScope.() -> Unit) {
        list.item(key, contentType) { this@ProbeList.probe.Track(requireNotNull(key)) { content() } }
    }

    override fun items(
        count: Int, key: ((Int) -> Any)?, contentType: (Int) -> Any?,
        itemContent: @Composable LazyItemScope.(index: Int) -> Unit,
    ) {
        list.items(count, key, contentType) { i -> this@ProbeList.probe.Track(requireNotNull(key)(i)) { itemContent(i) } }
    }
}
