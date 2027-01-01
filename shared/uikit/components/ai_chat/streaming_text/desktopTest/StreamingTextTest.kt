@file:OptIn(androidx.compose.ui.test.ExperimentalTestApi::class)

package ru.aequicor.stream

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asSkiaBitmap
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.*
import androidx.compose.ui.test.v2.runDesktopComposeUiTest
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import java.io.File
import kotlin.math.abs
import kotlin.test.*
import kotlin.time.Duration
import kotlin.time.Duration.Companion.seconds
import org.jetbrains.skia.Image
import ru.aequicor.uikit.components.ai_chat.*
import ru.aequicor.uikit.chat.*
import ru.aequicor.uikit.components.*
import ru.aequicor.uikit.gallery.*
import ru.aequicor.uikit.theme.*
import ru.aequicor.uikit.tokens.*

private fun DesktopComposeUiTest.capture(key: String) {
    val out = File("build/visual-check/streaming-text").apply { mkdirs() }
    Image.makeFromBitmap(captureToImage().asSkiaBitmap()).use { image ->
        checkNotNull(image.encodeToData()).use { out.resolve("$key.png").writeBytes(it.bytes) }
    }
}

class StreamingTextTest {
    private val long = (1..17).joinToString("\n") { "Строка **$it** с `кодом`." }

    @Test fun theStreamFollowsThenFoldsAndReopensAtTheStart() = runDesktopComposeUiTest(552, 630) {
        var text by mutableStateOf("Первая строка")
        var receiving by mutableStateOf(true)
        val events = mutableListOf<Boolean>()
        setContent {
            AuroraTheme(ThemeMode.AuroraLight) {
                Box(Modifier.fillMaxSize().background(Aurora.colors.background).padding(20.dp)) {
                    AuroraStreamingText(text, receiving, duration = 65.seconds, maxHeight = 180.dp,
                        onExpandedChange = { events += it })
                }
            }
        }
        val button = onNodeWithTag("stream-toggle")
        val panel = onNodeWithTag("tool-preview-thinking")
        fun height() = panel.fetchSemanticsNode().size.height
        fun settle() { mainClock.advanceTimeBy(1050); waitForIdle() }
        val document = onNodeWithText("Строка 1 с кодом.", substring = true, useUnmergedTree = true)
        settle()
        val firstHeight = height()
        val top = button.fetchSemanticsNode().boundsInRoot.top
        runOnIdle { text = long }
        settle()
        capture("following")
        val compact = height()
        val layouts = mutableListOf<TextLayoutResult>()
        document.performSemanticsAction(SemanticsActions.GetTextLayoutResult) { assertTrue(it(layouts)) }
        val lines = layouts.single()
        assertEquals(17, lines.lineCount)
        // Inline code can raise the line height above the normal 18 sp.
        assertEquals(lines.size.height - lines.getLineTop(15), compact - 4f, 1f)
        assertTrue(firstHeight < compact)
        fun assertTail() {
            val layout = document.fetchSemanticsNode()
            assertEquals(panel.fetchSemanticsNode().boundsInRoot.bottom,
                layout.positionInRoot.y + layout.size.height, 1f)
        }
        assertTail()
        button.performMouseInput { moveTo(center); press(); release(); exit() }
        settle()
        button.assertIsFocused()
        val open = onNodeWithTag("tool-output-thinking")
        assertTrue(open.fetchSemanticsNode().size.height > 180)
        capture("live-open")
        runOnIdle { text += "\nНовый токен" }
        settle()
        onNodeWithText("Новый токен", substring = true, useUnmergedTree = true).assertIsDisplayed()
        button.performKeyInput { pressKey(Key.Spacebar) }
        settle()
        assertTail()
        runOnIdle { receiving = false }
        settle()
        capture("finished")
        assertEquals(compact, height())
        assertEquals(panel.fetchSemanticsNode().boundsInRoot.top + 4, document.fetchSemanticsNode().positionInRoot.y, 1f)
        assertEquals(top, button.fetchSemanticsNode().boundsInRoot.top)
        onNodeWithText("Рассуждал 1 мин 5 с", useUnmergedTree = true).assertIsDisplayed()
        button.assertIsFocused().performKeyInput { pressKey(Key.Enter) }
        settle()
        open.assertIsDisplayed()
        button.performTouchInput { click() }
        settle()
        panel.assertIsDisplayed()
        button.performTouchInput { click() }
        settle()
        open.assertIsDisplayed()
        assertEquals(listOf(true, false, true, false, true), events)
        capture("review")
    }

