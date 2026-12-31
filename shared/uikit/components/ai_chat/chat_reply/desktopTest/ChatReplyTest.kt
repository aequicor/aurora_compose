@file:OptIn(androidx.compose.ui.test.ExperimentalTestApi::class)

package ru.aequicor.chat

import androidx.compose.foundation.layout.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.test.*
import androidx.compose.ui.test.v2.runDesktopComposeUiTest
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.unit.dp
import kotlin.test.*
import kotlin.time.Duration
import ru.aequicor.uikit.chat.*
import ru.aequicor.uikit.components.ai_chat.*
import ru.aequicor.uikit.gallery.templates.NavigationShellTemplate
import ru.aequicor.uikit.theme.*
import ru.aequicor.uikit.tokens.AuroraMotion

class ChatReplyTest {
    private val ref = MessageReference("agent", "У меня то все замечательно", "Лягушка", format = OutputKind.Text)
    private val original = AgentMessage(ref.sourceId!!, ref.text)
    private val text = "Рад это слышать"
    private val sent = UserMessage("sent", ChatDraft(text, replyTo = ref))

    private fun DesktopComposeUiTest.install(
        state: AgentChatState, actions: MutableList<ChatAction> = mutableListOf(),
    ) {
        setContent {
            AuroraTheme(ThemeMode.AuroraLight) {
                AuroraPromptComposer(state, actions::add, Modifier.fillMaxWidth())
            }
        }
        waitForIdle()
    }

    private fun DesktopComposeUiTest.escape() {
        onNodeWithTag("chat-input").requestFocus().performKeyInput { pressKey(Key.Escape) }
        waitForIdle()
    }

    @Test fun contextActionPinsTheAgentWithoutPuttingAnObjectInTheText() =
        runDesktopComposeUiTest(800, 610) {
            val body = ChatDraft(text, selection = TextRange(7, 4))
            val state = AgentChatState(ChatSnapshot("reply", listOf(original), body))
            setContent {
                AuroraTheme(ThemeMode.AuroraLight) {
                    AuroraAgentChat(state, {}, Modifier.fillMaxSize())
                }
            }
            onNodeWithTag("message-text-agent").performMouseInput { rightClick(center) }
            waitForIdle()
            onNodeWithText("Ответить").performMouseInput { click(center) }
            waitForIdle()
            val linked = state.draft
            assertEquals(ref.sourceId, linked.replyTo?.sourceId)
            assertEquals(body, linked.copy(replyTo = null))
            onNodeWithText("В ответ Агент").assertIsDisplayed()
            onNodeWithTag("chat-input").assertIsFocused()
            onNodeWithTag("quote-card").assertDoesNotExist()
            onNodeWithTag("reply-remove").performMouseInput { click(center) }
            waitForIdle()
            onNodeWithTag("chat-input").assertIsFocused()
            onNodeWithTag("chat-reply").assertDoesNotExist()
            assertEquals(body, state.draft)
        }

    @Test fun openAndDismissAreIndependentAndRestoringFocusKeepsTheDraft() =
        runDesktopComposeUiTest(400, 352) {
            val attachment = ChatFile("note", "note.txt", "text/plain", byteArrayOf(1))
            val draft = ChatDraft("А\n$QuoteMarker\nБ", listOf(ref), listOf(attachment), ref, selection = TextRange(5, 1))
            val state = AgentChatState(ChatSnapshot("open", draft = draft))
            val actions = mutableListOf<ChatAction>()
            install(state, actions)
            val source = onNodeWithTag("reply-follow")
            source.performMouseInput { click(center) }
            waitForIdle()
            assertEquals(listOf<ChatAction>(ChatAction.OpenSource("open", "agent")), actions)
            assertEquals(draft, state.draft)
            onNodeWithTag("reply-remove").requestFocus().performKeyInput { pressKey(Key.Spacebar) }
            waitForIdle()
            onNodeWithTag("chat-reply").assertDoesNotExist()
            onNodeWithTag("quote-card").assertIsDisplayed()
            onNodeWithTag("chat-input").assertIsFocused()
            assertEquals(draft.copy(replyTo = null), state.draft)
            assertEquals(1, actions.size)
        }

