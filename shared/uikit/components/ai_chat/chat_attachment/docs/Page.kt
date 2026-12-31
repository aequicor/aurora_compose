package ru.aequicor.uikit.pages.ai_chat.chat_attachment

import ru.aequicor.uikit.components.ai_chat.*
import ru.aequicor.uikit.gallery.*
import androidx.compose.foundation.layout.*
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import ru.aequicor.uikit.chat.*
import ru.aequicor.uikit.components.AuroraButton
import ru.aequicor.uikit.gallery.motion.rememberExampleValue
import ru.aequicor.uikit.motion.promptResize
import ru.aequicor.uikit.tokens.AuroraStrings as S

import ru.aequicor.uikit.pages.motion.aiChatAttachmentMotion

internal val page = Page(
    addedAt = kotlin.time.Instant.parse("2026-12-31T06:25:24.205938Z"),
    section = aiChat.section,
    group = aiChat,
    title = S.ChatAttachmentTitle,
    codeName = "AuroraChatAttachment",
    description = S.ChatAttachmentDescription,
    searchAliases = S.ChatAttachmentKeywords,
    content = { Example() },
    includes = listOf("message-actions"),
    related = listOf("agent-chat", "prompt-composer"),
    preview = {
        Box(Modifier.widthIn(max = 304.dp).fillMaxWidth().height(136.dp), contentAlignment = androidx.compose.ui.Alignment.Center) {
            AttachmentPreviewExample()
        }
    },
    spec = Specification(
        anatomy = S.ChatAttachmentAnatomy,
        variants = S.ChatAttachmentVariants,
        states = S.ChatAttachmentStates,
        sizing = ComponentSizing(
            width = S.ChatAttachmentLayoutWidth,
            height = S.ChatAttachmentLayoutHeight,
            padding = S.ChatAttachmentLayoutPadding,
        ),
        behavior = S.ChatAttachmentBehavior,
        motion = aiChatAttachmentMotion,
        accessibility = S.ChatAttachmentAccessibility,
        keyboard = S.ChatAttachmentKeyboard,
        placement = S.ChatAttachmentPlacement,
        usage = listOf(
            UsageTopic(S.AttachmentPreviewTitle, S.AttachmentPreviewGuide, UsageExamples.AttachmentPreviewExample),
            UsageTopic(S.AttachmentRetryTitle, S.AttachmentRetryGuide, UsageExamples.AttachmentRetryExample),
        ),
        requirements = listOf(
            WidgetRequirement("ATT-01", S.ChatAttachmentRule1, S.ChatAttachmentBehavior),
            WidgetRequirement("ATT-02", S.ChatAttachmentRule2, S.ChatAttachmentKeyboard),
            WidgetRequirement("ATT-03", S.ChatAttachmentRule3, S.ChatAttachmentLayoutHeight),
            WidgetRequirement("ATT-04", S.ChatAttachmentRule4, S.ChatAttachmentAccessibility),
        ),
        api = listOf(
            ApiParameter("file: ChatFile", S.ChatAttachmentApiFile),
            ApiParameter("onOpen: (ChatFile) → Unit", S.ChatAttachmentApiOnOpen),
            ApiParameter("modifier: Modifier = Modifier", S.ApiModifier, inOverview = false),
            ApiParameter("capabilities: ChatCapabilities = ChatCapabilities()", S.ChatAttachmentApiCapabilities),
            ApiParameter("result: Boolean = false", S.ChatAttachmentApiResult),
            ApiParameter("onRemove: ((ChatFile) → Unit)? = null", S.ChatAttachmentApiOnRemove),
            ApiParameter("onRetry: ((ChatFile) → Unit)? = null", S.ChatAttachmentApiOnRetry),
            ApiParameter("onAttachAgain: ((ChatFile) → Unit)? = null", S.ChatAttachmentApiOnAttachAgain),
            ApiParameter("onCopy: ((ChatFile) → Unit)? = null", S.ChatAttachmentApiOnCopy, inOverview = false),
            ApiParameter("onSave: ((ChatFile) → Unit)? = null", S.ChatAttachmentApiOnSave),
            ApiParameter("onReveal: ((ChatFile) → Unit)? = null", S.ChatAttachmentApiOnReveal, inOverview = false),
            ApiParameter("onOpenExternal: ((ChatFile) → Unit)? = null", S.ChatAttachmentApiOnOpenExternal, inOverview = false),
        ),
        tokens = listOf(Token.Primary, Token.Surface, Token.Body, Token.Caption, Token.Error,
            Token.Gap, Token.Padding, Token.Fast, Token.Spring),
    ),
)

private enum class Scenario(val label: S) {
    Draft(S.ChatDraft), Message(S.Message), Loading(S.ChatLoading), Error(S.Error), Removed(S.ChatAttachmentRemoved),
}

@Composable
private fun Example() {
    var mode by rememberExampleValue("state", Scenario.Draft)
    var name by rememberExampleValue("name", "report.md")
    var result by rememberExampleValue("result", false)
    var retry by rememberExampleValue("retryAllowed", true)
    var open by rememberExampleValue("open", false)
    val draft = mode != Scenario.Message
    val error = if (mode == Scenario.Error) S.ChatFileError.text else null
    val progress = if (mode == Scenario.Loading) .65f else null
    val restore = S.ChatAttachAgain.text
    StatePreview(
        mode, Scenario.entries.map { it to it.label }, { mode = it; open = false },
        properties = {
            PropertyText("name", name) { name = it }
            PropertyToggle("result", result) {
                result = it
                if (it) mode = Scenario.Message
            }
            PropertyToggle("retryAllowed", retry) { retry = it }
        },
        code = {
            """var removed by remember { mutableStateOf(${mode == Scenario.Removed}) }
var draft by remember { mutableStateOf($draft) }
var open by remember { mutableStateOf($open) }
var failed by remember { mutableStateOf(${error != null}) }
val file = ChatFile("doc", ${name.kotlinLiteral()}, "text/markdown", "# Aurora".encodeToByteArray(),
    progress = ${progress?.let { "${it}f" } ?: "null"},
    error = if (failed) ${S.ChatFileError.text.kotlinLiteral()} else null, retryAllowed = $retry)
if (removed) AuroraButton(${restore.kotlinLiteral()}, { removed = false })
else Column(Modifier.smoothContentSize()) {
    AuroraChatAttachment(file,
        onOpen = { open = !open },
        result = $result,
        onRemove = if (draft) ({ removed = true; open = false }) else null,
        onAttachAgain = { draft = true },
        onRetry = { failed = false },
    )
    if (open) Text(file.bytes?.decodeToString().orEmpty())
}"""
        },
    ) {
        Column(Modifier.widthIn(max = 440.dp).fillMaxWidth().promptResize()) {
            if (mode == Scenario.Removed) {
                AuroraButton(restore, { mode = Scenario.Draft })
            } else {
                val file = ChatFile("doc", name, "text/markdown", "# Aurora".encodeToByteArray(),
                    progress = progress, error = error, retryAllowed = retry)
                AuroraChatAttachment(file,
                    onOpen = { open = !open },
                    result = result,
                    onRemove = if (draft) ({ mode = Scenario.Removed; open = false }) else null,
                    onAttachAgain = { mode = Scenario.Draft },
                    onRetry = { mode = Scenario.Draft },
                )
                if (open) Text(file.bytes?.decodeToString().orEmpty())
            }
        }
    }
}
