@file:OptIn(androidx.compose.ui.test.ExperimentalTestApi::class)

package ru.aequicor.chat

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.graphics.asSkiaBitmap
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.*
import androidx.compose.ui.test.v2.runDesktopComposeUiTest
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.unit.dp
import java.io.File
import kotlin.math.abs
import kotlin.test.*
import kotlin.time.Duration
import org.jetbrains.skia.Image
import ru.aequicor.uikit.chat.*
import ru.aequicor.uikit.components.ai_chat.*
import ru.aequicor.uikit.theme.*
import ru.aequicor.uikit.tokens.AuroraMotion
import ru.aequicor.uikit.tokens.AuroraStrings as S

class SentReplyJumpTest {
    private val reference = MessageReference("source", "Готовы **два из трёх** этапов.", "Агент")
    private val original = AgentMessage("source", reference.text, "14:08")
    private val response = UserMessage("response", ChatDraft("Проверю ещё раз", replyTo = reference), "14:09")
    private val draft = ChatDraft("Не менять текст", selection = TextRange(10, 2))
    private val reduced = AuroraMotion(fast = Duration.ZERO, normal = Duration.ZERO, slow = Duration.ZERO)

    private fun history(count: Int, first: ChatMessage = original, last: ChatMessage = response) =
        List(6) { AgentMessage("before-$it", "Начало $it") } + first +
            List(count) { AgentMessage("middle-$it", "Сообщение $it " + "Обсудим позже. ".repeat(it % 7)) } + last

    private fun DesktopComposeUiTest.install(
        state: AgentChatState, mode: ThemeMode = ThemeMode.AuroraLight,
        palette: AuroraPalette = AuroraPalette.Classic, motion: AuroraMotion = AuroraMotion(),
        actions: MutableList<ChatAction> = mutableListOf(),
    ) {
        setContent {
            AuroraTheme(mode, palette = palette, motion = motion) {
                AuroraAgentChat(state, actions::add, Modifier.fillMaxSize())
            }
        }
        waitForIdle()
    }

    private fun DesktopComposeUiTest.frame(ms: Long = 16) {
        mainClock.advanceTimeBy(ms)
        waitForIdle()
    }

    private fun DesktopComposeUiTest.bounds(id: String) = onAllNodesWithTag("message-$id", useUnmergedTree = true)
        .fetchSemanticsNodes().singleOrNull()?.boundsInRoot

    private fun DesktopComposeUiTest.flashes() =
        onAllNodes(hasStateDescription(S.ChatSourceHighlighted.ru), useUnmergedTree = true).fetchSemanticsNodes()

    private fun DesktopComposeUiTest.progress(): Float = onNodeWithTag("chat-feed")
        .fetchSemanticsNode().config[SemanticsProperties.VerticalScrollAxisRange].value()

    private fun DesktopComposeUiTest.shot(dir: File?, key: String) {
        if (dir == null) return
        Image.makeFromBitmap(captureToImage().asSkiaBitmap()).use { bitmap ->
            bitmap.encodeToData()!!.use { dir.resolve("$key.png").writeBytes(it.bytes) }
        }
    }

