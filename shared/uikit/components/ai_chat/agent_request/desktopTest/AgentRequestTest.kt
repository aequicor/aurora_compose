@file:OptIn(androidx.compose.ui.test.ExperimentalTestApi::class)

package ru.aequicor.chat

import androidx.compose.runtime.*
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.test.*
import androidx.compose.ui.test.v2.runDesktopComposeUiTest
import kotlin.test.*
import ru.aequicor.uikit.components.ai_chat.*
import ru.aequicor.uikit.chat.*
import ru.aequicor.uikit.theme.AuroraTheme
import ru.aequicor.uikit.theme.ThemeMode
import ru.aequicor.uikit.tokens.AuroraStrings as S

class AgentRequestTest {
    @Test
    fun escapeStopsOnlyAnActiveTurnAndNeverGrantsPermission() = runDesktopComposeUiTest(320, 640) {
        val state = AgentChatState("escape")
        state.editDraft(ChatDraft("Start"))
        val sent = assertNotNull(state.send())
        state.delivery(sent.turn.attempt)
        val question = AgentRequest(RequestKey("agent", "q"), listOf(ChatQuestion("q", "Details?")))
        state.enqueue(question)
        state.enqueue(AgentRequest(RequestKey("agent", "p"), permission = PermissionDetails(
            "Read?", decisions = linkedMapOf("allow" to "Allow", "deny" to "Deny"),
        )))
        val actions = mutableListOf<ChatAction>()
        setContent { AuroraTheme(ThemeMode.AuroraLight) { AuroraAgentChat(state, { actions += it }) } }
        onNodeWithTag("question-answer").requestFocus().performTextInput("Draft")
        onNodeWithTag("question-answer").performKeyInput { pressKey(Key.Escape) }
        runOnIdle {
            assertTrue(actions.isEmpty())
            assertEquals("Draft", state.requests.answer(state.requests.current!!.key).text)
            state.closeRequest(question.key)
        }
        onNodeWithTag("decision-allow").requestFocus().performKeyInput { pressKey(Key.Tab) }
        onNodeWithTag("decision-deny").assertIsFocused().performKeyInput {
            withKeyDown(Key.ShiftLeft) { pressKey(Key.Tab) }
        }
        onNodeWithTag("decision-allow").assertIsFocused().performKeyInput { pressKey(Key.Escape) }
        runOnIdle {
            assertIs<ChatAction.Stop>(actions.single())
            assertTrue(state.requests.answers.isEmpty())
        }
    }

    @Test
    fun changingPermissionDuringPressCancelsActivation() = runDesktopComposeUiTest(320, 480) {
        val permission = PermissionDetails("Read?", decisions = mapOf("allow" to "Allow"))
        var request by mutableStateOf(AgentRequest(RequestKey("agent", "a"), permission = permission))
        val events = mutableListOf<AgentRequestInteraction>()
        setContent {
            AuroraTheme(ThemeMode.AuroraDark) {
                AuroraAgentRequest(RequestQueue(listOf(request)), { events += it })
            }
        }
        val target = onNodeWithTag("decision-allow")
        target.performTouchInput { down(center) }
        runOnIdle { request = request.copy(key = RequestKey("agent", "b")) }
        target.performTouchInput { up() }
        runOnIdle { assertTrue(events.isEmpty()) }
        target.requestFocus().performKeyInput { pressKey(Key.Spacebar) }
        runOnIdle { assertEquals(AgentRequestInteraction.Submit("allow"), events.single()) }
    }

    @Test
    fun longOptionsWrapAndRemainAvailableByTouchAndKeyboard() = runDesktopComposeUiTest(320, 360) {
        val longLabel = "Include a detailed explanation of every change and every test result"
        val request = AgentRequest(RequestKey("agent", "options"), listOf(
            ChatQuestion("q", "Details?", listOf(longLabel, "Brief"), multiple = true),
        ))
        val events = mutableListOf<AgentRequestInteraction>()
        setContent {
            AuroraTheme(ThemeMode.AuroraLight) {
                AuroraAgentRequest(RequestQueue(listOf(request)), { events += it })
            }
        }
        val long = onNodeWithTag("answer-option-0")
        val brief = onNodeWithTag("answer-option-1")
        long.assertTextEquals(longLabel).performTouchInput { click() }
        brief.requestFocus().performKeyInput { pressKey(Key.Enter) }
        assertTrue(long.fetchSemanticsNode().boundsInRoot.height > brief.fetchSemanticsNode().boundsInRoot.height)
        runOnIdle {
            val key = AnswerKey(request.key, "q")
            assertEquals(listOf<AgentRequestInteraction>(
                AgentRequestInteraction.Choose(key, longLabel), AgentRequestInteraction.Choose(key, "Brief"),
            ), events)
        }
    }

