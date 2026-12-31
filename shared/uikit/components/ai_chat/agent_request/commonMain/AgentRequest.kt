package ru.aequicor.uikit.components.ai_chat

import ru.aequicor.uikit.chat.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.key.*
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import ru.aequicor.uikit.icons.AuroraIcons
import ru.aequicor.uikit.motion.chatDecisionPanelSize
import ru.aequicor.uikit.primitives.AuroraTextInput
import ru.aequicor.uikit.components.ai_chat.items.AuroraRequestOption
import ru.aequicor.uikit.theme.Aurora
import ru.aequicor.uikit.tokens.FieldBorder
import ru.aequicor.uikit.i18n.ai_chat.AuroraStrings as S

/** User interaction with the currently displayed question or authorization request. */
sealed interface AgentRequestInteraction {
    data class Navigate(
        val step: Int,
    ) : AgentRequestInteraction
    data class Choose(
        val key: AnswerKey,
        val option: String,
    ) : AgentRequestInteraction
    data class Edit(
        val key: AnswerKey,
        val text: String,
    ) : AgentRequestInteraction
    data class Skip(
        val key: AnswerKey,
    ) : AgentRequestInteraction
    /** A null decision submits question drafts. A non-null ID submits only an authorization. */
    data class Submit(
        val decision: String? = null,
    ) : AgentRequestInteraction
    data class CheckOutcome(
        val key: AnswerKey,
    ) : AgentRequestInteraction
}

/** Render the active block of a caller-owned request queue. An empty queue draws no card. */
@Composable
fun AuroraAgentRequest(
    queue: RequestQueue,
    onInteraction: (AgentRequestInteraction) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    subagentTitle: String? = null,
) {
    val field = queue.current ?: return
    val key = field.key
    val permission = field.request.permission
    val answer = queue.answer(key)
    val disabled = queue.locked || !enabled
    val colors = Aurora.colors
    val shape = Aurora.shapes.large
    val space = Aurora.spacing
    val fields = queue.fields
    val count = fields.size
    val accepted = fields.count { queue.answer(it.key).outcome == RequestOutcome.Accepted }
    val pending = queue.pending.size - queue.batch.size
    val scroll = rememberScrollState()
    LaunchedEffect(key) { scroll.scrollTo(0) }
    Column(
        modifier.layout { child, bounds ->
            // The conversation supplies a viewport. A standalone card inside a
            // scrolling example still needs a finite limit for its own scroll.
            val cap = if (bounds.hasBoundedHeight) bounds else
                bounds.copy(maxHeight = 420.dp.roundToPx().coerceAtLeast(bounds.minHeight))
            val item = child.measure(cap)
            layout(item.width, item.height) { item.placeRelative(0, 0) }
        }.chatIsland(shape, colors.surfaceContainer, colors.border)
            .chatDecisionPanelSize().verticalScroll(scroll).padding(space.medium)
            .testTag("chat-request"),
        verticalArrangement = Arrangement.spacedBy(space.small),
    ) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(space.small)) {
            Icon(if (permission == null) AuroraIcons.MessageSquare else AuroraIcons.Eye,
                null, Modifier.size(18.dp), tint = colors.primary)
            Text(if (permission == null) S.ChatQuestion.text else S.ChatPermission.text,
                Modifier.weight(1f), style = Aurora.typography.label, color = colors.primary)
            if (pending > 0) Text("${S.ChatQueued.text} · $pending", style = Aurora.typography.caption,
                color = colors.textTertiary, modifier = Modifier.weight(1f, fill = false))
            if (count > 1) Text("${queue.step + 1} / $count", style = Aurora.typography.caption, color = colors.textTertiary)
        }
        field.request.subagentId?.let { id ->
            Text("${S.ChatSubagent.text} · ${subagentTitle ?: id}", style = Aurora.typography.caption, color = colors.primary)
        }
        Text(field.question.prompt, Modifier.semantics { heading() }, style = Aurora.typography.body,
            fontWeight = FontWeight.SemiBold, color = colors.textPrimary)
        if (permission != null) {
            listOf(S.ChatTarget to permission.target, S.ChatArguments to permission.arguments, S.ChatScope to permission.scope)
                .forEach { (label, value) ->
                    if (value != null) Text("${label.text} · $value", style = Aurora.typography.bodySmall, color = colors.textSecondary)
                }
        }
        if (queue.waiting) {
            RequestStatus(S.ChatChecking.text)
        } else {
            if (permission == null) key(key) { QuestionForm(field, answer, !disabled && answer.editable, onInteraction) }
            if (accepted > 0 && accepted < count) RequestStatus("${S.ChatPartial.text} · $accepted / $count")
            when (answer.outcome) {
                RequestOutcome.Accepted -> RequestStatus(S.ChatAccepted.text)
                RequestOutcome.Unknown -> {
                    RequestStatus(S.ChatUnknown.text, error = true)
                    if (!disabled) InlineAction(S.ChatDemoResolve.text, Modifier.testTag("check-answer")) {
                        onInteraction(AgentRequestInteraction.CheckOutcome(key))
                    }
                }
                RequestOutcome.Rejected -> RequestStatus(answer.error?.takeIf { it.isNotBlank() } ?: S.ChatDenied.text, error = true)
                RequestOutcome.Closed -> RequestStatus(S.ChatClosed.text)
                RequestOutcome.Expired -> RequestStatus(S.ChatExpired.text)
                RequestOutcome.Sending -> RequestStatus(S.ChatSending.text)
                RequestOutcome.Editing -> Unit
            }
            if (queue.invalid == key) RequestStatus(S.ChatRequired.text, error = true)
        }

        FlowRow(
            Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(space.small, Alignment.End),
            verticalArrangement = Arrangement.spacedBy(space.extraSmall),
        ) {
            if (permission != null) {
                permission.decisions.entries.forEachIndexed { index, (id, label) ->
                    // A press begun on a previous permission must not activate its replacement.
                    key(key, permission, id) {
                        ChatButton(label, Modifier.testTag("decision-$id"), enabled = !disabled && answer.ready,
                            primary = index == 0) { onInteraction(AgentRequestInteraction.Submit(id)) }
                    }
                }
            } else {
                if (queue.step > 0) ChatButton(S.ChatPrevious.text, Modifier.testTag("question-back"), enabled = !disabled) {
                    onInteraction(AgentRequestInteraction.Navigate(queue.step - 1))
                }
                if (!field.question.required && answer.editable) ChatButton(
                    S.ChatSkip.text, Modifier.testTag("question-skip"), enabled = !disabled,
                ) { onInteraction(AgentRequestInteraction.Skip(key)) }
                if (queue.step < count - 1) {
                    ChatButton(S.ChatNext.text, Modifier.testTag("question-next"), !disabled, primary = true) {
                        onInteraction(AgentRequestInteraction.Navigate(queue.step + 1))
                    }
                } else {
                    val retry = fields.any { queue.answer(it.key).retryAllowed }
                    val canSend = fields.any { queue.answer(it.key).ready }
                    ChatButton(if (retry) S.ChatRetry.text else S.ChatAnswers.text, Modifier.testTag("question-submit"),
                        enabled = !disabled && canSend, primary = true) { onInteraction(AgentRequestInteraction.Submit()) }
                }
            }
        }
    }
}

