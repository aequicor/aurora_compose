@file:OptIn(androidx.compose.ui.test.ExperimentalTestApi::class)

package ru.aequicor

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asSkiaBitmap
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.*
import androidx.compose.ui.test.v2.runDesktopComposeUiTest
import org.jetbrains.skia.EncodedImageFormat
import org.jetbrains.skia.Image
import ru.aequicor.uikit.gallery.*
import ru.aequicor.uikit.theme.*
import java.io.File
import kotlin.test.*

class KitJourneyTest {
    private fun DesktopComposeUiTest.save(name: String) {
        waitForIdle()
        val bytes = Image.makeFromBitmap(captureToImage().asSkiaBitmap()).encodeToData(EncodedImageFormat.PNG)!!.bytes
        File("build/visual-check").apply { mkdirs() }.resolve("kit-$name.png").writeBytes(bytes)
    }

    private fun DesktopComposeUiTest.page(id: String) {
        setContent {
            AuroraTheme(ThemeMode.AuroraLight) {
                Box(Modifier.fillMaxSize().background(Aurora.colors.background)) {
                    WorkbenchScreen(GalleryCatalog.requireById(id), {})
                }
            }
        }
    }

    @Test
    fun overviewAndStoryboardShowTheirOwnDescriptions() = runDesktopComposeUiTest(width = 1280, height = 900) {
        val id = "animated-collapsing-items"
        val example = GalleryCatalog.requireById(id).page
        val spec = requireNotNull(example.spec)
        val motion = requireNotNull(spec.motion)
        page(id)
        val counts = linkedMapOf<String, Int>()
        fun count(name: String, text: String) {
            counts[name] = onAllNodesWithText(text).fetchSemanticsNodes().size
        }
        save("description")
        count("overview-heading", "Описание")
        count("overview-description", example.description.ru)
        count("overview-behavior", spec.behavior.ru)
        count("overview-transition", motion.description.ru)
        count("overview-link", "Открыть в разделе «Анимации» →")
        onNodeWithTag("storyboard-expand").performClick()
        save("description-overlay")
        count("overlay-transition", motion.description.ru)
        count("overlay-link", "Открыть в разделе «Анимации» →")
        File("build/visual-gate/descriptions").apply { mkdirs() }.resolve("counts.tsv")
            .writeText(counts.entries.joinToString("\n") { "${it.key}\t${it.value}" })
        assertEquals(listOf(1, 1, 0, 0, 0, 1, 1), counts.values.toList())
        onNodeWithText(motion.description.ru).assertIsDisplayed()
        onNodeWithTag("storyboard-close").performClick()
        onNodeWithText(example.description.ru).assertIsDisplayed()
        onNodeWithText(motion.description.ru).assertDoesNotExist()
    }

    @Test
    fun fieldOverviewShowsTheGuideBeforeTheReference() {
        for (width in listOf(320, 1280)) runDesktopComposeUiTest(width = width, height = 920) {
            var id by mutableStateOf("outlined-text-field")
            setContent {
                AuroraTheme(if (width == 320) ThemeMode.AuroraDark else ThemeMode.AuroraLight) {
                    Box(Modifier.fillMaxSize().background(Aurora.colors.background)) {
                        key(id) { WorkbenchScreen(GalleryCatalog.requireById(id), {}, compact = width == 320) }
                    }
                }
            }
            val fields = GalleryCatalog.bySection(GallerySection.Components).filter { it.page.stage == Stage.Input }
            assertTrue(fields.isNotEmpty())
            for (field in fields) {
                runOnUiThread { id = field.id }
                val entry = field.page
                val spec = requireNotNull(entry.spec)
                onNodeWithText(entry.description.ru).assertExists()
                onNodeWithText(spec.states.ru).assertExists()
                val properties = onNodeWithTag("component-properties").fetchSemanticsNode()
                var bottom = properties.positionInRoot.y
                for (parameter in spec.overviewProperties) {
                    val row = onNodeWithTag("property-${parameter.name}")
                    row.assertTextEquals(parameter.name, parameter.description.ru)
                    val node = row.fetchSemanticsNode()
                    assertTrue(node.positionInRoot.y >= bottom, "$id ${parameter.name}")
                    bottom = node.positionInRoot.y + node.size.height
                }
                val sizes = onNodeWithText("Размеры и отступы").fetchSemanticsNode()
                val reference = onNodeWithText("Спецификация").fetchSemanticsNode()
                val editor = onNodeWithTag("property-editor").fetchSemanticsNode()
                assertTrue(editor.positionInRoot.y + editor.size.height <= reference.positionInRoot.y)
                assertTrue(reference.positionInRoot.y < properties.positionInRoot.y && bottom <= sizes.positionInRoot.y)
                val sizing = requireNotNull(spec.sizing)
                listOf(sizing.width, sizing.height, sizing.padding, sizing.margin).forEach {
                    onNodeWithText(it.ru).assertExists()
                }
                save("guide-$id-$width")
                if (id == "outlined-text-field" && width == 320) {
                    onNodeWithText(sizing.margin.ru).performScrollTo().assertIsDisplayed()
                    save("guide-sizing-$width")
                }
            }
        }
    }

