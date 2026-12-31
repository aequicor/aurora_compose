package ru.aequicor

import androidx.compose.ui.test.isPopup

import androidx.compose.ui.test.hasAnyAncestor

import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasContentDescription

import androidx.compose.runtime.Composable
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.asSkiaBitmap
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.click
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onChildAt
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.performKeyInput
import androidx.compose.ui.test.performMouseInput
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.pressKey
import androidx.compose.ui.test.requestFocus
import androidx.compose.ui.test.v2.runDesktopComposeUiTest
import org.jetbrains.skia.EncodedImageFormat
import org.jetbrains.skia.Image
import ru.aequicor.uikit.gallery.GalleryCatalog
import ru.aequicor.uikit.gallery.initialComponentId
import ru.aequicor.uikit.gallery.GalleryPreferences
import ru.aequicor.uikit.gallery.UIKitRoot
import java.io.File
import kotlin.test.Test
import kotlin.test.assertEquals

private class MemoryPreferences(val data: MutableMap<String, String> = mutableMapOf()) : GalleryPreferences {
    override fun read(key: String) = data[key]
    override fun write(key: String, value: String) {
        data[key] = value
    }
}

// Gallery tests must neither read nor change the developer's saved appearance.
@Composable
internal fun TestGallery() {
    UIKitRoot(preferences = remember { MemoryPreferences(mutableMapOf("language" to "en")) })
}

@OptIn(ExperimentalTestApi::class)
class GalleryPreferencesTest {
    private val latest = GalleryCatalog.requireById(requireNotNull(initialComponentId))

    @Test
    fun russianIsDefaultAndExplicitChoicesSurviveRecreatingTheGallery() = runDesktopComposeUiTest(width = 1280, height = 900) {
        val saved = mutableMapOf<String, String>()
        val launch = mutableIntStateOf(0)
        setContent {
            key(launch.intValue) {
                UIKitRoot(preferences = remember { MemoryPreferences(saved) })
            }
        }
        fun capture(name: String) {
            waitForIdle()
            val image = Image.makeFromBitmap(captureToImage().asSkiaBitmap())
            val dir = File("build/visual-check").apply { mkdirs() }
            dir.resolve("language-$name.png").writeBytes(image.encodeToData(EncodedImageFormat.PNG)!!.bytes)
        }

        onNodeWithContentDescription("Светлая тема").assertIsSelected()
        onNodeWithContentDescription("Русский").assertIsSelected()
        onNodeWithTag("toolbar-title").assertTextEquals(latest.toolbarTitle.ru)
        onNodeWithText(latest.page.description.ru).assertExists()
        assertEquals(emptyMap(), saved)
        capture("ru-light")
        onNodeWithTag("group-Components/ai-chat").onChildAt(0).performScrollTo().assertIsDisplayed().performClick()
        onNodeWithTag("catalog-Components/ai-chat").performScrollToNode(hasTestTag("catalog-card-todo-list"))
        onNodeWithTag("catalog-card-todo-list").performScrollTo().performClick()
        onNode(hasText("План работы") and hasAnyAncestor(hasTestTag("live-preview"))).assertExists()
        onNodeWithContentDescription("Тёмная тема").performMouseInput { click(center) }
        onNodeWithText("Код").performClick()
        onNodeWithText("title = \"План работы\"", substring = true).assertExists()
        val english = onNodeWithContentDescription("English")
        english.requestFocus()
        english.performKeyInput { pressKey(Key.Enter) }
        english.assertIsSelected()
        onNode(hasContentDescription("Copy") and hasAnyAncestor(hasTestTag("property-editor"))).assertExists()
        onNodeWithText("title = \"Implementation plan\"", substring = true).assertExists()
        assertEquals(mapOf("language" to "en", "theme" to "dark"), saved)

        runOnUiThread { launch.intValue++ }
        onNodeWithContentDescription("Dark theme").assertIsSelected()
        english.assertIsSelected()
        onNodeWithTag("toolbar-title").assertTextEquals(latest.toolbarTitle.en)
        onNodeWithText(latest.page.description.en).assertExists()
        capture("en-dark-restored")
        onNodeWithContentDescription("Light theme").performClick()
        onNodeWithContentDescription("Русский").performClick()
        runOnUiThread { launch.intValue++ }
        onNodeWithContentDescription("Светлая тема").assertIsSelected()
        onNodeWithContentDescription("Русский").assertIsSelected()
        assertEquals(mapOf("language" to "ru", "theme" to "light"), saved)
        onNodeWithText("Компоненты").performClick()
        onAllNodesWithText("Выпадающее меню").onFirst().performScrollTo().performClick()
        onNodeWithTag("menu-trigger").assertTextEquals("Параметры").performClick()
        onNode(hasText("Мой аккаунт") and hasAnyAncestor(isPopup())).assertExists()
        onNodeWithText("Выйти").assertExists()
        capture("ru-menu")
    }

    @Test
    fun invalidPreferencesFallBackAndTouchChangesLanguage() = runDesktopComposeUiTest(width = 320, height = 800) {
        val preferences = MemoryPreferences(mutableMapOf("theme" to "old", "language" to "unknown"))
        setContent { UIKitRoot(preferences = preferences) }
        onNodeWithContentDescription("Светлая тема").assertIsSelected()
        onNodeWithContentDescription("Русский").assertIsSelected()
        onNodeWithContentDescription("Открыть меню").assertExists()
        onNodeWithTag("toolbar-title").assertTextEquals(latest.toolbarTitle.ru)
        onNodeWithText(latest.page.description.ru).assertExists()
        val image = Image.makeFromBitmap(captureToImage().asSkiaBitmap())
        File("build/visual-check").apply { mkdirs() }.resolve("language-ru-compact.png")
            .writeBytes(image.encodeToData(EncodedImageFormat.PNG)!!.bytes)
        onNodeWithContentDescription("Открыть меню").performClick()
        onNodeWithText("Главная").assertExists()
        onNodeWithContentDescription("English").performTouchInput { click() }
        onNodeWithText("Home").assertExists()
    }
}
