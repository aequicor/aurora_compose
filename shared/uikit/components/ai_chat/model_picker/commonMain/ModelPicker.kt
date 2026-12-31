package ru.aequicor.uikit.components.ai_chat

import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import ru.aequicor.uikit.chat.*
import ru.aequicor.uikit.i18n.ai_chat.AuroraStrings as S

/** Keep the confirmed parameters on the trigger while a separate draft moves
 * through the three menus. A successful [onApply] must update [ChatSettings.applied]. */
@Composable
fun AuroraModelPicker(
    settings: ChatSettings,
    onApply: (ChatConfiguration) -> Unit,
    onDismiss: () -> Unit = {},
    onRetryLoad: () -> Unit = {},
    modifier: Modifier = Modifier,
    idle: Boolean = true,
    draft: ChatConfiguration? = null,
    onDraftChange: (ChatConfiguration) -> Unit = {},
) {
    ModelWizard(settings, onApply, onDismiss, onRetryLoad, modifier, idle, draft, onDraftChange, solid = false)
}

internal enum class WizardStep(val label: S, val tag: String) {
    Engine(S.ChatEngine, "picker-engine"),
    Model(S.ChatModel, "picker-model"),
    Reasoning(S.ChatReasoning, "picker-reasoning"),
}

internal data class WizardOption(val id: String, val name: String, val provider: String? = null, val enabled: Boolean = true) {
    val label get() = provider?.let { "$it · $name" } ?: name
}

private fun ChatModel.supports(reasoning: String?): Boolean =
    if (reasoning == null) this.reasoning.isEmpty() else reasoning in this.reasoning

/** Choices form a path, so a fixed downstream value also constrains earlier steps. */
private fun ChatSettings.compatible(model: ChatModel): Boolean =
    (!fixedModel || model.id == applied.model) && (!fixedReasoning || model.supports(applied.reasoning))

internal fun ChatSettings.parameters(): Map<WizardStep, String> {
    val engine = engines.find { it.id == applied.engine }
    val model = engine?.models?.find { it.id == applied.model }
    return buildMap {
        if (!fixedEngine) put(WizardStep.Engine, engine?.label ?: applied.engine)
        if (!fixedModel) put(WizardStep.Model, model?.displayName ?: applied.model)
        if (!fixedReasoning && applied.reasoning != null) put(WizardStep.Reasoning, applied.reasoning)
    }
}

private val ChatModel.displayName get() = provider?.takeIf { it.isNotBlank() }?.let { "$it · $label" } ?: label