    @Test fun multipleInstancesExternalStateReducedMotionAndTypography() = runDesktopComposeUiTest(440, 670) {
        var open by mutableStateOf(false)
        val changes = mutableListOf<Boolean>()
        var latest by mutableStateOf("**Готово**")
        val motion = AuroraMotion(fast = Duration.ZERO, normal = Duration.ZERO, slow = Duration.ZERO)
        setContent {
            CompositionLocalProvider(LocalDensity provides Density(1f,1.2f)) {
                AuroraTheme(ThemeMode.AuroraDark, palette = AuroraPalette.Monochrome, motion = motion,
                    spacing = AuroraSpacing(small = 11.dp, extraSmall = 7.dp, tiny = 3.dp)) {
                    AuroraTheme(ThemeMode.AuroraDark) {
                        Column(Modifier.fillMaxSize().background(Aurora.colors.background).padding(16.dp)) {
                            AuroraStreamingText(long, false, expanded = open, onExpandedChange = { changes += it },
                                summary = "Сводка", maxHeight = 90.dp)
                            AuroraStreamingText(latest, true, reserveHeight = false, maxHeight = 150.dp)
                            AuroraStreamingText("**Исходник**", false, presentation = StreamingTextPresentation.Response, markdown = false)
                        }
                    }
                }
            }
        }
        onNodeWithText("Сводка").performClick()
        assertEquals(listOf(true),changes)
        onNodeWithTag("tool-output-thinking").assertDoesNotExist()
        val panels = onAllNodesWithTag("tool-preview-thinking").fetchSemanticsNodes()
        assertEquals(2, panels.size)
        assertTrue(panels[0].size.height > panels[1].size.height)
        assertEquals(7f + 18f * 1.2f, panels[1].size.height.toFloat(), 1f)
        runOnIdle { open = true; latest = "Обновлённый **текст**" }
        onNodeWithText("Строка 1 с кодом.", substring = true, useUnmergedTree = true).assertIsDisplayed()
        onNodeWithText("Обновлённый текст").assertIsDisplayed()
        onNodeWithText("**Исходник**").assertIsDisplayed()
        capture("custom")
    }

    @Test fun interruptedRevisionsDoNotReplayThePreviousRun() = runDesktopComposeUiTest(660, 480) {
        var text by mutableStateOf("Начало")
        var receiving by mutableStateOf(true)
        val seen = mutableListOf<String>()
        setContent {
            AuroraTheme(ThemeMode.AuroraLight) {
                AuroraStreamingText(text, receiving, presentation = StreamingTextPresentation.Response) {
                    SideEffect { if (seen.lastOrNull()!=it) seen += it }
                    androidx.compose.foundation.text.BasicText(it)
                }
            }
        }
        waitForIdle()
        mainClock.autoAdvance = false
        runOnUiThread { text = "Начало" + "🙂".first() }
        mainClock.advanceTimeBy(32)
        assertEquals("Начало", seen.last())
        runOnUiThread { text = "Начало" + "🙂".repeat(32) }
        mainClock.advanceTimeBy(95)
        assertTrue(seen.last().length in 7..69, seen.toString())
        runOnUiThread { text = "Другая версия" }
        mainClock.advanceTimeBy(48)
        assertEquals("Другая версия", seen.last())
        runOnUiThread { text = "Итог **целиком**"; receiving = false }
        mainClock.autoAdvance = true
        waitForIdle()
        assertEquals(text, seen.last())
        assertTrue(seen.none { it.lastOrNull()?.isHighSurrogate() == true })
    }

