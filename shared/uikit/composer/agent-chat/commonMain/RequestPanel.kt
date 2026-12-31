package ru.aequicor.uikit.chat

import androidx.compose.runtime.Composable
import ru.aequicor.uikit.components.ai_chat.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.key.*

@Composable
internal fun RequestPanel(ui: ChatUi, modifier: Modifier = Modifier) {
    val state = ui.state
    val snapshot = state.snapshot
    val current = snapshot.requests.current ?: return
    val subagent = current.request.subagentId
    AuroraAgentRequest(
        queue = snapshot.requests,
        modifier = modifier.onKeyEvent { event ->
            // Let the editor and any open menus handle Escape before the enclosing panel.
            if (event.type == KeyEventType.KeyDown && event.key == Key.Escape &&
                state.snapshot.canStop && state.draft.editingId == null &&
                ui.editFile == null && ui.preview == null && ui.review.isEmpty()
            ) {
                ui.emit(state.stop())
                true
            } else false
        },
        enabled = snapshot.turn?.stopping != true && snapshot.disconnected == null,
        subagentTitle = snapshot.subagents.find { it.id == subagent }?.title,
        onInteraction = handle@{ interaction ->
            // Another view may have advanced the queue since this card was rendered.
            val latest = state.snapshot
            if (latest.disconnected != null || latest.turn?.stopping == true ||
                latest.requests.locked || latest.requests.current != current) return@handle
            when (interaction) {
                is AgentRequestInteraction.Navigate -> state.goTo(interaction.step)
                is AgentRequestInteraction.Choose -> state.choose(interaction.key, interaction.option)
                is AgentRequestInteraction.Edit -> state.answer(interaction.key, interaction.text)
                is AgentRequestInteraction.Skip -> state.skip(interaction.key)
                is AgentRequestInteraction.Submit -> ui.emit(state.submit(interaction.decision))
                is AgentRequestInteraction.CheckOutcome -> {
                    if (latest.requests.answer(interaction.key).outcome == RequestOutcome.Unknown) {
                        ui.emit(ChatAction.CheckAnswer(state.chatId, interaction.key))
                    }
                }
            }
        },
    )
}
