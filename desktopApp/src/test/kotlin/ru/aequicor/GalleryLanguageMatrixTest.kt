@file:OptIn(androidx.compose.ui.test.ExperimentalTestApi::class)

package ru.aequicor

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asSkiaBitmap
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.*
import androidx.compose.ui.test.v2.runDesktopComposeUiTest
import androidx.compose.ui.text.TextLayoutResult
import org.jetbrains.skia.Image
import ru.aequicor.chat.scenario
import ru.aequicor.uikit.gallery.*
import ru.aequicor.uikit.theme.*
import ru.aequicor.uikit.tokens.*
import java.io.File
import kotlin.test.*

/** Change the locale of an already mounted example. Do not recreate its composition per language. */
class GalleryLanguageMatrixTest {
    private val output = File("build/visual-check/language-matrix").apply { mkdirs() }
    private val issues = linkedSetOf<String>()
    private val isText = SemanticsMatcher.keyIsDefined(SemanticsActions.GetTextLayoutResult)

    private fun DesktopComposeUiTest.inspect(label: String): Int {
        val nodes = onAllNodes(isText, useUnmergedTree = true).fetchSemanticsNodes()
        runOnUiThread {
            for (node in nodes) {
                val lines = mutableListOf<TextLayoutResult>()
                val read = node.config[SemanticsActions.GetTextLayoutResult].action?.invoke(lines)
                if (read == false) issues += "$label\ttext unavailable"
                for (result in lines) {
                    val text = result.layoutInput.text.text
                    if (text.isBlank()) continue
                    val bad = result.multiParagraph.didExceedMaxLines || (0 until result.lineCount).any { line ->
                        result.isLineEllipsized(line) || result.getLineLeft(line) < -1f ||
                            result.getLineRight(line) - result.getLineLeft(line) > result.size.width + 1 ||
                            result.getLineBottom(line) > result.size.height + 1
                    }
                    if (bad) issues += "$label\t${result.size}\t${text.replace('\n', ' ').take(90)}"
                }
            }
        }
        return nodes.size
    }

    private fun DesktopComposeUiTest.capture(name: String) {
        Image.makeFromBitmap(captureToImage().asSkiaBitmap()).use { image ->
            checkNotNull(image.encodeToData()).use { File(output, "$name.png").writeBytes(it.bytes) }
        }
    }

    @Test fun streamStaysReadableInAllThreeStates() {
        val log = output.resolve("stream-states.tsv").apply { writeText("case\ttextLayouts\n") }
        val failures = output.resolve("stream-issues.tsv").apply { writeText("") }
        val entry = GalleryCatalog.requireById("streaming-text")
        val states = listOf(AuroraStrings.StreamingTextWorking, AuroraStrings.Expanded, AuroraStrings.Collapsed)
        for (width in listOf(320, 1280)) for (palette in AuroraPalette.entries) {
            runDesktopComposeUiTest(width, 1080) {
                var language by mutableStateOf(GalleryLanguage.Default)
                var mode by mutableStateOf(ThemeMode.AuroraLight)
                setContent {
                    CompositionLocalProvider(LocalGalleryLanguage provides language) {
                        AuroraTheme(mode, palette = palette) {
                            Box(Modifier.fillMaxSize().background(Aurora.colors.background)) {
                                WorkbenchScreen(entry, {}, compact = width == 320)
                            }
                        }
                    }
                }
                val selector = onNodeWithTag("preview-state")
                val origin = selector.fetchSemanticsNode().boundsInRoot
                for (theme in ThemeMode.entries) {
                    runOnIdle { mode = theme }
                    for (index in listOf(1, 2, 0)) {
                        selector.performClick()
                        waitForIdle()
                        mainClock.autoAdvance = false
                        onNodeWithTag("preview-state-option-$index").performClick()
                        mainClock.advanceTimeBy(450)
                        val locales = GalleryLanguage.entries.sortedBy { states[index].resolve(it).length }
                        for (locale in listOf(locales.first(), locales.last(), locales.first()) + locales.drop(1).dropLast(1)) {
                            runOnUiThread { language = locale }
                            mainClock.advanceTimeBy(380)
                            waitForIdle()
                            val key = "stream-$width-$palette-$mode-$index-${locale.code}"
                            selector.assertTextEquals(states[index].resolve(locale))
                            assertEquals(origin, selector.fetchSemanticsNode().boundsInRoot, key)
                            if (index == 0) onNodeWithTag("stream-status", useUnmergedTree = true).assertIsDisplayed()
                            val count = inspect(key)
                            log.appendText("$key\t$count\n")
                            if (locale == GalleryLanguage.Russian) capture(key)
                        }
                        mainClock.autoAdvance = true
                        failures.writeText(issues.joinToString("\n"))
                    }
                }
            }
        }
        assertTrue(issues.isEmpty(), issues.take(12).joinToString("\n"))
    }

