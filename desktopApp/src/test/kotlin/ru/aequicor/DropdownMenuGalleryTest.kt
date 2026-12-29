package ru.aequicor

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asSkiaBitmap
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isPopup
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.assertIsFocused
import androidx.compose.ui.test.assertIsNotSelected
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.click
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performKeyInput
import androidx.compose.ui.test.performMouseInput
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.pressKey
import androidx.compose.ui.test.requestFocus
import androidx.compose.ui.test.runDesktopComposeUiTest
import org.jetbrains.skia.EncodedImageFormat
import org.jetbrains.skia.Image
import ru.aequicor.uikit.gallery.GalleryCatalog
import ru.aequicor.uikit.gallery.WorkbenchScreen
import ru.aequicor.uikit.theme.Aurora
import ru.aequicor.uikit.theme.AuroraTheme
import ru.aequicor.uikit.theme.ThemeMode
import java.io.File
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

@OptIn(ExperimentalTestApi::class)
class DropdownMenuGalleryTest {
    private val outputDir = File("build/visual-check").apply { mkdirs() }

    private fun save(image: androidx.compose.ui.graphics.ImageBitmap, name: String) {
        val data = Image.makeFromBitmap(image.asSkiaBitmap())
            .encodeToData(EncodedImageFormat.PNG) ?: error("encode failed")
        File(outputDir, name).writeBytes(data.bytes)
    }

    @Test
    fun workbenchRendersInEveryTheme() = runDesktopComposeUiTest(width = 1280, height = 900) {
        val theme = mutableStateOf(ThemeMode.AuroraDark)
        setContent {
            AuroraTheme(theme.value) {
                Box(
                    Modifier
                        .fillMaxSize()
                        .background(Aurora.colors.background)
                        .testTag("gallery-bg"),
                ) {
                    WorkbenchScreen(
                        component = GalleryCatalog.requireById("dropdown-menu"),
                        onOpenComponent = {},
                    )
                }
            }
        }
        waitForIdle()
        onNodeWithTag("menu-trigger").assertTextEquals("Параметры").assertExists()
        val bg = onNodeWithTag("gallery-bg")
        val bgBounds = bg.fetchSemanticsNode().boundsInRoot

        for (mode in ThemeMode.entries) {
            runOnUiThread { theme.value = mode }
            waitForIdle()
            val name = mode.name.lowercase()
            save(captureToImage(), "gallery-$name-closed.png")
            val anchor = onNodeWithTag("menu-trigger").assertTextEquals("Параметры")
            anchor.performMouseInput { click(center) }
            waitForIdle()
            onNode(hasText("Мой аккаунт") and hasAnyAncestor(isPopup())).assertExists()
            onNodeWithText("Выйти").assertExists()
            save(captureToImage(), "gallery-$name-open.png")
            bg.performMouseInput {
                click(Offset(20f - bgBounds.left, 20f - bgBounds.top))
            }
            waitForIdle()
            assertTrue(
                onAllNodes(hasText("Мой аккаунт") and hasAnyAncestor(isPopup())).fetchSemanticsNodes().isEmpty(),
                "outside press closes menu in ${mode.name}",
            )
        }
    }

    @Test
    fun catalogNavigationOpensDropdownMenuItem() = runDesktopComposeUiTest(width = 1280, height = 900) {
        setContent {
            TestGallery()
        }
        waitForIdle()
        save(captureToImage(), "gallery-app-initial.png")
        onNodeWithText("Components").performClick()
        onAllNodesWithText("Dropdown Menu").onFirst().performScrollTo().performClick()
        waitForIdle()
        onNodeWithTag("menu-trigger").assertTextEquals("Options").assertExists()
        onNodeWithTag("toolbar-title").assertTextEquals("Dropdown Menu | DropdownMenu")
        onNodeWithText(GalleryCatalog.requireById("dropdown-menu").page.description.en).assertExists()
        save(captureToImage(), "gallery-app-dropdown-closed.png")

        onNodeWithTag("menu-trigger").assertTextEquals("Options").performClick()
        waitForIdle()
        onNode(hasText("My account") and hasAnyAncestor(isPopup())).assertExists()
        save(captureToImage(), "gallery-app-dropdown-open.png")
    }

