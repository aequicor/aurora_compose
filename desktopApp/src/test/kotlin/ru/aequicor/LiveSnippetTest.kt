@file:OptIn(androidx.compose.ui.test.ExperimentalTestApi::class)
@file:Suppress("DEPRECATION")

package ru.aequicor

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asSkiaBitmap
import androidx.compose.ui.platform.ClipboardManager
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.*
import androidx.compose.ui.test.v2.runDesktopComposeUiTest
import androidx.compose.ui.text.AnnotatedString
import java.io.File
import kotlin.test.*
import org.jetbrains.skia.Image
import ru.aequicor.uikit.gallery.*
import ru.aequicor.uikit.theme.*
import ru.aequicor.uikit.tokens.AuroraStrings

class LiveSnippetTest {
    private val output = File("build/visual-check/snippets").apply { mkdirs() }
    private val clipboard = object : ClipboardManager {
        var copied: AnnotatedString? = null
        override fun getText() = copied
        override fun setText(annotatedString: AnnotatedString) { copied = annotatedString }
    }

    private fun DesktopComposeUiTest.show(id: () -> String) {
        setContent {
            CompositionLocalProvider(LocalClipboardManager provides clipboard) {
                AuroraTheme(ThemeMode.AuroraLight) {
                    Box(Modifier.fillMaxSize().background(Aurora.colors.background)) {
                        key(id()) { WorkbenchScreen(GalleryCatalog.requireById(id()), {}) }
                    }
                }
            }
        }
    }

    private fun DesktopComposeUiTest.copy(name: String): String {
        val code = onNodeWithTag("component-code").fetchSemanticsNode().config[SemanticsProperties.Text].single().text
        clipboard.copied = null
        onNode(hasContentDescription(AuroraStrings.Copy.ru) and hasAnyAncestor(hasTestTag("property-editor")))
            .assertIsDisplayed().performClick()
        waitForIdle()
        assertEquals(code, clipboard.copied?.text, name)
        output.resolve("$name.txt").writeText(code)
        return code
    }

    @Test
    fun usageExamplesExpandAndCopyIndependentlyOfTheEditor() = runDesktopComposeUiTest(width = 1280, height = 960) {
        var id by mutableStateOf("button")
        show { id }
        val guides = File("build/visual-check/usage").apply { mkdirs() }
        for (entry in GalleryCatalog.bySection(GallerySection.Components)) {
            runOnUiThread { id = entry.id }
            if (id == "dropdown-menu") onNodeWithTag("edit-text").performTextReplacement("Файл")
            for ((index, topic) in requireNotNull(entry.page.spec).usage.withIndex()) {
                val section = onNodeWithTag("usage-$index")
                section.performScrollTo().assertIsDisplayed()
                onNode(hasText(topic.title.ru) and hasAnyAncestor(hasTestTag("usage-$index")) and
                    SemanticsMatcher.keyIsDefined(SemanticsProperties.Heading)).assertIsDisplayed()
                val preview = onNodeWithTag("usage-preview-$index").assertIsDisplayed()
                val controls = (hasSetTextAction() or hasClickAction()) and hasAnyAncestor(hasTestTag("usage-preview-$index"))
                assertTrue(onAllNodes(controls).fetchSemanticsNodes().isNotEmpty(), "$id $index")
                val toggle = onNodeWithTag("usage-toggle-$index")
                val block = onNodeWithTag("usage-code-$index")
                block.assertDoesNotExist()
                toggle.performClick()
                preview.assertExists()
                block.performScrollTo().assertIsDisplayed()
                val inside = hasAnyAncestor(hasTestTag("usage-code-$index"))
                val code = onNode(hasText(requireNotNull(entry.page.codeName), substring = true) and inside)
                    .fetchSemanticsNode().config[SemanticsProperties.Text].single().text
                clipboard.copied = null
                onNode(hasContentDescription(AuroraStrings.Copy.ru) and inside).performClick()
                waitForIdle()
                assertEquals(code, clipboard.copied?.text, topic.title.ru)
                assertFalse("AuroraStrings." in code)
                assertFalse("UsageExamples." in code)
                assertFalse(".forCode(" in code)
                guides.resolve("$id-$index.txt").writeText(code)
                if (id == "dropdown-menu" && index == 1 || id == "search-text-field" && index == 1) {
                    val image = Image.makeFromBitmap(captureToImage().asSkiaBitmap()).encodeToData()!!
                    guides.resolve("$id.png").writeBytes(image.bytes)
                }
                toggle.performScrollTo().performClick()
                block.assertDoesNotExist()
            }
            if (id == "dropdown-menu") onNodeWithTag("menu-trigger").assertTextEquals("Файл")
        }
    }

