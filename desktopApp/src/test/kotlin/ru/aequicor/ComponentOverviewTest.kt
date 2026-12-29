@file:OptIn(androidx.compose.ui.test.ExperimentalTestApi::class)

package ru.aequicor

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asSkiaBitmap
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.compose.ui.test.*
import androidx.compose.ui.test.v2.runDesktopComposeUiTest
import org.jetbrains.skia.EncodedImageFormat
import org.jetbrains.skia.Image
import ru.aequicor.uikit.gallery.*
import ru.aequicor.uikit.theme.*
import java.io.File
import kotlin.test.Test
import kotlin.test.assertTrue

class ComponentOverviewTest {
    private fun DesktopComposeUiTest.save(name: String) {
        val png = Image.makeFromBitmap(captureToImage().asSkiaBitmap()).encodeToData(EncodedImageFormat.PNG)!!
        File("build/visual-check").apply { mkdirs() }.resolve("overview-$name.png").writeBytes(png.bytes)
    }

    @Test
    fun documentedFieldSizesIncludeLabelAndPadding() = runDesktopComposeUiTest(width = 320, height = 1320) {
        // Single-line labels, default type scale, no error or external spacing.
        val heights = mapOf(
            "outlined-text-field" to 74, "underlined-text-field" to 74, "plain-text-field" to 64,
            "filled-text-field" to 74, "floating-text-field" to 74, "search-text-field" to 48,
            "password-text-field" to 74, "prefix-text-field" to 74,
            "outlined-text-area" to 136, "underlined-text-area" to 128, "plain-text-area" to 128,
            "material-text-field" to 56, "material-text-area" to 98,
        )
        setContent {
            AuroraTheme(ThemeMode.AuroraLight) {
                Column {
                    for (id in heights.keys) {
                        Box(Modifier.width(260.dp)) {
                            Box(Modifier.testTag(id)) { GalleryCatalog.requireById(id).page.preview() }
                        }
                    }
                    // Leave a clear gap on either side of the wrap threshold, which depends on the font.
                    for (width in listOf(210, 288)) {
                        Box(Modifier.width(width.dp).testTag("tags-$width")) {
                            GalleryCatalog.requireById("tags-text-field").page.preview()
                        }
                    }
                }
            }
        }
        onNodeWithTag("tags-288").assertHeightIsEqualTo(74.dp)
        onNodeWithTag("tags-210").assertHeightIsEqualTo((74 + 44).dp)
        for ((id, height) in heights) {
            onNodeWithTag(id).assertWidthIsEqualTo(260.dp).assertHeightIsEqualTo(height.dp)
        }
    }

    @Test
    fun componentsShowLivePreviewAndOnlyAvailableRecordings() {
        for (width in listOf(320, 1280)) runDesktopComposeUiTest(width = width, height = 900) {
            val pages = GalleryCatalog.bySection(GallerySection.Components)
            var current by mutableStateOf(pages.first())
            var theme by mutableStateOf(ThemeMode.AuroraLight)
            setContent {
                AuroraTheme(theme) {
                    Box(Modifier.fillMaxSize().background(Aurora.colors.background)) {
                        key(current.id) { WorkbenchScreen(current, {}, compact = width == 320) }
                    }
                }
            }
            for (mode in ThemeMode.entries) for (page in pages) {
                runOnUiThread { theme = mode; current = page }
                onNodeWithTag("preview-state").assertIsDisplayed()
                val preview = onNodeWithTag("live-preview").assertIsDisplayed().fetchSemanticsNode().boundsInRoot
                if (page.id in listOf("icon-button", "dropdown-menu")) {
                    assertTrue(preview.height <= 90, "${page.id} reserves ${preview.height} dp")
                }
                if (page.id == "badge") {
                    // The default now compares six labels vertically. A single status stays compact.
                    assertTrue(preview.height <= 200f)
                    onNodeWithTag("preview-state").performClick()
                    onNode(hasText("Готово") and hasClickAction() and !hasSetTextAction()).performClick()
                    assertTrue(onNodeWithTag("live-preview").fetchSemanticsNode().boundsInRoot.height <= 90)
                    onNodeWithTag("preview-state").performClick()
                    onNode(hasText("Все") and hasClickAction()).performClick()
                }
                onNodeWithTag("preview-grid").assertDoesNotExist()
                onNodeWithTag("motion-player").assertDoesNotExist()
                onNodeWithText("Раскадровка").assertDoesNotExist()
                val opener = onNodeWithTag("storyboard-expand")
                if (page.page.spec?.motion != null) opener.assertIsDisplayed().assertTextEquals("Анимация")
                else opener.assertDoesNotExist()
                save("${page.id}-$width-$mode")
            }
        }
    }

