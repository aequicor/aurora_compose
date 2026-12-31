@file:OptIn(androidx.compose.ui.test.ExperimentalTestApi::class)

package ru.aequicor.chat

import androidx.compose.runtime.*
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.SemanticsProperties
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
import ru.aequicor.uikit.tokens.AuroraStrings as S

class PromptComposerTest {
    @Test fun attachmentActionsStaySeparateAndStationaryDuringImport() = runDesktopComposeUiTest(320, 640) {
        val file = ChatFile("note", "report.md", "text/markdown", "contents".encodeToByteArray())
        val sent = AgentMessage("source", "Done", files = listOf(file))
        val state = AgentChatState(ChatSnapshot("files", listOf(sent), ChatDraft("keep", files = listOf(file))))
        var importing by mutableStateOf(false)
        setContent {
            AuroraTheme(ThemeMode.AuroraLight) {
                AuroraAgentChat(
                    state, {}, Modifier.fillMaxSize(),
                    slots = ChatSlots(showDraftFileActions = true, attachmentImporting = importing),
                )
            }
        }
        val preview = onNodeWithTag("draft-file-note")
        val menu = onNodeWithTag("draft-menu-note")
        val remove = onNodeWithTag("remove-draft-file-note")
        val controls = listOf(preview, menu, remove)
        val positions = controls.map { it.assertIsDisplayed().assertIsEnabled().fetchSemanticsNode().boundsInRoot }
        assertTrue(positions.zipWithNext().all { (first, second) -> first.right <= second.left })
        menu.performClick()
        onNodeWithText(S.ChatEditFile.ru).assertIsDisplayed()
        onNodeWithTag("chat-dialog").assertDoesNotExist()
        onNodeWithText(S.ChatEditFile.ru).performKeyInput { pressKey(Key.Escape) }
        runOnIdle { importing = true }
        val disabled = controls.map { it.assertIsNotEnabled().fetchSemanticsNode().boundsInRoot }
        assertEquals(positions, disabled)
        remove.performTouchInput { click() }
        assertEquals(listOf(file), state.draft.files)
        runOnIdle { importing = false }
        remove.assertIsEnabled().performTouchInput { click() }
        preview.assertDoesNotExist()
        onNodeWithTag("open-file-note").assertIsDisplayed()
        onNodeWithTag("chat-dialog").assertDoesNotExist()
        assertEquals("keep", state.draft.text)
        assertTrue(state.draft.files.isEmpty())
        assertEquals(listOf(file), state.snapshot.messages.single().files)
    }

    @Test fun formattingFollowsSelectionWithoutChangingTheDraftOnDismiss() = runDesktopComposeUiTest(480, 480) {
        val state = AgentChatState(ChatSnapshot("format", draft = ChatDraft("one two\nthree")))
        setContent {
            AuroraTheme(ThemeMode.AuroraLight) {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.BottomCenter) {
                    AuroraPromptComposer(state, {})
                }
            }
        }
        val field = onNodeWithTag("chat-input")
        val trigger = onNodeWithTag("chat-format")
        val menu = onNodeWithTag("chat-action-menu")
        field.performClick()
        trigger.assertDoesNotExist()
        field.performTextInputSelection(TextRange(4, 7))
        trigger.assertIsDisplayed().performMouseInput { click() }
        menu.assertIsDisplayed()
        onNodeWithText(S.ChatBold.ru).performClick()
        field.assertIsFocused()
        assertEquals("one **two**\nthree", state.draft.text)
        assertEquals(TextRange(6, 9), state.draft.selection)
        field.performTextInputSelection(TextRange(17, 12))
        val before = state.draft
        field.performKeyInput { withKeyDown(Key.ShiftLeft) { pressKey(Key.F10) } }
        menu.assertIsDisplayed().performKeyInput { pressKey(Key.Escape) }
        menu.assertDoesNotExist()
        field.assertIsFocused()
        assertEquals(before, state.draft)
        field.performTextInputSelection(TextRange(12))
        trigger.assertDoesNotExist()
    }

    @Test fun bottomAlignedControlsAndNoActivityLine() = runDesktopComposeUiTest(320, 400) {
        val state = AgentChatState("prompt")
        val access = ChatFileAccess(pick = { emptyList() })
        setContent {
            AuroraTheme(ThemeMode.AuroraLight) {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.BottomCenter) {
                    AuroraPromptComposer(state, {}, services = ChatServices(files = access))
                }
            }
        }
        fun measure(action: String): Float {
            mainClock.advanceTimeBy(700)
            val bounds = onNodeWithTag("prompt-field").fetchSemanticsNode().boundsInRoot
            for (tag in listOf("chat-attach", action)) {
                val button = onNodeWithTag(tag).fetchSemanticsNode().boundsInRoot
                assertEquals(bounds.bottom, button.bottom)
                assertEquals(32f, button.height)
            }
            val island = onNodeWithTag("chat-composer").fetchSemanticsNode().boundsInRoot
            assertEquals(400f, island.bottom)
            assertEquals(island.bottom - 9f, bounds.bottom)
            return island.height
        }
        assertEquals(50f, measure("chat-send"))
        val input = onNodeWithTag("chat-input")
        input.performClick().performTextInput("Aurora ".repeat(12))
        val wrapped = measure("chat-send")
        assertTrue(wrapped > 50f)
        input.performTextReplacement("line\n".repeat(30))
        assertEquals(278f, measure("chat-send"))
        input.performTextReplacement("line\n".repeat(50))
        assertEquals(278f, measure("chat-send"))
        onNodeWithTag("chat-send").performClick()
        assertEquals(50f, measure("chat-stop"))
        runOnIdle { state.delivery(requireNotNull(state.snapshot.turn).attempt) }
        assertEquals(50f, measure("chat-stop"))
        onNodeWithText(S.ChatWorking.ru).assertDoesNotExist()
        onNodeWithTag("chat-stop").assert(SemanticsMatcher.keyIsDefined(SemanticsProperties.StateDescription))
        onNodeWithTag("chat-stop").performClick().assertIsNotEnabled()
        assertEquals(50f, measure("chat-stop"))
        runOnIdle { state.stopFailed(requireNotNull(state.snapshot.turn).attempt, "Retry stop") }
        onNodeWithText("Retry stop").assertIsDisplayed()
        onNodeWithTag("chat-stop").assertIsEnabled()
    }

    @Test fun capabilitiesHideBothPickerAndFilesWithoutLosingDraft() = runDesktopComposeUiTest(360, 480) {
        val state = AgentChatState("caps")
        state.attach(ChatFile("log", "log.txt", "text/plain", progress = .4f))
        val services = ChatServices(files = ChatFileAccess(pick = { emptyList() }, paste = { emptyList() }))
        setContent { AuroraTheme(ThemeMode.AuroraDark) { AuroraPromptComposer(state, {}, services = services) } }
        onNodeWithTag("draft-file-log").assertIsDisplayed()
        onNodeWithTag("chat-attach").assertIsDisplayed()
        onNodeWithTag("chat-send").assertIsNotEnabled()
        runOnIdle { state.capabilities(ChatCapabilities(attachments = false)) }
        onNodeWithTag("chat-attach").assertDoesNotExist()
        onNodeWithTag("draft-file-log").assertDoesNotExist()
        runOnIdle { state.capabilities(ChatCapabilities()) }
        onNodeWithTag("draft-file-log").assertIsDisplayed()
        assertEquals("log", state.draft.files.single().id)
    }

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
        onNodeWithTag("remove-log").assertDoesNotExist()
        onNodeWithTag("draft-file-log").performClick()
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
