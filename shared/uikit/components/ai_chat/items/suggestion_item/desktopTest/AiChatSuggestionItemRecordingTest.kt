package ru.aequicor

import androidx.compose.foundation.layout.width
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import kotlin.test.Test
import ru.aequicor.uikit.chat.CompletionAction
import ru.aequicor.uikit.chat.CompletionItem
import ru.aequicor.uikit.components.ai_chat.items.AuroraSuggestionItem
import ru.aequicor.uikit.tokens.AuroraStrings as S

class AiChatSuggestionItemRecordingTest {
    @Test fun hoverAndChoose() = recordChatChoice("suggestion-item", "suggestion-review") {
        var selected by remember { mutableStateOf(false) }
        val command = CompletionItem(
            "review", "/review", S.ChatCommands.text, CompletionAction.Custom("review"), S.Verify.text,
        )
        AuroraSuggestionItem(command, { selected = true }, Modifier.width(272.dp), selected = selected)
    }
}