    @Test fun anEditHasAnImmutablePreviewAndDoesNotCreateAReplyToItself() =
        runDesktopComposeUiTest(450, 330) {
            val message = UserMessage("a", ChatDraft("Сверить **итоги**"))
            val state = AgentChatState(ChatSnapshot("edit", listOf(message)))
            state.editMessage("a")
            install(state)
            onNodeWithText("Редактирование сообщения").assertIsDisplayed()
            onNodeWithTag("reply-preview", useUnmergedTree = true).assertTextEquals("Сверить итоги").assertIsDisplayed()
            onNodeWithTag("chat-input").performTextReplacement("Итоги сверены.")
            waitForIdle()
            onNodeWithTag("reply-preview", useUnmergedTree = true).assertTextEquals("Сверить итоги").assertIsDisplayed()
            assertEquals("Итоги сверены.", state.draft.text)
            assertEquals("a", state.draft.editingId)
            assertNull(state.draft.replyTo)
            onNodeWithTag("reply-follow").requestFocus().performKeyInput { pressKey(Key.Escape) }
            waitForIdle()
            assertEquals(ChatDraft("Итоги сверены."), state.draft)
            onNodeWithTag("chat-input").assertIsFocused()
        }

    @Test fun editingAReplyKeepsBothDestinationsAndCanClearEitherInIsolation() =
        runDesktopComposeUiTest(392, 336) {
            val state = AgentChatState(ChatSnapshot("edit", listOf(original, sent)))
            state.editMessage("sent")
            val actions = mutableListOf<ChatAction>()
            install(state, actions)
            onNodeWithText("В ответ Лягушка").assertIsDisplayed()
            onNodeWithTag("chat-edit-source").assertIsDisplayed()
            onNodeWithTag("reply-follow").performClick()
            onNodeWithText("На основе сообщения").performClick()
            assertEquals(listOf<ChatAction>(ChatAction.OpenSource("edit", "agent"),
                ChatAction.OpenSource("edit", "sent")), actions)
            onNodeWithTag("chat-cancel-edit").performClick()
            waitForIdle()
            assertEquals(sent.content, state.draft)
            onNodeWithText("В ответ Лягушка").assertIsDisplayed()
            onNodeWithTag("chat-edit-source").assertDoesNotExist()
            runOnIdle { state.editMessage("sent") }
            waitForIdle()
            onNodeWithTag("reply-remove").performMouseInput { click(center) }
            waitForIdle()
            assertNull(state.draft.replyTo)
            assertEquals("sent", state.draft.editingId)
            assertEquals(text, state.draft.text)
            onNodeWithText("Редактирование сообщения").assertIsDisplayed()
            onNodeWithTag("chat-input").assertIsFocused()
            escape()
            assertEquals(ChatDraft(text), state.draft)
            runOnIdle { state.editMessage("sent") }
            escape()
            assertEquals(ChatDraft(text, editingId = "sent"), state.draft)
            escape()
            assertEquals(ChatDraft(text), state.draft)
        }

    @Test fun sendingAndEditingTheSentReplyRestoresItsExactTarget() = runDesktopComposeUiTest(620, 390) {
        val target = ref.copy(target = MessageTarget(MessagePart.Tool, "test", "android"))
        val state = AgentChatState(ChatSnapshot("route", listOf(original), ChatDraft(replyTo = target)))
        val actions = mutableListOf<ChatAction>()
        install(state, actions)
        onNodeWithTag("chat-send").assertIsNotEnabled()
        onNodeWithTag("chat-input").performTextInput(text)
        onNodeWithTag("chat-send").performClick()
        waitForIdle()
        val action = assertIs<ChatAction.Send>(actions.single())
        assertEquals(target, action.content.replyTo)
        assertEquals(text, action.content.markdown)
        assertEquals(ChatDraft(), state.draft)
        onNodeWithTag("chat-reply").assertDoesNotExist()
        val id = assertNotNull(action.turn.userId)
        runOnIdle {
            state.delivery(action.turn.attempt)
            state.receive(action.turn.attempt, 1, AgentMessage(action.turn.replyId, "Принято"))
            state.editMessage(id)
        }
        waitForIdle()
        onNodeWithText("В ответ Лягушка").assertIsDisplayed()
        assertEquals(target, state.draft.replyTo)
        assertEquals(id, state.draft.editingId)
        onNodeWithTag("chat-input").performTextReplacement("Правка")
        onNodeWithTag("chat-send").performClick()
        waitForIdle()
        val edited = assertIs<ChatAction.Send>(actions.last())
        assertEquals(id, edited.content.editingId)
        assertEquals(target, edited.content.replyTo)
        assertEquals("Правка", edited.content.text)
    }

