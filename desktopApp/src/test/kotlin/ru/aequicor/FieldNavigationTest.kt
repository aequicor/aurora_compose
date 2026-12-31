@file:OptIn(androidx.compose.ui.test.ExperimentalTestApi::class)

package ru.aequicor

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asSkiaBitmap
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.*
import androidx.compose.ui.test.v2.runDesktopComposeUiTest
import androidx.compose.ui.unit.dp
import org.jetbrains.skia.EncodedImageFormat
import org.jetbrains.skia.Image
import ru.aequicor.uikit.components.*
import ru.aequicor.uikit.components.text_fields.material_classic.AuroraMaterialTextArea
import ru.aequicor.uikit.components.text_fields.material_classic.AuroraMaterialTextField
import ru.aequicor.uikit.components.text_fields.outlined.AuroraOutlinedTextArea
import ru.aequicor.uikit.components.text_fields.outlined.AuroraOutlinedTextField
import ru.aequicor.uikit.components.text_fields.plain.AuroraPlainTextArea
import ru.aequicor.uikit.components.text_fields.plain.AuroraPlainTextField
import ru.aequicor.uikit.theme.*
import ru.aequicor.uikit.tokens.FieldFocus
import ru.aequicor.uikit.tokens.FieldBorder
import java.io.File
import kotlin.test.*

class FieldNavigationTest {
    private fun DesktopComposeUiTest.save(name: String) {
        val image = Image.makeFromBitmap(captureToImage().asSkiaBitmap())
        File("build/visual-check").apply { mkdirs() }.resolve("navigation-$name.png")
            .writeBytes(image.encodeToData(EncodedImageFormat.PNG)!!.bytes)
    }

    @Test
    fun tabFromMultilineDoesNotInsertText() = runDesktopComposeUiTest(width = 400, height = 480) {
        var value by mutableStateOf("Aurora")
        setContent {
            AuroraTheme(ThemeMode.AuroraLight) {
                Column(Modifier.fillMaxSize().background(Aurora.colors.background).padding(16.dp)) {
                    AuroraOutlinedTextArea(value, { value = it }, "Description")
                    AuroraOutlinedTextField("", {}, "Title")
                }
            }
        }
        val fields = onAllNodes(hasSetTextAction())
        fields[0].performMouseInput { click() }
        fields[0].performKeyInput { pressKey(Key.Tab) }
        save("multiline-tab")
        assertEquals("Aurora", value)
        fields[1].assertIsFocused().performKeyInput { withKeyDown(Key.ShiftLeft) { pressKey(Key.Tab) } }
        fields[0].assertIsFocused()
    }

    @Test
    fun tabRespectsFieldPolicyAfterMouseAndTyping() {
        for (mode in ThemeMode.entries) runDesktopComposeUiTest(width = 400, height = 860) {
            var value by mutableStateOf("")
            setContent {
                AuroraTheme(mode) {
                    Column(Modifier.fillMaxSize().background(Aurora.colors.background).padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        AuroraButton("Start", {}, Modifier.testTag("start"))
                        AuroraOutlinedTextField(value, { value = it }, "Outlined")
                        AuroraPlainTextField(value, { value = it }, "Plain")
                        AuroraMaterialTextField(value, { value = it }, "Material")
                        AuroraOutlinedTextArea(value, { value = it }, "Outlined area")
                        AuroraPlainTextArea(value, { value = it }, "Plain area")
                        AuroraMaterialTextArea(value, { value = it }, "Material area")
                        AuroraOutlinedTextField("", {}, "Disabled", enabled = false)
                        AuroraButton("End", {}, Modifier.testTag("end"))
                    }
                }
            }
            val fields = onAllNodes(hasSetTextAction())
            fun sample(i: Int): List<androidx.compose.ui.graphics.Color> {
                mainClock.advanceTimeBy(360)
                val pixels = fields[i].captureToImage().toPixelMap()
                return listOf(pixels[1, pixels.height / 2], pixels[pixels.width - 18, pixels.height / 2],
                    pixels[pixels.width / 2, pixels.height - 2])
            }
            val idle = List(6) { sample(it) }
            fun checkFocus(i: Int) {
                val actual = sample(i)
                assertEquals(idle[i], actual, "$mode field $i: expected caret only")
            }
            onNodeWithTag("start").performMouseInput { click() }
            onRoot().performKeyInput { pressKey(Key.Tab) }
            for (index in 0..5) {
                val field = fields[index].assertIsFocused()
                checkFocus(index)
                save("$mode-$index-keyboard")
                field.performMouseInput { moveTo(center); press() }
                assertEquals(idle[index], sample(index), "$mode field $index: pointer down")
                field.performMouseInput { release() }
                field.assertIsFocused()
                field.performKeyInput { pressKey(Key.A) }
                field.performTextInput("x")
                assertEquals(idle[index], sample(index), "$mode field $index: typing")
                save("$mode-$index-pointer")
                field.performKeyInput { pressKey(Key.Tab) }
            }
            val end = onNodeWithTag("end").assertIsFocused()
            end.performKeyInput { withKeyDown(Key.ShiftLeft) { pressKey(Key.Tab) } }
            for (i in 5 downTo 0) {
                fields[i].assertIsFocused()
                checkFocus(i)
                fields[i].performKeyInput { withKeyDown(Key.ShiftLeft) { pressKey(Key.Tab) } }
            }
            onNodeWithTag("start").assertIsFocused()
            assertTrue(value.contains("x"))
            assertFalse(value.contains('\t'))
        }
    }