    @Test fun switchLanguagesInEveryChatScenario() {
        val log = output.resolve("chat-states.tsv")
        val issuesLog = output.resolve("chat-issues.tsv")
        log.writeText("case\ttextLayouts\n")
        issuesLog.writeText("")
        val entry = GalleryCatalog.requireById("agent-chat")
        for (width in listOf(320, 1280)) for (palette in AuroraPalette.entries) {
            runDesktopComposeUiTest(width = width, height = 740) {
                var mode by mutableStateOf(ThemeMode.AuroraLight)
                var language by mutableStateOf(GalleryLanguage.Default)
                setContent {
                    CompositionLocalProvider(LocalGalleryLanguage provides language) {
                        AuroraTheme(mode, palette = palette) { entry.content() }
                    }
                }
                waitForIdle()
                val control = onNodeWithTag("preview-state")
                val origin = control.fetchSemanticsNode().boundsInRoot
                control.performClick()
                val count = onAllNodes(SemanticsMatcher("preview-state-option") { node ->
                    node.config.getOrElse(androidx.compose.ui.semantics.SemanticsProperties.TestTag) { "" }
                        .startsWith("preview-state-option-")
                }).fetchSemanticsNodes().size
                assertTrue(count >= 20)
                for (locale in GalleryLanguage.entries) {
                    runOnIdle { language = locale }
                    waitForIdle()
                    inspect("menu-$width-$palette-${locale.code}")
                }
                control.performClick()
                for (index in 0 until count) {
                    if (index > 0) scenario(index)
                    for (theme in ThemeMode.entries) {
                        runOnIdle { mode = theme }
                        val group = "chat-$index-$width-$palette-$theme"
                        val before = issues.size
                        for (locale in GalleryLanguage.entries) {
                            runOnIdle { language = locale }
                            waitForIdle()
                            val label = "$group-${locale.code}"
                            val countText = inspect(label)
                            if (control.fetchSemanticsNode().boundsInRoot != origin) issues += "$label\tselector moved"
                            log.appendText("$label\t$countText\n")
                        }
                        if (issues.size > before) capture("problem-$group")
                        issuesLog.writeText(issues.joinToString("\n"))
                    }
                }
            }
        }
        assertTrue(issues.isEmpty(), issues.take(20).joinToString("\n"))
    }