    private fun demo(index: Int) = hasAnyAncestor(hasTestTag("usage-preview-$index"))

    private fun DesktopComposeUiTest.toggleExample(index: Int) {
        onNodeWithTag("usage-toggle-$index").performScrollTo().performClick()
    }

    private fun DesktopComposeUiTest.copyExample(index: Int, name: String): String {
        val code = onNodeWithTag("usage-source-$index").fetchSemanticsNode()
            .config[SemanticsProperties.Text].single().text
        clipboard.copied = null
        onNode(hasContentDescription(AuroraStrings.Copy.ru) and hasAnyAncestor(hasTestTag("usage-code-$index")))
            .performScrollTo().performClick()
        waitForIdle()
        assertEquals(code, clipboard.copied?.text, name)
        assertFalse(".forCode(" in code)
        File("build/visual-check/usage").apply { mkdirs() }.resolve("current-$name.txt").writeText(code)
        return code
    }

    @Test
    fun menuSourceUpdatesBeforeOpeningWhileOpenAndOnReset() = runDesktopComposeUiTest(width = 1280, height = 960) {
        show { "dropdown-menu" }
        val trigger = onNode(hasClickAction() and demo(0))
        fun choose(label: String) {
            trigger.performScrollTo().performClick()
            onNode(hasText(label) and hasAnyAncestor(isPopup())).performClick()
        }
        choose("По дате")
        toggleExample(0)
        val byDate = copyExample(0, "sort-date")
        assertContains(byDate, "mutableStateOf(\"По дате\")")
        assertContains(byDate, "onClick = { selected = label }")
        choose("По названию")
        val byName = copyExample(0, "sort-name")
        assertContains(byName, "mutableStateOf(\"По названию\")")
        assertNotEquals(byName, byDate)
        choose("По дате")
        onNodeWithTag("usage-reset-0").performScrollTo().performClick()
        assertEquals(byName, copyExample(0, "sort-reset"))
    }

    @Test
    fun menuSettingsUpdateTogetherWhileTheSourceIsVisible() = runDesktopComposeUiTest(width = 1200, height = 980) {
        show { "dropdown-menu" }
        toggleExample(3)
        val source = onNodeWithTag("usage-source-3")
        onNode(hasClickAction() and demo(3)).performScrollTo().performClick()
        source.assertTextContains("var open by remember { mutableStateOf(true) }", substring = true)
        onNode(hasText(AuroraStrings.StatusBar.ru) and hasAnyAncestor(isPopup())).performClick()
        onNode(hasText(AuroraStrings.Right.ru) and hasAnyAncestor(isPopup())).performClick()
        val snapshot = copyExample(3, "settings")
        assertContains(snapshot, "var open by remember { mutableStateOf(false) }")
        assertContains(snapshot, "var statusBar by remember { mutableStateOf(false) }")
        assertContains(snapshot, "var panel by remember { mutableStateOf(\"right\") }")
        onNodeWithTag("usage-3").performScrollTo()
        val image = Image.makeFromBitmap(captureToImage().asSkiaBitmap()).encodeToData()!!
        output.resolve("current-settings.png").writeBytes(image.bytes)
    }