    @Test fun distantSourceTravelsBeforeItIsHighlightedThenReturnsToItsOriginalPixels() {
        for (width in listOf(320, 1280)) for (theme in ThemeMode.entries) {
            runDesktopComposeUiTest(width, 650) {
                val state = AgentChatState(ChatSnapshot("jump", history(45), draft))
                val events = mutableListOf<ChatAction>()
                install(state, theme, actions = events)
                val dir = System.getenv("AURORA_SENT_CAPTURE")?.let {
                    File("build/visual-gate/ai-chat/sent-reply/$it/trip-$width-$theme").apply { mkdirs() }
                }
                val button = onNodeWithTag("message-reply", useUnmergedTree = true)
                button.assertHasClickAction().assertIsDisplayed()
                assertNull(bounds("source"))
                mainClock.autoAdvance = false
                shot(dir, "start")
                button.performMouseInput { click(center) }
                val log = StringBuilder("ms\tprogress\ttop\tbottom\thighlights\n")
                val locations = mutableListOf<Float>()
                var litAt: Int? = null
                val stop = onNodeWithTag("chat-composer").fetchSemanticsNode().boundsInRoot.top
                for (i in 1..65) {
                    frame()
                    val area = bounds("source")
                    val marked = flashes()
                    assertTrue(marked.size <= 1)
                    val progress = progress()
                    locations.add(progress)
                    log.appendLine(listOf(i * 16, progress, area?.top, area?.bottom, marked.size).joinToString("\t"))
                    if (i in listOf(1, 6, 10, 14, 18, 22, 26, 32, 52, 65)) shot(dir, "step-$i")
                    if (marked.isNotEmpty() && litAt == null) {
                        litAt = i
                        assertNotNull(area)
                        assertTrue(area.top >= 0 && area.bottom <= stop + 1, "Clipped at $i: $area / $stop")
                        shot(dir, "lit")
                    }
                }
                dir?.resolve("travel.tsv")?.writeText(log.toString())
                val arrival = assertNotNull(litAt, log.toString())
                assertTrue(arrival >= 8, "Jumped instantly: $log")
                assertTrue(locations.distinct().size >= 8, log.toString())
                val steps = locations.zipWithNext { a, b -> b - a }
                assertTrue(steps.maxOf { abs(it) } < locations.last() * .32f, "Jump in motion: $log")
                assertTrue(steps.min() >= -.2f, "Reversal: $log")
                assertTrue(locations.drop(arrival).all { abs(it - locations.last()) < .03f }, "Late shift: $log")
                assertEquals(1, flashes().size)
                val resting = bounds("source")
                frame((arrival * 16L + 1168 - 65 * 16L).coerceAtLeast(16))
                assertEquals(1, flashes().size)
                shot(dir, "hold")
                frame(176)
                shot(dir, "fade")
                frame(320)
                assertTrue(flashes().isEmpty())
                assertEquals(resting, bounds("source"))
                shot(dir, "rest")
                assertTrue(events.isEmpty(), events.toString())
                assertEquals(draft, state.draft)
                mainClock.autoAdvance = true
            }
        }
    }

    @Test fun visibleSourceStaysStillAndASecondClickRestartsTheHighlight() =
        runDesktopComposeUiTest(770, 560) {
            val state = AgentChatState(ChatSnapshot("near", listOf(original, response), draft))
            install(state)
            val link = onNodeWithTag("message-reply")
            val start = assertNotNull(bounds("source"))
            mainClock.autoAdvance = false
            link.performTouchInput { click(center) }
            frame(128)
            assertEquals(start, bounds("source"))
            assertEquals(1, flashes().size)
            frame(942)
            link.performMouseInput { click(Offset(width - 8f, center.y)) }
            frame(832)
            assertEquals(1, flashes().size)
            assertEquals(start, bounds("source"))
            frame(920)
            assertTrue(flashes().isEmpty())
            assertEquals(draft, state.draft)
            mainClock.autoAdvance = true
        }

    @Test fun missingSourceKeepsTheReaderAndTheDraft() = runDesktopComposeUiTest(420, 530) {
        val state = AgentChatState(ChatSnapshot("deleted", history(14).filter { it.id != "source" }, draft))
        val actions = mutableListOf<ChatAction>()
        install(state, actions = actions)
        val start = bounds("response")
        mainClock.autoAdvance = false
        onNodeWithTag("message-reply").performClick()
        frame(160)
        assertEquals(listOf<ChatAction>(ChatAction.OpenSource("deleted", "source")), actions)
        assertEquals(start, bounds("response"))
        assertEquals(draft, state.draft)
        assertTrue(flashes().isEmpty())
        onNodeWithText(S.ChatUnavailable.ru).assertIsDisplayed()
        mainClock.autoAdvance = true
    }

    @Test fun reducedMotionKeepsTheReadingWindowButSkipsTravelAndFade() =
        runDesktopComposeUiTest(480, 600) {
            val state = AgentChatState(ChatSnapshot("reduce", history(35), draft))
            install(state, ThemeMode.AuroraDark, AuroraPalette.Monochrome, reduced)
            mainClock.autoAdvance = false
            onNodeWithTag("message-reply").requestFocus().performKeyInput { pressKey(Key.Enter) }
            frame(160)
            assertNotNull(bounds("source"))
            assertEquals(1, flashes().size)
            frame(870)
            assertEquals(1, flashes().size)
            frame(375)
            assertTrue(flashes().isEmpty())
            assertEquals(draft, state.draft)
            mainClock.autoAdvance = true
        }

