package ru.aequicor.uikit.pages.ai_chat.items.suggestion_item

import androidx.compose.runtime.*
import ru.aequicor.uikit.chat.*
import ru.aequicor.uikit.components.ai_chat.items.AuroraSuggestionItem
import ru.aequicor.uikit.gallery.forCode
import ru.aequicor.uikit.tokens.AuroraStrings

@Composable
internal fun SuggestionItemActionExample() {
    var selected by remember { mutableStateOf(false) }.forCode("selected")
    val command = CompletionItem("review", "/review", AuroraStrings.ChatCommands.text,
        CompletionAction.Custom("review"), AuroraStrings.Verify.text)
    AuroraSuggestionItem(command, onChoose = { selected = !selected }, selected = selected)
}

@Composable
internal fun SuggestionItemDetailExample() {
    var show by remember { mutableStateOf(false) }.forCode("show")
    val file = ChatFile("doc", "README.md", "text/markdown")
    val entry = CompletionItem(file.id, file.name, AuroraStrings.ChatProjectFiles.text,
        CompletionAction.Attach(file), detail = if (show) file.mime else null)
    AuroraSuggestionItem(entry, onChoose = { show = !show })
}
