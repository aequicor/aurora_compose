package ru.aequicor

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.asSkiaBitmap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.click
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performMouseInput
import androidx.compose.ui.test.runDesktopComposeUiTest
import org.jetbrains.skia.EncodedImageFormat
import org.jetbrains.skia.Image
import ru.aequicor.uikit.gallery.GalleryCatalog
import ru.aequicor.uikit.gallery.UIKitRoot
import ru.aequicor.uikit.gallery.WorkbenchScreen
import ru.aequicor.uikit.theme.Aurora
import ru.aequicor.uikit.theme.AuroraTheme
import ru.aequicor.uikit.theme.ThemeMode
import java.io.File
import kotlin.test.Test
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
        val theme = mutableStateOf(ThemeMode.Dark)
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
        onNodeWithText("Dropdown Menu").assertExists()
        val bg = onNodeWithTag("gallery-bg")
        val bgBounds = bg.fetchSemanticsNode().boundsInRoot

        for (mode in listOf(ThemeMode.Dark, ThemeMode.Light, ThemeMode.Aurora)) {
            runOnUiThread { theme.value = mode }
            waitForIdle()
            val name = mode.name.lowercase()
            save(captureToImage(), "gallery-$name-closed.png")
            val anchor = onNodeWithText("Options")
            val anchorBounds = anchor.fetchSemanticsNode().boundsInRoot
            anchor.performMouseInput { click(center) }
            waitForIdle()
            onNodeWithText("My account").assertExists()
            onNodeWithText("Log out").assertExists()
            save(captureToImage(), "gallery-$name-open.png")
            bg.performMouseInput {
                click(Offset(20f - bgBounds.left, 20f - bgBounds.top))
            }
            waitForIdle()
            assertTrue(
                onAllNodesWithText("My account").fetchSemanticsNodes().isEmpty(),
                "outside press closes menu in ${mode.name}",
            )
        }
    }

    @Test
    fun catalogNavigationOpensDropdownMenuItem() = runDesktopComposeUiTest(width = 1280, height = 900) {
        setContent {
            UIKitRoot()
        }
        waitForIdle()
        save(captureToImage(), "gallery-app-initial.png")
        onAllNodesWithText("Dropdown Menu").onFirst().performClick()
        waitForIdle()
        onNodeWithText("Options").assertExists()
        onNodeWithText("Menus with a gliding highlight, submenus and full keyboard control.").assertExists()
        save(captureToImage(), "gallery-app-dropdown-closed.png")

        onNodeWithText("Options").performClick()
        waitForIdle()
        onNodeWithText("My account").assertExists()
        save(captureToImage(), "gallery-app-dropdown-open.png")
    }

    @Test
    fun wideGalleryAndCodeTab() = runDesktopComposeUiTest(width = 1800, height = 1000) {
        setContent {
            UIKitRoot()
        }
        waitForIdle()
        onAllNodesWithText("Dropdown Menu").onFirst().performClick()
        waitForIdle()
        onNodeWithText("Options").assertExists()
        save(captureToImage(), "gallery-wide-dropdown-closed.png")
        onNodeWithText("Code").performClick()
        waitForIdle()
        save(captureToImage(), "gallery-wide-code.png")
        onNodeWithText("Preview").performClick()
        waitForIdle()
        onNodeWithText("Options").performClick()
        waitForIdle()
        onNodeWithText("My account").assertExists()
        save(captureToImage(), "gallery-wide-dropdown-open.png")
    }

    @Test
    fun compactGalleryDrawer() = runDesktopComposeUiTest(width = 420, height = 900) {
        setContent {
            UIKitRoot()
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
            UIKitRoot()
        }
        waitForIdle()
        onNodeWithContentDescription("Light theme").performClick()
        waitForIdle()
        save(captureToImage(), "gallery-app-light.png")
        onNodeWithContentDescription("Aurora theme").performClick()
        waitForIdle()
        save(captureToImage(), "gallery-app-aurora.png")
        onNodeWithContentDescription("Dark theme").performClick()
        waitForIdle()
        onNodeWithText("Home").performClick()
        waitForIdle()
        save(captureToImage(), "gallery-app-catalog.png")
    }
}
