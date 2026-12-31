@file:OptIn(androidx.compose.ui.test.ExperimentalTestApi::class)

package ru.aequicor.chat

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asSkiaBitmap
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.*
import ru.aequicor.uikit.theme.AuroraPalette
import androidx.compose.ui.test.v2.runDesktopComposeUiTest
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import java.io.File
import javax.imageio.ImageIO
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlin.math.roundToInt
import org.jetbrains.skia.Image
import ru.aequicor.uikit.chat.*
import ru.aequicor.uikit.components.ai_chat.AuroraWorkHistory
import ru.aequicor.uikit.theme.*

/** Same open steps as the supplied 998 x 648 crop, with an uncut copy for inspection. */
class TimelineCaptureTest {
    @Test fun lastPanel() {
        val pass = System.getenv("AURORA_LINE_CAPTURE") ?: return
        val dir = File("build/visual-gate/ai-chat/timeline/$pass").apply { mkdirs() }
        val ready = WorkStatus.Completed
        val report = "Проверены отступы и переносы строк."
        val steps = listOf(
            WorkStep("build", "Проверка сборки", ready, listOf(
                ToolEvent("read", "Изучить поток данных", ready, ToolKind.Read,
                    content = listOf(ToolContent.Text("build.gradle.kts"))),
            ), report),
            WorkStep("tests", "Запуск тестов", ready, listOf(
                ToolEvent("verify", "Проверить макет на 320 dp", ready, content = listOf(ToolContent.Text(report))),
                ToolEvent("task", "Ревью кода", ready, content = listOf(ToolContent.Code("check()"))),
            )),
        )
        runDesktopComposeUiTest(1016, 796) {
            setContent {
                CompositionLocalProvider(LocalDensity provides Density(2f, 1f)) {
                    AuroraTheme(ThemeMode.AuroraLight) {
                        Box(Modifier.fillMaxSize().background(Color.White).padding(2.dp)) {
                            AuroraWorkHistory(steps, Modifier.width(504.dp), "Ход работы", expanded = true)
                        }
                    }
                }
            }
            for (tag in listOf("step-tests", "tool-verify", "tool-task")) {
                onNodeWithTag(tag).performSemanticsAction(androidx.compose.ui.semantics.SemanticsActions.OnClick)
                mainClock.advanceTimeBy(340)
            }
            onRoot().performMouseInput { moveTo(Offset(1009f, 785f)) }
            mainClock.advanceTimeBy(420)
            fun take(name: String) {
                waitForIdle()
                val png = Image.makeFromBitmap(captureToImage().asSkiaBitmap()).use { picture ->
                    checkNotNull(picture.encodeToData()).use { it.bytes }
                }
                dir.resolve("$name-full.png").writeBytes(png)
                val image = ImageIO.read(png.inputStream())
                ImageIO.write(image.getSubimage(0, 44, 998, 648), "png", dir.resolve("$name.png"))
            }
            take("open")
            onNodeWithTag("tool-task").performSemanticsAction(androidx.compose.ui.semantics.SemanticsActions.OnClick)
            mainClock.advanceTimeBy(385)
            take("closed")
        }
    }
    @Test fun longLabel() {
        val pass = System.getenv("AURORA_LINE_CAPTURE") ?: return
        val dir = File("build/visual-gate/ai-chat/timeline/$pass").apply { mkdirs() }
        val ready = WorkStatus.Completed
        val task = ToolEvent("measure", "Проверить макет на 320 dp", ready,
            content = listOf(ToolContent.Text("Проверены отступы и переносы строк.")))
        val step = WorkStep("tests", "Запуск тестов", ready, listOf(task),
            "Проверка завершена. Отчёт и диаграмма готовы.")
        runDesktopComposeUiTest(886, 318) {
            setContent {
                CompositionLocalProvider(LocalDensity provides Density(2f, 1f)) {
                    AuroraTheme(ThemeMode.AuroraLight) {
                        Box(Modifier.fillMaxSize().background(Color(0xFFF2F8F4)).padding(start = 14.dp, top = 7.dp)) {
                            AuroraWorkHistory(listOf(step), Modifier.width(420.dp), expanded = true)
                        }
                    }
                }
            }
            onNodeWithTag("step-tests").assertDoesNotExist()
            onNodeWithTag("tool-measure").assertIsDisplayed()
            mainClock.advanceTimeBy(460)
            fun shot(name: String) {
                waitForIdle()
                Image.makeFromBitmap(captureToImage().asSkiaBitmap()).use { image ->
                    checkNotNull(image.encodeToData()).use { dir.resolve("$name.png").writeBytes(it.bytes) }
                }
            }
            shot("wrapped")
            onNodeWithTag("tool-measure").performMouseInput { moveTo(center) }
            mainClock.advanceTimeBy(348)
            shot("wrapped-hover")
        }
    }

    @Test fun theRailEndsAtTheVisibleEdgeIncludingDuringReversals() {
        for (palette in AuroraPalette.entries) for (theme in ThemeMode.entries) {
            runDesktopComposeUiTest(430, 460) {
                val event = ToolEvent("last", "Output", WorkStatus.Completed, content = listOf(ToolContent.Code("A\nB\nC\nD")))
                val step = WorkStep("task", "Test", WorkStatus.Completed, listOf(event))
                setContent {
                    AuroraTheme(theme, palette = palette) {
                        Box(Modifier.fillMaxSize()) {
                            AuroraWorkHistory(listOf(step), expanded = true)
                        }
                    }
                }
                val body = onNodeWithTag("work-history-view")
                val trigger = onNodeWithTag("tool-last")
                val title = trigger.fetchSemanticsNode().boundsInRoot
                val y = title.bottom.roundToInt()
                val x = title.left.roundToInt() + 5
                val initial = body.fetchSemanticsNode().size.height
                val sample = captureToImage().toPixelMap()
                val paper = sample[x, y]
                val trace = StringBuilder("frame,height,coloredRows,drift\n")
                var observed = 0
                var moving = 0
                mainClock.autoAdvance = false
                for (length in listOf(7, 5, 19, 19)) {
                    trigger.performSemanticsAction(SemanticsActions.OnClick)
                    repeat(length) {
                        mainClock.advanceTimeByFrame()
                        waitForIdle()
                        val pixels = captureToImage().toPixelMap()
                        val bounds = trigger.fetchSemanticsNode().boundsInRoot
                        val h = body.fetchSemanticsNode().size.height - initial
                        val count = (y until y + h).count { line -> pixels[x, line] != paper }
                        val drift = (bounds.top - title.top).roundToInt()
                        trace.appendLine("$observed,$h,$count,$drift")
                        assertEquals(0, drift, "$theme $palette frame $observed")
                        assertEquals(h, count, "Gap on frame $observed, $theme $palette")
                        assertEquals(paper, pixels[x, y + h + 1], "Rail overshoot on frame $observed")
                        if (h > 0) moving++
                        observed++
                    }
                }
                mainClock.autoAdvance = true
                assertTrue(moving > 20)
                assertEquals(initial, body.fetchSemanticsNode().size.height)
                System.getenv("AURORA_LINE_CAPTURE")?.let { pass ->
                    File("build/visual-gate/ai-chat/timeline/$pass").apply { mkdirs() }
                        .resolve("motion-$palette-$theme.csv").writeText(trace.toString())
                }
            }
        }
    }
}
