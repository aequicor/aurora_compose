@file:OptIn(androidx.compose.ui.test.ExperimentalTestApi::class)

package ru.aequicor

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.asSkiaBitmap
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.*
import androidx.compose.ui.test.v2.runDesktopComposeUiTest
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import org.jetbrains.skia.Image
import ru.aequicor.uikit.components.dropdown.*
import ru.aequicor.uikit.theme.*
import ru.aequicor.uikit.tokens.AuroraFocus
import java.io.File
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class DropdownEscapeFocusTest {
    @Test
    fun escapeHidesFocusRingAndPreservesKeyboardNavigation() {
        val output = File("build/visual-gate/dropdown-escape/${System.getenv("AURORA_ESCAPE_PASS") ?: "latest"}").apply { mkdirs() }
        val metrics = output.resolve("metrics.csv")
        metrics.writeText("case,changedPixels,widthBefore,widthAfter,heightBefore,heightAfter\n")
        val failures = mutableListOf<String>()
        for (theme in ThemeMode.entries) for (style in AuroraDropdownMenuTriggerStyle.entries) {
            for (controlled in listOf(false, true)) runDesktopComposeUiTest(width = 480, height = 360) {
                setContent {
                    CompositionLocalProvider(LocalDensity provides Density(1f, 1f)) {
                        AuroraTheme(theme, focus = AuroraFocus(ringWidth = 4.dp)) {
                            var open by remember { mutableStateOf(false) }
                            Column(Modifier.fillMaxSize().background(Aurora.colors.background).padding(30.dp)) {
                                AuroraDropdownMenu(open = if (controlled) open else null, onOpenChange = { open = it }) {
                                    AuroraDropdownMenuTrigger("Входящие", style)
                                    AuroraDropdownMenuContent {
                                        AuroraDropdownMenuSub {
                                            AuroraDropdownMenuSubTrigger("Переместить")
                                            AuroraDropdownMenuSubContent {
                                                AuroraDropdownMenuItem("Архив", {})
                                            }
                                        }
                                    }
                                }
                                AuroraDropdownMenu { AuroraDropdownMenuTrigger("Next") }
                            }
                        }
                    }
                }
                val trigger = onNodeWithText("Входящие")
                val prefix = "$theme-$style-$controlled"
                fun frame(name: String): java.awt.image.BufferedImage {
                    mainClock.advanceTimeBy(400)
                    val bytes = Image.makeFromBitmap(captureToImage().asSkiaBitmap()).encodeToData()!!.bytes
                    output.resolve("$prefix-$name.png").writeBytes(bytes)
                    return javax.imageio.ImageIO.read(bytes.inputStream())
                }
                val bounds = trigger.fetchSemanticsNode().boundsInRoot
                val initial = frame("idle")
                fun checkClosed(name: String) {
                    onNodeWithText("Переместить").assertDoesNotExist()
                    onNodeWithText("Архив").assertDoesNotExist()
                    trigger.assertIsFocused()
                    val actual = frame(name)
                    val after = trigger.fetchSemanticsNode().boundsInRoot
                    var changed = 0
                    for (y in 0 until initial.height) for (x in 0 until initial.width) {
                        if (initial.getRGB(x, y) != actual.getRGB(x, y)) changed++
                    }
                    metrics.appendText("$prefix-$name,$changed,${bounds.width},${after.width},${bounds.height},${after.height}\n")
                    if (changed != 0) failures += "$prefix-$name: $changed changed pixels"
                    assertEquals(bounds, after)
                }
                trigger.performMouseInput { moveTo(center); click(); moveTo(Offset(-20f, -20f)) }
                onNodeWithText("Переместить").performKeyInput { pressKey(Key.Escape) }
                checkClosed("mouse-escape")

                trigger.performMouseInput { moveTo(center); click(); moveTo(Offset(-20f, -20f)) }
                onNodeWithText("Переместить").performMouseInput { moveTo(center) }
                mainClock.advanceTimeBy(400)
                onNodeWithText("Архив").assertIsDisplayed().performMouseInput { moveTo(center) }
                frame("submenu")
                onNodeWithText("Архив").performKeyInput { pressKey(Key.Escape) }
                checkClosed("submenu-escape")

                trigger.performTouchInput { click() }
                onNodeWithText("Переместить").performKeyInput { pressKey(Key.Escape) }
                checkClosed("touch-escape")

                fun focusFromTab() {
                    trigger.performKeyInput { pressKey(Key.Tab) }
                    onNodeWithText("Next").assertIsFocused().performKeyInput { withKeyDown(Key.ShiftLeft) { pressKey(Key.Tab) } }
                    trigger.assertIsFocused()
                    val keyboard = frame("tab-focus")
                    assertTrue((bounds.top.toInt() - 5 until bounds.top.toInt()).any { y ->
                        keyboard.getRGB(bounds.center.x.toInt(), y) != initial.getRGB(bounds.center.x.toInt(), y)
                    }, "Tab must restore the keyboard focus indicator after Escape")
                }
                for ((name, key) in listOf("enter" to Key.Enter, "space" to Key.Spacebar,
                    "down" to Key.DirectionDown, "up" to Key.DirectionUp)) {
                    focusFromTab()
                    trigger.performKeyInput { pressKey(key) }
                    onNodeWithText("Переместить").assertIsFocused().performKeyInput { pressKey(Key.Escape) }
                    checkClosed("keyboard-$name-escape")
                }
                focusFromTab()
                trigger.performKeyInput { pressKey(Key.DirectionDown) }
                onNodeWithText("Переместить").performKeyInput { pressKey(Key.DirectionRight) }
                onNodeWithText("Архив").assertIsFocused().performKeyInput { pressKey(Key.Escape) }
                checkClosed("keyboard-submenu-escape")
                focusFromTab()
            }
        }
        assertTrue(failures.isEmpty(), failures.joinToString("\n"))
    }
}
