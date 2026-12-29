@file:OptIn(androidx.compose.ui.test.ExperimentalTestApi::class)

package ru.aequicor

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.graphics.asSkiaBitmap
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.test.*
import androidx.compose.ui.test.v2.runDesktopComposeUiTest
import org.jetbrains.skia.Image
import ru.aequicor.uikit.gallery.*
import ru.aequicor.uikit.theme.*
import java.io.File
import kotlin.test.*

class PreviewCanvasTest {
    private val inPreview = hasAnyAncestor(hasTestTag("live-preview")) or
        hasAnyAncestor(hasTestTag("preview-zoom-dialog"))

    private val output = File("build/visual-gate/preview").apply { mkdirs() }

    private fun DesktopComposeUiTest.save(name: String) {
        val png = Image.makeFromBitmap(captureToImage().asSkiaBitmap()).encodeToData()!!
        output.resolve("$name.png").writeBytes(png.bytes)
    }

    @Test
    fun gridAndColumnLayout() = runDesktopComposeUiTest(width = 1280, height = 900) {
        var page by mutableStateOf("animated-collapsing-items")
        setContent {
            AuroraTheme(ThemeMode.AuroraLight) {
                Box(Modifier.fillMaxSize().background(Aurora.colors.background)) {
                    key(page) { WorkbenchScreen(GalleryCatalog.requireById(page), {}) }
                }
            }
        }
        fun box(tag: String) = onNodeWithTag(tag).fetchSemanticsNode().boundsInRoot
        val stage = box("live-preview")
        val selector = box("preview-state")
        val footer = box("preview-size")
        val area = onNode(hasText("Задачи") and inPreview).fetchSemanticsNode().boundsInRoot
        val pixels = captureToImage().toPixelMap()
        save("open")
        val x = stage.left.toInt()
        fun gridColumns(left: Float, top: Float, right: Float, bottom: Float) =
            (left.toInt() until right.toInt()).count { i ->
                (top.toInt() until bottom.toInt()).any { j ->
                    val p = pixels[i, j]
                    p.red < .99f && p.blue > p.red && p.red > p.green
                }
            }
        val measurements = linkedMapOf(
            "titleGrid" to gridColumns(stage.left + 100, selector.top, selector.left - 8, selector.bottom - 2),
            "footerGrid" to gridColumns(stage.left + 112, footer.top - 6, stage.left + 208, footer.bottom + 6),
            "componentGrid" to gridColumns(area.right - 100, area.top + 2, area.right - 20, area.bottom - 2),
            "framePixels" to (stage.top.toInt() + 20 until stage.bottom.toInt() - 20)
                .count { pixels[x, it].red < .95f },
            "selectorWidth" to selector.width.toInt(),
            "zoomButtons" to onAllNodesWithTag("preview-zoom").fetchSemanticsNodes().size,
        )
        onNode(hasText("Задачи") and inPreview).performClick()
        save("tasks")
        measurements["selectorShift"] = (box("preview-state").left - selector.left).toInt()
        fun rows(labels: List<String>) = labels.map { onNode(hasText(it) and hasAnyAncestor(hasTestTag("live-preview"))).fetchSemanticsNode().boundsInRoot }
            .zipWithNext().count { (a, b) -> b.top >= a.bottom && kotlin.math.abs(a.center.x - b.center.x) <= 1f } + 1
        runOnUiThread { page = "button" }
        measurements["buttonRows"] = rows(listOf("Основная", "Вторичная", "Без фона", "Запустить"))
        save("buttons")
        runOnUiThread { page = "badge" }
        measurements["badgeRows"] = rows(listOf("Новое", "Бета", "12", "Готово", "На проверке", "Заблокировано"))
        save("badges")
        output.resolve("measurements.tsv").writeText(measurements.entries.joinToString("\n") { "${it.key}\t${it.value}" })
        assertTrue(measurements.getValue("titleGrid") >= 4)
        assertTrue(measurements.getValue("footerGrid") >= 4)
        assertTrue(measurements.getValue("componentGrid") >= 4)
        assertEquals(0, measurements["framePixels"])
        assertEquals(176, measurements["selectorWidth"])
        assertEquals(0, measurements["selectorShift"])
        assertEquals(1, measurements["zoomButtons"])
        assertEquals(4, measurements["buttonRows"])
        assertEquals(6, measurements["badgeRows"])
    }

