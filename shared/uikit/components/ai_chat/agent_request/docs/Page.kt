package ru.aequicor.uikit.pages.ai_chat.agent_request

import androidx.compose.foundation.layout.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import ru.aequicor.uikit.components.ai_chat.*
import ru.aequicor.uikit.chat.*
import ru.aequicor.uikit.gallery.*
import ru.aequicor.uikit.gallery.motion.rememberExampleValue
import ru.aequicor.uikit.tokens.AuroraStrings as S

import ru.aequicor.uikit.pages.motion.aiChatRequestMotion

internal val page = Page(
    group = aiChat,
    section = aiChat.section,
    stage = Stage.Chat,
    addedAt = kotlin.time.Instant.parse("2026-12-31T06:25:30Z"),
    title = S.AgentRequestTitle,
    codeName = "AuroraAgentRequest",
    description = S.AgentRequestDescription,
    searchAliases = S.AgentRequestKeywords,
    content = { AgentRequestPreview() },
    preview = { AgentQuestionExample() },
    includes = listOf("request-option"),
    related = listOf("agent-chat", "model-picker"),
    spec = Specification(
        anatomy = S.AgentRequestAnatomy,
        variants = S.AgentRequestVariants,
        states = S.AgentRequestStates,
        behavior = S.AgentRequestBehavior,
        motion = aiChatRequestMotion,
        accessibility = S.AgentRequestAccessibility,
        input = S.AgentRequestInput,
        keyboard = S.AgentRequestKeyboard,
        sizing = ComponentSizing(S.AgentRequestWidth, S.AgentRequestHeight, S.AgentRequestPadding),
        api = listOf(
            ApiParameter("queue: RequestQueue", S.AgentRequestApiQueue),
            ApiParameter("onInteraction: (AgentRequestInteraction) → Unit", S.AgentRequestApiInteraction),
            ApiParameter("modifier: Modifier = Modifier", S.ApiModifier, inOverview = false),
            ApiParameter("enabled: Boolean = true", S.AgentRequestApiEnabled),
            ApiParameter("subagentTitle: String? = null", S.AgentRequestApiSubagent),
        ),
        parts = listOf(
            ApiOverload("AgentRequestInteraction.Navigate", listOf(ApiParameter("step: Int", S.AgentRequestApiStep))),
            ApiOverload("AgentRequestInteraction.Choose", listOf(
                ApiParameter("key: AnswerKey", S.AgentRequestApiKey),
                ApiParameter("option: String", S.AgentRequestApiOption),
            )),
            ApiOverload("AgentRequestInteraction.Edit", listOf(
                ApiParameter("key: AnswerKey", S.AgentRequestApiKey),
                ApiParameter("text: String", S.AgentRequestApiText),
            )),
            ApiOverload("AgentRequestInteraction.Skip", listOf(ApiParameter("key: AnswerKey", S.AgentRequestApiKey))),
            ApiOverload("AgentRequestInteraction.Submit", listOf(ApiParameter("decision: String? = null", S.AgentRequestApiDecision))),
            ApiOverload("AgentRequestInteraction.CheckOutcome", listOf(ApiParameter("key: AnswerKey", S.AgentRequestApiKey))),
        ),
        tokens = listOf(Token.Primary, Token.Inset, Token.Border, Token.Error, Token.Large, Token.Body, Token.LabelText, Token.Gap, Token.Spring),
        requirements = listOf(
            WidgetRequirement("REQ-01", S.ChatQuestion, S.AgentRequestQuestionRule),
            WidgetRequirement("REQ-02", S.ChatPermission, S.AgentRequestPermissionRule),
            WidgetRequirement("REQ-03", S.ChatUnknown, S.AgentRequestReceiptRule),
        ),
        usage = listOf(
            UsageTopic(S.ChatQuestion, S.AgentRequestQuestionRule, UsageExamples.AgentQuestionExample),
            UsageTopic(S.ChatPermission, S.AgentRequestPermissionRule, UsageExamples.AgentPermissionExample),
        ),
    ),
)

