@file:OptIn(androidx.compose.ui.test.ExperimentalTestApi::class)

package ru.aequicor

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.asSkiaBitmap
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.*
import androidx.compose.ui.test.v2.runDesktopComposeUiTest
import org.jetbrains.skia.EncodedImageFormat
import org.jetbrains.skia.Image
import ru.aequicor.uikit.gallery.*
import ru.aequicor.uikit.theme.*
import java.io.File
import kotlin.test.*

class StoryboardOverlayTest {
    private fun DesktopComposeUiTest.save(name: String) {
        val png = Image.makeFromBitmap(captureToImage().asSkiaBitmap()).encodeToData(EncodedImageFormat.PNG)!!
        File("build/visual-check").apply { mkdirs() }.resolve("storyboard-$name.png").writeBytes(png.bytes)
    }

    @Test
    fun dragDividerResizesBothPanesAndPersistsTheRatio() = runDesktopComposeUiTest(width = 1440, height = 960) {
        val prefs = mutableMapOf<String, String>()
        setContent {
            UIKitRoot(preferences = remember {
                object : GalleryPreferences {
                    override fun read(key: String) = prefs[key]
                    override fun write(key: String, value: String) { prefs[key] = value }
                }
            })
        }
        onNodeWithTag("catalog-search").performTextInput("card")
        onAllNodesWithText("Карточка").onFirst().performClick()
        val open = onNodeWithTag("storyboard-expand")
        open.performClick()
        val panel = onNodeWithTag("storyboard-panel")
        val preview = onNodeWithTag("live-preview")
        val first = onNodeWithTag("motion-key-0")
        fun bounds(node: SemanticsNodeInteraction) = node.fetchSemanticsNode().boundsInRoot
        val folder = File("build/visual-gate/storyboard").apply { mkdirs() }
        fun capture(name: String) {
            val png = Image.makeFromBitmap(captureToImage().asSkiaBitmap()).encodeToData(EncodedImageFormat.PNG)!!
            folder.resolve("$name.png").writeBytes(png.bytes)
        }
        val before = bounds(preview)
        val keys = bounds(first)
        val outer = bounds(panel)
        val x = (before.right + keys.left) / 2f - outer.left
        capture("before")
        panel.performMouseInput {
            val start = Offset(x, center.y)
            moveTo(start)
            press()
            for (step in 1..12) moveTo(start + Offset(10f * step, 0f))
            release()
            moveTo(Offset(20f, 12f))
        }
        val after = bounds(preview)
        val shifted = bounds(first)
        capture("after")
        folder.resolve("panes.txt").writeText(
            "${before.right} ${keys.left} ${after.right} ${shifted.left} ${outer.width} ${bounds(panel).width}"
        )
        assertEquals(outer, bounds(panel))
        assertEquals(120f, after.right - before.right, 1f)
        assertEquals(120f, shifted.left - keys.left, 1f)
        assertTrue(shifted.width < keys.width)
        val handle = onNodeWithTag("storyboard-splitter")
        onNodeWithTag("storyboard-close").performClick()
        open.performClick()
        assertEquals(after.width, bounds(preview).width, 1f)
        handle.requestFocus()
        handle.performKeyInput { pressKey(Key.DirectionLeft) }
        assertEquals(after.width - 16f, bounds(preview).width, 1f)
        handle.performKeyInput { pressKey(Key.MoveHome) }
        assertEquals(before.width, bounds(preview).width, 1f)
    }

    @Test
    fun dividerClampsTouchAndAccessibilityAtBothMinimumWidths() = runDesktopComposeUiTest(width = 1440, height = 960) {
        setContent {
            AuroraTheme(ThemeMode.AuroraLight) {
                WorkbenchScreen(GalleryCatalog.requireById("card"), {})
            }
        }
        onNodeWithTag("storyboard-expand").performTouchInput { click() }
        val handle = onNodeWithTag("storyboard-splitter")
        val panel = onNodeWithTag("storyboard-panel")
        val preview = onNodeWithTag("live-preview")
        val first = onNodeWithTag("motion-key-0")
        fun bounds(node: SemanticsNodeInteraction) = node.fetchSemanticsNode().boundsInRoot
        val outer = bounds(panel)
        handle.performTouchInput { swipe(center, center + Offset(-240f, 0f)) }
        assertEquals(360f, bounds(preview).width, 1f)
        handle.performSemanticsAction(SemanticsActions.SetProgress) { check(it(2000f)) }
        assertEquals(320f, outer.right - 24f - bounds(first).left, 1f)
        assertEquals(outer, bounds(panel))
    }

