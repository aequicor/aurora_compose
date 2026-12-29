@file:OptIn(androidx.compose.ui.test.ExperimentalTestApi::class)

package ru.aequicor

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asSkiaBitmap
import androidx.compose.ui.test.*
import androidx.compose.ui.test.v2.runDesktopComposeUiTest
import org.jetbrains.skia.EncodedImageFormat
import org.jetbrains.skia.Image
import ru.aequicor.uikit.gallery.GalleryCatalog
import ru.aequicor.uikit.gallery.WorkbenchScreen
import ru.aequicor.uikit.theme.Aurora
import ru.aequicor.uikit.theme.AuroraTheme
import ru.aequicor.uikit.theme.ThemeMode
import ru.aequicor.uikit.tokens.AuroraStrings
import ru.aequicor.uikit.tokens.GalleryLanguage
import java.io.File
import kotlin.test.Test
import kotlin.test.assertTrue

class ApiDocumentationTest {
    private val group = GalleryCatalog.requireById("animated-collapsing-items")

    private fun DesktopComposeUiTest.snapshot(name: String) {
        val image = Image.makeFromBitmap(captureToImage().asSkiaBitmap())
        File("build/visual-check").apply { mkdirs() }.resolve("api-$name.png")
            .writeBytes(image.encodeToData(EncodedImageFormat.PNG)!!.bytes)
    }

    @Test
    fun menuReferenceSeparatesCommandsAndCheckboxes() {
        for (width in listOf(320, 1280)) runDesktopComposeUiTest(width = width, height = 1000) {
            setContent {
                AuroraTheme(if (width == 320) ThemeMode.AuroraDark else ThemeMode.AuroraLight) {
                    Box(Modifier.fillMaxSize().background(Aurora.colors.background)) {
                        WorkbenchScreen(GalleryCatalog.requireById("dropdown-menu"), {}, compact = width == 320)
                    }
                }
            }
            onNodeWithTag("usage-preview-0").assertIsDisplayed()
            onNodeWithTag("usage-code-0").assertDoesNotExist()
            for ((part, default) in listOf("AuroraDropdownMenuItem" to "true", "AuroraDropdownMenuCheckboxItem" to "false")) {
                val header = onNodeWithTag("parameters-$part")
                header.performScrollTo().performClick()
                val setting = onNodeWithTag("$part-0-closeOnSelect")
                setting.performScrollTo().assertIsDisplayed().assertTextContains("closeOnSelect")
                val row = setting.onParent()
                row.assert(hasAnyDescendant(hasText("Boolean", substring = true)))
                row.assert(hasAnyDescendant(hasText(default, substring = true)))
                onNodeWithTag("$part-0-textValue").performScrollTo()
                snapshot("$part-$width")
                header.performScrollTo().performClick()
                setting.assertDoesNotExist()
            }
        }
    }

    @Test
    fun commentsAlignWithParameters() = runDesktopComposeUiTest(width = 1280, height = 900) {
        setContent {
            AuroraTheme(ThemeMode.AuroraLight) {
                Box(Modifier.fillMaxSize().background(Aurora.colors.background)) {
                    WorkbenchScreen(group, {})
                }
            }
        }
        onNodeWithText("itemKey: (T) → Any = { it }", useUnmergedTree = true).performScrollTo()
        onNodeWithText("expanded: Boolean? = null").assertIsDisplayed()
        onNodeWithText("onExpandedChange: (Boolean) → Unit = {}").assertIsDisplayed()
        snapshot("wide")
        val comments = onAllNodesWithText("/** ", substring = true, useUnmergedTree = true)
        comments.assertCountEquals(16)
        val title = onNodeWithText("title: String", useUnmergedTree = true).fetchSemanticsNode().boundsInRoot
        val first = comments[0].fetchSemanticsNode().boundsInRoot
        assertTrue(first.left > title.right && first.top == title.top)
    }

    @Test
    fun languageSwitchUpdatesEachCommentOnTheOpenPage() = runDesktopComposeUiTest(width = 1280, height = 900) {
        setContent { TestGallery() }
        onNodeWithTag("catalog-search").performTextInput(group.id)
        onAllNodesWithText(group.page.title.en).onFirst().performClick()
        onNodeWithTag("catalog-search").performTextClearance()
        val entries = requireNotNull(group.page.spec).api
        onNodeWithText(entries.last().signature, useUnmergedTree = true).performScrollTo()
        for (language in GalleryLanguage.entries) {
            onNodeWithContentDescription(language.nativeName).performClick()
            for (entry in entries) {
                onNodeWithText(entry.signature).assertTextEquals(
                    entry.signature, "/** ${entry.description.resolve(language)} */",
                )
            }
            if (language == GalleryLanguage.German) snapshot("de")
        }
    }

    @Test
    fun compactApiShowsLongDefaultsAndRequiredNullableParameters() = runDesktopComposeUiTest(width = 320, height = 900) {
        setContent {
            AuroraTheme(ThemeMode.AuroraDark) {
                Box(Modifier.fillMaxSize().background(Aurora.colors.background)) {
                    WorkbenchScreen(GalleryCatalog.requireById("icon-button"), {}, compact = true)
                }
            }
        }
        onNodeWithText("interactionSource: MutableInteractionSource = remember { MutableInteractionSource() }")
            .performScrollTo().assertIsDisplayed()
        onNodeWithText("shape: Shape? = null").assertIsDisplayed()
        onNodeWithText("contentDescription: String?").assertIsDisplayed()
        snapshot("defaults-compact")
    }

    @Test
    fun compactOverloadsKeepCommentsBelowTheirOwnParameters() = runDesktopComposeUiTest(width = 320, height = 800) {
        val menu = GalleryCatalog.requireById("dropdown-menu")
        setContent {
            AuroraTheme(ThemeMode.AuroraDark) {
                Box(Modifier.fillMaxSize().background(Aurora.colors.background)) {
                    WorkbenchScreen(menu, {}, compact = true)
                }
            }
        }
        onAllNodesWithText("AuroraDropdownMenuTrigger(").assertCountEquals(2)
        onAllNodesWithText("/** ", substring = true, useUnmergedTree = true).assertCountEquals(13)
        val comment = onNodeWithText("/** ${AuroraStrings.ApiTriggerStyle.ru} */", useUnmergedTree = true)
            .performScrollTo().assertIsDisplayed()
        val signature = onNodeWithText("style: AuroraDropdownMenuTriggerStyle", useUnmergedTree = true)
            .assertIsDisplayed().fetchSemanticsNode().boundsInRoot
        val text = comment.fetchSemanticsNode().boundsInRoot
        assertTrue(text.top > signature.bottom && text.left == signature.left && text.right <= 320f)
        snapshot("compact")
    }
}