    @Test
    fun compactStoryboardDescriptionIsReachable() = runDesktopComposeUiTest(width = 320, height = 760) {
        val entry = GalleryCatalog.requireById("animated-collapsing-items")
        setContent {
            AuroraTheme(ThemeMode.AuroraDark) {
                Box(Modifier.fillMaxSize().background(Aurora.colors.background)) {
                    WorkbenchScreen(entry, {}, compact = true)
                }
            }
        }
        onNodeWithText(entry.page.description.ru).assertIsDisplayed()
        onNodeWithTag("storyboard-expand").performTouchInput { click() }
        onNodeWithText(entry.page.spec!!.motion!!.description.ru).performScrollTo().assertIsDisplayed()
        save("description-phone")
    }

    @Test
    fun eachSectionOpensItsOwnGrid() = runDesktopComposeUiTest(width = 1280, height = 900) {
        setContent { TestGallery() }
        for (section in GallerySection.entries) {
            onNodeWithTag("section-${section.name}").onChildAt(0).performScrollTo().performClick()
            val grid = onNodeWithTag("catalog-${section.name}").assertIsDisplayed()
            val expected = GalleryCatalog.bySection(section)
            for (page in expected) {
                grid.performScrollToNode(hasTestTag("catalog-card-${page.id}"))
                onNodeWithTag("catalog-card-${page.id}").assertHasClickAction()
            }
            for (page in GalleryCatalog.components - expected) {
                onNodeWithTag("catalog-card-${page.id}").assertDoesNotExist()
            }
            if (section == GallerySection.Components) {
                onNodeWithContentDescription("Dark theme").performClick()
                save("fields-grid")
            }
        }
    }

    @Test
    fun searchInBothLanguages() = runDesktopComposeUiTest(width = 1280, height = 880) {
        setContent { TestGallery() }
        val search = onNodeWithTag("catalog-search")
        search.performTextInput("без рамки")
        onNodeWithText("No results").assertIsDisplayed()
        onNodeWithContentDescription("Русский").performClick()
        onNodeWithText("Поле без рамки").assertIsDisplayed()
        search.performTextReplacement("borderless однострочное")
        onNodeWithText("Поле без рамки").assertIsDisplayed()
        save("search-ru")
        search.performTextReplacement(",tp hfvrb single")
        onNodeWithText("Поле без рамки").assertIsDisplayed()
        search.assertTextContains(",tp hfvrb single")
        save("search-layout")
        search.performTextReplacement("borderless")
        onNodeWithContentDescription("English").performClick()
        onNodeWithText("Plain Text Field").performClick()
        onAllNodes(hasSetTextAction() and hasAnyAncestor(hasTestTag("live-preview")))[0].performTextInput("Aurora")
        onNode(hasText("Aurora") and !hasAnyAncestor(hasTestTag("property-editor"))).assertExists()
        save("plain")
        search.performTextReplacement("not-a-component")
        onNodeWithText("No results").assertExists()
        onNodeWithText("Clear search").performClick()
        search.performTextInput("outlined")
        onNodeWithText("Outlined Text Area").performClick()
        save("outlined-area")
    }

    @Test
    fun compactSearchAcceptsMixedTagsAndKeyboardNavigation() = runDesktopComposeUiTest(width = 320, height = 800) {
        setContent { TestGallery() }
        onNodeWithContentDescription("Dark theme").performClick()
        onNodeWithContentDescription("Русский").performClick()
        onNodeWithContentDescription("Открыть меню").performTouchInput { click() }
        val search = onNodeWithTag("catalog-search")
        search.performMouseInput { moveTo(center); press() }
        search.performMouseInput { release(); exit() }
        search.assertIsFocused().performTextInput("pill счётчик")
        val badge = onNode(hasText("Метка") and hasAnyAncestor(hasTestTag("section-Components")))
        badge.assertIsDisplayed()
        save("search-dark")
        search.performTextReplacement("pill счётчки")
        badge.assertIsDisplayed()
        save("search-typo")
        search.performKeyInput { pressKey(Key.Tab) }
        search.assertIsNotFocused()
        onRoot().performKeyInput { withKeyDown(Key.ShiftLeft) { pressKey(Key.Tab) } }
        search.assertIsFocused()
        badge.performTouchInput { click() }
        onNodeWithTag("toolbar-title").assertTextEquals("Метка | Badge")
    }