    @Test fun aDragInterruptsTheTripAndDoesNotLeaveALateFlash() = runDesktopComposeUiTest(610, 580) {
        val state = AgentChatState(ChatSnapshot("interrupt", history(86), draft))
        install(state)
        mainClock.autoAdvance = false
        onNodeWithTag("message-reply").performClick()
        frame(112)
        assertTrue(progress() > 0f)
        onNodeWithTag("chat-feed").performTouchInput {
            down(center)
            moveBy(Offset(0f, -42f), 32)
            moveBy(Offset(0f, -24f), 52)
            advanceEventTime(230)
            up()
        }
        frame(430)
        val stopped = progress()
        frame(960)
        assertEquals(stopped, progress())
        assertNull(bounds("source"))
        assertTrue(flashes().isEmpty())
        mainClock.autoAdvance = true
    }

    @Test fun aLaterRequestReplacesTheFirstTripAndReturningToTheTailClearsItsMark() =
        runDesktopComposeUiTest(688, 580) {
            val alternate = MessageReference("middle-24", "Другая реплика")
            val initial = draft.copy(replyTo = alternate)
            val state = AgentChatState(ChatSnapshot("redirect", history(58), initial))
            install(state)
            mainClock.autoAdvance = false
            onNodeWithTag("message-reply").performClick()
            frame(110)
            onNodeWithTag("reply-follow").performClick()
            frame(660)
            val marked = flashes().single()
            assertEquals(bounds("middle-24"), marked.boundsInRoot)
            assertNull(bounds("source"))
            onNodeWithTag("chat-tail").performClick()
            frame(1200)
            assertTrue(flashes().isEmpty())
            onNodeWithTag("message-response").assertIsDisplayed()
            assertEquals(initial, state.draft)
            mainClock.autoAdvance = true
        }

    @Test fun aNewStreamCannotMoveTheDestinationOrRestartItsFlash() = runDesktopComposeUiTest(800, 600) {
        val turn = ChatTurn(ChatAttempt("live", 1), null, "incoming")
        val state = AgentChatState(ChatSnapshot("live", history(81), draft, turn))
        install(state)
        mainClock.autoAdvance = false
        onNodeWithTag("message-reply").performClick()
        for (i in 1..31) {
            frame(32)
            runOnIdle {
                state.receive(turn.attempt, i.toLong(), AgentMessage("incoming",
                    "Новый ответ ".repeat(i), status = ReplyStatus.Running))
            }
        }
        frame(48)
        val target = assertNotNull(bounds("source"))
        assertEquals(target, flashes().single().boundsInRoot)
        assertEquals(draft, state.draft)
        runOnIdle { state.receive(turn.attempt, 32, AgentMessage("incoming", "Готово")) }
        frame(1152)
        assertTrue(flashes().isEmpty())
        assertEquals(target, bounds("source"))
        mainClock.autoAdvance = true
    }

    @Test fun aLongSourceShowsItsBeginningAndAReplyDoesNotBecomeAnExpandableQuote() =
        runDesktopComposeUiTest(320, 522) {
            val body = "Важное начало\n" + "Строка результата\n".repeat(100)
            val src = original.copy(text = body)
            val item = response.copy(content = ChatDraft("Сверю", replyTo = reference.copy(text = body)))
            val state = AgentChatState(ChatSnapshot("tall", history(25, src, item)))
            install(state)
            onNodeWithTag("quote-toggle").assertDoesNotExist()
            onNodeWithTag("quote-card").assertDoesNotExist()
            val preview = onNodeWithTag("message-reply-text", true).fetchSemanticsNode().size
            assertEquals(22, preview.height)
            mainClock.autoAdvance = false
            onNodeWithTag("message-reply").performClick()
            frame(900)
            val placed = assertNotNull(bounds("source"))
            assertTrue(placed.top in 10f..14f, placed.toString())
            assertEquals(1, flashes().size)
            mainClock.autoAdvance = true
        }

