@file:OptIn(androidx.compose.ui.test.ExperimentalTestApi::class)

package ru.aequicor

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asSkiaBitmap
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.test.*
import androidx.compose.ui.test.v2.runDesktopComposeUiTest
import java.io.File
import kotlin.test.*
import org.jetbrains.skia.Image
import ru.aequicor.uikit.gallery.*
import ru.aequicor.uikit.theme.*
import ru.aequicor.uikit.tokens.AuroraStrings

class UsageInteractionTest {
    private fun DesktopComposeUiTest.show(id: String, compact: Boolean = false) {
        setContent {
            AuroraTheme(if (compact) ThemeMode.AuroraDark else ThemeMode.AuroraLight) {
                Box(Modifier.fillMaxSize().background(Aurora.colors.background)) {
                    WorkbenchScreen(GalleryCatalog.requireById(id), {}, compact = compact)
                }
            }
        }
    }

    private fun demo(index: Int) = hasAnyAncestor(hasTestTag("usage-preview-$index"))

    private fun DesktopComposeUiTest.save(name: String) {
        val png = Image.makeFromBitmap(captureToImage().asSkiaBitmap()).encodeToData()!!
        File("build/visual-check/usage").apply { mkdirs() }.resolve("$name.png").writeBytes(png.bytes)
    }

    @Test
    fun menuChoiceSurvivesCodeAndLocalResetLeavesOtherExamplesAlone() {
        for (width in listOf(320, 1280)) runDesktopComposeUiTest(width = width, height = 940) {
            show("dropdown-menu", width == 320)
            onNodeWithTag("edit-text").performTextReplacement("Файл")
            val first = onNode(hasClickAction() and demo(0))
            val second = onNode(hasClickAction() and demo(1))
            first.performScrollTo().assertTextEquals("По названию").performClick()
            save("sort-open-$width")
            onNode(hasText("По дате") and hasAnyAncestor(isPopup())).performClick()
            first.assertTextEquals("По дате")
            second.performScrollTo().performTouchInput { click() }
            onNode(hasText("По названию") and hasAnyAncestor(isPopup())).performTouchInput { click() }
            second.assertTextEquals("По названию")
            val toggle = onNodeWithTag("usage-toggle-0").performScrollTo()
            toggle.requestFocus().performKeyInput { pressKey(Key.Enter) }
            onNodeWithTag("usage-code-0").performScrollTo().assertIsDisplayed()
            first.assertTextEquals("По дате")
            save("sort-code-$width")
            toggle.performScrollTo().performClick()
            onNodeWithTag("usage-code-0").assertDoesNotExist()
            first.assertTextEquals("По дате")
            onNodeWithTag("usage-reset-0").performTouchInput { click() }
            first.assertTextEquals("По названию")
            second.assertTextEquals("По названию")
            onNodeWithTag("menu-trigger").assertTextEquals("Файл")
        }
    }

    @Test
    fun formInputsValidationAndResetAreLocal() = runDesktopComposeUiTest(width = 1100, height = 940) {
        show("outlined-text-field")
        val first = onNode(hasSetTextAction() and demo(0))
        val required = onNode(hasSetTextAction() and demo(1))
        val error = onNode(hasText(AuroraStrings.EnterValue.ru) and demo(1))
        first.performScrollTo().performTextReplacement("Проект А")
        onNode(hasText(AuroraStrings.Save.ru) and demo(1)).performScrollTo().performClick()
        error.assertIsDisplayed()
        required.performTextReplacement("Проект Б")
        error.assertDoesNotExist()
        onNodeWithTag("usage-toggle-1").performScrollTo().performClick()
        required.assertTextContains("Проект Б")
        onNodeWithTag("usage-reset-1").performScrollTo().performClick()
        first.assertTextContains("Проект А")
        required.assertTextContains("")
        error.assertDoesNotExist()
        onNodeWithTag("usage-code-1").assertExists()
    }

    @Test
    fun counterControlsOnlyChangeTheirOwnBadge() = runDesktopComposeUiTest(width = 320, height = 900) {
        show("badge", compact = true)
        onNode(hasContentDescription(AuroraStrings.MoreUnread.ru) and demo(0)).performScrollTo().performClick()
        onNode(hasText("99+") and demo(0)).assertIsDisplayed()
        onNode(hasText(AuroraStrings.SwitchStatus.ru) and demo(1)).performScrollTo().performClick()
        onNode(hasText(AuroraStrings.Done.ru) and demo(1)).assertIsDisplayed()
        onNode(hasText("99+") and demo(0)).assertExists()
    }
}
