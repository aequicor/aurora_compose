@file:OptIn(androidx.compose.ui.test.ExperimentalTestApi::class)

package ru.aequicor

import androidx.compose.runtime.*
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asSkiaBitmap
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.*
import androidx.compose.ui.test.v2.runDesktopComposeUiTest
import androidx.compose.ui.text.TextRange
import kotlin.test.Test
import kotlin.test.assertEquals
import org.jetbrains.skia.Image
import java.io.File
import ru.aequicor.uikit.components.text_fields.filled.AuroraSearchTextField
import ru.aequicor.uikit.theme.Aurora
import ru.aequicor.uikit.theme.AuroraTheme
import ru.aequicor.uikit.theme.ThemeMode
import ru.aequicor.uikit.tokens.AuroraStrings
import ru.aequicor.uikit.tokens.GalleryLanguage

class SuggestionSearchTest {
    @Test
    fun selectionFromTheInitiallyOpenListFocusesTheFieldAtTheEnd() =
        runDesktopComposeUiTest(width = 320, height = 480) {
            var value by mutableStateOf("")
            setContent {
                AuroraTheme(ThemeMode.AuroraLight) {
                    AuroraSearchTextField(value, { value = it }, "Project",
                        suggestions = listOf("Сайт студии"), initiallyExpanded = true)
                }
            }
            onNodeWithText("Сайт студии").performMouseInput { click() }
            val field = onNode(hasSetTextAction())
            field.assertIsFocused()
            field.assert(SemanticsMatcher.expectValue(SemanticsProperties.TextSelectionRange, TextRange(11)))
            onNodeWithTag("field-results").assertDoesNotExist()
            field.performTextInput("!")
            assertEquals("Сайт студии!", value)
        }

    @Test
    fun selectionRemainsEditableAcrossLanguagesWidthsAndThemes() {
        val output = File("build/visual-check/search-caret").apply { mkdirs() }
        for (width in listOf(320, 1280)) for (theme in ThemeMode.entries) {
            runDesktopComposeUiTest(width = width, height = 320) {
                var language by mutableStateOf(GalleryLanguage.Default)
                var value by mutableStateOf("")
                setContent {
                    AuroraTheme(theme) {
                        Box(Modifier.fillMaxSize().background(Aurora.colors.background)) {
                            AuroraSearchTextField(value, { value = it }, AuroraStrings.SearchTextFieldTitle.resolve(language),
                                placeholder = AuroraStrings.FieldFind.resolve(language),
                                suggestions = listOf(AuroraStrings.FieldStudio.resolve(language)))
                        }
                    }
                }
                val field = onNode(hasSetTextAction())
                for (locale in GalleryLanguage.entries) {
                    runOnUiThread { language = locale; value = "" }
                    field.performTouchInput { click() }
                    val bounds = field.fetchSemanticsNode().boundsInRoot
                    val name = AuroraStrings.FieldStudio.resolve(locale)
                    onNodeWithText(name).performTouchInput { click() }
                    field.assertIsFocused().assertTextEquals(name)
                    field.assert(SemanticsMatcher.expectValue(SemanticsProperties.TextSelectionRange, TextRange(name.length)))
                    assertEquals(bounds, field.fetchSemanticsNode().boundsInRoot)
                    output.resolve("$width-$theme-${locale.code}.png").writeBytes(
                        Image.makeFromBitmap(captureToImage().asSkiaBitmap()).encodeToData()!!.bytes)
                    field.performTextInput("!")
                    assertEquals("$name!", value)
                }
            }
        }
    }

    @Test
    fun customAcceptanceDoesNotReportSelectionAsAnEdit() =
        runDesktopComposeUiTest(width = 320, height = 480) {
            var value by mutableStateOf("Stu")
            val edits = mutableListOf<String>()
            val accepted = mutableListOf<String>()
            setContent {
                AuroraTheme(ThemeMode.AuroraLight) {
                    AuroraSearchTextField(value, { edits += it; value = it }, "Project",
                        suggestions = listOf("Studio"), onSelect = { accepted += it; value = it })
                }
            }
            val field = onNode(hasSetTextAction())
            field.performClick()
            field.performTextInputSelection(TextRange(1, 3))
            field.performImeAction()
            assertEquals(listOf("Studio"), accepted)
            assertEquals(emptyList(), edits)
            field.assertIsFocused()
            field.assert(SemanticsMatcher.expectValue(SemanticsProperties.TextSelectionRange, TextRange(6)))
            field.performTextInput("!")
            assertEquals(listOf("Studio!"), edits)
        }

    @Test
    fun mouseSelectionPlacesTheCaretAfterTheAcceptedName() =
        runDesktopComposeUiTest(width = 320, height = 480) {
            var value by mutableStateOf("")
            setContent {
                AuroraTheme(ThemeMode.AuroraLight) {
                    AuroraSearchTextField(value, { value = it }, "Project",
                        suggestions = listOf("Мобильное приложение", "Сайт студии"))
                }
            }
            val field = onNode(hasSetTextAction())
            field.performMouseInput { click() }
            onNodeWithText("Сайт студии").performMouseInput { click() }
            field.assertIsFocused().assertTextEquals("Сайт студии")
            field.assert(SemanticsMatcher.expectValue(SemanticsProperties.TextSelectionRange, TextRange(value.length)))
            onNodeWithTag("field-results").assertDoesNotExist()
            field.performTextInput("!")
            assertEquals("Сайт студии!", value)
        }

    @Test
    fun keyboardAcceptanceMovesTheCaretEvenWhenTheNameIsUnchanged() =
        runDesktopComposeUiTest(width = 320, height = 480) {
            var value by mutableStateOf("Studio")
            setContent {
                AuroraTheme(ThemeMode.AuroraDark) {
                    AuroraSearchTextField(value, { value = it }, "Project", suggestions = listOf("Studio"))
                }
            }
            val field = onNode(hasSetTextAction())
            field.performClick()
            field.performTextInputSelection(TextRange(2))
            field.performKeyInput { pressKey(Key.DirectionDown); pressKey(Key.Enter) }
            field.assertIsFocused()
            field.assert(SemanticsMatcher.expectValue(SemanticsProperties.TextSelectionRange, TextRange(6)))
            field.performTextInput("!")
            assertEquals("Studio!", value)
            // Ordinary editing must continue to respect an explicitly positioned caret.
            field.performTextInputSelection(TextRange(2))
            field.performTextInput("x")
            assertEquals("Stxudio!", value)
        }

    @Test
    fun typingKeepsTheQueryUntilTheUserAcceptsTheOriginalName() =
        runDesktopComposeUiTest(width = 320, height = 480) {
            var value by mutableStateOf("")
            setContent {
                AuroraTheme(ThemeMode.AuroraDark) {
                    AuroraSearchTextField(value, { value = it }, "Project",
                        suggestions = listOf("Aurora", "Aurora UI Kit", "Studio"))
                }
            }
            val field = onNode(hasSetTextAction())
            field.performTextInput("Aruora")
            onNodeWithText("Aurora UI Kit").assertIsDisplayed()
            assertEquals("Aruora", value)
            field.performTextReplacement("ыегвшщ")
            onNodeWithText("Studio").assertIsDisplayed()
            onNodeWithText("Aurora").assertDoesNotExist()
            assertEquals("ыегвшщ", value)
            field.performKeyInput { pressKey(Key.Enter) }
            assertEquals("Studio", value)
        }
}
