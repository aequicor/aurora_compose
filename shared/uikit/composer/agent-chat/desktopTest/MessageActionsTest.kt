@file:OptIn(androidx.compose.ui.test.ExperimentalTestApi::class, androidx.compose.ui.ExperimentalComposeUiApi::class)

package ru.aequicor.chat

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.platform.ClipEntry
import androidx.compose.ui.platform.Clipboard
import androidx.compose.ui.platform.LocalClipboard
import androidx.compose.ui.test.*
import androidx.compose.ui.test.v2.runDesktopComposeUiTest
import androidx.compose.ui.text.TextRange
import java.awt.datatransfer.DataFlavor
import java.awt.datatransfer.Transferable
import kotlin.test.*
import ru.aequicor.uikit.chat.*
import ru.aequicor.uikit.theme.*
import ru.aequicor.uikit.tokens.AuroraStrings as S

class MessageActionsTest {
    private val task = WorkStep("tests", "Тесты", WorkStatus.Completed, listOf(
        ToolEvent("unit", "Проверка модулей", WorkStatus.Completed,
            content = listOf(ToolContent.Markdown("отчёт **готов**"))),
        ToolEvent("verify", "Проверка клиента", WorkStatus.Completed,
            content = listOf(ToolContent.Diff("+ Web\n- Старое"))),
    ))
    private val answer = AgentMessage("bot","Ответ **готов**.", "12:34", steps = listOf(task))
    private val user = UserMessage("author", ChatDraft("Проверь проект"), "12:33")
    private fun DesktopComposeUiTest.install(state: AgentChatState, record: ((Transferable) -> Unit)? = null) {
        setContent {
            val native = LocalClipboard.current
            val clipboard = remember(native) {
                object : Clipboard by native {
                    override suspend fun setClipEntry(clipEntry: ClipEntry?) {
                        val data = clipEntry?.nativeClipEntry as? Transferable
                        if (data != null) record?.invoke(data)
                    }
                }
            }
            CompositionLocalProvider(LocalClipboard provides clipboard) {
                AuroraTheme(ThemeMode.AuroraLight) { AuroraAgentChat(state, {}, Modifier.fillMaxSize()) }
            }
        }
        waitForIdle()
    }

    private fun DesktopComposeUiTest.settle() { mainClock.advanceTimeBy(760); waitForIdle() }
    private fun DesktopComposeUiTest.badge(id: String, key: Key = Key.Enter) {
        onNodeWithTag("message-menu-$id").requestFocus().performKeyInput { pressKey(key) }
        settle()
        onNodeWithTag("chat-action-menu").assertIsDisplayed()
    }
    private fun DesktopComposeUiTest.escape() {
        onNodeWithTag("chat-action-menu").performKeyInput { pressKey(Key.Escape) }
        settle()
        onNodeWithTag("chat-action-menu").assertDoesNotExist()
    }