    @Test
    fun filledMaterialFieldOnlyAddsCaretOnTab() {
        for (theme in ThemeMode.entries) runDesktopComposeUiTest(width = 460, height = 280) {
            setContent {
                AuroraTheme(theme) {
                    Column(Modifier.fillMaxSize().background(Aurora.colors.background).padding(20.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)) {
                        AuroraButton("Start", {}, Modifier.testTag("start"))
                        AuroraMaterialTextField("sdssad", {}, "Обязательное поле", Modifier.testTag("required"))
                        AuroraButton("Next", {}, Modifier.testTag("next"))
                    }
                }
            }
            val field = onNode(hasSetTextAction())
            val item = onNodeWithTag("required")
            fun capture(): IntArray {
                val image = item.captureToImage()
                return IntArray(image.width * image.height).also { image.readPixels(it) }
            }
            val idle = capture()
            val width = item.fetchSemanticsNode().boundsInRoot.width.toInt()
            for ((button, backwards) in listOf("start" to false, "next" to true)) {
                onNodeWithTag(button).performMouseInput { click() }
                onRoot().performKeyInput {
                    if (backwards) withKeyDown(Key.ShiftLeft) { pressKey(Key.Tab) } else pressKey(Key.Tab)
                }
                field.assertIsFocused()
                for (delay in listOf(80L, 220L)) {
                    mainClock.advanceTimeBy(delay)
                    val focused = capture()
                    val changed = idle.indices.filter { focused[it] != idle[it] }
                    save("material-$theme-$button-$delay")
                    if (delay == 80L) assertTrue(changed.isNotEmpty(), "Expected a visible caret")
                    assertTrue(changed.size <= 72 && changed.map { it % width }.distinct().size <= 3,
                        "$theme $button: ${changed.size} pixels changed on keyboard focus")
                    assertTrue(changed.none { it / width < 23 || it / width >= 54 }, "Label or underline changed")
                }
            }
        }
    }

    @Test
    fun caretOnlyPreservesSurfaceLabelAndErrors() = runDesktopComposeUiTest(width = 400, height = 720) {
        setContent {
            AuroraTheme(ThemeMode.AuroraLight) {
                Column(Modifier.fillMaxSize().background(Aurora.colors.background).padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    AuroraButton("Start", {}, Modifier.testTag("start"))
                    AuroraOutlinedTextField("", {}, "Title", Modifier.testTag("item0"),
                        errorText = "Required", focusIndicator = FieldFocus.CaretOnly)
                    AuroraMaterialTextArea("", {}, "Notes", Modifier.testTag("item1"),
                        focusIndicator = FieldFocus.CaretOnly)
                    AuroraPlainTextField("", {}, "Name", Modifier.testTag("item2"))
                    AuroraButton("End", {}, Modifier.testTag("end"))
                }
            }
        }
        val fields = onAllNodes(hasSetTextAction())
        fun pixels(i: Int): IntArray {
            mainClock.advanceTimeBy(96)
            val image = onNodeWithTag("item$i").captureToImage()
            return IntArray(image.width * image.height).also { image.readPixels(it) }
        }
        val idle = List(3) { pixels(it) }
        onNodeWithTag("start").requestFocus()
        for (i in 0..2) {
            onRoot().performKeyInput { pressKey(Key.Tab) }
            fields[i].assertIsFocused()
            val focused = pixels(i)
            val width = onNodeWithTag("item$i").fetchSemanticsNode().boundsInRoot.width.toInt()
            val changes = focused.indices.filter { focused[it] != idle[i][it] }
            save("caret-only-$i")
            assertTrue(changes.size in 1..72, "Field $i changed ${changes.size} pixels")
            assertTrue(changes.map { it % width }.distinct().size <= 3, "Changes outside the caret on field $i")
        }
        onNodeWithText("Required").assertIsDisplayed()
        onRoot().performKeyInput { pressKey(Key.Tab) }
        onNodeWithTag("end").assertIsFocused()
    }

    @Test
    fun clickFillIsOptInAndDoesNotChangeTheOutline() = runDesktopComposeUiTest(width = 380, height = 250) {
        setContent {
            AuroraTheme(ThemeMode.AuroraLight) {
                Column(Modifier.fillMaxSize().background(Aurora.colors.background).padding(16.dp)) {
                    AuroraPlainTextField("", {}, "Name", border = FieldBorder.Outline,
                        focusIndicator = FieldFocus.ClickFill)
                    AuroraButton("Next", {})
                }
            }
        }
        val field = onNode(hasSetTextAction())
        fun surface() = field.captureToImage().toPixelMap().let {
            listOf(it[0, it.height / 2], it[1, it.height / 2], it[it.width - 20, it.height / 2])
        }
        val idle = surface()
        field.performMouseInput { click() }
        field.assertIsFocused()
        val pointer = surface()
        assertEquals(idle.first(), pointer.first())
        assertEquals(pointer[1], pointer[2])
        assertNotEquals(idle.last(), pointer.last())
        field.performKeyInput { pressKey(Key.Tab) }
        onNodeWithText("Next").assertIsFocused()
        assertEquals(idle, surface())
        onNodeWithText("Next").performKeyInput { withKeyDown(Key.ShiftLeft) { pressKey(Key.Tab) } }
        field.assertIsFocused()
        assertEquals(idle, surface(), "Pointer fill must not apply to Shift+Tab")
    }
}
