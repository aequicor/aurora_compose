package ru.aequicor.uikit.pages.ai_chat.prompt_composer

import ru.aequicor.uikit.components.ai_chat.*
import ru.aequicor.uikit.gallery.*
import androidx.compose.foundation.layout.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import ru.aequicor.uikit.chat.*
import ru.aequicor.uikit.gallery.motion.LocalExampleRevision
import ru.aequicor.uikit.gallery.motion.rememberExampleValue
import ru.aequicor.uikit.tokens.AuroraStrings as S

import ru.aequicor.uikit.pages.motion.aiChatPromptMotion

internal val page = Page(
    addedAt = kotlin.time.Instant.parse("2026-12-31T06:25:24.172372Z"),
    section = aiChat.section,
    group = aiChat,
    title = S.PromptComposerTitle,
    codeName = "AuroraPromptComposer",
    description = S.PromptComposerDescription,
    searchAliases = S.PromptComposerKeywords,
    content = { Example() },
    includes = listOf("chat-reference", "chat-attachment", "chat-suggestions"),
    related = listOf("agent-chat", "plain-text-area"),
    preview = {
        Box(Modifier.widthIn(max = 304.dp).fillMaxWidth().height(136.dp), contentAlignment = androidx.compose.ui.Alignment.Center) {
            PromptSendExample()
        }
    },
    spec = Specification(
        anatomy = S.PromptComposerAnatomy,
        variants = S.PromptComposerVariants,
        states = S.PromptComposerStates,
        sizing = ComponentSizing(
            width = S.PromptComposerLayoutWidth,
            height = S.PromptComposerLayoutHeight,
            padding = S.PromptComposerLayoutPadding,
        ),
        behavior = S.PromptComposerBehavior,
        motion = aiChatPromptMotion,
        accessibility = S.PromptComposerAccessibility,
        keyboard = S.PromptComposerKeyboard,
        placement = S.PromptComposerPlacement,
        input = S.PromptComposerInput,
        usage = listOf(
            UsageTopic(S.PromptSendTitle, S.PromptSendGuide, UsageExamples.PromptSendExample),
            UsageTopic(S.PromptCompletionTitle, S.PromptCompletionGuide, UsageExamples.PromptCompletionExample),
            UsageTopic(S.PromptFilesTitle, S.PromptFilesGuide, UsageExamples.PromptFilesExample),
        ),
        requirements = listOf(
            WidgetRequirement("PRM-01", S.PromptComposerRule1, S.PromptComposerBehavior),
            WidgetRequirement("PRM-02", S.PromptComposerRule2, S.PromptComposerKeyboard),
            WidgetRequirement("PRM-03", S.PromptComposerRule3, S.PromptComposerLayoutHeight),
            WidgetRequirement("PRM-04", S.PromptComposerRule4, S.PromptComposerAccessibility),
        ),
        api = listOf(
            ApiParameter("state: AgentChatState", S.PromptComposerApiState),
            ApiParameter("onAction: (ChatAction) → Unit", S.PromptComposerApiOnAction),
            ApiParameter("modifier: Modifier = Modifier", S.ApiModifier, inOverview = false),
            ApiParameter("services: ChatServices = ChatServices()", S.PromptComposerApiServices),
        ),
        tokens = listOf(Token.Primary, Token.Surface, Token.Body, Token.Caption, Token.Error,
            Token.Gap, Token.Padding, Token.Fast, Token.Spring),
    ),
)

private enum class Scenario(val label: S) {
    Draft(S.Filled), Empty(S.Empty), Working(S.ChatDemoPending),
}

@Composable
private fun Example() {
    val sample = S.ChatDemoInput.text
    val initial = remember(LocalExampleRevision.current) { AgentChatState(ChatSnapshot("demo", draft = ChatDraft(sample))) }
    var state by rememberExampleValue("state", initial)
    var lastSample by rememberExampleValue("sample", sample)
    LaunchedEffect(sample) {
        if (state.draft.text == lastSample && lastSample != sample) {
            state.editDraft(ChatDraft(sample), record = false)
        }
        lastSample = sample
    }
    val draft = state.draft
    val active = state.snapshot.turn != null
    val stop = state.snapshot.capabilities.stop
    val mode = when {
        active -> Scenario.Working
        draft.text.isEmpty() -> Scenario.Empty
        else -> Scenario.Draft
    }
    StatePreview(
        mode, Scenario.entries.map { it to it.label }, { selected ->
            state = AgentChatState(ChatSnapshot("demo",
                draft = ChatDraft(if (selected == Scenario.Draft) sample else ""),
                turn = if (selected == Scenario.Working) ChatTurn(ChatAttempt("demo", 1), null, "reply") else null,
                capabilities = state.snapshot.capabilities,
            ))
        },
        properties = {
            PropertyText("text", draft.text) { state.editDraft(ChatDraft(it.replace(QuoteMarker, '\uFFFD'))) }
            PropertyToggle("stop", stop) { state.capabilities(state.snapshot.capabilities.copy(stop = it)) }
        },
        code = {
            val turn = if (active) """ChatTurn(ChatAttempt("demo", 1), null, "reply")""" else "null"
            """val state = remember {
    AgentChatState(ChatSnapshot("demo",
        draft = ChatDraft(${draft.text.kotlinLiteral()}),
        turn = $turn,
        capabilities = ChatCapabilities(stop = $stop),
    ))
}
AuroraPromptComposer(state, { action ->
    when (action) {
        is ChatAction.Send -> state.delivery(action.turn.attempt)
        is ChatAction.Stop -> {
            val reply = requireNotNull(state.snapshot.turn).replyId
            state.receive(action.attempt, 1, AgentMessage(reply, status = ReplyStatus.Stopped))
        }
        else -> Unit
    }
})"""
        },
    ) {
        Box(Modifier.widthIn(max = 560.dp).fillMaxWidth().heightIn(min = 132.dp, max = 280.dp),
            contentAlignment = androidx.compose.ui.Alignment.Center) {
            AuroraPromptComposer(state, { action ->
                when (action) {
                    is ChatAction.Send -> state.delivery(action.turn.attempt)
                    is ChatAction.Stop -> {
                        val reply = requireNotNull(state.snapshot.turn).replyId
                        state.receive(action.attempt, 1, AgentMessage(reply, status = ReplyStatus.Stopped))
                    }
                    else -> Unit
                }
            })
        }
    }
}
