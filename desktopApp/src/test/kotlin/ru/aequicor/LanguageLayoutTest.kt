@file:OptIn(androidx.compose.ui.test.ExperimentalTestApi::class)

package ru.aequicor

import androidx.compose.runtime.*
import androidx.compose.ui.graphics.asSkiaBitmap
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.*
import androidx.compose.ui.test.v2.runDesktopComposeUiTest
import androidx.compose.ui.text.TextLayoutResult
import org.jetbrains.skia.Image
import ru.aequicor.uikit.gallery.*
import ru.aequicor.uikit.tokens.AuroraStrings
import ru.aequicor.uikit.tokens.GalleryLanguage
import java.io.File
import kotlin.math.abs
import kotlin.test.*

class LanguageLayoutTest {
    private val output = File("build/visual-check/languages").apply { mkdirs() }
    private val problems = linkedSetOf<String>()
    private val textNodes = SemanticsMatcher.keyIsDefined(SemanticsActions.GetTextLayoutResult)

    private fun DesktopComposeUiTest.checkText(case: String) {
        val nodes = onAllNodes(textNodes, useUnmergedTree = true).fetchSemanticsNodes()
        runOnUiThread {
            for (node in nodes) {
                val layouts = mutableListOf<TextLayoutResult>()
                check(node.config[SemanticsActions.GetTextLayoutResult].action?.invoke(layouts) == true)
                for (layout in layouts) {
                    val text = layout.layoutInput.text.text
                    if (text.isBlank()) continue
                    // Skia's fractional advances can exceed the rounded box by less than a pixel.
                    val cut = layout.multiParagraph.didExceedMaxLines || (0 until layout.lineCount).any {
                        layout.isLineEllipsized(it) || layout.getLineRight(it) - layout.getLineLeft(it) > layout.size.width + 1f ||
                            layout.getLineLeft(it) < -1f || layout.getLineBottom(it) > layout.size.height + 1f
                    }
                    if (cut) problems.add("$case\t${layout.size}\t${text.replace('\n',' ').take(100)}")
                }
            }
        }
    }

    private fun DesktopComposeUiTest.snapshot(name: String) {
        output.resolve("$name.png").writeBytes(Image.makeFromBitmap(captureToImage().asSkiaBitmap()).encodeToData()!!.bytes)
    }

    @Test
    fun languageRuleIsReadableInEverySupportedLanguage() {
        for (width in listOf(320, 1280)) runDesktopComposeUiTest(width = width, height = 990) {
            val compact = width == 320
            setContent { TestGallery() }
            if (compact) onNodeWithContentDescription("Open menu").performClick()
            onNodeWithTag("section-Design").onChildAt(0).performScrollTo().performClick()
            onNodeWithTag("catalog-Design").performScrollToNode(hasTestTag("catalog-card-spacing"))
            onNodeWithTag("catalog-card-spacing").performClick()
            if (compact) onNodeWithContentDescription("Dark theme").performClick()
            for (language in GalleryLanguage.entries) {
                if (compact) onNodeWithTag("language-menu").performClick()
                val target = if (compact) onNodeWithText(language.nativeName) else onNodeWithContentDescription(language.nativeName)
                target.performClick()
                onNodeWithText(AuroraStrings.LanguageCheckDescription.resolve(language)).performScrollTo().assertIsDisplayed()
                onNodeWithText(AuroraStrings.LanguageCheckTitle.resolve(language)).assertIsDisplayed()
                val case = "spacing-$width-${language.code}"
                checkText(case)
                snapshot(case)
            }
        }
        assertTrue(problems.isEmpty(), problems.joinToString("\n"))
    }