    @Test fun aSubagentUsesItsOwnHistoryWhenIdsRepeat() = runDesktopComposeUiTest(800, 710) {
        val child = ChatSubagent("review", "Редактор", WorkStatus.Completed, history = history(24))
        val task = WorkStep("check", "Проверка", WorkStatus.Completed, listOf(
            ToolEvent("call", "Сверка", WorkStatus.Completed, subagentId = child.id),
        ))
        val state = AgentChatState(ChatSnapshot("parent",
            listOf(AgentMessage("source", "Родитель", steps = listOf(task))), draft, subagents = listOf(child)))
        install(state)
        onNodeWithTag("message-source").performMouseInput { moveTo(center) }
        frame(820)
        onNodeWithTag("toggle-work-source").performClick()
        frame(710)
        onNodeWithTag("subagent-review").performClick()
        frame(740)
        onNodeWithTag("subagent-back").assertIsDisplayed()
        mainClock.autoAdvance = false
        onNodeWithTag("message-reply").performClick()
        frame(690)
        assertEquals(bounds("source"), flashes().single().boundsInRoot)
        onNode(hasText("Готовы два из трёх этапов.") and hasAnyAncestor(hasTestTag("message-source")),
            useUnmergedTree = true).assertIsDisplayed()
        onNodeWithText("Родитель").assertDoesNotExist()
        onNodeWithTag("subagent-back").performClick()
        frame(460)
        assertTrue(flashes().isEmpty())
        onNodeWithText("Родитель", useUnmergedTree = true).assertIsDisplayed()
        assertEquals(draft, state.draft)
        mainClock.autoAdvance = true
    }

    @Test fun aReplyToAnOffscreenCallOpensTheRightBranchAndHighlightsTheCall() =
        runDesktopComposeUiTest(715, 680) {
            val output = ToolContent.Console("check", "OK\n".repeat(200))
            val call = ToolEvent("specific", "Сверка", WorkStatus.Completed, content = listOf(output))
            val steps = listOf(WorkStep("build", "Сборка", WorkStatus.Completed,
                listOf(ToolEvent("other", "Повтор", WorkStatus.Completed), call)))
            val link = reference.copy(text = "check", target = MessageTarget(MessagePart.Tool, "build", call.id))
            val data = history(55, original.copy(steps = steps), response.copy(content = ChatDraft("Итог", replyTo = link)))
            val state = AgentChatState(ChatSnapshot("tool", data, draft))
            install(state)
            mainClock.autoAdvance = false
            onNodeWithTag("message-reply").performClick()
            frame(820)
            val box = onNodeWithTag("tool-specific").assertIsDisplayed().fetchSemanticsNode().boundsInRoot
            val marker = flashes().single().boundsInRoot
            assertTrue(box.overlaps(marker), "$marker vs $box")
            onNodeWithTag("tool-output-other").assertDoesNotExist()
            assertEquals(draft, state.draft)
            mainClock.autoAdvance = true
        }

    @Test fun standaloneReplyUsesOneActionAcrossThumbnailTextAndIcon() = runDesktopComposeUiTest(470, 270) {
        val image = ChatFile("file", "Chart.png", "image/png", preview = ImageBitmap(14, 12))
        val opened = mutableListOf<MessageReference>()
        setContent {
            AuroraTheme(ThemeMode.AuroraLight) {
                Column {
                    AuroraMessageReply(reference, thumbnail = image, onFollow = opened::add)
                    AuroraChatMessage(response, onOpenReply = opened::add)
                    AuroraMessageReply(reference)
                }
            }
        }
        val buttons = onAllNodesWithTag("message-reply", true)
        buttons.assertCountEquals(3)
        val thumbnail = onNodeWithTag("reply-thumbnail", true).fetchSemanticsNode().size
        assertEquals(32, thumbnail.height)
        val row = buttons[0]
        row.assertHasClickAction().performMouseInput { click(Offset(22f, center.y)) }
        row.performTouchInput { click(center) }
        row.performMouseInput { click(Offset(width - 9f, center.y)) }
        buttons[1].assertHasClickAction().requestFocus().performKeyInput { pressKey(Key.Spacebar) }
        buttons[2].assertHasNoClickAction()
        assertEquals(List(4) { reference }, opened)
        onNodeWithTag("reply-remove").assertDoesNotExist()
        onNodeWithTag("quote-toggle").assertDoesNotExist()
    }

