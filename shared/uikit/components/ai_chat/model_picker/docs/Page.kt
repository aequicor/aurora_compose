package ru.aequicor.uikit.pages.ai_chat.model_picker

import androidx.compose.foundation.layout.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import ru.aequicor.uikit.components.ai_chat.*
import ru.aequicor.uikit.chat.*
import ru.aequicor.uikit.gallery.*
import ru.aequicor.uikit.gallery.motion.rememberExampleValue
import ru.aequicor.uikit.pages.motion.aiChatModelPickerMotion
import ru.aequicor.uikit.tokens.AuroraStrings as S

internal val page = Page(
    group = aiChat,
    section = aiChat.section,
    stage = Stage.Popup,
    addedAt = kotlin.time.Instant.parse("2026-12-31T06:25:31Z"),
    title = S.ModelPickerTitle,
    codeName = "AuroraModelPicker",
    description = S.ModelPickerDescription,
    searchAliases = S.ModelPickerKeywords,
    content = { ModelPickerPreview() },
    preview = { ModelChoiceExample() },
    includes = listOf("model-option"),
    related = listOf("agent-chat", "agent-request", "dropdown-menu"),
    spec = Specification(
        anatomy = S.ModelPickerAnatomy,
        variants = S.ModelPickerVariants,
        states = S.ModelPickerStates,
        behavior = S.ModelPickerBehavior,
        accessibility = S.ModelPickerAccessibility,
        keyboard = S.ModelPickerKeyboard,
        placement = S.ModelPickerPlacement,
        sizing = ComponentSizing(S.ModelPickerWidth, S.ModelPickerHeight, S.ModelPickerPadding),
        motion = aiChatModelPickerMotion,
        api = listOf(
            ApiParameter("settings: ChatSettings", S.ModelPickerApiSettings),
            ApiParameter("onApply: (ChatConfiguration) → Unit", S.ModelPickerApiApply),
            ApiParameter("onDismiss: () → Unit = {}", S.ModelPickerApiDismiss),
            ApiParameter("onRetryLoad: () → Unit = {}", S.ModelPickerApiRetry),
            ApiParameter("modifier: Modifier = Modifier", S.ApiModifier, inOverview = false),
            ApiParameter("idle: Boolean = true", S.ModelPickerApiIdle),
            ApiParameter("draft: ChatConfiguration? = null", S.ModelPickerApiDraft),
            ApiParameter("onDraftChange: (ChatConfiguration) → Unit = {}", S.ModelPickerApiDraftChange),
        ),
        tokens = listOf(Token.Primary, Token.Inset, Token.Error, Token.Large, Token.Text, Token.LabelText, Token.Padding, Token.Spring),
        requirements = listOf(
            WidgetRequirement("MDL-01", S.ChatModel, S.ModelPickerSelectionRule),
            WidgetRequirement("MDL-02", S.ChatApply, S.ModelPickerApplyRule),
            WidgetRequirement("MDL-03", S.ChatRetry, S.ModelPickerRetryRule),
        ),
        usage = listOf(
            UsageTopic(S.ChatModel, S.ModelPickerSelectionRule, UsageExamples.ModelChoiceExample),
            UsageTopic(S.ChatSettings, S.ModelPickerApplyRule, UsageExamples.ModelLevelChoiceExample),
        ),
    ),
)

private enum class PreviewState(val label: S) {
    Ready(S.ModelPickerReady), Loading(S.ChatLoading), Error(S.ModelPickerErrorState), Locked(S.ModelPickerLocked),
}