    @Test
    fun everyFieldHasIndependentInputAndError() {
        for (style in listOf("outlined", "plain", "material")) for (suffix in listOf("field", "area")) {
            runDesktopComposeUiTest(width = 860, height = 980) {
                val id = "$style-text-$suffix"
                page(id)
                val fields = onAllNodes(hasSetTextAction() and hasAnyAncestor(hasTestTag("live-preview")))
                onNodeWithText("Заполните поле").assertExists()
                fields[0].performTextInput("Aurora")
                onNodeWithText("Заполните поле").assertExists()
                fields[1].performTextInput("Пример")
                onNodeWithText("Заполните поле").assertDoesNotExist()
                onNode(hasText("Aurora") and !hasAnyAncestor(hasTestTag("property-editor"))).assertExists()
                onNodeWithText("Недоступно").assertIsNotEnabled()
                save(id)
            }
        }
    }

    @Test
    fun actualFramesAndTimeline() = runDesktopComposeUiTest(width = 920, height = 940) {
        page("dropdown-menu")
        onNodeWithTag("storyboard-expand").performClick()
        onNodeWithTag("motion-player").performScrollTo()
        val slider = onNodeWithContentDescription("Время анимации")
        slider.performSemanticsAction(androidx.compose.ui.semantics.SemanticsActions.SetProgress) { it(112f) }
        val time = onNodeWithTag("motion-time")
        time.assertTextContains("112 /", substring = true)
        save("timeline")
        onNodeWithTag("motion-play").performClick()
        mainClock.advanceTimeBy(2000)
        onNodeWithText("Повторить").assertExists()
        onNodeWithText("Закрытие").performClick()
        time.assertTextContains("0 /", substring = true)
    }

    @Test
    fun composerAndIcons() = runDesktopComposeUiTest(width = 1152, height = 870) {
        setContent { TestGallery() }
        val search = onNodeWithTag("catalog-search")
        search.performTextInput("webview")
        onNodeWithText("WebView screen").performClick()
        onNodeWithText("Expand screen").performClick()
        onNodeWithText("Article unavailable").assertExists()
        onNodeWithText("Retry").performClick()
        onNodeWithText("Loading article…").assertExists()
        mainClock.advanceTimeBy(900)
        onNodeWithText("Designing motion").assertExists()
        save("webview")
        onNodeWithText("Back to docs").performClick()
        search.performTextReplacement("icons")
        onAllNodes(hasText("Icons") and hasAnyAncestor(hasTestTag("section-Icons"))).onLast().performScrollTo().performClick()
        val iconSearch = onNodeWithTag("icon-search")
        iconSearch.performTextInput("конверт")
        onNodeWithText("No matches").assertExists()
        onNodeWithContentDescription("Русский").performClick()
        onNodeWithText("Mail").assertExists()
        iconSearch.performTextReplacement("envelope почта")
        onNodeWithText("Mail").assertExists()
        save("icon-search")
        iconSearch.performTextReplacement("rjydthn envleope")
        onNodeWithText("Mail").assertIsDisplayed()
        onNodeWithText("Home").assertDoesNotExist()
        save("icon-search-corrected")
        iconSearch.performTextReplacement("mail")
        onNodeWithText("Mail").performClick()
        onNodeWithText("AuroraIcons.Mail").assertExists()
    }

    @Test
    fun motionEntryPlaysButtonAndLinksBack() = runDesktopComposeUiTest(width = 1300, height = 970) {
        setContent { TestGallery() }
        onNodeWithTag("section-Motion").onChildAt(0).performScrollTo().assertIsDisplayed().performClick()
        onNodeWithTag("catalog-card-motion-button").performScrollTo().performClick()
        onNodeWithTag("motion-player").assertIsDisplayed()
        save("button-motion")
        mainClock.autoAdvance = false
        onNodeWithTag("motion-play").performClick()
        mainClock.advanceTimeBy(380)
        onNodeWithTag("motion-play").performClick()
        mainClock.advanceTimeByFrame()
        val time = onNodeWithTag("motion-time").fetchSemanticsNode().config[androidx.compose.ui.semantics.SemanticsProperties.Text]
        mainClock.advanceTimeBy(150)
        assertEquals(time, onNodeWithTag("motion-time").fetchSemanticsNode().config[androidx.compose.ui.semantics.SemanticsProperties.Text])
        mainClock.autoAdvance = true
        onAllNodesWithText("Button").onLast().performScrollTo().performClick()
        onNodeWithText("Specification").assertExists()
        onNodeWithText("Open in Motion →").assertDoesNotExist()
        onNodeWithTag("storyboard-expand").performScrollTo().performClick()
        onNodeWithText("Open in Motion →").performScrollTo().performClick()
        onNodeWithTag("storyboard-overlay").assertDoesNotExist()
        onNodeWithText("Storyboard").assertExists()
    }