    @Test
    fun wideGalleryAndCodeTab() = runDesktopComposeUiTest(width = 1800, height = 1000) {
        setContent {
            TestGallery()
        }
        waitForIdle()
        onNodeWithText("Components").performClick()
        onAllNodesWithText("Dropdown Menu").onFirst().performScrollTo().performClick()
        waitForIdle()
        onNodeWithTag("menu-trigger").assertTextEquals("Options").assertExists()
        save(captureToImage(), "gallery-wide-dropdown-closed.png")
        onNodeWithText("Code").performClick()
        waitForIdle()
        save(captureToImage(), "gallery-wide-code.png")
        onNodeWithText("Properties").performClick()
        waitForIdle()
        onNodeWithTag("menu-trigger").assertTextEquals("Options").performClick()
        waitForIdle()
        onNode(hasText("My account") and hasAnyAncestor(isPopup())).assertExists()
        save(captureToImage(), "gallery-wide-dropdown-open.png")
    }

    @Test
    fun compactGalleryDrawer() = runDesktopComposeUiTest(width = 420, height = 900) {
        setContent {
            TestGallery()
        }
        waitForIdle()
        save(captureToImage(), "gallery-compact-closed.png")
        onNodeWithContentDescription("Open menu").performClick()
        waitForIdle()
        save(captureToImage(), "gallery-compact-drawer.png")
    }

    @Test
    fun galleryThemesAndCatalog() = runDesktopComposeUiTest(width = 1280, height = 900) {
        setContent {
            TestGallery()
        }
        waitForIdle()
        val light = onNodeWithContentDescription("Light theme")
        val dark = onNodeWithContentDescription("Dark theme")
        onNodeWithContentDescription("Aurora theme").assertDoesNotExist()
        assertEquals(listOf(ThemeMode.AuroraLight, ThemeMode.AuroraDark), ThemeMode.entries)
        light.assertIsSelected()
        dark.assertIsNotSelected()
        val lightScreen = captureToImage()
        assertEquals(Color.White, lightScreen.toPixelMap()[0, 0])
        save(lightScreen, "gallery-app-aurora-light.png")
        dark.performMouseInput { click(center) }
        waitForIdle()
        light.assertIsNotSelected()
        dark.assertIsSelected()
        val darkScreen = captureToImage()
        assertEquals(Color(0xFF202022), darkScreen.toPixelMap()[0, 0])
        save(darkScreen, "gallery-app-aurora-dark.png")
        light.performMouseInput { click(center) }
        light.assertIsSelected()
        dark.assertIsNotSelected()
        onNodeWithText("Home").performClick()
        waitForIdle()
        save(captureToImage(), "gallery-app-catalog.png")
    }

    @Test
    fun keyboardSwitchesAppearanceWithoutResettingTheCurrentTab() = runDesktopComposeUiTest {
        setContent { TestGallery() }
        onNodeWithText("Code").performClick()
        val light = onNodeWithContentDescription("Light theme")
        val dark = onNodeWithContentDescription("Dark theme")
        light.requestFocus()
        light.assertIsFocused().performKeyInput { pressKey(Key.Enter) }
        light.assertIsSelected().assertIsFocused()
        light.performKeyInput { pressKey(Key.Tab) }
        dark.assertIsFocused()
        waitForIdle()
        save(captureToImage(), "gallery-aurora-focus.png")
        dark.performKeyInput { pressKey(Key.Spacebar) }
        dark.assertIsSelected()
        onNodeWithContentDescription("Copy").assertExists()
    }

    @Test
    fun compactThemeControlsAreReachableByTouch() = runDesktopComposeUiTest(width = 320, height = 720) {
        setContent { TestGallery() }
        val light = onNodeWithContentDescription("Light theme")
        val dark = onNodeWithContentDescription("Dark theme")
        dark.performTouchInput { click() }
        dark.assertIsSelected()
        save(captureToImage(), "gallery-compact-aurora-dark.png")
        light.performTouchInput { click() }
        light.assertIsSelected()
        save(captureToImage(), "gallery-compact-aurora-light.png")
    }
}