    @Test
    fun switchLanguagesOnComponentPages() {
        val metrics = output.resolve("switches.tsv")
        metrics.writeText("")
        for (width in listOf(320, 1280)) runDesktopComposeUiTest(width = width, height = 990) {
            val compact = width == 320
            var page by mutableStateOf("")
            setContent { key(page) { TestGallery() } }
            for (entry in GalleryCatalog.bySection(GallerySection.Components)) {
                runOnUiThread { page = entry.id }
                if (compact) onNodeWithContentDescription("Open menu").performClick()
                onNodeWithTag("section-Components").onChildAt(0).performScrollTo().performClick()
                // A title can also occur in the sidebar or in a live preview. Scroll to the title inside its group.
                onNodeWithTag("catalog-Components").performScrollToNode(hasTestTag("catalog-card-${entry.id}"))
                onNodeWithTag("catalog-card-${entry.id}").assertIsDisplayed().assertHasClickAction().performClick()
                val title = onNodeWithTag("toolbar-title")
                title.assertIsDisplayed().assertTextEquals(entry.toolbarTitle.en)
                if (compact) onNodeWithContentDescription("Dark theme").performClick()
                val selector = onNodeWithTag("preview-state")
                val live = onNodeWithTag("live-preview")
                val footer = onNodeWithTag("preview-size")
                if (page == "card") {
                    selector.performClick()
                    onNodeWithText(AuroraStrings.Expanded.en).performClick()
                }
                for (language in GalleryLanguage.entries) {
                    val case = "$page-$width-${language.code}"
                    val samples = mutableListOf<Map<String, Int>>()
                    fun measure(phase: String) {
                        val control = selector.fetchSemanticsNode().boundsInRoot
                        val stage = live.fetchSemanticsNode().boundsInRoot
                        val caption = footer.fetchSemanticsNode()
                        val action = onAllNodesWithTag("storyboard-expand").fetchSemanticsNodes().singleOrNull()
                        val content = onNodeWithTag("preview-content").fetchSemanticsNode().size
                        val frame = linkedMapOf(
                            "selectorX" to control.left.toInt(),
                            "selectorY" to control.top.toInt(),
                            "selectorW" to control.width.toInt(),
                            "liveY" to stage.top.toInt(),
                            "footerGap" to (caption.boundsInRoot.top - stage.bottom).toInt(),
                            "animationW" to (action?.size?.width ?: 0),
                            "resetW" to onNodeWithTag("preview-reset").fetchSemanticsNode().size.width,
                            "titleH" to title.fetchSemanticsNode().size.height,
                            "footerH" to caption.size.height,
                            "contentW" to content.width,
                            "contentH" to content.height,
                            "liveH" to stage.height.toInt(),
                        )
                        samples += frame
                        if (metrics.length() == 0L) metrics.appendText("case\tphase\t" + frame.keys.joinToString("\t") + "\n")
                        metrics.appendText("$case\t$phase\t" + frame.values.joinToString("\t") + "\n")
                    }
                    measure("initial")
                    if (compact) onNodeWithTag("language-menu").performClick()
                    val target = if (compact) onNodeWithText(language.nativeName) else onNodeWithContentDescription(language.nativeName)
                    target.assertIsDisplayed()
                    mainClock.autoAdvance = false
                    target.performClick()
                    var elapsed = 0
                    for (ms in listOf(32, 112, 208)) {
                        mainClock.advanceTimeBy((ms - elapsed).toLong())
                        measure(ms.toString())
                        elapsed = ms
                    }
                    mainClock.autoAdvance = true
                    waitForIdle()
                    measure("settled")
                    for (key in samples.first().keys) {
                        val values = samples.map { it.getValue(key) }
                        val canWrap = key == "liveH" || key == "contentH"
                        val delta = abs(values.first() - values.last())
                        val jumped = delta > 3 && abs(values[1] - values.first()) >= delta * .8f
                        if ((!canWrap && values.distinct().size > 1) || jumped) {
                            problems.add("$case\t$key\t$values")
                        }
                    }
                    title.assertTextEquals(entry.toolbarTitle.resolve(language))
                    checkText(case)
                    if (page in listOf("dropdown-menu", "animated-collapsing-items", "material-text-area",
                            "outlined-text-area", "underlined-text-area", "card", "button")) snapshot(case)
                    selector.performClick()
                    checkText("$case-picker")
                    selector.performClick()
                    if (page == "dropdown-menu") {
                        val trigger = onNodeWithTag("menu-trigger").assertTextEquals(AuroraStrings.Options.resolve(language))
                        trigger.performClick()
                        checkText("$case-open")
                        snapshot("$case-open")
                        trigger.performClick()
                    }
                }
            }
        }
        output.resolve("clipping.tsv").writeText(problems.joinToString("\n"))
        assertTrue(problems.isEmpty(), problems.take(10).joinToString("\n"))
    }
}