    @Test fun badgeAndContextHaveDifferentActionsAndRespectTheHitRegion() = runDesktopComposeUiTest(890, 870) {
        val state = AgentChatState(ChatSnapshot("test", listOf(user,answer)))
        install(state)
        badge(user.id, Key.Spacebar)
        onNodeWithText(S.ChatReply.ru).assertIsDisplayed()
        onNodeWithText(S.ChatEdit.ru).assertIsDisplayed()
        onNodeWithText(S.ChatQuote.ru).assertDoesNotExist()
        escape()
        onNodeWithTag("message-menu-author").assertIsFocused()
        badge(answer.id)
        onNodeWithText(S.ChatReply.ru).assertDoesNotExist()
        onNodeWithText(S.ChatQuote.ru).assertDoesNotExist()
        onNodeWithText(S.ChatExpandAll.ru).performClick()
        settle()
        onNodeWithTag("tool-output-unit").assertIsDisplayed()
        onNodeWithTag("tool-output-verify").assertIsDisplayed()
        chatCapture("full-disclosure")
        badge(answer.id)
        onNodeWithText(S.ChatCollapseAll.ru).assertIsDisplayed()
        escape()
        onNodeWithTag("tool-output-unit").performMouseInput { rightClick(center) }
        settle()
        onNodeWithText(S.ChatCollapseStep.ru).assertDoesNotExist()
        onNodeWithText(S.ChatCollapseTool.ru).assertIsDisplayed()
        onNodeWithText(S.ChatCopyText.ru).assertIsDisplayed()
        onNodeWithText(S.ChatReply.ru).assertIsDisplayed()
        chatCapture("tool-context")
        onNodeWithText(S.ChatCollapseTool.ru).performClick()
        settle()
        onNodeWithTag("tool-output-unit").assertDoesNotExist()
        onNodeWithTag("tool-output-verify").assertIsDisplayed()
        onNodeWithTag("step-tests").performMouseInput { rightClick(center) }
        settle()
        onNodeWithText(S.ChatCollapseStep.ru).performClick()
        settle()
        onNodeWithTag("tool-unit").assertDoesNotExist()
        onNodeWithTag("toggle-work-bot").performMouseInput { rightClick(center) }
        settle()
        onNodeWithText(S.ChatCollapseWork.ru).performClick()
        settle()
        onNodeWithTag("step-tests").assertDoesNotExist()
        onNodeWithTag("message-text-bot").performMouseInput { rightClick(center) }
        settle()
        onNodeWithText(S.ChatQuote.ru).assertDoesNotExist()
        onNodeWithText(S.ChatReply.ru).performClick()
        settle()
        assertEquals("bot", state.draft.replyTo?.sourceId)
        onNodeWithTag("chat-input").assertIsFocused()
    }

    @Test fun jumpReopensOnlyTheRequestedOutputAndRetainsDraft() = runDesktopComposeUiTest(720, 612) {
        val target = MessageTarget(MessagePart.Output,"tests","verify")
        val quote = MessageReference("bot", "+ Web", "Агент", target, OutputKind.Diff)
        val draft = ChatDraft("черновик").quote(quote)
        val state = AgentChatState(ChatSnapshot("test",listOf(user,answer) +
            List(28) { AgentMessage("later$it","Дальше $it") }, draft))
        install(state)
        onNodeWithTag("message-bot").assertDoesNotExist()
        onNodeWithText("+ Web", useUnmergedTree = true).assertExists()
        assertTrue("> + Web" in state.draft.markdown)
        onNodeWithTag("quote-card", useUnmergedTree = true).performMouseInput { click(center) }
        settle()
        onNodeWithTag("tool-output-verify").assertIsDisplayed()
        onNodeWithTag("tool-output-unit").assertDoesNotExist()
        val out = onNodeWithTag("tool-output-verify").fetchSemanticsNode().boundsInRoot
        val composer = onNodeWithTag("chat-composer").fetchSemanticsNode().boundsInRoot
        assertTrue(out.top >= 0 && out.bottom <= composer.top, "Output behind composer: $out / $composer")
        assertEquals(draft,state.draft)
        chatCapture("jump-output")
    }

    @Test fun formattedClipboardCoversWholeTextAndSelectedRangesWithoutTouchingTheSystem() =
        runDesktopComposeUiTest(810, 640) {
            val raw = "Привет **мир** и [сайт](https://example.org) <script>"
            val state = AgentChatState(ChatSnapshot("test", listOf(AgentMessage("bot",raw))))
            val output = mutableListOf<Transferable>()
            install(state) { output.add(it) }
            badge("bot")
            onNodeWithText(S.Copy.ru).performClick()
            settle()
            val all = output.single()
            fun Transferable.value(type: String): String {
                val flavor = transferDataFlavors.first { it.isMimeTypeEqual(type) }
                return getTransferData(flavor).toString()
            }
            assertEquals(raw, all.value("text/markdown"))
            assertEquals(raw, all.getTransferData(DataFlavor.stringFlavor))
            assertTrue("<strong>мир</strong>" in all.value("text/html"))
            assertTrue("href=\"https://example.org\"" in all.value("text/html"))
            assertFalse("<script>" in all.value("text/html"))
            val body = onNodeWithTag("message-text-bot")
            body.performMouseInput { rightClick(Offset(6f,center.y)) }
            settle()
            onNodeWithText(S.ChatCopyText.ru).performClick()
            settle()
            assertEquals("Привет мир и сайт <script>",output.last().getTransferData(DataFlavor.stringFlavor))
            body.performMouseInput {
                moveTo(Offset(1f, center.y)); press()
                moveTo(Offset(51f, center.y)); release()
            }
            waitForIdle()
            body.performMouseInput { rightClick(Offset(4f,center.y)) }
            settle()
            onNodeWithText(S.ChatCopySelection.ru).performClick()
            settle()
            assertEquals(3,output.size)
            assertTrue(output.last().value("text/markdown").startsWith("Прив"))
            assertFalse(output.last().value("text/markdown").contains("мир"))
        }

