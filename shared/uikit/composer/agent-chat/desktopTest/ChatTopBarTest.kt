@file:OptIn(androidx.compose.ui.test.ExperimentalTestApi::class)

package ru.aequicor.chat

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asSkiaBitmap
import androidx.compose.ui.test.*
import androidx.compose.ui.test.v2.runDesktopComposeUiTest
import org.jetbrains.skia.Image
import java.io.File
import kotlin.test.*
import kotlin.time.Duration.Companion.minutes
import ru.aequicor.uikit.chat.*
import ru.aequicor.uikit.theme.*
import ru.aequicor.uikit.gallery.GalleryCatalog
import ru.aequicor.uikit.tokens.GalleryLanguage
import ru.aequicor.uikit.tokens.LocalGalleryLanguage
import ru.aequicor.uikit.tokens.AuroraStrings as S

class ChatTopBarTest {
    @Test fun galleryHeaderKeepsContextAndActionsReachable() {
        val entry = GalleryCatalog.requireById("agent-chat")
        for (width in listOf(320, 1280)) runDesktopComposeUiTest(width, 720, testTimeout = 4.minutes) {
            var language by mutableStateOf(GalleryLanguage.Russian)
            var mode by mutableStateOf(ThemeMode.AuroraLight)
            setContent {
                CompositionLocalProvider(LocalGalleryLanguage provides language) {
                    AuroraTheme(mode) { entry.content() }
                }
            }
            val right = onNodeWithTag("header-context").fetchSemanticsNode().boundsInRoot.right
            for (theme in ThemeMode.entries) for (locale in GalleryLanguage.entries) {
                runOnIdle { language = locale; mode = theme }
                mainClock.advanceTimeBy(700)
                val meter = onNodeWithTag("header-context").assertIsDisplayed().fetchSemanticsNode().boundsInRoot
                assertEquals(right, meter.right)
                for (tag in listOf("header-project", "header-title", "header-agents", "header-engine",
                        "picker-engine", "picker-model", "picker-reasoning")) {
                    val rect = onNodeWithTag(tag).assertIsDisplayed().fetchSemanticsNode().boundsInRoot
                    assertFalse(rect.overlaps(meter), "$width $locale $tag")
                }
                if (locale == GalleryLanguage.Russian) save("gallery-$width-$theme")
            }
            runOnIdle { language = GalleryLanguage.Russian; mode = ThemeMode.AuroraLight }
            onNodeWithTag("header-engine").performClick()
            save("settings-$width")
            onNodeWithTag("header-mode-plan").performClick()
            mainClock.advanceTimeBy(600)
            onNodeWithTag("header-mode-plan").assertIsSelected()
            onNodeWithTag("header-engine-menu").performKeyInput { pressKey(androidx.compose.ui.input.key.Key.Escape) }
            onNodeWithTag("header-agents").assertIsDisplayed()
            onNodeWithTag("chat-input").performClick().performTextInput("Plan")
            onNodeWithTag("chat-send").performClick()
            mainClock.advanceTimeBy(9000)
            onNodeWithText(S.ChatPlanReply.ru).assertExists()
        }
    }
    private val settings = ChatSettings(ChatConfiguration("deep", "flash", "Max"), listOf(
        ChatEngine("deep", "DeepSeek Harness", listOf(ChatModel("flash", "DeepSeek-V4.1-Flash", listOf("Max"))))
    ))