    @Test
    fun iconSelectionWorksInBothDirectionsAndKeepsTheFrame() = runDesktopComposeUiTest(width = 980, height = 800) {
        setContent {
            AuroraTheme(ThemeMode.AuroraLight) {
                Box(Modifier.fillMaxSize().background(Aurora.colors.background)) {
                    WorkbenchScreen(GalleryCatalog.requireById("icon-button"), {})
                }
            }
        }
        val selector = onNodeWithTag("preview-state")
        val favorite = onNodeWithContentDescription("В избранное")
        onNodeWithTag("storyboard-expand").performClick()
        val frame = onNodeWithTag("motion-key-0")
        onNodeWithTag("motion-play").performClick()
        mainClock.advanceTimeBy(3000)
        frame.assertIsNotSelected()
        val anchor = selector.fetchSemanticsNode().boundsInRoot
        selector.performMouseInput { moveTo(center); press() }
        save("selector-down")
        mainClock.autoAdvance = false
        selector.performMouseInput { release() }
        mainClock.advanceTimeBy(80)
        save("selector-opening")
        mainClock.autoAdvance = true
        save("selector-open")
        val option = onNodeWithText("Выбрана")
        val target = option.fetchSemanticsNode().boundsInRoot.center
        selector.performMouseInput {
            for (step in 1..12) {
                val position = anchor.center + (target - anchor.center) * (step / 12f)
                moveTo(position - anchor.topLeft)
            }
            press()
            release()
        }
        selector.assertTextEquals("Выбрана")
        frame.assertIsNotSelected()
        save("selector-chosen")
        selector.assertIsFocused().performKeyInput { pressKey(Key.Tab) }
        favorite.assertIsFocused().performClick()
        selector.assertTextEquals("Обычная")
        selector.requestFocus()
        selector.performKeyInput { pressKey(Key.Enter) }
        onNodeWithText("Выбрана").performKeyInput { pressKey(Key.DirectionDown); pressKey(Key.Enter) }
        selector.assertTextEquals("Выбрана").assertIsFocused()
        selector.performKeyInput { pressKey(Key.Tab) }
        favorite.assertIsFocused()
        save("selector-tab")
    }

    @Test
    fun resizingKeepsTheSelectedStateAndKeyboardDismissalReturnsFocus() =
        runDesktopComposeUiTest(width = 1280, height = 900) {
            var width by mutableStateOf(1280)
            setContent {
                Box(Modifier.width(width.dp).fillMaxHeight()) { TestGallery() }
            }
            onNodeWithTag("catalog-search").performTextInput("card")
            onAllNodesWithText("Card").onFirst().performClick()
            val selector = onNodeWithTag("preview-state")
            selector.performMouseInput { click() }
            onNodeWithText("Expanded").performMouseInput { click() }
            onNodeWithText("Collapse").assertIsDisplayed()
            save("card-expanded")
            runOnUiThread { width = 320 }
            selector.assertTextEquals("Expanded")
            onNodeWithText("Collapse").assertIsDisplayed()
            selector.requestFocus()
            selector.performKeyInput { pressKey(Key.Enter) }
            onNodeWithText("Collapsed").performKeyInput { pressKey(Key.Escape) }
            selector.assertIsFocused().assertTextEquals("Expanded")
            onNodeWithText("Collapse").performClick()
            selector.assertTextEquals("Collapsed")
            onNodeWithTag("storyboard-expand").performClick()
            onNodeWithTag("motion-key-27").performScrollTo().performClick()
            onNodeWithTag("motion-key-27").assertIsSelected()
        }

