@file:OptIn(androidx.compose.ui.test.ExperimentalTestApi::class)

package ru.aequicor

import androidx.compose.foundation.background
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asSkiaBitmap
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.*
import androidx.compose.ui.test.v2.runDesktopComposeUiTest
import androidx.compose.ui.unit.*
import org.jetbrains.skia.Image
import java.io.File
import ru.aequicor.uikit.gallery.TextFieldsShowcase
import ru.aequicor.uikit.theme.*
import kotlin.test.*

class TextFieldsShowcaseTest {
    private val output = File("build/visual-gate/fields").apply { mkdirs() }

    private fun DesktopComposeUiTest.capture(filename: String) {
        waitForIdle()
        output.resolve("$filename.png").writeBytes(Image.makeFromBitmap(captureToImage().asSkiaBitmap()).encodeToData()!!.bytes)
    }

    @Test
    fun narrowLayoutKeepsAllActionsReachable() = runDesktopComposeUiTest(width = 320, height = 800) {
        setContent {
            AuroraTheme(ThemeMode.AuroraDark) {
                Column(Modifier.fillMaxSize().background(Aurora.colors.background)
                    .verticalScroll(rememberScrollState()).padding(12.dp)) {
                    TextFieldsShowcase()
                }
            }
        }
        capture("phone-start")
        for (i in 0..7) onNodeWithTag("field-example-$i").performScrollTo().assertIsDisplayed()
        capture("phone-end")
        onNodeWithContentDescription("Добавить тег").assertIsDisplayed()
    }

    @Test
    fun reference() {
        val pass = generateSequence(1) { it + 1 }.first { !output.resolve("pass-$it-open.png").exists() }
        for (scale in listOf(2, 1)) runDesktopComposeUiTest(width = 760 * scale, height = 676 * scale) {
            val prefix = if (scale == 2) "pass-$pass" else "pass-$pass-1x"
            setContent {
                CompositionLocalProvider(LocalDensity provides Density(scale.toFloat(), 1f)) {
                    AuroraTheme(ThemeMode.AuroraLight) {
                        Box(Modifier.fillMaxSize().background(Aurora.colors.background)) {
                            TextFieldsShowcase(Modifier.offset { IntOffset(25 * scale / 2, 27 * scale / 2) }.width(724.dp))
                        }
                    }
                }
            }
            mainClock.advanceTimeBy(600)
            onNodeWithTag("field-showcase").performMouseInput { moveTo(androidx.compose.ui.geometry.Offset(6f, 6f)) }
            capture("$prefix-open")
            onNodeWithText("Проектов не найдено").assertIsDisplayed().performMouseInput { moveTo(center) }
            mainClock.advanceTimeBy(400)
            capture("$prefix-share")
        }
        runDesktopComposeUiTest(width = 1520, height = 1352) {
            setContent {
                AuroraTheme(ThemeMode.AuroraLight) {
                    Box(Modifier.fillMaxSize().background(Aurora.colors.background)) {
                        TextFieldsShowcase(Modifier.padding(start = 189.dp, top = 80.dp))
                    }
                }
            }
            mainClock.advanceTimeBy(600)
            for (state in listOf("open", "share")) {
                if (state == "share") onNodeWithText("Проектов не найдено").performMouseInput { moveTo(center) }
                mainClock.advanceTimeBy(400)
                val file = "pass-$pass-dom-$state"
                capture(file)
                measure(file)
            }
        }
    }

    private fun DesktopComposeUiTest.measure(file: String) {
        val rows = mutableListOf<String>()
        fun add(id: String, layout: SemanticsNodeInteraction, text: SemanticsNodeInteraction? = null) {
            val bounds = layout.fetchSemanticsNode().boundsInRoot
            var row = listOf(id, bounds.left, bounds.top, bounds.right, bounds.bottom).joinToString("\t")
            if (text != null) {
                val results = mutableListOf<TextLayoutResult>()
                text.performSemanticsAction(SemanticsActions.GetTextLayoutResult) { check(it(results)) }
                val style = results.first().layoutInput.style
                row += "\t" + listOf(style.fontSize.value, style.lineHeight.value, style.fontWeight?.weight ?: 400).joinToString("\t")
            }
            rows.add(row)
        }
        val labels = listOf("Название проекта", "Город", "Электронная почта", "Должность", "",
            "Адрес сайта", "Демо-пароль", "Навыки")
        for (i in labels.indices) {
            val inCell = hasAnyAncestor(hasTestTag("field-example-$i"))
            val editor = onNode(hasSetTextAction() and inCell)
            add("box$i", if (i == 7) onNodeWithTag("tags-container", true) else editor)
            add("input$i", onNode(hasTestTag("field-content") and inCell, true), editor)
            if (i != 4) {
                val label = onNodeWithText(labels[i], useUnmergedTree = true)
                add("label$i", label, label)
            }
        }
        add("button1", onNodeWithContentDescription("Очистить"))
        add("button6", onNodeWithContentDescription("Показать пароль"))
        add("button7", onNodeWithContentDescription("Добавить тег"))
        add("results", onNodeWithTag("field-results"))
        output.resolve("$file.tsv").writeText(rows.joinToString("\n"))
    }
}
