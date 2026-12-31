package ru.aequicor.uikit.pages.ai_chat.prompt_composer

import androidx.compose.runtime.*
import ru.aequicor.uikit.components.ai_chat.*
import ru.aequicor.uikit.chat.*
import ru.aequicor.uikit.tokens.AuroraStrings

@Composable
internal fun PromptSendExample() {
    val prompt = AuroraStrings.ChatDemoInput.text
    val state = remember(prompt) { AgentChatState(ChatSnapshot("send", draft = ChatDraft(prompt))) }
    AuroraPromptComposer(state, { action ->
        if (action is ChatAction.Send) {
            val turn = action.turn
            state.delivery(turn.attempt)
            state.receive(turn.attempt, 1, AgentMessage(turn.replyId, action.content.markdown))
        }
    })
}

@Composable
internal fun PromptCompletionExample() {
    val category = AuroraStrings.ChatSuggestions.text
    val source = remember(category) {
        CompletionSource(setOf('@')) { query ->
            listOf("Ada", "Alex").filter { it.startsWith(query.term, ignoreCase = true) }.map {
                CompletionItem(it, it, category, CompletionAction.Insert(it))
            }
        }
    }
    val state = remember { AgentChatState("people") }
    AuroraPromptComposer(state, { action ->
        if (action is ChatAction.Send) {
            state.receive(action.turn.attempt, 1, AgentMessage(action.turn.replyId))
        }
    }, services = ChatServices(completions = listOf(source)))
}

@Composable
internal fun PromptFilesExample() {
    val sample = ChatFile("note", "README.md", "text/markdown", "# Aurora".encodeToByteArray())
    val access = ChatFileAccess(pick = { listOf(sample) })
    val state = remember { AgentChatState("files") }
    AuroraPromptComposer(state, { action ->
        if (action is ChatAction.Send) {
            state.receive(action.turn.attempt, 1, AgentMessage(action.turn.replyId))
        }
    }, services = ChatServices(files = access))
}