    @Test
    fun inspectRecordedMotionAndResetTheExampleIndependently() = runDesktopComposeUiTest(width = 1440, height = 960) {
        setContent { TestGallery() }
        onNodeWithTag("catalog-search").performTextInput("card")
        onAllNodesWithText("Card").onFirst().performClick()
        onNodeWithTag("catalog-search").performTextClearance()
        val selector = onNodeWithTag("preview-state")
        onNodeWithText("Expand").performClick()
        selector.assertTextEquals("Expanded")
        onNodeWithText("Code").performClick()
        onNodeWithContentDescription("Copy").assertIsDisplayed()
        selector.assertTextEquals("Expanded")
        save("code-and-preview")
        onNodeWithText("Properties").performClick()
        selector.assertTextEquals("Expanded")
        val size = onNodeWithTag("preview-size")
        val height = size.fetchSemanticsNode().config[androidx.compose.ui.semantics.SemanticsProperties.Text]
        onNodeWithTag("storyboard-expand").performClick()
        val time = onNodeWithTag("motion-time")
        val curve = onNodeWithTag("motion-curve")
        onNodeWithTag("motion-property-height").performClick().assertIsSelected()
        onNodeWithTag("motion-next").performClick()
        time.assertTextContains("32 /", substring = true)
        onNodeWithTag("motion-previous").performClick()
        time.assertTextContains("0 /", substring = true)
        curve.performMouseInput { click(center) }
        time.assertTextContains("448 /", substring = true)
        onNodeWithTag("motion-key-27").assertIsSelected()
        save("height-curve")
        onNodeWithTag("storyboard-close").performClick()
        onNodeWithContentDescription("Русский").performClick()
        onNodeWithTag("storyboard-expand").performClick()
        onNodeWithTag("motion-value").assertTextContains("148.0 dp")
        save("card-ru")
        onNodeWithTag("storyboard-close").performClick()
        onNodeWithContentDescription("English").performClick()
        onNodeWithTag("storyboard-expand").performClick()
        curve.requestFocus()
        curve.performKeyInput { pressKey(Key.DirectionRight) }
        // The recording includes input dispatch. The next sample is 32 ms later.
        time.assertTextContains("480 /", substring = true)
        curve.performKeyInput { pressKey(Key.DirectionLeft) }
        time.assertTextContains("448 /", substring = true)
        onNodeWithTag("storyboard-close").performClick()
        onNodeWithTag("preview-grid").assertDoesNotExist()
        onNodeWithTag("preview-reset").performClick()
        selector.assertTextEquals("Collapsed")
        assertTrue(size.fetchSemanticsNode().config[androidx.compose.ui.semantics.SemanticsProperties.Text] != height)
        onNodeWithTag("storyboard-expand").performClick()
        time.assertTextContains("448 /", substring = true)
    }

    @Test
    fun inspectWithTouchInCompactGallery() = runDesktopComposeUiTest(width = 375, height = 850) {
        setContent { TestGallery() }
        onNodeWithContentDescription("Open menu").performTouchInput { click() }
        onNodeWithTag("section-Components").onChildAt(0).performTouchInput { click() }
        onNodeWithTag("catalog-card-button").performScrollTo().performTouchInput { click() }
        save("compact-button")
        onNodeWithTag("storyboard-expand").performTouchInput { click() }
        onNodeWithTag("motion-key-0").assertIsDisplayed()
        val curve = onNodeWithTag("motion-curve").performScrollTo()
        curve.assertIsDisplayed()
        curve.performTouchInput { swipe(centerLeft, centerRight, durationMillis = 500) }
        val time = onNodeWithTag("motion-time")
        time.assertTextContains("592 / 592", substring = true)
        save("compact-curve")
        val before = curve.fetchSemanticsNode().boundsInRoot.top
        val first = onNodeWithTag("motion-key-0")
        val start = first.fetchSemanticsNode().boundsInRoot.bottom
        first.performTouchInput { swipeUp() }
        assertTrue(first.fetchSemanticsNode().boundsInRoot.bottom < start)
        assertTrue(curve.fetchSemanticsNode().boundsInRoot.top == before)
        time.assertTextContains("592 / 592", substring = true)
    }

    @Test
    fun popupAndFieldPresetsStayInteractive() = runDesktopComposeUiTest(width = 320, height = 800) {
        var id by mutableStateOf("dropdown-menu")
        setContent {
            AuroraTheme(ThemeMode.AuroraDark) {
                Box(Modifier.fillMaxSize().background(Aurora.colors.background)) {
                    key(id) { WorkbenchScreen(GalleryCatalog.requireById(id), {}, compact = true) }
                }
            }
        }
        val selector = onNodeWithTag("preview-state")
        selector.performTouchInput { click() }
        onNodeWithText("Открыто").performTouchInput { click() }
        onNode(hasText("Мой аккаунт") and hasAnyAncestor(isPopup())).assertIsDisplayed()
        onNode(hasText("Профиль") and hasAnyAncestor(isPopup())).performClick()
        selector.assertTextEquals("Закрыто")
        selector.performClick()
        onNodeWithText("Отключено").performClick()
        onNodeWithTag("menu-trigger").assertTextEquals("Параметры").assertIsNotEnabled()
        runOnUiThread { id = "material-text-field" }
        selector.performClick()
        onNodeWithText("Ошибка").performClick()
        onNode(hasText("Заполните поле") and hasAnyAncestor(hasTestTag("live-preview"))).assertIsDisplayed()
        onNode(hasSetTextAction() and hasAnyAncestor(hasTestTag("live-preview"))).performTextInput("Aurora")
        selector.assertTextEquals("Заполнено")
        onNode(hasText("Заполните поле") and hasAnyAncestor(hasTestTag("live-preview"))).assertDoesNotExist()
    }
}