    @Test fun languageChangesWhileThumbnailsAreHoveredAndOverlaysAreOpen() {
        val log = output.resolve("overlays.tsv").apply { writeText("case\ttextLayouts\n") }
        val failures = output.resolve("overlay-issues.tsv").apply { writeText("") }
        val entries = GalleryCatalog.components
        for (width in listOf(320, 1280)) for (palette in AuroraPalette.entries) for (mode in ThemeMode.entries) {
            runDesktopComposeUiTest(width, 1024) {
                var current by mutableStateOf(entries.first())
                var card by mutableStateOf(true)
                var language by mutableStateOf(GalleryLanguage.Default)
                setContent {
                    CompositionLocalProvider(LocalGalleryLanguage provides language) {
                        AuroraTheme(mode, palette = palette) {
                            key(current.id, card) {
                                if (card) ComponentCard(current, {})
                                else WorkbenchScreen(current, {}, compact = width == 320)
                            }
                        }
                    }
                }
                fun exists(tag: String) = onAllNodesWithTag(tag).fetchSemanticsNodes().isNotEmpty()
                fun open(tag: String) {
                    val control = onAllNodesWithTag(tag).onFirst()
                    if (control.fetchSemanticsNode().config.contains(SemanticsActions.OnClick)) {
                        control.performSemanticsAction(SemanticsActions.OnClick)
                    } else control.performClick()
                    waitForIdle()
                }
                fun exercise(part: String) {
                    val label = "${current.id}-$width-$palette-$mode-$part"
                    val locales = GalleryLanguage.entries.sortedBy { current.page.title.resolve(it).length }
                    val start = issues.size
                    for (locale in listOf(locales.first(), locales.last(), locales.first()) + locales.drop(1).dropLast(1)) {
                        runOnIdle { language = locale }
                        waitForIdle()
                        val name = "$label-${locale.code}"
                        val count = inspect(name)
                        log.appendText("$name\t$count\n")
                    }
                    if (current.id == "agent-chat" || issues.size != start) capture(label)
                    failures.writeText(issues.joinToString("\n"))
                }
                for (entry in entries) {
                    runOnIdle { current = entry; card = true }
                    waitForIdle()
                    val preview = onNodeWithTag("preview-${entry.id}")
                    preview.performMouseInput { moveTo(center) }
                    mainClock.advanceTimeBy(700)
                    exercise("hover")
                    preview.performMouseInput { exit() }
                    runOnIdle { card = false }
                    waitForIdle()
                    if (exists("preview-state")) {
                        open("preview-state")
                        onNodeWithTag("preview-state-option-0").assertExists()
                        exercise("menu")
                        open("preview-state-option-0")
                    }
                    if (exists("preview-zoom")) {
                        open("preview-zoom")
                        open("preview-zoom-2")
                        exercise("zoom")
                        open("preview-zoom-close")
                    }
                    if (exists("storyboard-expand")) {
                        open("storyboard-expand")
                        onNodeWithTag("storyboard-overlay").assertExists()
                        waitUntil(timeoutMillis = 10_000) { exists("motion-player") }
                        if (entry.page.stage == Stage.Screen) {
                            val frame = onNodeWithTag("live-preview").fetchSemanticsNode().size
                            assertTrue(frame.height > 0 && frame.width > 0, "Missing live preview for ${entry.id}")
                        }
                        exercise("motion")
                        open("storyboard-close")
                    }
                    if (entry.page.stage == Stage.Screen) {
                        onNodeWithText(AuroraStrings.ExpandScreen.resolve(language)).performClick()
                        onNodeWithText(AuroraStrings.BackToDocs.resolve(language)).assertExists()
                        exercise("expanded")
                    }
                }
            }
        }
        assertTrue(issues.isEmpty(), issues.take(22).joinToString("\n"))
    }