    @Test fun contextOnAttachmentKeepsItsOwnActions() = runDesktopComposeUiTest(730, 624) {
        val file = ChatFile("a","note.txt","text/plain","one".encodeToByteArray())
        val model = AgentChatState(ChatSnapshot("chat", listOf(answer.copy(files=listOf(file)))))
        install(model)
        onNodeWithTag("file-a").performMouseInput { rightClick(center) }
        settle()
        onNodeWithText(S.ChatAttachAgain.ru).assertIsDisplayed()
        onNodeWithText(S.ChatQuote.ru).assertDoesNotExist()
        onNodeWithText(S.ChatAttachAgain.ru).performClick()
        settle()
        assertEquals(listOf("a"),model.draft.files.map { it.id })
        onNodeWithTag("chat-input").assertIsFocused()
    }

    @Test fun separateCtrlSelectionsBecomeOneUndoableEditAtTheCaret() = runDesktopComposeUiTest(760, 720) {
        val original=ChatDraft("ВерхНиз",selection=TextRange(4))
        val state=AgentChatState(ChatSnapshot("many", listOf(
            AgentMessage("one","**Первый** фрагмент"), AgentMessage("two","Второй фрагмент")
        ), original))
        install(state)
        for(id in listOf("one","two")){
            val node=onNodeWithTag("message-text-$id")
            node.performKeyInput { keyDown(Key.CtrlLeft) }
            node.performMouseInput {
                moveTo(Offset(1f,center.y)); press()
                moveTo(Offset(38f,center.y));release()
            }
            node.performKeyInput { keyUp(Key.CtrlLeft) }
            waitForIdle()
        }
        onNodeWithTag("message-text-two").performMouseInput { rightClick(Offset(5f,center.y)) }
        settle()
        onNodeWithText(S.ChatQuote.ru).performClick()
        settle()
        assertEquals(listOf("one","two"),state.draft.quotes.map { it.sourceId })
        assertTrue(state.draft.quotes.first().text.startsWith("**Пер"))
        assertEquals("Верх\n$QuoteMarker\n$QuoteMarker\nНиз",state.draft.text)
        onNodeWithTag("chat-input").assertIsFocused()
        state.undo()
        assertEquals(original,state.draft)
    }

