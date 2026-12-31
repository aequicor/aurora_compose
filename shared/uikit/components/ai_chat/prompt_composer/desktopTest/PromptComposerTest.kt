@file:OptIn(androidx.compose.ui.test.ExperimentalTestApi::class)

package ru.aequicor.chat

import androidx.compose.runtime.*
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.text.TextRange
import kotlinx.coroutines.awaitCancellation
import androidx.compose.ui.test.*
import androidx.compose.ui.test.v2.runDesktopComposeUiTest
import androidx.compose.ui.unit.dp
import kotlin.test.*
import kotlin.time.Duration
import ru.aequicor.uikit.components.ai_chat.*
import ru.aequicor.uikit.chat.*
import ru.aequicor.uikit.theme.*
import ru.aequicor.uikit.tokens.AuroraMotion
import ru.aequicor.uikit.tokens.AuroraSpacing

class PromptComposerTest {
    @Test fun sendAndStopAreSingleActionsWithoutAFeed() = runDesktopComposeUiTest(320, 380) {
        val state = AgentChatState("solo")
        val actions = mutableListOf<ChatAction>()
        setContent {
            AuroraTheme(ThemeMode.AuroraDark, spacing = AuroraSpacing(extraSmall = 6.dp),
                motion = AuroraMotion(fast = Duration.ZERO, normal = Duration.ZERO)) {
                AuroraPromptComposer(state, { actions += it })
            }
        }
        onNodeWithTag("chat-feed").assertDoesNotExist()
        onNodeWithTag("chat-send").assertIsNotEnabled()
        val input = onNodeWithTag("chat-input")
        input.performClick().performTextInput("**A**")
        input.performKeyInput { withKeyDown(Key.ShiftLeft) { pressKey(Key.Enter) } }
        input.performTextInput("B")
        input.performKeyInput { pressKey(Key.Enter) }
        waitForIdle()
        val send = assertIs<ChatAction.Send>(actions.single())
        assertEquals("**A**\nB", send.content.text)
        assertEquals("", state.draft.text)
        input.performTextInput("C")
        input.performKeyInput { pressKey(Key.Enter) }
        onNodeWithTag("chat-stop").performTouchInput { click() }
        onNodeWithTag("chat-stop").assertIsNotEnabled()
        assertEquals(listOf<ChatAction>(send, ChatAction.Stop(send.turn.attempt)), actions)
        runOnIdle { state.receive(send.turn.attempt, 1, AgentMessage(send.turn.replyId, status = ReplyStatus.Stopped)) }
        onNodeWithTag("chat-send").assertIsEnabled()
        assertEquals("C", state.draft.text)
    }

    @Test fun keyboardCompletionPrecedesSending() = runDesktopComposeUiTest(520, 440) {
        val state = AgentChatState("people")
        val source = CompletionSource(setOf('@')) {
            listOf("Ada", "Alex").map { CompletionItem(it, it, "Team", CompletionAction.Insert(it)) }
        }
        val actions = mutableListOf<ChatAction>()
        setContent {
            AuroraTheme(ThemeMode.AuroraLight) {
                AuroraPromptComposer(state, { actions += it }, services = ChatServices(completions = listOf(source)))
            }
        }
        val input = onNodeWithTag("chat-input")
        input.performClick().performTextInput("@a")
        mainClock.advanceTimeBy(420)
        onNodeWithTag("suggestion-Ada").assertIsDisplayed()
        input.performKeyInput { pressKey(Key.DirectionDown); pressKey(Key.Enter) }
        onNodeWithTag("chat-suggestions").assertDoesNotExist()
        input.assertIsFocused()
        assertEquals("Alex ", state.draft.text)
        assertTrue(actions.isEmpty())
        input.performKeyInput { pressKey(Key.Tab) }
        onNodeWithTag("chat-send").assertIsFocused()
        onNodeWithTag("chat-send").performKeyInput { withKeyDown(Key.ShiftLeft) { pressKey(Key.Tab) } }
        input.assertIsFocused()
        assertEquals("Alex ", state.draft.text)
    }