    @Test fun openPagesAndLivePreviewsInBothPalettes() {
        val log = output.resolve("cases.tsv")
        val failures = output.resolve("clipping.tsv")
        log.writeText("case\ttextLayouts\n")
        failures.writeText("")
        val entries = GalleryCatalog.components
        for (width in listOf(320, 1280)) {
            for (palette in AuroraPalette.entries) for (mode in ThemeMode.entries) {
                runDesktopComposeUiTest(width = width, height = 1000) {
                    var current by mutableStateOf(entries.first())
                    var thumbnail by mutableStateOf(false)
                    var language by mutableStateOf(GalleryLanguage.Default)
                    setContent {
                        CompositionLocalProvider(LocalGalleryLanguage provides language) {
                            AuroraTheme(mode, palette = palette) {
                                Box(Modifier.fillMaxSize().background(Aurora.colors.background)) {
                                    key(current.id, thumbnail) {
                                        if (thumbnail) ComponentCard(current, {})
                                        else WorkbenchScreen(current, {}, compact = width == 320)
                                    }
                                }
                            }
                        }
                    }
                    for (entry in entries) for (preview in listOf(false, true)) {
                        runOnIdle { current = entry; thumbnail = preview }
                        waitForIdle()
                        val selector = onAllNodesWithTag("preview-state").fetchSemanticsNodes().singleOrNull()?.boundsInRoot
                        val tag = "${entry.id}-$width-$palette-$mode-" + if (preview) "card" else "page"
                        val langs = GalleryLanguage.entries.sortedBy { entry.page.title.resolve(it).length }
                        val order = listOf(langs.first(), langs.last(), langs.first()) + langs.drop(1).dropLast(1)
                        val before = issues.size
                        for (locale in order) {
                            runOnIdle { language = locale }
                            waitForIdle()
                            val label = "$tag-${locale.code}"
                            if (selector != null) {
                                val frame = onNodeWithTag("preview-state").fetchSemanticsNode().boundsInRoot
                                if (selector != frame) issues += "$label\tselector moved $selector → $frame"
                            }
                            val count = inspect(label)
                            log.appendText("$label\t$count\n")
                            if (entry.id == "agent-chat" && locale == GalleryLanguage.Russian) capture(label)
                        }
                        if (issues.size > before) capture("problem-$tag")
                        failures.writeText(issues.joinToString("\n"))
                    }
                }
            }
        }
        assertEquals(8 * entries.size * 2 * (GalleryLanguage.entries.size + 1), log.readLines().size - 1)
        assertTrue(issues.isEmpty(), issues.take(24).joinToString("\n"))
    }
    @Test fun aiChatPartsKeepTheirStateWhenChangingLanguage() {
        val log = output.resolve("ai-states.tsv").apply { writeText("case\ttextLayouts\n") }
        val failures = output.resolve("ai-issues.tsv").apply { writeText("") }
        val entries = GalleryCatalog.components.filter {
            it.page.group?.path?.firstOrNull()?.id == "ai-chat" && it.id != "streaming-text"
        }
        assertTrue(entries.isNotEmpty())
        val option = SemanticsMatcher("preview option") { node ->
            node.config.getOrElse(androidx.compose.ui.semantics.SemanticsProperties.TestTag) { "" }
                .startsWith("preview-state-option-")
        }
        for (width in listOf(320, 1280)) for (palette in AuroraPalette.entries) {
            runDesktopComposeUiTest(width, 1050) {
                var current by mutableStateOf(entries.first())
                var language by mutableStateOf(GalleryLanguage.Default)
                var theme by mutableStateOf(ThemeMode.AuroraLight)
                setContent {
                    CompositionLocalProvider(LocalGalleryLanguage provides language) {
                        AuroraTheme(theme, palette = palette) {
                            Box(Modifier.fillMaxSize().background(Aurora.colors.background)) {
                                key(current.id) { current.content() }
                            }
                        }
                    }
                }
                for (entry in entries) {
                    runOnIdle { current = entry }
                    val choice = onNodeWithTag("preview-state")
                    val origin = choice.assertIsDisplayed().fetchSemanticsNode().boundsInRoot
                    choice.performClick()
                    waitForIdle()
                    val n = onAllNodes(option).fetchSemanticsNodes().size
                    assertTrue(n >= 2, entry.id)
                    for (i in 0 until n) {
                        if (i > 0) choice.performClick()
                        onNodeWithTag("preview-state-option-$i").performScrollTo().performClick()
                        waitForIdle()
                        for (mode in ThemeMode.entries) {
                            runOnIdle { theme = mode }
                            val case = "${entry.id}-$i-$width-$palette-$mode"
                            val start = issues.size
                            for (locale in GalleryLanguage.entries) {
                                runOnIdle { language = locale }
                                waitForIdle()
                                val label = "$case-${locale.code}"
                                assertEquals(origin, choice.fetchSemanticsNode().boundsInRoot, label)
                                val count = inspect(label)
                                log.appendText("$label\t$count\n")
                            }
                            if (issues.size > start) capture("problem-$case")
                            failures.writeText(issues.joinToString("\n"))
                        }
                    }
                }
            }
        }
        assertTrue(issues.isEmpty(), issues.take(24).joinToString("\n"))
    }
}