    @Test
    fun fieldSnapshotsEscapeTextAndNeverCopyPasswords() = runDesktopComposeUiTest(width = 1080, height = 920) {
        var page by mutableStateOf("outlined-text-area")
        show { page }
        val field = onNode(hasSetTextAction() and demo(0))
        toggleExample(0)
        val value = "Путь: \"C:\\\$folder\"\n\${1 + 1}"
        field.performScrollTo().performTextReplacement(value)
        val source = copyExample(0, "escaped")
        val dollar = '$'
        assertContains(source, """mutableStateOf("Путь: \"C:\\\${dollar}folder\"\n\${dollar}{1 + 1}")""")
        toggleExample(0)
        toggleExample(1)
        assertFalse(copyExample(1, "independent").contains("folder"))
        runOnUiThread { page = "password-text-field" }
        for (i in 0..1) {
            val secret = "hidden-value-$i"
            onNode(hasSetTextAction() and demo(i)).performScrollTo().performTextReplacement(secret)
            toggleExample(i)
            val passwordCode = copyExample(i, "masked-$i")
            assertFalse(passwordCode.contains(secret))
            assertContains(passwordCode, "mutableStateOf(\"\")")
        }
    }

    @Test
    fun collectionsFlagsAndNullableValuesRoundTrip() = runDesktopComposeUiTest(width = 1280, height = 980) {
        var page by mutableStateOf("tags-text-field")
        show { page }
        onNode(hasSetTextAction() and demo(0)).performScrollTo().performTextReplacement("Compose")
        onNode(hasContentDescription(AuroraStrings.FieldAddTag.ru) and demo(0)).performClick()
        toggleExample(0)
        assertContains(copyExample(0, "tags"), "listOf(\"UI\", \"UX\", \"Compose\")")
        runOnUiThread { page = "card" }
        toggleExample(0)
        assertContains(copyExample(0, "before-payment"), "mutableStateOf<Boolean?>(null)")
        onNode(hasText(AuroraStrings.MarkPaid.ru) and demo(0)).performScrollTo().performClick()
        assertContains(copyExample(0, "paid"), "mutableStateOf<Boolean?>(true)")
        runOnUiThread { page = "animated-collapsing-items" }
        onNode(hasText(AuroraStrings.People.ru) and demo(1)).performScrollTo().performClick()
        onNode(hasText(AuroraStrings.Tasks.ru) and demo(1)).performScrollTo().performClick()
        toggleExample(1)
        assertContains(copyExample(1, "expanded"), "setOf(0, 1)")
        runOnUiThread { page = "badge" }
        onNode(hasContentDescription(AuroraStrings.MoreUnread.ru) and demo(0)).performScrollTo().performClick()
        toggleExample(0)
        assertContains(copyExample(0, "badge"), "mutableIntStateOf(100)")
    }

    @Test
    fun everyComponentCopiesCurrentCode() = runDesktopComposeUiTest(width = 1200, height = 920) {
        var id by mutableStateOf("button")
        show { id }
        for (entry in GalleryCatalog.bySection(GallerySection.Components)) {
            runOnUiThread { id = entry.id }
            onNode(hasText("Код") and hasAnyAncestor(hasTestTag("property-editor")) and
                SemanticsMatcher.keyIsDefined(SemanticsProperties.Selected)).performClick()
            val original = copy(id)
            if (id == "chat-reference") {
                // The default demo edits the actual object in a draft. The standalone
                // rendering API remains available in both message examples.
                assertContains(original, "AuroraPromptComposer(")
                assertContains(original, "MessageReference(")
                assertContains(original, "QuoteMarker")
                assertContains(original, "quotes = listOf(quote)")
            } else if (id == "chat-reply") {
                assertContains(original, "AuroraPromptComposer(")
                assertContains(original, "MessageReference(")
                assertContains(original, "replyTo = source")
                assertTrue("QuoteMarker" !in original)
            } else assertContains(original, requireNotNull(entry.page.codeName) + "(")
            onNode(hasText("Свойства") and hasAnyAncestor(hasTestTag("property-editor"))).performClick()
            when (id) {
                "button", "badge", "text", "dropdown-menu", "tooltip" -> onNodeWithTag("edit-text").performTextReplacement("Пример № 2")
                "card" -> onNodeWithTag("edit-content").performTextReplacement("Пример № 2")
                "icon-button" -> onNodeWithTag("edit-contentDescription").performTextReplacement("Пример № 2")
                "chat-message", "prompt-composer", "chat-reference", "chat-reply", "thinking" -> onNodeWithTag("edit-text").performTextReplacement("Пример № 2")
                "chat-attachment", "model-option" -> onNodeWithTag("edit-name").performTextReplacement("Пример № 2")
                "chat-code" -> onNodeWithTag("edit-source").performTextReplacement("Пример № 2")
                "agent-request" -> onNodeWithTag("edit-prompt").performTextReplacement("Пример № 2")
                "model-picker" -> onNodeWithTag("edit-engineLabel").performTextReplacement("Пример № 2")
                "todo-item", "suggestion-item", "tool-call", "tool-output", "work-step",
                "message-actions", "work-history", "chat-suggestions", "tool-result", "todo-list",
                "animated-collapsing-items" -> onNodeWithTag("edit-title").performTextReplacement("Пример № 2")
                "pagination" -> {
                    onNodeWithTag("edit-pageCount").performClick()
                    onNodeWithTag("edit-pageCount-1").performClick()
                }
                "select" -> onNodeWithTag("edit-placeholder").performTextReplacement("Пример № 2")
                "streaming-text" -> onNodeWithTag("edit-activeLabel").performTextReplacement("Пример № 2")
                else -> onNodeWithTag("edit-label").performTextReplacement("Пример № 2")
            }
            onNode(hasText("Код") and hasAnyAncestor(hasTestTag("property-editor")) and
                SemanticsMatcher.keyIsDefined(SemanticsProperties.Selected)).performClick()
            val edited = copy("$id-edited")
            assertNotEquals(original, edited)
            if (id == "pagination") assertContains(edited, "AuroraPagination(page, 8,")
            else assertContains(edited, "\"Пример № 2\"")
            onNodeWithTag("preview-reset").performClick()
            assertEquals(original, copy("$id-reset"))
        }
    }