@Composable
internal fun ModelWizard(
    settings: ChatSettings,
    onApply: (ChatConfiguration) -> Unit,
    onDismiss: () -> Unit,
    onRetryLoad: () -> Unit,
    modifier: Modifier,
    idle: Boolean,
    draft: ChatConfiguration? = null,
    onDraftChange: (ChatConfiguration) -> Unit = {},
    solid: Boolean,
) {
    var current by remember { mutableStateOf<WizardStep?>(null) }
    var local by remember { mutableStateOf<ChatConfiguration?>(null) }
    var submitted by remember { mutableStateOf<ChatConfiguration?>(null) }
    val confirmed = settings.applied
    val selection = draft ?: local ?: confirmed
    // ChatSettings carries one error for both loading and applying. Once the
    // rejected draft is abandoned, that error must not become a load failure.
    val latestError by rememberUpdatedState(settings.error)
    var discardedFailure by remember { mutableStateOf<String?>(null) }
    if (discardedFailure != null && (settings.loading || settings.error != discardedFailure)) {
        SideEffect { discardedFailure = null }
    }
    val engine = settings.engines.find { it.id == selection.engine }
    val model = engine?.models?.find { it.id == selection.model }
    val values = settings.parameters()
    val pending = settings.pending != null
    fun update(next: ChatConfiguration) {
        if (draft == null) local = next
        onDraftChange(next)
    }
    fun discardAttempt() {
        if (submitted != null) discardedFailure = latestError
        submitted = null
    }
    fun close() {
        if (current == null) return
        current = null
        local = null
        discardAttempt()
        onDismiss()
    }
    fun back() {
        if (pending) return
        discardAttempt()
        current = when {
            current == WizardStep.Reasoning && !settings.fixedModel -> WizardStep.Model
            current != WizardStep.Engine && !settings.fixedEngine -> WizardStep.Engine
            else -> return close()
        }
    }
    fun submit(next: ChatConfiguration) {
        if (!idle || pending || settings.loading || !settings.allows(next)) return
        if (next == confirmed) return close()
        discardedFailure = null
        submitted = next
        onApply(next)
    }
    fun choose(id: String) {
        if (!idle || pending || settings.loading) return
        when (current) {
            WizardStep.Engine -> {
                val chosen = settings.engines.find { it.id == id } ?: return
                val compatible = chosen.models.filter { settings.compatible(it) }
                if (compatible.isEmpty() && (settings.fixedModel || settings.fixedReasoning)) return
                val next = compatible.find { it.id == confirmed.model && chosen.id == confirmed.engine }
                    ?: compatible.firstOrNull()
                val level = when {
                    settings.fixedReasoning -> confirmed.reasoning
                    chosen.id == confirmed.engine && next?.supports(confirmed.reasoning) == true -> confirmed.reasoning
                    else -> next?.reasoning?.firstOrNull()
                }
                update(ChatConfiguration(id, next?.id.orEmpty(), level))
                current = if (settings.fixedModel) WizardStep.Reasoning else WizardStep.Model
            }
            WizardStep.Model -> {
                val chosen = engine?.models?.find { it.id == id && settings.compatible(it) } ?: return
                val level = when {
                    settings.fixedReasoning -> confirmed.reasoning
                    id == selection.model && chosen.supports(selection.reasoning) -> selection.reasoning
                    else -> chosen.reasoning.firstOrNull()
                }
                update(selection.copy(model = id, reasoning = level))
                current = WizardStep.Reasoning
            }
            WizardStep.Reasoning -> {
                val next = selection.copy(reasoning = id)
                if (!settings.allows(next)) return
                update(next)
                submit(next)
            }
            null -> Unit
        }
    }
    val acknowledged = submitted != null && !pending && !settings.loading && settings.error == null && submitted == confirmed
    val unavailable = when (current) {
        WizardStep.Engine -> settings.fixedEngine
        WizardStep.Model -> settings.fixedModel
        else -> values.isEmpty()
    }
    val closing = acknowledged || !pending && (!idle || unavailable)
    if (current != null && closing) SideEffect { close() }
    WizardHeader(values, current.takeUnless { closing }, modifier, enabled = idle && !pending, solid = solid, open = {
        local = confirmed
        discardAttempt()
        current = it
    }) { step, anchor, showing ->
        val subtitle = when (step) {
            WizardStep.Engine -> S.ModelPickerCurrent.text + " · " +
                (settings.engines.find { it.id == confirmed.engine }?.label ?: confirmed.engine)
            WizardStep.Model -> engine?.label.orEmpty()
            WizardStep.Reasoning -> listOfNotNull(engine?.label, model?.displayName).joinToString(" · ")
        }
        val options = if (!showing) emptyList() else when (step) {
            WizardStep.Engine -> settings.engines.map { entry ->
                WizardOption(entry.id, entry.label, enabled =
                    !settings.fixedModel && !settings.fixedReasoning || entry.models.any { settings.compatible(it) })
            }
            WizardStep.Model -> engine?.models.orEmpty().map {
                WizardOption(it.id, it.label, it.provider?.takeIf(String::isNotBlank), settings.compatible(it))
            }
            WizardStep.Reasoning -> if (settings.fixedReasoning) emptyList()
                else model?.reasoning.orEmpty().map { WizardOption(it, it) }
        }
        val selected = when (step) {
            WizardStep.Engine -> selection.engine
            WizardStep.Model -> selection.model
            WizardStep.Reasoning -> selection.reasoning
        }
        val valid = settings.allows(selection)
        val retry = submitted?.takeIf { step == WizardStep.Reasoning && it == selection && valid }
        val hideFailure = discardedFailure == settings.error || submitted != null && retry == null
        WizardPopup(
            step, anchor, showing, subtitle, options, selected,
            if (hideFailure && settings.error != null) settings.copy(error = null) else settings,
            canApply = valid && selection != confirmed,
            retryApply = retry != null,
            onBack = ::back,
            onDismiss = { if (!pending) close() },
            onChoose = ::choose,
            onApply = { submit(selection) },
            onRetry = { retry?.let(::submit) ?: onRetryLoad() },
        )
    }
}