    @Test
    fun zoomHasRealHitTargetsAndRetainsSelection() = runDesktopComposeUiTest(width = 1280, height = 900) {
        setContent {
            AuroraTheme(ThemeMode.AuroraLight) {
                Box(Modifier.fillMaxSize().background(Aurora.colors.background)) {
                    WorkbenchScreen(GalleryCatalog.requireById("animated-collapsing-items"), {})
                }
            }
        }
        val zoom = onNodeWithTag("preview-zoom")
        val dialog = onNodeWithTag("preview-zoom-dialog")
        val tasks = onNode(hasText("Задачи") and inPreview)
        val original = tasks.fetchSemanticsNode().size.width
        zoom.performMouseInput { moveTo(center); press() }
        dialog.assertDoesNotExist()
        zoom.performMouseInput { release() }
        dialog.assertIsDisplayed()
        onNodeWithTag("preview-zoom-2").assertIsSelected()
        assertEquals(original * 2, tasks.fetchSemanticsNode().size.width)
        save("zoom-2x")
        tasks.performMouseInput { click() }
        onNode(hasText("Сегодня") and inPreview).assertIsDisplayed()
        onNodeWithTag("preview-zoom-3").performClick().assertIsSelected()
        assertEquals(original * 3, tasks.fetchSemanticsNode().size.width)
        save("zoom-3x")
        onNodeWithTag("preview-zoom-1").performClick()
        assertEquals(original, tasks.fetchSemanticsNode().size.width)
        onNodeWithTag("preview-zoom-close").performClick()
        dialog.assertDoesNotExist()
        onNode(hasText("Сегодня") and inPreview).assertIsDisplayed()
        zoom.assertIsFocused().performKeyInput { pressKey(Key.Enter) }
        dialog.assertIsDisplayed()
        onNodeWithTag("preview-zoom-close").performKeyInput { pressKey(Key.Escape) }
        dialog.assertDoesNotExist()
        zoom.assertIsFocused()
    }

    @Test
    fun phoneZoomPreservesTextAndWorksInsideStoryboard() = runDesktopComposeUiTest(width = 320, height = 760) {
        setContent {
            AuroraTheme(ThemeMode.AuroraDark) {
                Box(Modifier.fillMaxSize().background(Aurora.colors.background)) {
                    WorkbenchScreen(GalleryCatalog.requireById("material-text-field"), {}, compact = true)
                }
            }
        }
        val zoom = onNodeWithTag("preview-zoom")
        onNode(hasSetTextAction() and inPreview).performTextInput("Aurora")
        zoom.performTouchInput { click() }
        onNode(hasText("Aurora") and !hasAnyAncestor(hasTestTag("property-editor"))).assertIsDisplayed()
        save("phone")
        onNode(hasSetTextAction() and inPreview).performTextReplacement("Kit")
        onNodeWithTag("preview-zoom-close").performTouchInput { click() }
        onNode(hasText("Kit") and !hasAnyAncestor(hasTestTag("property-editor"))).assertIsDisplayed()
        onNodeWithTag("storyboard-expand").performClick()
        zoom.performScrollTo().performClick()
        onNode(hasText("Kit") and !hasAnyAncestor(hasTestTag("property-editor"))).assertIsDisplayed()
        onNodeWithTag("preview-zoom-close").performKeyInput { pressKey(Key.Escape) }
        onNodeWithTag("preview-zoom-dialog").assertDoesNotExist()
        onNodeWithTag("storyboard-panel").assertIsDisplayed()
    }

    @Test
    fun zoomedDropdownStillOpensAndOutsidePressClosesTheModal() =
        runDesktopComposeUiTest(width = 1280, height = 900) {
            setContent {
                AuroraTheme(ThemeMode.AuroraLight) {
                    Box(Modifier.fillMaxSize().background(Aurora.colors.background)) {
                        WorkbenchScreen(GalleryCatalog.requireById("dropdown-menu"), {})
                    }
                }
            }
            val zoom = onNodeWithTag("preview-zoom")
            zoom.performClick()
            onNodeWithTag("menu-trigger").assertTextEquals("Параметры").performMouseInput { click() }
            onNode(hasText("Профиль") and hasAnyAncestor(isPopup())).assertIsDisplayed()
            save("zoom-menu")
            onNode(hasText("Профиль") and hasAnyAncestor(isPopup())).performMouseInput { click() }
            onNode(hasText("Профиль") and hasAnyAncestor(isPopup())).assertDoesNotExist()
            onNodeWithTag("preview-zoom-dialog").performMouseInput {
                click(topLeft - androidx.compose.ui.geometry.Offset(8f, 8f))
            }
            onNodeWithTag("preview-zoom-dialog").assertDoesNotExist()
            zoom.assertIsFocused()
        }
}