    @Test
    fun compactDocumentation() = runDesktopComposeUiTest(width = 320, height = 780) {
        page("outlined-text-field")
        onNodeWithText("Спецификация").performScrollTo()
        save("compact")
    }

    @Test
    fun eachRecordingIsAvailableInBothThemes() = runDesktopComposeUiTest(width = 1000, height = 900) {
        val articles = GalleryCatalog.bySection(GallerySection.Motion).filter { it.motionSource != null }
        assertTrue(articles.isNotEmpty())
        val entry = mutableStateOf(articles.first())
        val mode = mutableStateOf(ThemeMode.AuroraLight)
        setContent {
            AuroraTheme(mode.value) {
                Box(Modifier.fillMaxSize().background(Aurora.colors.background)) {
                    key(entry.value.id) { WorkbenchScreen(entry.value, {}) }
                }
            }
        }
        for (theme in ThemeMode.entries) {
            for (article in articles) {
                runOnUiThread { mode.value = theme; entry.value = article }
                val profile = requireNotNull(article.motionSource?.page?.spec?.motion)
                onNodeWithTag("motion-player").performScrollTo()
                for (scenario in profile.scenarios) {
                    onNodeWithTag("scenario-$scenario").performScrollTo().performClick()
                    onNodeWithTag("motion-player").assertExists()
                    assertTrue(onAllNodesWithText("Запись недоступна").fetchSemanticsNodes().isEmpty(),
                        "Unavailable recording: ${article.id}/$scenario ($theme)")
                    onNodeWithContentDescription("Время анимации").performSemanticsAction(
                        androidx.compose.ui.semantics.SemanticsActions.SetProgress
                    ) { it(96f) }
                    // Pointer injection can advance the clock by two frames. Choose the earlier
                    // recorded sample on a tie instead of inventing a frame at the requested time.
                    val folder = kitFolder(article.motionSource!!.id).resolve("assets/motion")
                    val palette = if (theme.isDark) "dark" else "light"
                    val times = folder.resolve("$scenario-$palette.tsv").readLines().drop(1)
                        .map { it.substringBefore('\t').toInt() }
                    val expected = times.minBy { kotlin.math.abs(it - 96) }
                    onNodeWithTag("motion-time").assertTextContains("$expected / ${times.last()}", substring = true)
                }
            }
        }
    }

    @Test
    fun addressFormClearsAndValidates() = runDesktopComposeUiTest(width = 520, height = 740) {
        page("address-field")
        val address = onNode(hasSetTextAction())
        onNodeWithContentDescription("Очистить адрес").performClick()
        onNodeWithContentDescription("Очистить адрес").assertDoesNotExist()
        address.performTextInput("http://example.org")
        onNodeWithText("Укажите адрес с https://").assertExists()
        address.performTextReplacement("https://example.org")
        onNodeWithText("Укажите адрес с https://").assertDoesNotExist()
    }

    @Test
    fun allPagesCanRenderAtPhoneWidth() = runDesktopComposeUiTest(width = 320, height = 740) {
        val entry = mutableStateOf(GalleryCatalog.components.first())
        setContent {
            AuroraTheme(ThemeMode.AuroraDark) {
                Column(Modifier.fillMaxSize().background(Aurora.colors.background)) {
                    GalleryTopBar(true, {}, ThemeMode.AuroraDark, {}, {}, localizedTitle = entry.value.toolbarTitle)
                    key(entry.value.id) { WorkbenchScreen(entry.value, {}, compact = true) }
                }
            }
        }
        for (page in GalleryCatalog.components) {
            runOnUiThread { entry.value = page }
            onNodeWithTag("toolbar-title").assertTextEquals(page.toolbarTitle.ru).assertIsDisplayed()
            val guide = page.page.stage == Stage.Guide
            // Code can also be an option inside the playground and a related-page link.
            val tab = SemanticsMatcher.keyIsDefined(SemanticsProperties.Selected)
            onNode(hasText(if (guide) "Команды" else "Код") and tab).performClick()
            if (page.section == GallerySection.Components) {
                onNode(hasContentDescription("Копировать") and hasAnyAncestor(hasTestTag("property-editor"))).assertExists()
            } else onNodeWithContentDescription("Копировать").assertExists()
            val example = when {
                guide -> "Скилы"
                page.section == GallerySection.Components -> "Свойства"
                else -> "Пример"
            }
            onNode(hasText(example) and tab).performClick()
            if (page.id in setOf("reader-screen", "icons", "button", "banner", "motion", "colors", "material-text-field")) {
                save("phone-${page.id}")
            }
        }
    }
}