private enum class PreviewState(val label: S) {
    Question(S.ChatQuestion),
    Permission(S.ChatPermission),
    Sending(S.ChatSending),
    Unknown(S.AgentRequestStateUnknown),
    Retry(S.ChatRetry),
    Restoring(S.AgentRequestStateRestoring),
}

@Composable
private fun AgentRequestPreview() {
    var mode by rememberExampleValue("state", PreviewState.Question)
    var enabled by rememberExampleValue("enabled", true)
    var editedPrompt by rememberExampleValue<String?>("prompt", null)
    var editedContext by rememberExampleValue<String?>("context", null)
    var editedPermission by rememberExampleValue<String?>("permission", null)
    var changedQueue by rememberExampleValue<RequestQueue?>("queue", null)
    val prompt = editedPrompt ?: S.AgentRequestDemoPrompt.text
    val permission = editedPermission ?: S.AgentRequestDemoPermission.text
    val brief = S.AgentRequestDemoBrief.text
    val detail = S.AgentRequestDemoDetail.text
    val context = editedContext ?: S.AgentRequestDemoContext.text
    val allow = S.AgentRequestDemoAllow.text
    val deny = S.AgentRequestDemoDeny.text
    val requestKey = RequestKey("demo", "request")
    val request = if (mode == PreviewState.Permission) AgentRequest(requestKey, permission = PermissionDetails(
        permission, target = "notes.md", decisions = linkedMapOf("allow" to allow, "deny" to deny),
    )) else AgentRequest(requestKey, listOf(
        ChatQuestion("format", prompt, listOf(brief, detail)),
        ChatQuestion("notes", context, required = false),
    ))
    val outcome = when (mode) {
        PreviewState.Sending -> RequestOutcome.Sending
        PreviewState.Unknown -> RequestOutcome.Unknown
        PreviewState.Retry -> RequestOutcome.Rejected
        else -> RequestOutcome.Editing
    }
    val restorable = mode == PreviewState.Restoring
    val key = AnswerKey(requestKey, "format")
    val error = S.ChatDenied.text
    val initial = RequestQueue(
        pending = listOf(request),
        answers = if (outcome == RequestOutcome.Editing) emptyMap() else mapOf(key to AnswerDraft(
            choices = setOf(brief), outcome = outcome, retryAllowed = outcome == RequestOutcome.Rejected,
            error = error.takeIf { outcome == RequestOutcome.Rejected },
        )),
        awaitingConfirmation = if (restorable) setOf(requestKey) else emptySet(),
        step = if (mode == PreviewState.Retry) 1 else 0,
    )
    val queue = changedQueue?.let { saved ->
        val previous = saved.pending.firstOrNull()
        if (previous == null) saved else saved.copy(
            pending = listOf(request),
            answers = saved.answers.mapValues { (key, draft) ->
                if (key.questionId != "format") draft else draft.copy(
                    choices = draft.choices.mapNotNull { value ->
                        val index = previous.questions.first().options.indexOf(value)
                        request.questions.first().options.getOrNull(index)
                    }.toSet(),
                )
            },
        )
    } ?: initial
    val editingNotes = queue.current?.question?.id == "notes"
    val editingPermission = mode == PreviewState.Permission
    StatePreview(mode, PreviewState.entries.map { it to it.label }, {
        mode = it
        changedQueue = null
    },
        properties = {
            PropertyText("prompt", if (editingPermission) permission else if (editingNotes) context else prompt) {
                when {
                    editingPermission -> editedPermission = it
                    editingNotes -> editedContext = it
                    else -> editedPrompt = it
                }
            }
            PropertyToggle("enabled", enabled) { enabled = it }
        },
        code = {
            val requestCode = if (request.permission != null)
                """AgentRequest(key, permission = PermissionDetails(
    ${permission.kotlinLiteral()}, target = "notes.md",
    decisions = linkedMapOf("allow" to ${allow.kotlinLiteral()}, "deny" to ${deny.kotlinLiteral()}),
))""" else """AgentRequest(key, listOf(
    ChatQuestion("format", ${prompt.kotlinLiteral()}, listOf(${brief.kotlinLiteral()}, ${detail.kotlinLiteral()})),
    ChatQuestion("notes", ${context.kotlinLiteral()}, required = false),
))"""
            val answersCode = if (queue.answers.isEmpty()) "emptyMap()" else queue.answers.entries.joinToString(
                separator = ",\n        ", prefix = "mapOf(\n        ", postfix = ",\n    )",
            ) { (answer, draft) ->
                val choices = draft.choices.joinToString { it.kotlinLiteral() }
                """AnswerKey(key, ${answer.questionId.kotlinLiteral()}) to AnswerDraft(
            choices = setOf($choices),
            text = ${draft.text.kotlinLiteral()},
            skipped = ${draft.skipped},
            outcome = RequestOutcome.${draft.outcome.name},
            error = ${draft.error?.kotlinLiteral() ?: "null"},
            retryAllowed = ${draft.retryAllowed},
        )"""
            }
            val pending = if (queue.pending.isEmpty()) "emptyList()" else "listOf(request)"
            val invalid = queue.invalid?.let { "AnswerKey(key, ${it.questionId.kotlinLiteral()})" } ?: "null"
            """val key = RequestKey("demo", "request")
val request = $requestCode
var queue by remember {
    mutableStateOf(RequestQueue(
        pending = $pending,
        answers = $answersCode,
        frozen = ${if (queue.frozen.isEmpty()) "emptyList()" else "listOf(key)"},
        step = ${queue.step},
        invalid = $invalid,
        resolved = ${if (queue.resolved.isEmpty()) "emptySet()" else "setOf(key)"},
        awaitingConfirmation = ${if (queue.waiting) "setOf(key)" else "emptySet()"},
    ))
}
AuroraAgentRequest(
    queue = queue,
    enabled = $enabled,
    onInteraction = { action ->
        val state = AgentChatState(ChatSnapshot("demo", requests = queue))
        when (action) {
            is AgentRequestInteraction.Navigate -> state.goTo(action.step)
            is AgentRequestInteraction.Choose -> state.choose(action.key, action.option)
            is AgentRequestInteraction.Edit -> state.answer(action.key, action.text)
            is AgentRequestInteraction.Skip -> state.skip(action.key)
            is AgentRequestInteraction.Submit -> state.submit(action.decision)?.let { submission ->
                state.receipt(submission.attempt, submission.answers.associate { it.key to AnswerResult(RequestOutcome.Accepted) })
            }
            is AgentRequestInteraction.CheckOutcome -> state.resolve(action.key, AnswerResult(RequestOutcome.Accepted))
        }
        queue = state.requests
    },
)"""
        },
    ) {
        Box(Modifier.widthIn(max = 460.dp).fillMaxWidth().heightIn(min = 220.dp)) {
            AuroraAgentRequest(queue, { interaction ->
                val state = AgentChatState(ChatSnapshot("demo", requests = queue))
                handlePreviewRequest(state, interaction)
                changedQueue = state.requests
            }, enabled = enabled)
        }
    }
}

private fun handlePreviewRequest(state: AgentChatState, interaction: AgentRequestInteraction) {
    when (interaction) {
        is AgentRequestInteraction.Navigate -> state.goTo(interaction.step)
        is AgentRequestInteraction.Choose -> state.choose(interaction.key, interaction.option)
        is AgentRequestInteraction.Edit -> state.answer(interaction.key, interaction.text)
        is AgentRequestInteraction.Skip -> state.skip(interaction.key)
        is AgentRequestInteraction.Submit -> state.submit(interaction.decision)?.let { action ->
            state.receipt(action.attempt, action.answers.associate { it.key to AnswerResult(RequestOutcome.Accepted) })
        }
        is AgentRequestInteraction.CheckOutcome -> state.resolve(interaction.key, AnswerResult(RequestOutcome.Accepted))
    }
}
