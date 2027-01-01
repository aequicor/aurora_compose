package ru.aequicor.uikit.pages.ai_chat.chat_reference

import androidx.compose.foundation.layout.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import ru.aequicor.uikit.components.ai_chat.*
import ru.aequicor.uikit.chat.*
import ru.aequicor.uikit.components.AuroraButton
import ru.aequicor.uikit.gallery.*
import ru.aequicor.uikit.gallery.motion.LocalExampleRevision
import ru.aequicor.uikit.gallery.motion.rememberExampleValue
import ru.aequicor.uikit.motion.smoothContentSize
import ru.aequicor.uikit.tokens.AuroraStrings as S
import ru.aequicor.uikit.pages.motion.aiChatReferenceMotion

internal val page = Page(
    addedAt = kotlin.time.Instant.parse("2026-12-31T06:34:12.359074Z"),
    section = aiChat.section,
    group = aiChat,
    title = S.ChatReferenceTitle,
    codeName = "AuroraChatReference",
    description = S.ChatReferenceDescription,
    searchAliases = S.ChatReferenceKeywords,
    content = { Example() },
    related = listOf("chat-reply", "chat-message", "message-actions", "prompt-composer", "agent-chat"),
    preview = {
        Box(Modifier.widthIn(max = 296.dp).heightIn(min = 152.dp), contentAlignment = Alignment.Center) {
            val reference = MessageReference("suite", S.ChatReferenceSuite.text, S.ChatAgent.text)
            EditorExample(reference, modifier = Modifier.testTag("chat-reference-card"))
        }
    },
    spec = Specification(
        anatomy = S.ChatReferenceAnatomy,
        variants = S.ChatReferenceVariants,
        states = S.ChatReferenceStates,
        sizing = ComponentSizing(
            width = S.ChatReferenceLayoutWidth,
            height = S.ChatReferenceLayoutHeight,
            padding = S.ChatReferenceLayoutPadding,
        ),
        behavior = S.ChatReferenceBehavior,
        motion = aiChatReferenceMotion,
        accessibility = S.ChatReferenceAccessibility,
        keyboard = S.ChatReferenceKeyboard,
        usage = listOf(
            UsageTopic(S.ChatReferenceFollowTitle, S.ChatReferenceFollowGuide, UsageExamples.ChatReferenceFollowExample),
            UsageTopic(S.ChatReferenceRemoveTitle, S.ChatReferenceRemoveGuide, UsageExamples.ChatReferenceRemoveExample),
        ),
        requirements = listOf(
            WidgetRequirement("REF-01", S.ChatReferenceFoldTitle, S.ChatReferenceFoldRule),
            WidgetRequirement("REF-02", S.ChatReferenceFollowTitle, S.ChatReferenceFollowRule),
            WidgetRequirement("REF-03", S.ChatReferenceCaretTitle, S.ChatReferenceCaretRule),
            WidgetRequirement("REF-04", S.ChatReferenceSelectionTitle, S.ChatReferenceSelectionRule),
            WidgetRequirement("REF-05", S.ChatReferenceSymmetry, S.ChatReferenceSymmetryRule),
            WidgetRequirement("REF-06", S.ChatReferencePair, S.ChatReferencePairRule),
            WidgetRequirement("REF-07", S.ChatReferenceEdgesTitle, S.ChatReferenceEdgesRule),
        ),
        api = listOf(
            ApiParameter("reference: MessageReference", S.ChatReferenceApiReference),
            ApiParameter("modifier: Modifier = Modifier", S.ApiModifier, inOverview = false),
            ApiParameter("outgoing: Boolean = false", S.ChatReferenceApiOutgoing),
            ApiParameter("selected: Boolean = false", S.ChatReferenceApiSelected),
            ApiParameter("expanded: Boolean? = null", S.ChatReferenceApiExpanded),
            ApiParameter("onExpandedChange: ((Boolean) → Unit)? = null", S.ChatReferenceApiChange),
            ApiParameter("onFollow: ((MessageReference) → Unit)? = null", S.ChatReferenceApiFollow),
            ApiParameter("onRemove: (() → Unit)? = null", S.ChatReferenceApiRemove),
        ),
        tokens = listOf(Token.Caption, Token.Secondary, Token.Gap, Token.Spring),
    ),
)