    @Test
    fun canvasOwnsTheOnlyPreviewAndPanelKeepsItsState() = runDesktopComposeUiTest(width = 1440, height = 960) {
        val prefs = mutableMapOf<String, String>()
        setContent {
            UIKitRoot(preferences = remember {
                object : GalleryPreferences {
                    override fun read(key: String) = prefs[key]
                    override fun write(key: String, value: String) { prefs[key] = value }
                }
            })
        }
        onNodeWithTag("catalog-search").performTextInput("card")
        onAllNodesWithText("Карточка").onFirst().performClick()
        onNodeWithTag("catalog-search").performTextClearance()
        val open = onNodeWithTag("storyboard-expand")
        val close = onNodeWithTag("storyboard-close")
        val panel = onNodeWithTag("storyboard-panel")
        val live = onNodeWithTag("live-preview")
        val key = onNodeWithTag("motion-key-27")
        key.assertDoesNotExist()
        open.assertTextEquals("Анимация")
        save("main")
        open.performClick()
        close.assertIsFocused()
        val height = live.fetchSemanticsNode().boundsInRoot.height
        onNodeWithTag("motion-frame").assertDoesNotExist()
        onNodeWithTag("motion-property-height").performClick()
        onNodeWithTag("motion-key-13").performClick()
        val partial = live.fetchSemanticsNode().boundsInRoot.height
        assertTrue(partial > height)
        save("partial")
        panel.assertIsDisplayed()
        onNodeWithTag("catalog-search").assertDoesNotExist()
        onNodeWithTag("motion-key-13").assertIsSelected()
        onNodeWithTag("motion-property-height").assertIsSelected()
        assertTrue(key.fetchSemanticsNode().boundsInRoot.width > 280f)
        key.performClick()
        save("after-selection")
        key.assertIsSelected()
        assertTrue(live.fetchSemanticsNode().boundsInRoot.height > partial)
        onNodeWithTag("preview-state").assertTextEquals("Развёрнуто")
        onNodeWithTag("motion-frame").assertDoesNotExist()
        save("fullscreen")
        val handle = onNodeWithTag("storyboard-edge-1")
        handle.performSemanticsAction(SemanticsActions.SetProgress) { check(it(1040f)) }
        assertEquals(1040f, panel.fetchSemanticsNode().boundsInRoot.width)
        handle.requestFocus()
        handle.performKeyInput { pressKey(Key.DirectionLeft) }
        assertEquals(1008f, panel.fetchSemanticsNode().boundsInRoot.width)
        handle.performKeyInput { pressKey(Key.Escape) }
        panel.assertDoesNotExist()
        open.assertIsFocused()
        key.assertDoesNotExist()
        onNodeWithTag("preview-state").assertTextEquals("Развёрнуто")
        open.performClick()
        key.assertIsSelected()
        assertEquals(1008f, panel.fetchSemanticsNode().boundsInRoot.width)
        onNodeWithTag("storyboard-overlay").performMouseInput { click(Offset(8f, 120f)) }
        panel.assertDoesNotExist()
        open.performClick()
        key.assertIsSelected()
        onNodeWithTag("motion-key-0").performClick()
        onNodeWithTag("preview-state").assertTextEquals("Свёрнуто")
        close.performClick()
        onNodeWithText("Раскрыть").performMouseInput { click() }
        onNodeWithTag("preview-state").assertTextEquals("Развёрнуто")
        save("returned")
    }

    @Test
    fun keepsTheEditedFieldAndMovesItsLabelOnPhone() = runDesktopComposeUiTest(width = 375, height = 840) {
        setContent {
            AuroraTheme(ThemeMode.AuroraDark) {
                Box(Modifier.fillMaxSize().background(Aurora.colors.background)) {
                    WorkbenchScreen(GalleryCatalog.requireById("material-text-field"), {}, compact = true)
                }
            }
        }
        onAllNodes(hasSetTextAction() and hasAnyAncestor(hasTestTag("live-preview")))[0].performTextInput("Aurora")
        onNodeWithTag("storyboard-expand").performTouchInput { click() }
        onNode(hasText("Aurora") and !hasAnyAncestor(hasTestTag("property-editor"))).assertIsDisplayed()
        val label = onNodeWithText("Название", useUnmergedTree = true)
        val curve = onNodeWithTag("motion-curve")
        curve.performSemanticsAction(SemanticsActions.SetProgress) { check(it(0f)) }
        val start = label.fetchSemanticsNode().boundsInRoot.top
        curve.performSemanticsAction(SemanticsActions.SetProgress) { check(it(348f)) }
        assertTrue(label.fetchSemanticsNode().boundsInRoot.top < start)
        save("phone")
        onNodeWithTag("storyboard-close").performTouchInput { click() }
        onNode(hasText("Aurora") and !hasAnyAncestor(hasTestTag("property-editor"))).assertIsDisplayed()
    }

    @Test
    fun cascadeAndMenuCanBeScrubbedBackwards() = runDesktopComposeUiTest(width = 1280, height = 920) {
        var id by mutableStateOf("animated-collapsing-items")
        setContent {
            AuroraTheme(ThemeMode.AuroraLight) {
                Box(Modifier.fillMaxSize().background(Aurora.colors.background)) {
                    key(id) { WorkbenchScreen(GalleryCatalog.requireById(id), {}) }
                }
            }
        }
        fun seek(time: Float) {
            onNodeWithTag("motion-curve").performSemanticsAction(SemanticsActions.SetProgress) { check(it(time)) }
        }
        fun height() = onNodeWithTag("live-preview").fetchSemanticsNode().boundsInRoot.height
        onNodeWithTag("storyboard-expand").performClick()
        val expanded = height()
        seek(0f)
        val small = height()
        seek(64f)
        assertTrue(height() > small && height() < expanded)
        seek(400f)
        assertEquals(expanded, height())
        seek(0f)
        assertEquals(small, height())
        onNodeWithTag("storyboard-close").performClick()
        runOnUiThread { id = "dropdown-menu" }
        onNodeWithTag("storyboard-expand").performClick()
        seek(144f)
        onNodeWithText("Профиль").assertIsDisplayed()
        onNodeWithTag("scenario-glide").performClick()
        seek(128f)
        onNodeWithText("Профиль").assertIsDisplayed()
        save("glide")
        onNodeWithTag("scenario-open").performClick()
        seek(0f)
        save("menu-zero")
        onNodeWithTag("motion-time").assertTextContains("0 / 304", substring = true)
        onNodeWithText("Профиль").assertDoesNotExist()
    }
}