    @Test fun messageUsesTheSameFormattedLogAndKeepsItsAnswer() = runDesktopComposeUiTest(780, 720) {
        val turn = ChatTurn(ChatAttempt("chat", 10), "user", "reply")
        val state = AgentChatState(ChatSnapshot("chat", turn = turn))
        val actions = mutableListOf<ChatAction>()
        setContent {
            AuroraTheme(ThemeMode.AuroraLight) {
                AuroraAgentChat(state, { actions += it }, Modifier.fillMaxSize())
            }
        }
        val live = AgentMessage("reply", "**Собир", status = ReplyStatus.Running, interim = "Проверяю `код")
        runOnIdle { state.receive(turn.attempt, 0, live) }
        onNodeWithTag("stream-status", useUnmergedTree = true).assertIsDisplayed()
        onNodeWithText("Проверяю код").assertIsDisplayed()
        val layouts = mutableListOf<TextLayoutResult>()
        onNodeWithText("Собир",useUnmergedTree=true).performSemanticsAction(SemanticsActions.GetTextLayoutResult) { assertTrue(it(layouts)) }
        assertTrue(layouts.single().layoutInput.text.spanStyles.any { it.item.fontWeight==FontWeight.SemiBold })
        runOnIdle { state.receive(turn.attempt,1,live.copy(text = "**Собираю**",interim = long)) }
        mainClock.advanceTimeBy(1700)
        capture("chat-working")
        onNodeWithTag("chat-input").performTextInput("Черновик")
        runOnIdle { state.receive(turn.attempt,2,live.copy(text = "**Готово**",interim=long,status=ReplyStatus.Completed)) }
        mainClock.advanceTimeBy(750)
        waitForIdle()
        onNodeWithText("Готово",useUnmergedTree=true).assertIsDisplayed()
        onNodeWithTag("tool-preview-thinking").assertDoesNotExist()
        onNodeWithTag("stream-toggle").assertDoesNotExist()
        capture("chat-completed")
        onNodeWithTag("message-reply").performMouseInput { moveTo(center) }
        mainClock.advanceTimeBy(900)
        val history = onNodeWithTag("toggle-work-reply")
        history.assertIsDisplayed().performClick()
        mainClock.advanceTimeBy(600)
        onNodeWithText("Ход работы", useUnmergedTree = true).assertIsDisplayed()
        onNodeWithTag("tool-preview-thinking").assertIsDisplayed()
        val toggle = onNodeWithTag("stream-toggle")
        val initial = toggle.fetchSemanticsNode().boundsInRoot
        toggle.performMouseInput { moveTo(center); click() }
        mainClock.advanceTimeBy(600)
        val reopened = toggle.fetchSemanticsNode().boundsInRoot
        assertTrue(abs(reopened.top - initial.top) <= 1f, "$initial → $reopened")
        assertEquals("Черновик",state.draft.text)
        assertEquals("**Готово**",state.snapshot.messages.last().text)
        onNodeWithText("Строка 1 с кодом.", substring = true, useUnmergedTree=true).assertIsDisplayed()
        capture("chat-review")
        history.performClick()
        mainClock.advanceTimeBy(600)
        onNodeWithTag("stream-toggle").assertDoesNotExist()
        onNodeWithText("Готово", useUnmergedTree = true).assertIsDisplayed()
    }

    @Test fun catalogStoryAndReplay() {
        for (width in listOf(320,1280)) runDesktopComposeUiTest(width,1040) {
            val entry = GalleryCatalog.requireById("streaming-text")
            setContent { AuroraTheme(ThemeMode.AuroraLight) {
                Box(Modifier.fillMaxSize().background(Aurora.colors.background)) {
                    WorkbenchScreen(entry, {}, compact = width==320)
                }
            } }
            mainClock.advanceTimeBy(7400)
            waitForIdle()
            onAllNodesWithTag("stream-toggle").onFirst().performClick()
            waitForIdle()
            capture("catalog-$width")
            val selector = onNodeWithTag("preview-state")
            val bounds = selector.fetchSemanticsNode().boundsInRoot
            val replay = onNodeWithTag("stream-replay")
            replay.performClick()
            mainClock.autoAdvance = false
            mainClock.advanceTimeBy(850)
            onNodeWithTag("stream-status", useUnmergedTree = true).assertExists()
            capture("playing-$width")
            mainClock.advanceTimeBy(7400)
            mainClock.autoAdvance = true
            waitForIdle()
            assertEquals(bounds,selector.fetchSemanticsNode().boundsInRoot)
            onNodeWithTag("preview-state").assertTextEquals(AuroraStrings.Collapsed.ru)
            onNodeWithTag("preview-reset").performClick()
            onNodeWithTag("storyboard-expand").performClick()
            onNodeWithTag("motion-key-22").performScrollTo().performClick()
            onNodeWithTag("motion-value").assertExists()
            capture("motion-$width")
            onNodeWithTag("storyboard-close").performClick()
        }
    }
}