@Composable
private fun sample(format: OutputKind): String = when (format) {
    OutputKind.Code -> "val total = 12\nval failed = 0\nval passed = total - failed\nprintln(passed)"
    OutputKind.Diff -> "@@ -1,2 +1,2 @@\n-val total = 8\n+val total = 12\n val failed = 0"
    else -> listOf(S.ChatReferenceSuite.text, "Android · 4/4", "Desktop · 4/4", "Web · 4/4").joinToString("\n")
}

private enum class ExampleMode(val label: S) {
    Editor(S.ChatDraft), Collapsed(S.Collapsed), Expanded(S.Expanded), Pair(S.ChatReferencePair),
}

@Composable
private fun Example() {
    var mode by rememberExampleValue("state", ExampleMode.Editor)
    val pair = mode == ExampleMode.Pair
    val editing = mode == ExampleMode.Editor || pair
    val expanded = mode == ExampleMode.Expanded
    var removed by rememberExampleValue("removed", false)
    var source by rememberExampleValue("source", false)
    var outgoing by rememberExampleValue("outgoing", false)
    var selection by rememberExampleValue("selected", false)
    var remove by rememberExampleValue("onRemove", true)
    var format by rememberExampleValue("format", OutputKind.Text)
    var customText by rememberExampleValue<String?>("text", null)
    var otherText by rememberExampleValue<String?>("secondText", null)
    var customAuthor by rememberExampleValue<String?>("author", null)
    val author = customAuthor ?: if (outgoing) S.ChatYou.text else S.ChatAgent.text
    val text = customText ?: when {
        pair && format == OutputKind.Text -> S.ChatReferencePairFirst.text
        editing && format == OutputKind.Text -> S.ChatReferenceSuite.text
        else -> sample(format)
    }
    val reference = MessageReference("suite", text, author.ifBlank { null }, format = format)
    val second = if (pair) MessageReference("build", otherText ?: S.ChatReferencePairSecond.text,
        reference.author, format = OutputKind.Text) else null
    var textBefore by rememberExampleValue("textBefore", true)
    var textAfter by rememberExampleValue("textAfter", true)
    val breakText = if (pair) "\r\n" else "\n"
    val before = if (textBefore) S.ChatReferenceBefore.text + breakText else ""
    val after = when {
        !textAfter -> ""
        pair -> "\r\n" + S.ChatReferencePairAfter.text
        else -> "\n" + S.ChatReferenceAfter.text
    }
    StatePreview(mode, ExampleMode.entries.map { it to it.label }, {
        mode = it
        source = false
        removed = false
    }, properties = {
        PropertyText("text", text.replace("\n", "\\n")) { customText = it.replace("\\n", "\n").replace(QuoteMarker, ' ') }
        if (second != null) {
            PropertyText("secondText", second.text) { otherText = it.replace(QuoteMarker, ' ') }
        }
        PropertyText("author", author) { customAuthor = it }
        PropertyChoice("format", format, OutputKind.entries.map { it to it.name }) { format = it }
        PropertyToggle("outgoing", outgoing) { outgoing = it }
        if (editing) {
            PropertyToggle("textBefore", textBefore) { textBefore = it }
            PropertyToggle("textAfter", textAfter) { textAfter = it }
        } else {
            PropertyToggle("selected", selection) { selection = it }
            PropertyToggle("onRemove", remove) { remove = it }
        }
    }, code = {
        if (editing) inlineCode(reference, before, after, second)
        else """var expanded by remember { mutableStateOf($expanded) }
var source by remember { mutableStateOf($source) }
var removed by remember { mutableStateOf($removed) }
val quote = MessageReference("suite", ${text.kotlinLiteral()}, ${reference.author?.kotlinLiteral() ?: "null"}, format = OutputKind.$format)
when {
    removed -> AuroraButton(${S.Reset.text.kotlinLiteral()}, { removed = false })
    source -> Column {
        AuroraChatMessage(${if (outgoing) """UserMessage("suite", ChatDraft(quote.text), "14:07")""" else """AgentMessage("suite", quote.text, "14:07")"""})
        AuroraButton(${S.ChatPrevious.text.kotlinLiteral()}, { source = false })
    }
    else -> AuroraChatReference(
        quote, outgoing = $outgoing, selected = $selection,
        expanded = expanded, onExpandedChange = { expanded = it },
        onFollow = { source = it.sourceId == "suite" },
        onRemove = ${if (remove) "{ removed = true }" else "null"},
    )
}"""
    }) {
        Box(Modifier.widthIn(max = 408.dp).fillMaxWidth().smoothContentSize().heightIn(min = 180.dp)
            .testTag("chat-reference-demo"), contentAlignment = Alignment.Center) {
            when {
                removed -> AuroraButton(S.Reset.text, { removed = false })
                source && !editing -> Column {
                    AuroraChatMessage(if (outgoing) UserMessage("suite", ChatDraft(text), "14:07")
                        else AgentMessage("suite", text, "14:07"))
                    AuroraButton(S.ChatPrevious.text, { source = false })
                }
                editing -> EditorExample(reference, outgoing = outgoing, before = before, after = after, second = second)
                else -> AuroraChatReference(
                    reference, outgoing = outgoing, selected = selection,
                    expanded = expanded, onExpandedChange = { mode = if (it) ExampleMode.Expanded else ExampleMode.Collapsed },
                    onFollow = { source = it.sourceId == "suite" },
                    onRemove = if (remove) ({ removed = true }) else null,
                )
            }
        }
    }
}