    @Test
    fun requiredAnswerReturnsToMissingStepAndTextSurvivesNavigation() = runDesktopComposeUiTest(320, 640) {
        val state = AgentChatState("question")
        val request = AgentRequest(RequestKey("agent", "1"), listOf(
            ChatQuestion("folder", "Which folder?"),
            ChatQuestion("format", "Which format?", listOf("Short", "Detailed"), required = false),
        ))
        state.enqueue(request)
        val events = mutableListOf<ChatAction.Submit>()
        setContent {
            AuroraTheme(ThemeMode.AuroraLight) {
                AuroraAgentRequest(state.requests, {
                    when (it) {
                        is AgentRequestInteraction.Edit -> state.answer(it.key, it.text)
                        is AgentRequestInteraction.Navigate -> state.goTo(it.step)
                        is AgentRequestInteraction.Choose -> state.choose(it.key, it.option)
                        is AgentRequestInteraction.Skip -> state.skip(it.key)
                        is AgentRequestInteraction.Submit -> state.submit(it.decision)?.let(events::add)
                        is AgentRequestInteraction.CheckOutcome -> error("Unexpected status check")
                    }
                })
            }
        }

        onNodeWithTag("question-next").performClick()
        onNodeWithTag("question-skip").performClick()
        onNodeWithTag("question-submit").performClick()
        onNodeWithText(S.ChatRequired.ru).assertIsDisplayed()
        runOnIdle { assertTrue(events.isEmpty()) }

        onNodeWithTag("question-answer").performTextInput("reports")
        onNodeWithTag("question-next").performClick()
        onNodeWithTag("answer-option-1").performClick().assertIsSelected()
        onNodeWithTag("question-back").performClick()
        onNodeWithTag("question-answer").assertTextContains("reports")
        onNodeWithTag("question-next").performClick()
        onNodeWithTag("answer-option-1").assertIsSelected()
        onNodeWithTag("question-submit").performClick().assertIsNotEnabled()
        runOnIdle {
            val sent = events.single().answers
            assertEquals("reports", sent[0].text)
            assertEquals(setOf("Detailed"), sent[1].choices)
        }
    }

    @Test
    fun permissionUsesDecisionIdAndUnknownOutcomeCanOnlyBeChecked() = runDesktopComposeUiTest(320, 540) {
        val request = AgentRequest(
            RequestKey("agent", "permission"),
            permission = PermissionDetails("Read notes?", target = "notes.md",
                decisions = linkedMapOf("allow_once" to "Allow once", "deny" to "Reject")),
        )
        val later = AgentRequest(RequestKey("agent", "next"), listOf(ChatQuestion("q", "Which folder?")))
        val key = AnswerKey(request.key, "")
        var queue by mutableStateOf(RequestQueue(pending = listOf(request, later)))
        var enabled by mutableStateOf(true)
        val interactions = mutableListOf<AgentRequestInteraction>()
        setContent {
            AuroraTheme(ThemeMode.AuroraDark) {
                AuroraAgentRequest(queue, { interactions += it }, enabled = enabled)
            }
        }

        onNodeWithText("Which folder?").assertDoesNotExist()
        onNodeWithTag("question-answer").assertDoesNotExist()
        onNodeWithTag("decision-deny").performClick()
        runOnIdle {
            assertEquals(listOf<AgentRequestInteraction>(AgentRequestInteraction.Submit("deny")), interactions)
            queue = queue.copy(answers = mapOf(key to AnswerDraft(outcome = RequestOutcome.Unknown)))
            enabled = false
        }
        onNodeWithTag("check-answer").assertDoesNotExist()
        onNodeWithText(S.ChatUnknown.ru).assertIsDisplayed()
        runOnIdle { enabled = true }
        onNodeWithTag("decision-allow_once").assertIsNotEnabled()
        onNodeWithTag("decision-deny").assertIsNotEnabled()
        onNodeWithTag("check-answer").performClick()
        runOnIdle {
            assertEquals(AgentRequestInteraction.CheckOutcome(key), interactions.last())
            assertEquals(2, interactions.size)
            queue = queue.copy(awaitingConfirmation = setOf(request.key))
        }
        onNodeWithText(S.ChatChecking.ru).assertIsDisplayed()
        onNodeWithTag("check-answer").assertDoesNotExist()
        onNodeWithTag("decision-deny").assertIsNotEnabled()
        runOnIdle {
            queue = queue.copy(awaitingConfirmation = emptySet(),
                answers = mapOf(key to AnswerDraft(outcome = RequestOutcome.Rejected, retryAllowed = true)))
        }
        onNodeWithTag("decision-allow_once").performClick()
        runOnIdle { assertEquals(AgentRequestInteraction.Submit("allow_once"), interactions.last()) }
    }
}
