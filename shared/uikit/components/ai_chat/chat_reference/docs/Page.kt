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
    related = listOf("chat-message", "message-actions", "prompt-composer", "agent-chat"),
    preview = {
        Box(Modifier.widthIn(max = 296.dp).heightIn(min = 152.dp), contentAlignment = Alignment.Center) {
            AuroraChatReference(
                MessageReference(null, sample(OutputKind.Text), S.ChatAgent.text, format = OutputKind.Text),
                Modifier.testTag("chat-reference-card"),
            )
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

@Composable
private fun Example() {
    var expanded by rememberExampleValue("state", false)
    var removed by rememberExampleValue("removed", false)
    var source by rememberExampleValue("source", false)
    var outgoing by rememberExampleValue("outgoing", false)
    var selection by rememberExampleValue("selected", false)
    var remove by rememberExampleValue("onRemove", true)
    var format by rememberExampleValue("format", OutputKind.Text)
    var customText by rememberExampleValue<String?>("text", null)
    var customAuthor by rememberExampleValue<String?>("author", null)
    val author = customAuthor ?: if (outgoing) S.ChatYou.text else S.ChatAgent.text
    val text = customText ?: sample(format)
    val reference = MessageReference("suite", text, author.ifBlank { null }, format = format)
    StatePreview(expanded, listOf(false to S.Collapsed, true to S.Expanded), {
        expanded = it
        source = false
        removed = false
    }, properties = {
        PropertyText("text", text.replace("\n", "\\n")) { customText = it.replace("\\n", "\n").replace(QuoteMarker, ' ') }
        PropertyText("author", author) { customAuthor = it }
        PropertyChoice("format", format, OutputKind.entries.map { it to it.name }) { format = it }
        PropertyToggle("outgoing", outgoing) { outgoing = it }
        PropertyToggle("selected", selection) { selection = it }
        PropertyToggle("onRemove", remove) { remove = it }
    }, code = {
        """var expanded by remember { mutableStateOf($expanded) }
var source by remember { mutableStateOf($source) }
var removed by remember { mutableStateOf($removed) }
val quote = MessageReference("suite", ${text.kotlinLiteral()}, ${reference.author?.kotlinLiteral() ?: "null"}, format = OutputKind.$format)
when {
    removed -> AuroraButton(${S.Reset.text.kotlinLiteral()}, { removed = false })
    source -> Column {
        AuroraChatMessage(${if (outgoing) """UserMessage("suite", ChatDraft(quote.text), "14:07")""" else """AgentMessage("suite", quote.text, "14:07")"""})
        AuroraButton(${S.Close.text.kotlinLiteral()}, { source = false })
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
                source -> Column {
                    AuroraChatMessage(if (outgoing) UserMessage("suite", ChatDraft(text), "14:07")
                        else AgentMessage("suite", text, "14:07"))
                    AuroraButton(S.Close.text, { source = false })
                }
                else -> AuroraChatReference(
                    reference, outgoing = outgoing, selected = selection,
                    expanded = expanded, onExpandedChange = { expanded = it },
                    onFollow = { source = it.sourceId == "suite" },
                    onRemove = if (remove) ({ removed = true }) else null,
                )
            }
        }
    }
}
