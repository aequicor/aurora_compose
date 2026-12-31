@file:OptIn(androidx.compose.ui.test.ExperimentalTestApi::class)

package ru.aequicor.chat

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.asSkiaBitmap
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.*
import androidx.compose.ui.test.v2.runDesktopComposeUiTest
import androidx.compose.ui.unit.Density
import java.io.File
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import org.jetbrains.skia.Image
import ru.aequicor.uikit.gallery.GalleryCatalog
import ru.aequicor.uikit.theme.*

/** The shadow must only be visible outside an island. Scan across the text and graphics layer
 * boundaries on Skia, including a 2x desktop backing store and the normal 100% density. */
class FloatingIslandsTest {
    @Test fun glassSurfacesInBothPalettes() {
        val pass = System.getenv("AURORA_CHAT_CAPTURE")
        val out = File("build/visual-gate/agent-chat/islands").apply { mkdirs() }
        val failures = mutableListOf<String>()
        for (scale in 1..2) for (palette in AuroraPalette.entries) for (mode in ThemeMode.entries) {
            val color = if (palette == AuroraPalette.Classic) "classic" else "mono"
            val name = "$color-${if (mode.isDark) "dark" else "light"}-$scale"
            runDesktopComposeUiTest(width = 880 * scale, height = 640 * scale) {
                val example = GalleryCatalog.requireById("agent-chat")

                setContent {
                    CompositionLocalProvider(LocalDensity provides Density(scale.toFloat(), 1f)) {
                        AuroraTheme(mode, palette = palette) {
                            example.content()
                        }
                    }
                }
                val settings = onNodeWithTag("chat-settings")
                val field = onNodeWithTag("chat-input")
                val formatter = onNodeWithTag("chat-format")
                val composer = onNodeWithTag("chat-composer")
                val anchor = onNodeWithTag("agent-chat")
                fun settle() {
                    mainClock.advanceTimeBy(690)
                    waitForIdle()
                }
                fun capture(phase: String, hover: Boolean = false, popup: Boolean = false) {
                    settle()
                    val bitmap = captureToImage()
                    val stages = listOf("agent-chat", "chat-settings", "chat-composer",
                        "chat-attach", "chat-input", "chat-send", "message-question", "message-result") +
                        if (popup) listOf("chat-format", "chat-action-menu") else emptyList()
                    if (pass != null) {
                        val filename = "pass-$pass-$name-$phase"
                        Image.makeFromBitmap(bitmap.asSkiaBitmap()).use { image ->
                            checkNotNull(image.encodeToData()).use { out.resolve("$filename.png").writeBytes(it.bytes) }
                        }
                        out.resolve("$filename.tsv").writeText(stages.joinToString("\n") { tag ->
                            val node = onNodeWithTag(tag).fetchSemanticsNode()
                            val b = node.boundsInWindow
                            listOf(tag, b.left, b.top, b.right, b.bottom).joinToString("\t")
                        } + "\n")
                    }
                    // Ignore intended menu occlusion and hover feedback. Probe the entire empty
                    // right half of the text field, not a single sample from the middle of a band.
                    if (popup) return
                    val pixels = bitmap.toPixelMap()
                    val panel = composer.fetchSemanticsNode().boundsInRoot
                    val top = settings.fetchSemanticsNode().boundsInRoot
                    val edit = field.fetchSemanticsNode().boundsInRoot
                    formatter.assertDoesNotExist()
                    assertTrue(edit.left > panel.left && edit.right < panel.right)
                    for (part in listOf("settings", "composer")) {
                        if (hover && part == "settings") continue
                        val rect = if (part == "settings") top else panel
                        val xs = if (part == "composer") edit.center.x.toInt() until edit.right.toInt() - scale
                            else rect.left.toInt() + 9 * scale until rect.right.toInt() - 9 * scale
                        val ys = rect.top.toInt() + 2 * scale until rect.bottom.toInt() - 2 * scale
                        var invalid = 0
                        for (y in ys) for (x in xs) {
                            if (part != "composer" && y >= rect.top + 6 * scale && y < rect.bottom - 6 * scale) continue
                            // Both glass surfaces transmit color without sharp edges.
                            val color = pixels[x, y]
                            val adjacent = pixels[x + 1, y]
                            if (maxOf(kotlin.math.abs(color.red - adjacent.red),
                                    kotlin.math.abs(color.green - adjacent.green),
                                    kotlin.math.abs(color.blue - adjacent.blue)) > .025f) invalid++
                        }
                        if (invalid > 0) failures += "$name $phase $part ($invalid)"
                    }
                }
                settle()
                anchor.performMouseInput { moveTo(Offset(width - 2f, height / 2f)) }
                capture("open")
                settings.performMouseInput { moveTo(center) }
                capture("hover", hover = true)
                field.performClick().performTextReplacement("Aurora")
                field.performTextInputSelection(androidx.compose.ui.text.TextRange(0, 6))
                formatter.assertIsDisplayed()
                formatter.performMouseInput { moveTo(center); click() }
                onNodeWithTag("chat-action-menu").assertIsDisplayed()
                capture("share", popup = true)
                onNodeWithTag("chat-action-menu").performKeyInput { pressKey(Key.Escape) }
                anchor.performMouseInput { moveTo(Offset(width - 2f, height / 2f)) }
                field.performClick().performTextReplacement("**Aurora**")
                field.performKeyInput { pressKey(Key.Tab); keyDown(Key.ShiftLeft); pressKey(Key.Tab); keyUp(Key.ShiftLeft) }
                field.assertIsFocused()
                capture("filled")
                assertEquals(32 * scale, settings.fetchSemanticsNode().size.height)
                assertEquals(50 * scale, composer.fetchSemanticsNode().size.height)
                assertEquals(panelBottom(composer) - 9 * scale, panelBottom(onNodeWithTag("chat-send")))
                assertEquals(panelBottom(onNodeWithTag("prompt-field")), panelBottom(onNodeWithTag("chat-send")))
            }
        }
        assertTrue(failures.isEmpty(), failures.joinToString("\n"))
    }

    private fun panelBottom(node: SemanticsNodeInteraction) = node.fetchSemanticsNode().boundsInRoot.bottom
}