    @Test fun theSourceStaysAboveFilesAndLongInputAtBothScrollLimits() {
        for (theme in ThemeMode.entries) for (palette in AuroraPalette.entries) {
            runDesktopComposeUiTest(320, 222) {
                val body = (1..32).joinToString("\n") { "Строка $it" }
                val files = List(4) { ChatFile("f$it", "$it.txt", "text/plain", byteArrayOf(1)) }
                val long = ref.copy(author = "Длинное имя ".repeat(12), text = "Сообщение ".repeat(150))
                val draft = ChatDraft(body, files = files, replyTo = long)
                val state = AgentChatState(ChatSnapshot("long", draft = draft))
                setContent {
                    AuroraTheme(theme, palette = palette, motion = AuroraMotion(
                        fast = Duration.ZERO, normal = Duration.ZERO, slow = Duration.ZERO,
                    )) { AuroraPromptComposer(state, {}, Modifier.fillMaxWidth()) }
                }
                val field = onNodeWithTag("chat-input").requestFocus()
                val header = onNodeWithTag("chat-reply")
                val panel = onNodeWithTag("chat-composer")
                val close = onNodeWithTag("reply-remove")
                waitForIdle()
                val origin = header.assertIsDisplayed().fetchSemanticsNode().boundsInWindow
                assertEquals(5f, origin.top - panel.fetchSemanticsNode().boundsInWindow.top, 1f)
                fun checkHeader() {
                    waitForIdle()
                    assertEquals(origin, header.assertIsDisplayed().fetchSemanticsNode().boundsInWindow)
                    close.assertIsDisplayed()
                    assertEquals(long, state.draft.replyTo)
                }
                for (key in listOf(Key.MoveHome, Key.MoveEnd)) {
                    field.performKeyInput { withKeyDown(Key.CtrlLeft) { pressKey(key) } }
                    checkHeader()
                }
                for (delta in listOf(-24f, 27f)) {
                    panel.performMouseInput { moveTo(Offset(center.x, center.y + 2f)); scroll(delta) }
                    checkHeader()
                }
                close.performTouchInput { click(center) }
                waitForIdle()
                assertEquals(draft.copy(replyTo = null), state.draft)
                field.assertIsFocused()
            }
        }
    }

    @Test fun removingAndReattachingNeverMovesTheStartOfTheTextHorizontally() {
        val sizes = listOf(320 to 265, 408 to 500, 635 to 480, 720 to 150)
        for (attachments in listOf(false, true)) for ((width, height) in sizes) {
            runDesktopComposeUiTest(width, height) {
                val draft = ChatDraft(text, selection = TextRange(7, 4))
                val state = AgentChatState(ChatSnapshot("caret", draft = draft,
                    capabilities = ChatCapabilities(attachments = attachments)))
                install(state)
                val field = onNodeWithTag("chat-input").requestFocus()
                waitForIdle()
                val initial = field.fetchSemanticsNode().boundsInWindow
                if (!attachments) assertEquals(if (width == 635) 12f else 9f, initial.left)
                fun verify() {
                    waitForIdle()
                    val bounds = field.assertIsDisplayed().fetchSemanticsNode().boundsInWindow
                    assertEquals(initial.left, bounds.left)
                    assertEquals(initial.right, bounds.right)
                    assertEquals(draft, state.draft.copy(replyTo = null))
                }
                runOnIdle { state.editDraft(draft.copy(replyTo = ref)) }
                verify()
                onNodeWithTag("reply-remove").performMouseInput { click(center) }
                verify()
                field.assertIsFocused()
            }
        }
    }

