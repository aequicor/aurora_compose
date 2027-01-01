@file:OptIn(androidx.compose.ui.test.ExperimentalTestApi::class)

package ru.aequicor.chat

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.test.*
import androidx.compose.ui.test.v2.runDesktopComposeUiTest
import kotlin.test.*
import ru.aequicor.uikit.chat.*
import ru.aequicor.uikit.theme.*
import ru.aequicor.uikit.tokens.GalleryLanguage
import ru.aequicor.uikit.tokens.LocalGalleryLanguage

class PendingReplyTest {
    @Test fun hostedSendStartsBeforeTheTurnAndKeepsOneReveal() {
        for (width in listOf(320, 1280)) for (mode in ThemeMode.entries) {
            runDesktopComposeUiTest(width, 560) {
                val prompt = UserMessage("question", ChatDraft("Ок"), "12:34", Delivery.Sending)
                val turn = ChatTurn(ChatAttempt("chat", 0), prompt.id, "previous", sending = true)
                val initial = ChatSnapshot("chat", listOf(AgentMessage("previous", "Готово")))
                val snapshot = mutableStateOf(initial)
                val language = mutableStateOf(GalleryLanguage.Russian)
                val footers = mutableSetOf<String>()
                setContent {
                    CompositionLocalProvider(LocalGalleryLanguage provides language.value) {
                        AuroraTheme(mode) {
                            val state = rememberHostedAgentChatState(snapshot.value) {}
                            AuroraAgentChat(state, {}, Modifier.fillMaxSize(), slots = ChatSlots(
                                messageFooter = { footers.add(it.id) },
                            ))
                        }
                    }
                }
                mainClock.autoAdvance = false
                val waiting = onNodeWithTag("chat-pending-reply")
                val question = onNodeWithTag("message-question")
                fun bounds() = question.fetchSemanticsNode().boundsInRoot
                fun update(value: ChatSnapshot, ms: Long) {
                    runOnIdle { snapshot.value = value }
                    mainClock.advanceTimeBy(ms)
                }
                val sending = initial.copy(messages = initial.messages + prompt)
                val accepted = sending.copy(messages = initial.messages + prompt.copy(delivery = Delivery.Delivered),
                    turn = turn.copy(replyId = "answer", sending = false))
                update(sending, 192)
                waiting.assertIsDisplayed()
                fun timeX() = onNodeWithText("12:34", useUnmergedTree = true).fetchSemanticsNode().boundsInRoot.right
                val before = bounds()
                val clock = timeX()
                update(sending.copy(turn = turn), 980)
                waiting.assertIsDisplayed()
                assertEquals(before, bounds())
                assertEquals(setOf("previous", "question"), footers)
                val key = "pending-$width-$mode"
                chatCapture("$key-sending")
                update(accepted, 64)
                val during = bounds()
                assertEquals(clock, timeX())
                waiting.assertIsDisplayed()
                chatCapture("$key-resizing")
                mainClock.advanceTimeBy(900)
                val after = bounds()
                chatCapture("$key-accepted")
                assertEquals(before.right, during.right)
                assertEquals(before.right, after.right)
                assertTrue(during.width in (after.width + 1)..(before.width - 1), "$before → $during → $after")
                assertEquals(clock, timeX())
                assertEquals(before.height, during.height)
                assertEquals(before.height, after.height)
                val reply = AgentMessage("answer", status = ReplyStatus.Running)
                update(accepted.copy(messages = accepted.messages + reply), 64)
                waiting.assertDoesNotExist()
                val real = onNodeWithTag("message-answer").assertIsDisplayed().fetchSemanticsNode().boundsInRoot
                val x = real.left.toInt() + 26
                val y = real.bottom.toInt() - 5
                val first = captureToImage().toPixelMap()[x, y]
                mainClock.advanceTimeBy(1000)
                assertEquals(first, captureToImage().toPixelMap()[x, y], "Reply restarted its reveal")
                assertEquals(after, bounds())
                for (locale in GalleryLanguage.entries) {
                    runOnIdle { language.value = locale }
                    update(sending, 1100)
                    waiting.assertIsDisplayed()
                    assertTrue(bounds().left >= 0 && bounds().right <= width)
                    update(accepted, 900)
                    waiting.assertIsDisplayed()
                    update(initial, 80)
                    waiting.assertDoesNotExist()
                }
            }
        }
    }

    @Test fun withoutTimestampTheFooterCollapsesGradually() = runDesktopComposeUiTest(480, 360) {
        val state = AgentChatState("local")
        setContent {
            AuroraTheme(ThemeMode.AuroraLight) { AuroraAgentChat(state, {}, Modifier.fillMaxSize()) }
        }
        onNodeWithTag("chat-input").performTextInput("Ок")
        onNodeWithTag("chat-send").performClick()
        val turn = requireNotNull(state.snapshot.turn)
        fun height() = onNodeWithTag("message-${turn.userId}").fetchSemanticsNode().boundsInRoot.height
        val before = height()
        mainClock.autoAdvance = false
        runOnIdle { state.delivery(turn.attempt) }
        mainClock.advanceTimeBy(96)
        val during = height()
        mainClock.advanceTimeBy(500)
        assertTrue(height() < during && during < before)
    }

    @Test fun failedSendRetryAndStopNeverPersistAnEmptyReply() = runDesktopComposeUiTest(620, 520) {
        val state = AgentChatState("local")
        val events = mutableListOf<ChatAction>()
        setContent {
            AuroraTheme(ThemeMode.AuroraLight) { AuroraAgentChat(state, { events += it }, Modifier.fillMaxSize()) }
        }
        onNodeWithTag("chat-input").performTextInput("Ок")
        onNodeWithTag("chat-send").performClick()
        val waiting = onNodeWithTag("chat-pending-reply")
        waiting.assertIsDisplayed()
        val send = assertIs<ChatAction.Send>(events.single())
        val user = assertIs<UserMessage>(state.snapshot.messages.single())
        runOnIdle { state.delivery(send.turn.attempt, "Ошибка", retryAllowed = true) }
        waiting.assertDoesNotExist()
        runOnIdle { assertNotNull(state.retryMessage(user.id)) }
        waiting.assertIsDisplayed()
        onNodeWithTag("chat-stop").performClick()
        waiting.assertDoesNotExist()
        assertIs<UserMessage>(state.snapshot.messages.single())
    }
}
