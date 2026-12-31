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

    @Test fun theStreamFollowsThenFoldsAndReopensAtTheStart() = runDesktopComposeUiTest(552, 530) {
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
        val panel = onNodeWithTag("stream-viewport")
        fun height() = panel.fetchSemanticsNode().size.height
        fun offset() = onNodeWithTag("stream-list").fetchSemanticsNode().positionInRoot.y -
            panel.fetchSemanticsNode().positionInRoot.y
        fun settle() { mainClock.advanceTimeBy(1050); waitForIdle() }
        settle()
        assertEquals(180,height())
        assertEquals(0f,offset())
        onNodeWithTag("stream-toggle").assertDoesNotExist()
        runOnIdle { text = long }
        mainClock.advanceTimeBy(280)
        settle()
        capture("following")
        val end = 180 - onNodeWithTag("stream-list").fetchSemanticsNode().size.height
        assertTrue(end<0)
        assertEquals(end.toFloat(),offset(),1f)
        onNodeWithTag("stream-row-16", useUnmergedTree = true).assertIsDisplayed()
        assertEquals(180,height())
        panel.performMouseInput { moveTo(center); scroll(-15f) }
        settle()
        assertEquals(end.toFloat(),offset(),1f)
        mainClock.autoAdvance = false
        runOnUiThread { receiving = false }
        mainClock.advanceTimeBy(48)
        assertEquals(end.toFloat(), offset(), 1f, "The last lines must stay in view as the log folds")
        mainClock.autoAdvance = true
        settle()
        panel.assertDoesNotExist()
        assertEquals(listOf(false), events)
        val button = onNodeWithTag("stream-toggle")
        button.assertIsDisplayed().requestFocus().performKeyInput { pressKey(Key.Enter) }
        settle()
        assertEquals(0f,offset())
        assertEquals(listOf(false,true), events)
        onNodeWithText("Рассуждал 1 мин 5 с").assertIsDisplayed()
        capture("review")
        button.performKeyInput { pressKey(Key.MoveEnd) }
        settle()
        assertEquals(end.toFloat(),offset(),1f)
        button.performKeyInput { pressKey(Key.Spacebar) }
        settle()
        panel.assertDoesNotExist()
        button.assertIsFocused().performTouchInput { click() }
        settle()
        assertEquals(0f,offset())
        assertEquals(listOf(false,true,false,true), events)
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
        onNodeWithText("Строка 1 с кодом.").assertDoesNotExist()
        val panel = onNodeWithTag("stream-viewport").fetchSemanticsNode()
        assertEquals(60,panel.size.height) // 24 sp-scaled line plus two pairs of configured insets
        runOnIdle { open = true; latest = "Обновлённый **текст**" }
        onNodeWithText("Строка 1 с кодом.").assertIsDisplayed()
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
        onNodeWithTag("stream-status").assertIsDisplayed()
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
        onNodeWithTag("stream-viewport").assertDoesNotExist()
        val toggle = onNodeWithTag("stream-toggle")
        val initial = toggle.fetchSemanticsNode().boundsInRoot
        toggle.performMouseInput { moveTo(center); click() }
        mainClock.advanceTimeBy(600)
        val reopened = toggle.fetchSemanticsNode().boundsInRoot
        assertTrue(abs(reopened.top - initial.top) <= 1f, "$initial → $reopened")
        assertEquals("Черновик",state.draft.text)
        assertEquals("**Готово**",state.snapshot.messages.last().text)
        onNodeWithText("Строка 1 с кодом.", useUnmergedTree=true).assertIsDisplayed()
        capture("chat-review")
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
            onNodeWithTag("stream-status").assertExists()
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
