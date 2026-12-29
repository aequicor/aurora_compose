@file:OptIn(androidx.compose.ui.test.ExperimentalTestApi::class)

package ru.aequicor

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asSkiaBitmap
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.*
import androidx.compose.ui.test.v2.runDesktopComposeUiTest
import androidx.compose.ui.unit.dp
import org.jetbrains.skia.EncodedImageFormat
import org.jetbrains.skia.Image
import ru.aequicor.uikit.components.*
import ru.aequicor.uikit.gallery.GalleryCatalog
import ru.aequicor.uikit.gallery.WorkbenchScreen
import ru.aequicor.uikit.icons.AuroraIcons
import ru.aequicor.uikit.theme.Aurora
import ru.aequicor.uikit.theme.AuroraTheme
import ru.aequicor.uikit.theme.ThemeMode
import java.io.File
import kotlin.test.*

class KitHoverTest {
    private fun channels(c: Color) = listOf(c.red, c.green, c.blue).map { (255 * it + .5f).toInt() }

    // Sample the fill away from text. Neither entering nor an interrupted exit
    // should introduce an intermediate color darker/lighter than both endpoints.
    private fun DesktopComposeUiTest.checkFade(node: SemanticsNodeInteraction, name: String, inset: Int = 6) {
        mainClock.autoAdvance = false
        val rect = node.fetchSemanticsNode().boundsInRoot
        fun sample(): List<Int> {
            mainClock.advanceTimeByFrame()
            val pixels = captureToImage().toPixelMap()
            return channels(pixels[rect.left.toInt() + inset, rect.center.y.toInt()])
        }
        val idle = sample()
        node.performMouseInput { moveTo(center) }
        val enter = List(15) { sample() }
        val target = enter.last()
        val image = Image.makeFromBitmap(captureToImage().asSkiaBitmap())
        File("build/visual-check").apply { mkdirs() }.resolve("kit-hover-$name.png")
            .writeBytes(image.encodeToData(EncodedImageFormat.PNG)!!.bytes)
        assertNotEquals(idle, target, "$name should show hover")
        assertTrue(enter.any { it != idle && it != target }, "$name changed without a fade: $enter")
        val outside = Offset(-rect.left + 1f, rect.height / 2)
        node.performMouseInput { moveTo(outside) }
        val exit = List(4) { sample() }
        node.performMouseInput { moveTo(center) }
        val reverse = List(3) { sample() }
        node.performMouseInput { moveTo(outside) }
        val settle = List(15) { sample() }
        for (frame in enter + exit + reverse + settle) for (i in frame.indices) {
            val bounds = minOf(idle[i], target[i]) - 1..maxOf(idle[i], target[i]) + 1
            assertTrue(frame[i] in bounds, "$name flashed: $frame, expected $idle to $target")
        }
        assertEquals(idle, settle.last(), "$name retained hover")
        mainClock.autoAdvance = true
    }

    @Test
    fun tabsAndButtons() {
        for (mode in ThemeMode.entries) runDesktopComposeUiTest(width = 320, height = 390) {
            setContent {
                AuroraTheme(mode) {
                    Column(Modifier.fillMaxSize().background(Aurora.colors.background).padding(20.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        AuroraTabs(listOf("Preview", "Code"), 0, {})
                        AuroraButton("Save", {}, Modifier.testTag("save"))
                        AuroraButton("Edit", {}, Modifier.testTag("edit"), style = AuroraButtonStyle.Secondary)
                        AuroraButton("Open", {}, Modifier.testTag("ghost"), style = AuroraButtonStyle.Ghost)
                        AuroraIconButton(AuroraIcons.Star, "Star", {}, Modifier.testTag("star"))
                    }
                }
            }
            checkFade(onNodeWithText("Code"), "tab-$mode")
            for (tag in listOf("save", "edit", "ghost", "star")) checkFade(onNodeWithTag(tag), "$tag-$mode")
        }
    }

    @Test
    fun playbackControls() = runDesktopComposeUiTest(width = 1000, height = 920) {
        setContent {
            AuroraTheme(ThemeMode.AuroraLight) {
                Box(Modifier.fillMaxSize().background(Aurora.colors.background)) {
                    WorkbenchScreen(GalleryCatalog.requireById("motion-button"), {})
                }
            }
        }
        val speed = onNodeWithText("0.5×").performScrollTo()
        checkFade(speed, "speed")
        checkFade(onNodeWithTag("motion-key-0").performScrollTo(), "frame", inset = 2)
    }

    @Test
    fun darkStageKeepsTransparentHoversVisible() = runDesktopComposeUiTest(width = 1000, height = 920) {
        val entry = mutableStateOf(GalleryCatalog.requireById("button"))
        setContent {
            AuroraTheme(ThemeMode.AuroraDark) {
                Box(Modifier.fillMaxSize().background(Aurora.colors.background)) {
                    key(entry.value.id) { WorkbenchScreen(entry.value, {}) }
                }
            }
        }
        // The preview stage must not share the hover colour of its transparent controls.
        checkFade(onNodeWithText("Без фона"), "dark-stage-ghost")
        runOnUiThread { entry.value = GalleryCatalog.requireById("icon-button") }
        waitForIdle()
        checkFade(onNode(hasContentDescription("В избранное") and hasAnyAncestor(hasTestTag("live-preview"))), "dark-stage-icon")
    }
}
