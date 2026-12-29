@file:OptIn(
    androidx.compose.ui.test.ExperimentalTestApi::class,
    androidx.compose.ui.ExperimentalComposeUiApi::class,
    androidx.compose.runtime.tooling.ComposeToolingApi::class,
)

package ru.aequicor

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.awt.ComposeDialog
import androidx.compose.ui.awt.LocalAwtWindow
import androidx.compose.ui.test.*
import androidx.compose.ui.test.v2.runDesktopComposeUiTest
import com.sun.jna.NativeLibrary
import com.sun.jna.Platform
import com.sun.jna.Pointer
import java.awt.Frame
import java.awt.GraphicsEnvironment
import java.awt.event.WindowEvent
import java.io.File
import kotlin.math.roundToInt
import kotlin.test.*
import ru.aequicor.uikit.gallery.GalleryCatalog
import ru.aequicor.uikit.gallery.WorkbenchScreen
import ru.aequicor.uikit.theme.AuroraTheme
import ru.aequicor.uikit.theme.ThemeMode

class StoryboardMonitorTest {
    @Test
    fun nativeDialogUsesTheOwnersMonitorWithoutMaximizingTheOwner() {
        if (GraphicsEnvironment.isHeadless()) return
        for (device in GraphicsEnvironment.getLocalGraphicsEnvironment().screenDevices) {
            runDesktopComposeUiTest(width = 840, height = 680) {
                val config = device.defaultConfiguration
                val screen = config.bounds
                val owner = runOnUiThread {
                    Frame(config).apply { setBounds(screen.x + 28, screen.y + 46, 840, 680) }
                }
                val initial = owner.bounds
                try {
                    // Both windows stay hidden so this test never covers the developer's desktop.
                    setContent {
                        CompositionLocalProvider(LocalAwtWindow provides owner) {
                            AuroraTheme(ThemeMode.AuroraLight) {
                                WorkbenchScreen(GalleryCatalog.requireById("card"), {})
                            }
                        }
                    }
                    val open = onNodeWithTag("storyboard-expand").assertIsDisplayed()
                    // A hidden native window has no automatic display ticks.
                    mainClock.autoAdvance = false
                    open.performClick()
                    mainClock.advanceTimeBy(64)
                    val dialog = runOnUiThread {
                        val dialog = owner.ownedWindows.filterIsInstance<ComposeDialog>().single()
                        val scale = config.defaultTransform
                        assertFalse(dialog.isShowing)
                        assertTrue(dialog.isUndecorated)
                        assertFalse(dialog.isResizable)
                        assertEquals(0, dialog.background.alpha)
                        assertEquals(screen, dialog.bounds)
                        assertEquals(initial, owner.bounds)
                        dialog.validate()
                        dialog.renderImmediately()
                        val size = dialog.semanticsOwners.first().rootSemanticsNode.size
                        println("Owner $initial, monitor $screen, dialog ${dialog.bounds}, content $size")
                        assertEquals((screen.width * scale.scaleX).roundToInt(), size.width)
                        assertEquals((screen.height * scale.scaleY).roundToInt(), size.height)
                        if (Platform.isMac()) {
                            val nativeWindow = Pointer(dialog.windowHandle)
                            val objc = NativeLibrary.getInstance("objc")
                            val selector = objc.getFunction("sel_registerName").invokePointer(arrayOf("level"))
                            val level = objc.getFunction("objc_msgSend").invokeLong(arrayOf(nativeWindow, selector))
                            val levels = NativeLibrary.getInstance("CoreGraphics").getFunction("CGWindowLevelForKey")
                            val dock = levels.invokeInt(arrayOf(7))
                            val menu = levels.invokeInt(arrayOf(8))
                            File("build/visual-gate/storyboard").apply { mkdirs() }.resolve("level.txt")
                                .writeText("$level $dock $menu")
                            assertTrue(level > dock && level > menu, "NSWindow level $level, Dock $dock, menu $menu")
                        }
                        dialog.dispatchEvent(WindowEvent(dialog, WindowEvent.WINDOW_CLOSING))
                        dialog
                    }
                    mainClock.advanceTimeBy(64)
                    mainClock.autoAdvance = true
                    open.assertIsFocused()
                    runOnUiThread {
                        assertFalse(dialog.isDisplayable)
                        assertEquals(initial, owner.bounds)
                    }
                } finally {
                    runOnUiThread { owner.dispose() }
                }
            }
        }
    }
}