/** The exact same input as in the widget. The source and local send stay in this sample. */
@Composable
private fun EditorExample(
    quote: MessageReference,
    modifier: Modifier = Modifier,
    outgoing: Boolean = false,
    before: String = S.ChatReferenceBefore.text + "\n",
    after: String = "\n" + S.ChatReferenceAfter.text,
    second: MessageReference? = null,
) {
    val sample = remember(quote, second, before, after) {
        val quotes = listOfNotNull(quote, second)
        val objects = quotes.joinToString("\r\n") { QuoteMarker.toString() }
        ChatDraft(before + objects + after, quotes = quotes)
    }
    val originals = remember(sample.quotes, outgoing) {
        sample.quotes.map { ref ->
            val id = requireNotNull(ref.sourceId)
            if (outgoing) UserMessage(id, ChatDraft(ref.text), "14:07") else AgentMessage(id, ref.text, "14:07")
        }
    }
    val state = remember(LocalExampleRevision.current, second != null) {
        AgentChatState(ChatSnapshot("draft", originals, sample, capabilities = ChatCapabilities(attachments = false)))
    }
    var previous by remember(state) { mutableStateOf(sample) }
    var preview by remember(state) { mutableStateOf<ChatMessage?>(null) }
    LaunchedEffect(state, sample, originals) {
        state.updatePresentation(messages = state.snapshot.messages.map { item ->
            originals.firstOrNull { it.id == item.id } ?: item
        })
        val draft = state.draft
        // Preserve authored text when changing language or editing a source property.
        if (draft.quotes == previous.quotes && previous != sample) {
            state.editDraft(if (draft.text == previous.text) sample else draft.copy(quotes = sample.quotes), record = false)
        }
        previous = sample
    }
    val shown = preview
    if (shown == null) {
        AuroraPromptComposer(state, { action ->
            when (action) {
                is ChatAction.OpenSource -> preview = originals.firstOrNull { it.id == action.id }
                is ChatAction.Send -> {
                    state.delivery(action.turn.attempt)
                    state.receive(action.turn.attempt, 1, AgentMessage(action.turn.replyId, ""))
                    preview = UserMessage("sent", action.content, "14:08")
                }
                else -> Unit
            }
        }, modifier)
    } else {
        Column(modifier) {
            AuroraChatMessage(shown)
            AuroraButton(S.ChatPrevious.text, { preview = null })
        }
    }
}

private fun inlineCode(quote: MessageReference, before: String, after: String, second: MessageReference?): String {
    val author = quote.author?.kotlinLiteral() ?: "null"
    val next = if (second == null) "" else
        """val second = MessageReference("build", ${second.text.kotlinLiteral()}, $author, format = OutputKind.Text)
"""
    val objects = if (second == null) "QuoteMarker" else """QuoteMarker + "\r\n" + QuoteMarker"""
    val references = if (second == null) "quote" else "quote, second"
    return """${next}val quote = MessageReference("suite", ${quote.text.kotlinLiteral()}, $author, format = OutputKind.${quote.format})
val state = remember {
    val draft = ChatDraft(
        ${before.kotlinLiteral()} + $objects + ${after.kotlinLiteral()},
        quotes = listOf($references),
    )
    AgentChatState(ChatSnapshot("draft", draft = draft, capabilities = ChatCapabilities(attachments = false)))
}
AuroraPromptComposer(state, { action ->
    if (action is ChatAction.Send) {
        state.delivery(action.turn.attempt)
        state.receive(action.turn.attempt, 1, AgentMessage(action.turn.replyId, ""))
    }
})"""
}
