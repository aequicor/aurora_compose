package ru.aequicor.uikit.pages.ai_chat.agent_request

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.heightIn
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import ru.aequicor.uikit.components.ai_chat.*
import ru.aequicor.uikit.chat.*
import ru.aequicor.uikit.tokens.AuroraStrings

@Composable
internal fun AgentQuestionExample() {
    val prompt = AuroraStrings.AgentRequestDemoPrompt.text
    val brief = AuroraStrings.AgentRequestDemoBrief.text
    val detailed = AuroraStrings.AgentRequestDemoDetail.text
    val request = AgentRequest(RequestKey("demo", "format"), listOf(ChatQuestion("format", prompt, listOf(brief, detailed))))
    val key = AnswerKey(request.key, "format")
    var answer by remember(request) { mutableStateOf(AnswerDraft()) }
    Box(Modifier.heightIn(min = 144.dp)) {
        AuroraAgentRequest(
            queue = RequestQueue(pending = listOf(request), answers = mapOf(key to answer)),
            onInteraction = {
                when (it) {
                    is AgentRequestInteraction.Choose -> answer = answer.copy(choices = setOf(it.option), outcome = RequestOutcome.Editing)
                    is AgentRequestInteraction.Submit -> if (answer.choices.isNotEmpty()) answer = answer.copy(outcome = RequestOutcome.Accepted)
                    else -> Unit
                }
            },
        )
    }
}

@Composable
internal fun AgentPermissionExample() {
    val prompt = AuroraStrings.AgentRequestDemoPermission.text
    val allow = AuroraStrings.AgentRequestDemoAllow.text
    val deny = AuroraStrings.AgentRequestDemoDeny.text
    val request = AgentRequest(RequestKey("demo", "permission"), permission = PermissionDetails(
        action = prompt, target = "notes.md", decisions = linkedMapOf("allow" to allow, "deny" to deny),
    ))
    val key = AnswerKey(request.key, "")
    var answer by remember(request) { mutableStateOf(AnswerDraft()) }
    AuroraAgentRequest(
        queue = RequestQueue(pending = listOf(request), answers = mapOf(key to answer)),
        onInteraction = { interaction ->
            if (interaction is AgentRequestInteraction.Submit && interaction.decision != null) {
                answer = answer.copy(outcome = RequestOutcome.Accepted)
            }
        },
    )
}