    @Test fun draggingAHeadingCancelsButClickingItToggles() = runDesktopComposeUiTest(800,750) {
        val model = AgentChatState(ChatSnapshot("headings", listOf(user,answer)))
        install(model)
        val bubble = onNodeWithTag("message-bot")
        val header = onNodeWithTag("toggle-work-bot")
        bubble.performMouseInput { moveTo(center) }
        settle()
        header.performMouseInput { moveTo(Offset(34f, center.y)) }
        settle()
        header.performMouseInput {
            press()
            moveTo(Offset(55f, center.y))
            moveTo(Offset(79f, center.y))
            moveTo(Offset(124f, center.y))
        }
        waitForIdle()
        chatCapture("selecting-title")
        header.performMouseInput { release() }
        waitForIdle()
        onNodeWithTag("step-tests").assertDoesNotExist()
        chatCapture("dragged-title")
        header.performMouseInput { rightClick(Offset(49f, center.y)) }
        settle()
        chatCapture("dragged-title-actions")
        onNodeWithText(S.ChatQuote.ru).assertDoesNotExist()
        onNodeWithText(S.ChatReply.ru).performClick()
        settle()
        assertEquals(answer.text, assertNotNull(model.draft.replyTo).text)
        assertNull(model.draft.replyTo?.target?.range)
        bubble.performMouseInput { moveTo(center) }
        settle()
        header.performMouseInput { click(Offset(58f,center.y)) }
        settle()
        val step = onNodeWithTag("step-tests")
        step.performMouseInput {
            moveTo(Offset(21f, center.y))
            press()
            moveTo(Offset(69f, center.y))
            release()
        }
        settle()
        onNodeWithTag("tool-unit").assertDoesNotExist()
        chatCapture("dragged-step")
        step.performMouseInput { rightClick(Offset(43f, center.y)) }
        settle()
        onNodeWithText(S.ChatCopySelection.ru).assertDoesNotExist()
        onNodeWithText(S.ChatCopyText.ru).assertIsDisplayed()
        onNodeWithText(S.ChatReply.ru).performClick()
        settle()
        step.performMouseInput { click(Offset(43f,center.y)) }
        settle()
        val tool = onNodeWithTag("tool-unit")
        tool.performMouseInput { click(Offset(112f,center.y)) }
        settle()
        onNodeWithTag("tool-output-unit").assertIsDisplayed()
    }

    @Test fun aReverseDragLeavesTheWholeHeadingAndHistoryClosed() =
        runDesktopComposeUiTest(800,750) {
            val model = AgentChatState(ChatSnapshot("reverse", listOf(user,answer)))
            install(model)
            onNodeWithTag("message-bot").performMouseInput { moveTo(center) }
            settle()
            val header = onNodeWithTag("toggle-work-bot")
            header.performMouseInput {
                moveTo(Offset(124f,center.y))
                press()
                moveTo(Offset(34f,center.y))
                release()
            }
            waitForIdle()
            onNodeWithTag("step-tests").assertDoesNotExist()
            header.performMouseInput { rightClick(Offset(45f,center.y)) }
            onNodeWithText(S.ChatQuote.ru).assertDoesNotExist()
            onNodeWithText(S.ChatCopySelection.ru).assertDoesNotExist()
            onNodeWithText(S.ChatCopyText.ru).assertIsDisplayed()
        }

    @Test fun controlClickPicksToolsAsObjectsAndDoesNotToggleThem() = runDesktopComposeUiTest(760,720) {
        val model = AgentChatState(ChatSnapshot("objects", listOf(user,answer)))
        install(model)
        val message = onNodeWithTag("message-bot")
        message.performMouseInput { moveTo(center) }
        settle()
        onNodeWithTag("toggle-work-bot").performClick()
        onNodeWithTag("step-tests").performClick()
        settle()
        for (id in listOf("unit","verify","unit")) {
            val trigger = onNodeWithTag("tool-$id")
            trigger.performKeyInput { keyDown(Key.CtrlLeft) }
            trigger.performMouseInput { click(Offset(27f,center.y)) }
            trigger.performKeyInput { keyUp(Key.CtrlLeft) }
            settle()
            onNodeWithTag("tool-output-$id").assertDoesNotExist()
        }
        onNodeWithTag("tool-verify").performMouseInput { rightClick(center) }
        onNodeWithText(S.ChatQuote.ru).performClick()
        settle()
        val ref = model.draft.quotes.single()
        assertEquals(MessagePart.Tool,ref.target.part)
        assertEquals("verify",ref.target.eventId)
        assertEquals("Проверка клиента",ref.text)
    }