    @Test fun tabAndShiftTabVisitOnlyActiveActionsAndEnterDoesNotSendTheDraft() =
        runDesktopComposeUiTest(400, 300) {
            val draft = ChatDraft(text, replyTo = ref)
            val state = AgentChatState(ChatSnapshot("keys", draft = draft))
            val actions = mutableListOf<ChatAction>()
            install(state, actions)
            val source = onNodeWithTag("reply-follow")
            val close = onNodeWithTag("reply-remove")
            source.requestFocus().performKeyInput { pressKey(Key.Tab) }
            close.assertIsFocused().performKeyInput { withKeyDown(Key.ShiftLeft) { pressKey(Key.Tab) } }
            source.assertIsFocused().performKeyInput { pressKey(Key.Enter) }
            waitForIdle()
            assertEquals(listOf<ChatAction>(ChatAction.OpenSource("keys", "agent")), actions)
            assertEquals(draft, state.draft)
            close.requestFocus().performKeyInput { pressKey(Key.Spacebar) }
            waitForIdle()
            onNodeWithTag("chat-input").assertIsFocused()
            assertEquals(draft.copy(replyTo = null), state.draft)
            assertEquals(1, actions.size)
        }

    @Test fun aMissingSourceAllowsDismissalWithoutDispatchingAnInvalidLink() =
        runDesktopComposeUiTest(320, 350) {
            val draft = ChatDraft(text, replyTo = MessageReference(null, "", "  "))
            val state = AgentChatState(ChatSnapshot("missing", draft = draft))
            val actions = mutableListOf<ChatAction>()
            install(state, actions)
            onNodeWithText("Ответ на сообщение").assertIsDisplayed()
            onNodeWithTag("reply-preview", useUnmergedTree = true).assertTextEquals("Источник недоступен")
            onNodeWithTag("reply-follow").performClick()
            waitForIdle()
            assertTrue(actions.isEmpty())
            assertEquals(draft, state.draft)
            onNodeWithTag("reply-remove").performClick()
            waitForIdle()
            onNodeWithTag("chat-input").assertIsFocused()
            assertEquals(ChatDraft(text), state.draft)
        }

    @Test fun readOnlySourceHasTextAndNoButtons() = runDesktopComposeUiTest(320, 112) {
        setContent {
            AuroraTheme(ThemeMode.AuroraLight) {
                AuroraChatReply(MessageReference("id", "Проверить **ответ**\nещё раз"))
            }
        }
        onNodeWithText("Ответ на сообщение").assertIsDisplayed()
        onNodeWithText("Проверить ответ ещё раз").assertIsDisplayed()
        onNodeWithTag("reply-follow").assertHasNoClickAction()
        onNodeWithTag("reply-remove").assertDoesNotExist()
    }

    @Test fun changingTheShellLayoutKeepsFocusSelectionAndThePinnedSource() =
        runDesktopComposeUiTest(1326, 378) {
            val message = "А\n$QuoteMarker\nБ"
            val draft = ChatDraft(message, listOf(ref), replyTo = ref, selection = TextRange(5, 1))
            val state = AgentChatState(ChatSnapshot("size", draft = draft))
            var width by mutableStateOf(1280.dp)
            setContent {
                AuroraTheme(ThemeMode.AuroraLight) {
                    Box(Modifier.width(width).fillMaxHeight()) {
                        NavigationShellTemplate(false, {}, sidebar = {}, topBar = {}) {
                            AuroraPromptComposer(state, {})
                        }
                    }
                }
            }
            val field = onNodeWithTag("chat-input")
            waitForIdle()
            field.requestFocus()
            waitForIdle()
            for (size in listOf(770, 760, 320, 1280)) {
                runOnIdle { width = size.dp }
                waitForIdle()
                field.assertIsFocused()
                onNodeWithTag("chat-reply").assertIsDisplayed()
                onNodeWithTag("quote-card").assertIsDisplayed()
                assertEquals(draft, state.draft)
                field.performKeyInput { withKeyDown(Key.ShiftLeft) { pressKey(Key.DirectionRight) } }
                waitForIdle()
                assertEquals(TextRange(5, 2), state.draft.selection)
                field.performKeyInput { withKeyDown(Key.ShiftLeft) { pressKey(Key.DirectionLeft) } }
                waitForIdle()
                assertEquals(draft, state.draft)
            }
        }
}
