@file:OptIn(androidx.compose.ui.test.ExperimentalTestApi::class)

package ru.aequicor

import androidx.compose.runtime.*
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.*
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.test.v2.runDesktopComposeUiTest
import kotlin.test.*
import ru.aequicor.chat.chatCapture
import ru.aequicor.uikit.gallery.*
import ru.aequicor.uikit.theme.*
import ru.aequicor.uikit.tokens.AuroraStrings as S
import ru.aequicor.uikit.tokens.GalleryLanguage
import ru.aequicor.uikit.tokens.LocalGalleryLanguage

class WidgetSpecificationTest {
    @Test fun widgetPagesExposeRequirementsSizesAndCallableSignatures() {
        val widgets = GalleryCatalog.components.filter { it.section == GallerySection.Composer || it.page.group?.path?.firstOrNull()?.id == "ai-chat" }
        val ids = mutableSetOf<String>()
        for (entry in widgets) {
            val page = entry.page
            val spec = assertNotNull(page.spec)
            assertNotNull(spec.keyboard)
            val sizes = assertNotNull(spec.sizing)
            assertTrue(spec.requirements.isNotEmpty())
            for (rule in spec.requirements) assertTrue(ids.add(rule.id), rule.id)
            for (language in GalleryLanguage.entries) {
                val labels = listOf(spec.anatomy, spec.variants, spec.states, spec.behavior, spec.accessibility,
                    sizes.width, sizes.height, sizes.padding, sizes.margin) +
                    spec.requirements.flatMap { listOf(it.title, it.expectation) }
                labels.forEach { assertTrue(it.resolve(language).isNotBlank(), "${entry.id}: $language") }
                assertTrue(entry.matches(requireNotNull(page.codeName), language), entry.id)
            }
        }
        val chat = requireNotNull(GalleryCatalog.requireById("agent-chat").page.spec)
        assertEquals((1..42).map { "CHAT-" + it.toString().padStart(2, '0') }, chat.requirements.map { it.id })
        val byId = chat.requirements.associateBy { it.id }
        assertEquals(S.ChatTurnGroupingRule, byId.getValue("CHAT-41").expectation)
        assertEquals(S.ChatPaletteScopeRule, byId.getValue("CHAT-42").expectation)
    }

    @Test fun expandedChatReservesTheSelectorAtPhoneWidths() {
        val entry = GalleryCatalog.requireById("agent-chat")
        // 260 dp is the remaining width on a 320 dp phone with gesture insets.
        for (width in listOf(228, 260, 320)) runDesktopComposeUiTest(width, 740) {
            var language by mutableStateOf(GalleryLanguage.Default)
            setContent {
                CompositionLocalProvider(LocalGalleryLanguage provides language) {
                    AuroraTheme(ThemeMode.AuroraLight) { WorkbenchScreen(entry, {}, compact = true) }
                }
            }
            onNodeWithText(S.ExpandScreen.resolve(language)).performClick()
            val trigger = onNodeWithTag("preview-state", useUnmergedTree = true)
            chatCapture("expanded-chat-$width-initial")
            val first = trigger.fetchSemanticsNode().boundsInRoot
            assertEquals(176f, first.width)
            for (locale in GalleryLanguage.entries) {
                runOnIdle { language = locale }
                val layouts = mutableListOf<TextLayoutResult>()
                onNodeWithText(S.State.resolve(locale), useUnmergedTree = true)
                    .performSemanticsAction(SemanticsActions.GetTextLayoutResult) { assertTrue(it(layouts)) }
                assertEquals(1, layouts.single().lineCount, "$width dp, $locale")
                val label = layouts.single()
                // MultiParagraph can keep the parent's width after the Text
                // node has wrapped to its content. Check the actual line box.
                assertFalse(label.isLineEllipsized(0), "$width dp, $locale")
                assertTrue(label.getLineLeft(0) >= -1 && label.getLineRight(0) <= label.size.width + 1)
                assertTrue(label.getLineBottom(0) <= label.size.height + 1)
                assertEquals(first, trigger.fetchSemanticsNode().boundsInRoot)
            }
            chatCapture("expanded-chat-$width")
        }
    }

    @Test fun eachWidgetHasAReadableContractInTheWorkbench() {
        for (width in listOf(320, 1280)) for (entry in GalleryCatalog.bySection(GallerySection.Composer)) {
            runDesktopComposeUiTest(width, 1024) {
                val spec = requireNotNull(entry.page.spec)
                setContent {
                    AuroraTheme(if (width == 320) ThemeMode.AuroraDark else ThemeMode.AuroraLight) {
                        WorkbenchScreen(entry, {}, compact = width == 320)
                    }
                }
                onNodeWithTag("widget-description").assertExists()
                val rule = spec.requirements.first()
                onNodeWithTag("requirement-${rule.id}").performScrollTo().assertIsDisplayed()
                waitForIdle()
                chatCapture("spec-${entry.id}-$width")
                for (part in spec.parts) {
                    val group = onNodeWithTag("parameters-${part.name}")
                    group.performScrollTo().performClick()
                    waitForIdle()
                    val name = part.parameters.last().name
                    onNodeWithTag("${part.name}-0-$name").performScrollTo().assertIsDisplayed()
                    if (part.name == "ChatServices") chatCapture("spec-services-$width")
                    group.performScrollTo().performClick()
                    waitForIdle()
                }
                onNodeWithText(S.SizeAndSpacing.ru).performScrollTo().assertIsDisplayed()
                onNodeWithTag("search-keywords").performScrollTo().assertIsDisplayed()
            }
        }
    }

    @Test fun templateExamplesShareTheSameFixedSelector() = runDesktopComposeUiTest(700, 860) {
        val entry = GalleryCatalog.requireById("templates")
        setContent { AuroraTheme(ThemeMode.AuroraLight) { entry.content() } }
        val selector = onNodeWithTag("preview-state")
        val at = selector.fetchSemanticsNode().boundsInRoot
        for ((tag, index) in listOf("details" to 1, "return" to 0, "shell" to 2)) {
            onNodeWithTag("template-$tag").performClick()
            waitForIdle()
            onNodeWithTag("template-example-$index").assertIsDisplayed()
            assertEquals(at, selector.fetchSemanticsNode().boundsInRoot)
        }
        onNodeWithTag("template-nav-toggle").performClick()
        waitForIdle()
        chatCapture("spec-template-drawer")
    }
}
