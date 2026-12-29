@file:OptIn(androidx.compose.ui.test.ExperimentalTestApi::class)

package ru.aequicor

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asSkiaBitmap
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
    fun searchInBothLanguages() = runDesktopComposeUiTest(width = 1280, height = 880) {
        setContent { TestGallery() }
        val search = onNodeWithTag("catalog-search")
        search.performTextInput("без рамки")
        onNodeWithText("Plain Text Field").performClick()
        onAllNodes(hasSetTextAction())[1].performTextInput("Aurora")
        onNodeWithText("Aurora").assertExists()
        save("plain")
        search.performTextReplacement("not-a-component")
        onNodeWithText("No results").assertExists()
        onNodeWithText("Clear search").performClick()
        search.performTextInput("outlined")
        onNodeWithText("Outlined Text Area").performClick()
        save("outlined-area")
    }

    @Test
    fun everyFieldHasIndependentInputAndError() {
        for (style in listOf("outlined", "plain", "material")) for (suffix in listOf("field", "area")) {
            runDesktopComposeUiTest(width = 860, height = 980) {
                val id = "$style-text-$suffix"
                page(id)
                val fields = onAllNodes(hasSetTextAction())
                onNodeWithText("Заполните поле").assertExists()
                fields[0].performTextInput("Aurora")
                onNodeWithText("Заполните поле").assertExists()
                fields[1].performTextInput("Пример")
                onNodeWithText("Заполните поле").assertDoesNotExist()
                onNodeWithText("Aurora").assertExists()
                onNodeWithText("Недоступно").assertIsNotEnabled()
                save(id)
            }
        }
    }

    @Test
    fun actualFramesAndTimeline() = runDesktopComposeUiTest(width = 920, height = 940) {
        page("dropdown-menu")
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
        onAllNodesWithText("Icons").onLast().performClick()
        onNodeWithTag("icon-search").performTextInput("mail")
        onNodeWithText("Mail").performClick()
        onNodeWithText("AuroraIcons.Mail").assertExists()
    }

    @Test
    fun motionEntryPlaysButtonAndLinksBack() = runDesktopComposeUiTest(width = 1300, height = 970) {
        setContent { TestGallery() }
        onNodeWithTag("section-Motion").onChildAt(0).performClick()
        onNodeWithText("Button · Press").performClick()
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
        onNodeWithText("Open in Motion →").performScrollTo().performClick()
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
                    onNodeWithText("Запись недоступна").assertDoesNotExist()
                    onNodeWithContentDescription("Время анимации").performSemanticsAction(
                        androidx.compose.ui.semantics.SemanticsActions.SetProgress
                    ) { it(96f) }
                    // Pointer injection can advance the clock by two frames. Choose the earlier
                    // recorded sample on a tie instead of inventing a frame at the requested time.
                    val folder = File("../shared/uikit").listFiles()!!
                        .map { it.resolve("${article.motionSource!!.id}/assets/motion") }
                        .single { it.isDirectory }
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
                Box(Modifier.fillMaxSize().background(Aurora.colors.background)) {
                    key(entry.value.id) { WorkbenchScreen(entry.value, {}, compact = true) }
                }
            }
        }
        for (page in GalleryCatalog.components) {
            runOnUiThread { entry.value = page }
            onAllNodesWithText(page.page.title.ru).onFirst().assertExists()
            onNodeWithText("Код").performClick()
            onNodeWithContentDescription("Копировать").assertExists()
            onNodeWithText("Пример").performClick()
            if (page.id in setOf("reader-screen", "icons", "button", "banner", "motion", "colors", "material-text-field")) {
                save("phone-${page.id}")
            }
        }
    }
}
