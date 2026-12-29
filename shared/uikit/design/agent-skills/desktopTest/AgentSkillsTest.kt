@file:OptIn(androidx.compose.ui.test.ExperimentalTestApi::class)
@file:Suppress("DEPRECATION")

package ru.aequicor

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asSkiaBitmap
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.platform.ClipboardManager
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.test.*
import androidx.compose.ui.test.v2.runDesktopComposeUiTest
import androidx.compose.ui.text.AnnotatedString
import org.jetbrains.skia.EncodedImageFormat
import org.jetbrains.skia.Image
import ru.aequicor.uikit.gallery.*
import ru.aequicor.uikit.theme.*
import java.io.File
import kotlin.test.*

class AgentSkillsTest {
    private fun DesktopComposeUiTest.snapshot(name: String) {
        val data = Image.makeFromBitmap(captureToImage().asSkiaBitmap()).encodeToData(EncodedImageFormat.PNG)!!
        File("build/visual-check").apply { mkdirs() }.resolve("skills-$name.png").writeBytes(data.bytes)
    }

    @Test
    fun opensFromDesignAndCopiesRepositoryFiles() = runDesktopComposeUiTest(width = 1280, height = 900) {
        val clipboard = object : ClipboardManager {
            var value: AnnotatedString? = null
            override fun getText() = value
            override fun setText(annotatedString: AnnotatedString) { value = annotatedString }
        }
        setContent { CompositionLocalProvider(LocalClipboardManager provides clipboard) { TestGallery() } }
        onNodeWithText("Design System").performClick()
        onNodeWithTag("catalog-Design").performScrollToNode(hasTestTag("catalog-card-agent-skills"))
        onNodeWithTag("catalog-card-agent-skills").performScrollTo().performClick()
        onNodeWithTag("toolbar-title").assertTextEquals("Agent skills")
        val files = File("../skills").listFiles()!!.map { it.resolve("SKILL.md") }
            .filter { file ->
                if (!file.isFile) return@filter false
                val lines = file.readLines()
                lines.firstOrNull() == "---" && lines.drop(1).takeWhile { it != "---" }
                    .any { it.trim() == "aurora-ui: \"true\"" }
            }
        assertTrue(files.isNotEmpty())
        onNodeWithText("${files.size} / ${files.size}").assertExists()
        snapshot("catalog")
        for (file in files) {
            val id = file.parentFile.name
            onNodeWithTag("skill-$id").assertExists()
            onNodeWithContentDescription("Copy $id").performScrollTo().performClick()
            assertEquals(file.readText(), clipboard.value?.text, id)
            onNodeWithTag("skill-body-$id").assertDoesNotExist()
        }
        val search = onNodeWithTag("skill-search").performScrollTo()
        search.performTextInput("Prüfliste")
        onNodeWithText("No matching skills").assertExists()
        onNodeWithContentDescription("Deutsch").performClick()
        onNodeWithTag("skill-visual-self-check").assertExists()
        search.performTextReplacement("checklist Prüfliste")
        onNodeWithTag("skill-visual-self-check").assertIsDisplayed()
        snapshot("search-de")
        search.performTextReplacement("сруслдшые Prüflsite")
        onNodeWithTag("skill-visual-self-check").assertIsDisplayed()
        snapshot("corrected")
        onNodeWithContentDescription("English").performClick()
        search.performTextReplacement("AuroraTextInput")
        val header = onNodeWithTag("skill-catalog-component")
        header.assertIsDisplayed().requestFocus()
        header.performKeyInput { pressKey(Key.Enter) }
        onNodeWithText("Адаптация к Aurora").performScrollTo().assertIsDisplayed()
        snapshot("adaptation")
        header.performScrollTo().performClick()
        onNodeWithTag("skill-body-catalog-component").assertDoesNotExist()
        search.performTextReplacement("missing-skill-000")
        onNodeWithText("No matching skills").assertExists()
        search.performTextClearance()
        onNodeWithText("Commands").performScrollTo().performClick()
        onNodeWithText("python3 scripts/catalog.py check", substring = true).assertExists()
    }

    @Test
    fun compactRussianGuideAndTouch() = runDesktopComposeUiTest(width = 320, height = 780) {
        setContent {
            AuroraTheme(ThemeMode.AuroraDark) {
                Box(Modifier.fillMaxSize().background(Aurora.colors.background)) {
                    WorkbenchScreen(GalleryCatalog.requireById("agent-skills"), {}, compact = true)
                }
            }
        }
        val search = onNodeWithTag("skill-search")
        search.performTextInput("Визуальная самопроверка")
        onNodeWithTag("skill-catalog-component").assertDoesNotExist()
        val row = onNodeWithTag("skill-visual-self-check").performScrollTo()
        row.performTouchInput { click(centerLeft) }
        onNodeWithText("Физическая самопроверка результата").performScrollTo().assertIsDisplayed()
        snapshot("compact")
    }
}