@Composable
private fun ModelPickerPreview() {
    var mode by rememberExampleValue("state", PreviewState.Ready)
    var fixedEngine by rememberExampleValue("fixedEngine", false)
    var fixedModel by rememberExampleValue("fixedModel", false)
    var fixedReasoning by rememberExampleValue("fixedReasoning", false)
    var localLabel by rememberExampleValue<String?>("engineLabel", null)
    val engineLabel = localLabel ?: S.ModelPickerDemoLocal.text
    val remoteLabel = S.ModelPickerDemoRemote.text
    val speed = S.ModelPickerDemoFast.text
    val detail = S.ModelPickerDemoDeep.text
    val reason = S.ModelPickerDemoNormal.text
    val advanced = S.ModelPickerDemoAdvanced.text
    val error = S.ModelPickerDemoError.text
    val engines = listOf(
        ChatEngine("local", engineLabel, listOf(
            ChatModel("fast", speed, listOf(reason, advanced)), ChatModel("deep", detail, listOf(reason, advanced)),
        )),
        ChatEngine("remote", remoteLabel, listOf(
            ChatModel("fast", speed, listOf(reason, advanced)), ChatModel("deep", detail, listOf(reason, advanced)),
        )),
    )
    fun ChatConfiguration.localized() = copy(reasoning = if (reasoning == "extended") advanced else reason)
    fun ChatConfiguration.encoded() = copy(reasoning = if (reasoning == advanced) "extended" else "normal")
    var appliedChoice by rememberExampleValue("applied", ChatConfiguration("local", "fast", "normal"))
    var draftChoice by rememberExampleValue<ChatConfiguration?>("draft", null)
    val applied = appliedChoice.localized()
    val draft = draftChoice?.localized() ?: applied
    val settings = ChatSettings(applied, engines, fixedEngine, fixedModel, fixedReasoning,
        loading = mode == PreviewState.Loading, error = error.takeIf { mode == PreviewState.Error })
    val idle = mode != PreviewState.Locked
    fun resetDraft() {
        draftChoice = null
    }
    StatePreview(mode, PreviewState.entries.map { it to it.label }, { mode = it; resetDraft() },
        properties = {
            PropertyText("engineLabel", engineLabel) { localLabel = it }
            PropertyToggle("fixedEngine", fixedEngine) { fixedEngine = it; resetDraft() }
            PropertyToggle("fixedModel", fixedModel) { fixedModel = it; resetDraft() }
            PropertyToggle("fixedReasoning", fixedReasoning) { fixedReasoning = it; resetDraft() }
        },
        code = {
            """var applied by remember { mutableStateOf(ChatConfiguration("${applied.engine}", "${applied.model}", ${applied.reasoning?.kotlinLiteral() ?: "null"})) }
var draft by remember {
    mutableStateOf(ChatConfiguration("${draft.engine}", "${draft.model}", ${draft.reasoning?.kotlinLiteral() ?: "null"}))
}
var loadError by remember { mutableStateOf<String?>(${settings.error?.kotlinLiteral() ?: "null"}) }
AuroraModelPicker(
    settings = ChatSettings(
        applied = applied,
        engines = listOf(
            ChatEngine("local", ${engineLabel.kotlinLiteral()}, listOf(
                ChatModel("fast", ${speed.kotlinLiteral()}, listOf(${reason.kotlinLiteral()}, ${advanced.kotlinLiteral()})),
                ChatModel("deep", ${detail.kotlinLiteral()}, listOf(${reason.kotlinLiteral()}, ${advanced.kotlinLiteral()})),
            )),
            ChatEngine("remote", ${remoteLabel.kotlinLiteral()}, listOf(
                ChatModel("fast", ${speed.kotlinLiteral()}, listOf(${reason.kotlinLiteral()}, ${advanced.kotlinLiteral()})),
                ChatModel("deep", ${detail.kotlinLiteral()}, listOf(${reason.kotlinLiteral()}, ${advanced.kotlinLiteral()})),
            )),
        ),
        fixedEngine = $fixedEngine,
        fixedModel = $fixedModel,
        fixedReasoning = $fixedReasoning,
        loading = ${settings.loading},
        error = loadError,
    ),
    onApply = { applied = it },
    onDismiss = { draft = applied },
    onRetryLoad = { loadError = null },
    idle = $idle,
    draft = draft,
    onDraftChange = { draft = it },
)"""
        },
    ) {
        Box(Modifier.widthIn(max = 512.dp).fillMaxWidth().heightIn(min = 236.dp),
            contentAlignment = androidx.compose.ui.Alignment.TopCenter) {
            AuroraModelPicker(
                settings = settings,
                onApply = { appliedChoice = it.encoded() },
                onDismiss = { draftChoice = null },
                onRetryLoad = { mode = PreviewState.Ready },
                idle = idle,
                draft = draft,
                onDraftChange = { draftChoice = it.encoded() },
            )
        }
    }
}