    @Test fun thumbnailAndTextShareAnActionAfterTheSendersFiles() = runDesktopComposeUiTest(720, 700) {
        val file = ChatFile("report", "Report.png", "image/png", preview = ImageBitmap(24, 24))
        val answerFile = ChatFile("note", "Check.txt", "text/plain", byteArrayOf(1))
        val item = response.copy(content = response.content.copy(files = listOf(answerFile)))
        val account = original.copy(files = listOf(file))
        val state = AgentChatState(ChatSnapshot("attachments", listOf(account, item), draft))
        val actions = mutableListOf<ChatAction>()
        install(state, actions = actions)
        val ownFile = onNodeWithTag("file-note").assertIsDisplayed().fetchSemanticsNode().boundsInRoot
        val link = onNodeWithTag("message-reply").assertIsDisplayed()
        val rect = link.fetchSemanticsNode().boundsInRoot
        val body = onNodeWithTag("message-text-response").fetchSemanticsNode().boundsInRoot
        assertTrue(ownFile.bottom <= rect.top && rect.bottom <= body.top, "$ownFile / $rect / $body")
        val picture = onNodeWithTag("reply-thumbnail", true).fetchSemanticsNode().boundsInRoot
        assertEquals(32f, picture.width)
        mainClock.autoAdvance = false
        link.performMouseInput { click(picture.center - rect.topLeft) }
        frame(160)
        assertEquals(bounds("source"), flashes().single().boundsInRoot)
        assertTrue(actions.isEmpty())
        assertEquals(draft, state.draft)
        mainClock.autoAdvance = true
    }

    @Test fun theStripeFollowsTheSourceAndSpacingComesFromTheParent() {
        for (palette in AuroraPalette.entries) for (theme in ThemeMode.entries) {
            runDesktopComposeUiTest(486, 208) {
                var accent = androidx.compose.ui.graphics.Color.Unspecified
                setContent {
                    AuroraTheme(theme, palette = palette, spacing = ru.aequicor.uikit.tokens.AuroraSpacing(medium = 21.dp)) {
                        val colors = Aurora.colors
                        SideEffect { accent = colors.chatQuoteUserAccent }
                        Box(Modifier.fillMaxWidth().background(colors.chatOutgoing)) {
                            AuroraMessageReply(reference, fromUser = true, onFollow = {})
                        }
                    }
                }
                val link = onNodeWithTag("message-reply")
                val text = onNodeWithTag("message-reply-text", true)
                val slot = link.assertIsDisplayed().fetchSemanticsNode().boundsInRoot
                assertEquals(21f, text.fetchSemanticsNode().boundsInRoot.left - slot.left)
                fun verify() {
                    waitForIdle()
                    assertEquals(slot, link.fetchSemanticsNode().boundsInRoot)
                    val image = link.captureToImage().toPixelMap()
                    assertEquals(accent, image[0, 8])
                }
                verify()
                link.performMouseInput { moveTo(center) }
                frame(232)
                verify()
                link.performMouseInput { press() }
                frame(152)
                verify()
                link.performMouseInput { release() }
                frame(142)
                verify()
            }
        }
    }

    @Test fun leavingTheListDoesNotReplayTheHighlightWhenAnItemIsRecycled() = runDesktopComposeUiTest(632, 540) {
        val state = AgentChatState(ChatSnapshot("recycle", history(50), draft))
        install(state)
        mainClock.autoAdvance = false
        onNodeWithTag("message-reply").performClick()
        frame(602)
        assertEquals(1, flashes().size)
        val feed = onNodeWithTag("chat-feed")
        feed.performScrollToIndex(0)
        frame(86)
        assertNull(bounds("source"))
        frame(1912)
        feed.performScrollToIndex(51)
        frame(130)
        assertNotNull(bounds("source"))
        assertTrue(flashes().isEmpty())
        mainClock.autoAdvance = true
    }
}