@Composable
private fun RequestStatus(text: String, error: Boolean = false) {
    Text(text, Modifier.semantics { liveRegion = LiveRegionMode.Polite }, style = Aurora.typography.bodySmall,
        color = if (error) Aurora.colors.danger else Aurora.colors.primary)
}

@Composable
private fun QuestionForm(
    field: RequestField,
    answer: AnswerDraft,
    enabled: Boolean,
    onInteraction: (AgentRequestInteraction) -> Unit,
) {
    val question = field.question
    val colors = Aurora.colors
    val space = Aurora.spacing
    question.description?.let { Text(it, style = Aurora.typography.bodySmall, color = colors.textTertiary) }
    if (question.multiple) Text(S.ChatMulti.text, style = Aurora.typography.caption, color = colors.textTertiary)
    if (question.options.isNotEmpty()) FlowRow(
        horizontalArrangement = Arrangement.spacedBy(space.small),
        verticalArrangement = Arrangement.spacedBy(space.extraSmall),
    ) {
        question.options.forEachIndexed { index, value ->
            AuroraRequestOption(
                label = value,
                selected = value in answer.choices,
                onSelect = { onInteraction(AgentRequestInteraction.Choose(field.key, value)) },
                modifier = Modifier.testTag("answer-option-$index"),
                multiple = question.multiple,
                enabled = enabled,
            )
        }
    }
    if (question.freeText) {
        val hint = S.ChatYourAnswer.text
        val focus = LocalFocusManager.current
        AuroraTextInput(answer.text, { onInteraction(AgentRequestInteraction.Edit(field.key, it)) },
            Modifier.fillMaxWidth().testTag("question-answer").onKeyEvent {
                if (it.type == KeyEventType.KeyDown && it.key == Key.Escape) {
                    focus.clearFocus()
                    true
                } else false
            }, label = hint, enabled = enabled,
            singleLine = false, border = FieldBorder.None, filled = true,
        ) { _, editor ->
            Box(Modifier.padding(Aurora.spacing.small)) {
                if (answer.text.isEmpty()) Text(hint, style = Aurora.typography.body, color = colors.textTertiary)
                editor()
            }
        }
    }
}