    @Test
    fun menuCopiesEscapedTextStyleAndChoices() = runDesktopComposeUiTest(width = 1280, height = 920) {
        show { "dropdown-menu" }
        onNodeWithTag("edit-text").performTextReplacement("Файл \"A\" \\ \$folder")
        onNodeWithTag("edit-style").performClick()
        onNodeWithTag("edit-style-2").performClick()
        onNodeWithTag("menu-trigger").performClick()
        onNodeWithText(AuroraStrings.CompactRows.ru).performClick()
        if (onAllNodes(hasText(AuroraStrings.Profile.ru) and hasAnyAncestor(isPopup())).fetchSemanticsNodes().isNotEmpty()) {
            onNode(hasText(AuroraStrings.Profile.ru) and hasAnyAncestor(isPopup())).performClick()
        }
        onNodeWithTag("edit-disabled").performClick()
        onNode(hasText("Код") and hasAnyAncestor(hasTestTag("property-editor")) and
                SemanticsMatcher.keyIsDefined(SemanticsProperties.Selected)).performClick()
        val edited = copy("menu-custom")
        assertContains(edited, "text = \"Файл \\\"A\\\" \\\\ \\\$folder\"")
        assertContains(edited, "style = AuroraDropdownMenuTriggerStyle.Underlined")
        assertContains(edited, "disabled = true")
        assertContains(edited, "var compact by remember { mutableStateOf(true) }")
    }

    @Test
    fun codeStaysLiveOnDirectInteraction() = runDesktopComposeUiTest(width = 1280, height = 920) {
        show { "icon-button" }
        onNodeWithTag("edit-icon").performClick()
        onNodeWithTag("edit-icon-2").performClick()
        onNodeWithTag("edit-contentDescription").performTextReplacement("Найти")
        onNode(hasText("Код") and hasAnyAncestor(hasTestTag("property-editor")) and
                SemanticsMatcher.keyIsDefined(SemanticsProperties.Selected)).performClick()
        val initial = copy("icon-search")
        assertContains(initial, "icon = AuroraIcons.Search")
        assertContains(initial, "mutableStateOf(false)")
        onNodeWithContentDescription("Найти").performClick()
        assertContains(copy("icon-selected"), "mutableStateOf(true)")
        val png = Image.makeFromBitmap(captureToImage().asSkiaBitmap()).encodeToData()!!
        output.resolve("live-code.png").writeBytes(png.bytes)
    }

