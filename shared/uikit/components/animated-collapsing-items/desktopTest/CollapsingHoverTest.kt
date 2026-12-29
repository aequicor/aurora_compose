@file:OptIn(androidx.compose.ui.test.ExperimentalTestApi::class)

package ru.aequicor

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asSkiaBitmap
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.test.*
import androidx.compose.ui.test.v2.runDesktopComposeUiTest
import androidx.compose.ui.unit.dp
import org.jetbrains.skia.EncodedImageFormat
import org.jetbrains.skia.Image
import ru.aequicor.uikit.components.AnimatedCollapsingItems
import ru.aequicor.uikit.icons.AuroraIcons
import ru.aequicor.uikit.theme.*
import ru.aequicor.uikit.tokens.auroraLightColors
import ru.aequicor.uikit.tokens.auroraDarkColors
import java.io.File
import kotlin.test.*

class CollapsingHoverTest {
    @Test
    fun transitionsNeverFlashOutsideThePalette() {
        for (theme in ThemeMode.entries) for (preview in listOf(false, true)) {
            val colors = if (theme.isDark) auroraDarkColors() else auroraLightColors()
            val background = if (preview) colors.navigationHover else colors.background
            runDesktopComposeUiTest(width = 320, height = 260) {
                setContent {
                    AuroraTheme(theme) {
                        Column(Modifier.fillMaxSize().background(background).padding(20.dp)) {
                            AnimatedCollapsingItems(
                                title = "People", icon = AuroraIcons.User,
                                items = listOf("All people", "Recent activity", "Segments"),
                                selectedItem = "All people", defaultExpanded = true,
                                itemLabel = { it }, onSelect = { fail("Hover changed selection") },
                            )
                            AnimatedCollapsingItems(
                                title = "Tasks", icon = AuroraIcons.Tasks, items = listOf("Today"),
                                itemLabel = { it }, onSelect = {},
                            )
                            AnimatedCollapsingItems(
                                title = "Rail", icon = AuroraIcons.Home, items = listOf("Home"),
                                itemLabel = { it }, onSelect = {}, rail = true, modifier = Modifier.width(44.dp),
                            )
                        }
                    }
                }
                waitForIdle()
                val selected = onNodeWithText("All people")
                val second = onNodeWithText("Recent activity")
                val third = onNodeWithText("Segments")
                val header = onNodeWithText("Tasks")
                val rail = onNodeWithContentDescription("Rail")
                val rows = listOf(second, third, header, rail).map { it.fetchSemanticsNode().boundsInRoot }
                mainClock.autoAdvance = false
                fun channels(color: Color) = listOf(color.red, color.green, color.blue).map { (it * 255 + .5f).toInt() }
                val idle = channels(background)
                val hovered = channels(colors.navigationHover)
                fun transition(name: String, frames: Int, current: Int? = null) {
                    val series = List(frames) { frame ->
                        mainClock.advanceTimeByFrame()
                        val image = captureToImage()
                        if (frame == 4 && name == "enter") {
                            val bytes = Image.makeFromBitmap(image.asSkiaBitmap()).encodeToData(EncodedImageFormat.PNG)!!.bytes
                            File("build/visual-check").apply { mkdirs() }.resolve("hover-mid-$theme-$preview.png").writeBytes(bytes)
                        }
                        val pixels = image.toPixelMap()
                        rows.map { channels(pixels[it.right.toInt() - 42, it.center.y.toInt()]) }
                    }
                    for (sample in series.flatten()) for (channel in sample.indices) {
                        val range = minOf(idle[channel], hovered[channel]) - 1..maxOf(idle[channel], hovered[channel]) + 1
                        assertTrue(sample[channel] in range, "$theme $name preview=$preview range=$range, samples=$series")
                    }
                    if (frames >= 12) series.last().forEachIndexed { i, rgb ->
                        assertEquals(if (i == current) hovered else idle, rgb, "$name row $i")
                    }
                }
                second.performMouseInput { moveTo(center) }
                transition("enter", 14, 0)
                third.performMouseInput { moveTo(center) }
                transition("move", 14, 1)
                header.performMouseInput { moveTo(center) }
                transition("heading", 14, 2)
                rail.performMouseInput { moveTo(center) }
                transition("rail", 14, 3)
                second.performMouseInput { moveTo(center) }
                transition("reverse", 4)
                third.performMouseInput { moveTo(center) }
                transition("reverse again", 3)
                third.performMouseInput { moveTo(Offset(-18f, center.y)) }
                transition("exit", 14)
                selected.assertIsSelected()
            }
        }
    }
}