    @Test fun nativeShortcutKeepsMarkupEvenWhenTheStreamAdvances() = runDesktopComposeUiTest(760, 650) {
        val live = AgentMessage("reply","**First** second",status = ReplyStatus.Running)
        val turn = ChatTurn(ChatAttempt("live", 3), "user", live.id)
        val state = AgentChatState(ChatSnapshot("live", listOf(user,live),turn=turn))
        val output = mutableListOf<Transferable>()
        install(state) { output.add(it) }
        val text = onNodeWithTag("message-text-reply")
        text.performMouseInput {
            moveTo(Offset(1f,center.y)); press()
            moveTo(Offset(31f,center.y)); release()
        }
        settle()
        runOnIdle { state.receive(turn.attempt,0,live.copy(text=live.text+" updated")) }
        settle()
        onNodeWithText("updated",substring=true).assertDoesNotExist()
        text.performKeyInput { keyDown(Key.CtrlLeft); pressKey(Key.C); keyUp(Key.CtrlLeft) }
        settle()
        val copy = output.single()
        val selected = copy.getTransferData(copy.transferDataFlavors.first { it.isMimeTypeEqual("text/markdown") }) as String
        assertTrue(selected.startsWith("**Fir") && selected.endsWith("**"),selected)
        text.performKeyInput { pressKey(Key.Escape) }
        settle()
        onNodeWithText("updated",substring=true).assertExists()
    }

    @Test fun reentryDuringFadeRequiresNoSecondDwellAndAnotherRowTakesOver() =
        runDesktopComposeUiTest(850,710) {
            val model=AgentChatState(ChatSnapshot("linger",listOf(answer,answer.copy(id="second"))))
            install(model)
            val one=onNodeWithTag("message-bot")
            val two=onNodeWithTag("message-second")
            val header=onNodeWithTag("toggle-work-bot")
            mainClock.autoAdvance=false
            one.performMouseInput { moveTo(center) }
            mainClock.advanceTimeBy(432)
            header.assertDoesNotExist()
            mainClock.advanceTimeBy(340)
            header.assertExists()
            onNode(isRoot() and hasAnyDescendant(hasTestTag("agent-chat"))).performMouseInput { moveTo(Offset(4f,4f)) }
            mainClock.advanceTimeBy(352)
            header.assertExists()
            mainClock.advanceTimeBy(260)
            one.performMouseInput { moveTo(center) }
            mainClock.advanceTimeBy(64)
            header.assertExists()
            two.performMouseInput { moveTo(center) }
            mainClock.advanceTimeBy(906)
            header.assertDoesNotExist()
            onNodeWithTag("toggle-work-second").assertExists()
            mainClock.autoAdvance=true
        }

    @Test fun aToolReplyPointsToTheCallAndItsSelectedOutputKeepsItsOwnAddress() =
        runDesktopComposeUiTest(900, 900) {
            val model = AgentChatState(ChatSnapshot("nested", listOf(user, answer)))
            install(model)
            badge("bot")
            onNodeWithText(S.ChatExpandAll.ru).performClick()
            settle()
            val output = onNodeWithTag("tool-output-verify")
            output.performMouseInput { rightClick(Offset(100f, 40f)) }
            onNodeWithText(S.ChatReply.ru).performClick()
            settle()
            val reply = assertNotNull(model.draft.replyTo)
            assertEquals("Проверка клиента", reply.text)
            assertEquals(MessagePart.Tool, reply.target.part)
            assertEquals("verify",reply.target.eventId)
            val diff = onNodeWithText("+ Web\n- Старое", useUnmergedTree = true)
            diff.performMouseInput {
                moveTo(Offset(1f, 8f)); press()
                moveTo(Offset(46f, 8f)); release()
            }
            waitForIdle()
            diff.performMouseInput { rightClick(Offset(10f,8f)) }
            onNodeWithText(S.ChatQuote.ru).performClick()
            settle()
            val quote = model.draft.quotes.single()
            assertEquals("verify",quote.target.eventId)
            assertEquals(MessagePart.Output,quote.target.part)
            assertEquals(OutputKind.Diff,quote.format)
            assertTrue(quote.text.startsWith("+ W"),quote.text)
            assertEquals(reply,model.draft.replyTo)
            assertTrue("```diff" in model.draft.markdown)
        }
}