    @Test
    fun selectedVariantsAndNestedDataAreCopied() = runDesktopComposeUiTest(width = 1280, height = 960) {
        var id by mutableStateOf("button")
        show { id }
        fun choose(name: String, index: Int) {
            onNodeWithTag("edit-$name").performClick()
            onNodeWithTag("edit-$name-$index").performClick()
        }
        fun code() = onNode(hasText("Код") and hasAnyAncestor(hasTestTag("property-editor")) and
                SemanticsMatcher.keyIsDefined(SemanticsProperties.Selected)).performClick()

        choose("style", 2)
        onNodeWithTag("edit-leadingIcon").performClick()
        code()
        val button = copy("secondary")
        assertContains(button, "AuroraButtonStyle.Secondary")
        assertContains(button, "leadingIcon = AuroraIcons.Play")
        onNodeWithTag("preview-state").performClick()
        onNodeWithText(AuroraStrings.ButtonPressed.ru).performClick()
        assertContains(copy("pressed"), "PressInteraction.Press")

        runOnUiThread { id = "card" }
        choose("contentPadding", 4)
        onNodeWithTag("edit-onClick").performClick()
        code()
        val card = copy("padded-card")
        assertContains(card, "contentPadding = PaddingValues(24.dp)")
        assertContains(card, "onClick = null")

        runOnUiThread { id = "badge" }
        choose("containerColor", 1)
        choose("contentColor", 3)
        code()
        val badge = copy("badge-colors")
        assertContains(badge, "containerColor = Aurora.colors.primary,")
        assertContains(badge, "contentColor = Aurora.colors.surface,")

        runOnUiThread { id = "filled-text-field" }
        onNodeWithTag("edit-leadingIcon").performClick()
        onNodeWithTag("edit-clearable").performClick()
        onNodeWithTag("edit-errorText").performTextReplacement("Неверный город")
        code()
        val filled = copy("filled-error")
        assertContains(filled, "errorText = \"Неверный город\"")
        assertContains(filled, "leadingIcon = null")
        assertContains(filled, "clearable = false")

        runOnUiThread { id = "tags-text-field" }
        onNodeWithTag("edit-value").performTextReplacement("Compose")
        code()
        onAllNodesWithContentDescription(AuroraStrings.FieldAddTag.ru)[0].performClick()
        assertContains(copy("tags-added"), "listOf(\"UI\", \"UX\", \"Compose\")")
    }

    @Test
    fun fieldValuesFollowInputAndKeepSecretsOutOfTheClipboard() = runDesktopComposeUiTest(width = 1100, height = 960) {
        var id by mutableStateOf("prefix-text-field")
        show { id }
        onNodeWithTag("edit-prefix").performTextReplacement("https://docs.")
        onNodeWithTag("edit-value").performTextReplacement("example.org")
        onNodeWithTag("edit-placeholder").performTextReplacement("Ваш сайт")
        onNodeWithTag("edit-enabled").performClick()
        onNode(hasText("Код") and hasAnyAncestor(hasTestTag("property-editor")) and
                SemanticsMatcher.keyIsDefined(SemanticsProperties.Selected)).performClick()
        val code = copy("prefix-custom")
        assertContains(code, "prefix = \"https://docs.\"")
        assertContains(code, "mutableStateOf(\"example.org\")")
        assertContains(code, "placeholder = \"Ваш сайт\"")
        assertContains(code, "enabled = false")

        runOnUiThread { id = "outlined-text-area" }
        onNode(hasText("Код") and hasAnyAncestor(hasTestTag("property-editor")) and
                SemanticsMatcher.keyIsDefined(SemanticsProperties.Selected)).performClick()
        onAllNodes(hasSetTextAction() and hasAnyAncestor(hasTestTag("live-preview")))[0]
            .performTextReplacement("первая\nвторая")
        assertContains(copy("multiline"), "первая\\nвторая")

        runOnUiThread { id = "password-text-field" }
        onNodeWithTag("edit-value").performTextReplacement("not-a-real-secret")
        onNode(hasText("Код") and hasAnyAncestor(hasTestTag("property-editor")) and
                SemanticsMatcher.keyIsDefined(SemanticsProperties.Selected)).performClick()
        assertFalse(copy("password").contains("not-a-real-secret"))
    }
}
