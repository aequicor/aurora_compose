package ru.aequicor.uikit.pages.ai_chat.chat_suggestions

import androidx.compose.runtime.*
import ru.aequicor.uikit.components.ai_chat.*
import ru.aequicor.uikit.chat.*
import ru.aequicor.uikit.gallery.forCode
import ru.aequicor.uikit.tokens.AuroraStrings

@Composable
internal fun ChatSuggestionChoiceExample() {
    var index by remember { mutableIntStateOf(0) }.forCode("index")
    val group = AuroraStrings.ChatCommands.text
    val entries = listOf(
        CompletionItem("diff", "/diff", group, CompletionAction.Custom("diff")),
        CompletionItem("review", "/review", group, CompletionAction.Custom("review")),
    )
    AuroraChatSuggestions(entries, onChoose = { index = entries.indexOf(it) }, selectedIndex = index)
}

@Composable
internal fun ChatSuggestionRetryExample() {
    var failed by remember { mutableStateOf(true) }.forCode("failed")
    val group = AuroraStrings.ChatProjectFiles.text
    val file = ChatFile("notes", "README.md", "text/markdown")
    AuroraChatSuggestions(
        items = listOf(CompletionItem(file.id, file.name, group, CompletionAction.Attach(file))),
        onChoose = { failed = true },
        failed = failed,
        onRetry = { failed = false },
    )
}