    @Test fun onlyConfirmedModesAreSelected() = runDesktopComposeUiTest(640, 520) {
        val state = AgentChatState(ChatSnapshot("demo", settings = settings, draft = ChatDraft("Keep")))
        val requests = mutableListOf<String>()
        var mode by mutableStateOf(ChatAgentMode("deep", "run", mapOf("run" to "Run", "plan" to "Plan"),
            onSelect = { requests.add(it) }))
        setContent {
            AuroraTheme(ThemeMode.AuroraLight) {
                AuroraAgentChat(state, {}, Modifier.fillMaxSize(), header = ChatHeader(mode = mode))
            }
        }
        onNodeWithTag("header-engine").performClick()
        val plan = onNodeWithTag("header-mode-plan")
        plan.performClick()
        assertEquals(listOf("plan"), requests)
        runOnIdle { mode = mode.copy(pending = "plan") }
        plan.assertIsNotSelected().assertIsNotEnabled()
        onNodeWithTag("chat-send").assertIsNotEnabled()
        runOnIdle { mode = mode.copy(pending = null, error = "Retry") }
        onNodeWithText("Retry").assertIsDisplayed()
        onNodeWithTag("header-mode-run").assertIsSelected()
        plan.performClick()
        runOnIdle { mode = mode.copy(selected = "plan", error = null, onSelect = null) }
        plan.assertIsSelected().assertIsNotEnabled()
        runOnIdle { mode = mode.copy(engineId = "previous") }
        onNodeWithTag("header-engine").assertDoesNotExist()
        assertEquals("Keep", state.draft.text)
    }
    @Test fun layout() {
        for (width in listOf(798, 320, 1280)) runDesktopComposeUiTest(width, 540) {
            val state = AgentChatState(ChatSnapshot("demo", settings = settings))
            setContent {
                AuroraTheme(ThemeMode.AuroraLight) {
                    AuroraAgentChat(state, {}, Modifier.fillMaxSize(), header = ChatHeader(
                        project = "Heartbeat-v2", title = "Я бы стандартизировал описание гипотезы вокруг ч",
                        contextPercent = 20))
                }
            }
            save("open-$width")
            onNodeWithTag("picker-model").performScrollTo().performClick()
            save("menu-$width")
        }
    }

    @Test fun controlsRemainReachable() {
        for (width in listOf(320, 798)) runDesktopComposeUiTest(width, 600) {
            val child = ChatSubagent("test", "Reviewer", WorkStatus.Completed, history = listOf(AgentMessage("m", "Details")))
            val state = AgentChatState(ChatSnapshot("demo", settings = settings, subagents = listOf(child), draft = ChatDraft("Keep")))
            val actions = mutableListOf<ChatAction>()
            var title by mutableStateOf("Chat")
            setContent {
                AuroraTheme(if (width == 320) ThemeMode.AuroraDark else ThemeMode.AuroraLight) {
                    AuroraAgentChat(state, actions::add, Modifier.fillMaxSize(), header = ChatHeader(
                        "Heartbeat-v2", title, 20, { title = it }, { id -> androidx.compose.foundation.text.BasicText("Engine $id") }))
                }
            }
            save("all-$width")
            for (step in listOf("engine", "model", "reasoning")) {
                onNodeWithTag("picker-$step").assertIsDisplayed()
            }
            val tags = listOf("header-project", "header-title", "header-agents", "header-engine", "header-context", "chat-settings")
            val rects = tags.map { onNodeWithTag(it).assertIsDisplayed().fetchSemanticsNode().boundsInRoot }
            rects.forEachIndexed { i, rect ->
                assertTrue(rect.width > 0 && rect.left >= 0 && rect.right <= width, tags[i])
                for (other in rects.drop(i + 1)) assertFalse(rect.overlaps(other), "$rect / $other")
            }
            onNodeWithTag("header-title").performClick()
            onNodeWithTag("header-title-input").performTextReplacement("Renamed")
            onNodeWithTag("header-save-title").performClick()
            onNodeWithTag("header-title").assertContentDescriptionEquals("Renamed")
            onNodeWithTag("header-engine").performClick()
            onNodeWithText("Engine deep").assertIsDisplayed()
            onNodeWithTag("header-engine-menu").performKeyInput { pressKey(androidx.compose.ui.input.key.Key.Escape) }
            onNodeWithTag("header-engine-menu").assertDoesNotExist()
            onNodeWithTag("header-agents").performClick()
            onNodeWithTag("chat-dialog").assertDoesNotExist()
            onNodeWithTag("header-agents-menu").assertIsDisplayed()
            save("subagents-$width")
            onNodeWithTag("header-agent-test").performClick()
            onNodeWithTag("subagent-back").performClick()
            onNodeWithTag("header-agents").assertIsDisplayed()
            assertEquals(ChatAction.OpenSubagent("demo", "test"), actions.single())
            assertEquals("Keep", state.draft.text)
        }
    }

    private fun DesktopComposeUiTest.save(label: String) {
        mainClock.advanceTimeBy(500)
        waitForIdle()
        val dir = File("build/visual-gate/topbar").apply { mkdirs() }
        val file = generateSequence(0) { it + 1 }.map { dir.resolve("pass-$it-$label.png") }.first { !it.exists() }
        Image.makeFromBitmap(captureToImage().asSkiaBitmap()).use { image ->
            checkNotNull(image.encodeToData()).use { file.writeBytes(it.bytes) }
        }
    }
}