    @Test fun reviewBeforeAttachingAndRemoveFromDraft() = runDesktopComposeUiTest(760, 660) {
        val state = AgentChatState("files")
        val file = ChatFile("log", "run.log", "text/plain", "OK".encodeToByteArray())
        val services = ChatServices(files = ChatFileAccess(pick = { listOf(file) }))
        setContent { AuroraTheme(ThemeMode.AuroraLight) { AuroraPromptComposer(state, {}, services = services) } }
        onNodeWithTag("chat-attach").performClick()
        onNodeWithTag("file-name").performTextReplacement("../run.log")
        onNodeWithTag("file-confirm").assertIsNotEnabled()
        assertTrue(state.draft.files.isEmpty())
        onNodeWithTag("file-name").performTextReplacement("out.log")
        onNodeWithTag("file-confirm").performClick()
        onNodeWithTag("chat-send").assertIsEnabled()
        assertEquals("out.log", state.draft.files.single().name)
        onNodeWithTag("remove-log").performClick()
        onNodeWithTag("chat-send").assertIsNotEnabled()
        assertTrue(state.draft.files.isEmpty())
    }

    @Test fun escapeAfterEquivalentQueryAndDisabledAttachmentKeepTheDraft() = runDesktopComposeUiTest(460, 460) {
        val state = AgentChatState("people")
        val source = CompletionSource(setOf('@')) {
            listOf(
                CompletionItem("file", "File", "Files", CompletionAction.Attach(ChatFile("f", "a.txt", "text/plain"))),
                CompletionItem("person", "Аня", "People", CompletionAction.Insert("Аня")),
            )
        }
        setContent {
            AuroraTheme(ThemeMode.AuroraDark) {
                AuroraPromptComposer(state, { fail("Unexpected action: $it") }, services = ChatServices(listOf(source)))
            }
        }
        val input = onNodeWithTag("chat-input")
        input.performClick().performTextInput("A @а")
        mainClock.advanceTimeBy(420)
        onNodeWithTag("suggestion-file").assertIsSelected()
        runOnIdle { state.editDraft(ChatDraft("B @а")) }
        mainClock.advanceTimeBy(420)
        input.performKeyInput { pressKey(Key.Escape) }
        onNodeWithTag("chat-suggestions").assertDoesNotExist()
        assertEquals("B @а", state.draft.text)
        runOnIdle { state.capabilities(ChatCapabilities(attachments = false)) }
        input.performKeyInput { pressKey(Key.DirectionLeft) }
        mainClock.advanceTimeBy(420)
        onNodeWithTag("suggestion-file").assertDoesNotExist()
        onNodeWithTag("suggestion-person").assertIsSelected()
        input.performKeyInput { pressKey(Key.NumPadEnter) }
        assertEquals("B Аня ", state.draft.text)
        assertEquals(TextRange(6), state.draft.selection)
        assertTrue(state.draft.files.isEmpty())
    }

    @Test fun switchingChatCancelsThePendingQueryAndReleasesEnter() = runDesktopComposeUiTest(520, 480) {
        val first = AgentChatState("first")
        val second = AgentChatState("second")
        var state by mutableStateOf(first)
        val started = mutableListOf<String>()
        val cancelled = mutableListOf<String>()
        val services = ChatServices(listOf(CompletionSource(setOf('@')) { query ->
            started += query.term
            try { awaitCancellation() } finally { cancelled += query.term }
        }))
        val actions = mutableListOf<ChatAction>()
        setContent {
            AuroraTheme(ThemeMode.AuroraLight) {
                AuroraPromptComposer(state, { actions += it }, services = services)
            }
        }
        val input = onNodeWithTag("chat-input")
        input.performClick().performTextInput("@字")
        mainClock.advanceTimeBy(320)
        input.performKeyInput { pressKey(Key.Enter) }
        assertTrue(actions.isEmpty())
        input.performTextInput("β")
        mainClock.advanceTimeBy(320)
        runOnIdle { state = second }
        onNodeWithTag("chat-suggestions").assertDoesNotExist()
        assertEquals(listOf("字", "字β"), started)
        assertEquals(started, cancelled)
        assertEquals("@字β", first.draft.text)
        input.performClick().performTextInput("**Ready**")
        input.performKeyInput { pressKey(Key.Enter) }
        assertEquals("**Ready**", assertIs<ChatAction.Send>(actions.single()).content.text)
    }
}
