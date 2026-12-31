package ru.aequicor.uikit.pages.ai_chat.items.work_step

import androidx.compose.foundation.layout.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import ru.aequicor.uikit.chat.*
import ru.aequicor.uikit.components.ai_chat.items.AuroraWorkStep
import ru.aequicor.uikit.gallery.*
import ru.aequicor.uikit.gallery.motion.LocalPlayback
import ru.aequicor.uikit.gallery.motion.rememberExampleValue
import ru.aequicor.uikit.motion.workPreviewSize
import ru.aequicor.uikit.pages.motion.aiChatWorkStepMotion
import ru.aequicor.uikit.tokens.AuroraStrings as S

internal val page = Page(
    addedAt = kotlin.time.Instant.parse("2026-12-31T07:23:58.799766Z"),
    section = aiChatItems.section,
    group = aiChatItems,
    title = S.WorkStepTitle,
    codeName = "AuroraWorkStep",
    description = S.WorkStepDescription,
    searchAliases = S.WorkStepKeywords,
    content = { Example() },
    includes = listOf("tool-call", "thinking", "tool-result", "tool-output"),
    related = listOf("work-history", "agent-chat"),
    preview = {
        Box(Modifier.widthIn(max = 320.dp).fillMaxWidth().heightIn(min = 144.dp)) {
            AuroraWorkStep(
                WorkStep("tile", S.ChatDemoStepOne.text, WorkStatus.Completed,
                    listOf(ToolEvent("file", "Settings.kt", WorkStatus.Completed, ToolKind.Read,
                        content = listOf(ToolContent.Code("val port = 8080"))))),
                Modifier.testTag("work-step-card"),
            )
        }
    },
    spec = Specification(
        anatomy = S.WorkStepAnatomy,
        variants = S.WorkStepVariants,
        states = S.WorkStepStates,
        behavior = S.WorkStepBehavior,
        accessibility = S.WorkStepAccessibility,
        keyboard = S.WorkStepKeyboard,
        sizing = ComponentSizing(S.AiWorkWidth, S.WorkStepHeight, S.AiWorkPadding),
        motion = aiChatWorkStepMotion,
        usage = listOf(
            UsageTopic(S.WorkStepEventsTitle, S.WorkStepEventsGuide, UsageExamples.WorkStepEventsExample),
            UsageTopic(S.WorkStepFinishTitle, S.WorkStepFinishGuide, UsageExamples.WorkStepFinishExample),
            UsageTopic(S.WorkStepStreamTitle, S.WorkStepStreamGuide, UsageExamples.WorkStepStreamExample),
        ),
        requirements = listOf(
            WidgetRequirement("STEP-01", S.WorkStepEventsTitle, S.WorkStepEventsCheck),
            WidgetRequirement("STEP-02", S.WorkStepFinishTitle, S.WorkStepFinishCheck),
            WidgetRequirement("STEP-03", S.WorkStepStreamTitle, S.WorkStepStreamGuide),
        ),
        api = listOf(
            ApiParameter("step: WorkStep", S.WorkStepApiStep),
            ApiParameter("modifier: Modifier = Modifier", S.ApiModifier, inOverview = false),
            ApiParameter("expanded: Boolean? = null", S.AiWorkOpen),
            ApiParameter("onExpandedChange: ((Boolean) → Unit)? = null", S.ApiOnExpandedChange),
            ApiParameter("services: ChatServices = ChatServices()", S.AiWorkServices, inOverview = false),
            ApiParameter("onAction: (ChatAction) → Unit = {}", S.AiWorkAction, inOverview = false),
        ),
        parts = listOf(
            ApiOverload("WorkStep", listOf(
                ApiParameter("id: String", S.WorkStepApiId),
                ApiParameter("title: String", S.WorkStepApiTitle),
                ApiParameter("status: WorkStatus", S.WorkStepApiStatus),
                ApiParameter("events: List<ToolEvent> = emptyList()", S.WorkStepApiEvents),
                ApiParameter("summary: String? = null", S.WorkStepApiSummary),
            )),
        ),
        tokens = listOf(Token.LabelText, Token.Caption, Token.Gap, Token.Secondary, Token.Error, Token.Fast, Token.Slow),
    ),
)

@Composable
private fun Example() {
    var expanded by rememberExampleValue("state", true)
    LocalPlayback.current?.frame?.let { frame ->
        SideEffect { expanded = frame.progress >= .5f }
    }
    var custom by rememberExampleValue<String?>("title", null)
    var status by rememberExampleValue("status", WorkStatus.Completed)
    var summary by rememberExampleValue("summary", true)
    val title = custom ?: S.ChatDemoStepTwo.text
    val result = if (summary) S.ChatDemoReady.text else null
    val check = S.ChatDemoEvent.text
    val output = S.ChatDemoDetails.text
    val review = S.ChatDemoReview.text
    val step = WorkStep("preview", title, status, listOf(
        ToolEvent("layout", check, status, content = listOf(ToolContent.Text(output))),
        ToolEvent("review", review, WorkStatus.Completed, content = listOf(ToolContent.Code("check()"))),
    ), result)
    StatePreview(
        expanded, listOf(true to S.Expanded, false to S.Collapsed), { expanded = it },
        properties = {
            PropertyText("title", title) { custom = it }
            PropertyChoice("status", status, WorkStatus.entries.map { it to it.name }) { status = it }
            PropertyToggle("summary", summary) { summary = it }
        },
        code = {
            """var open by remember { mutableStateOf($expanded) }
AuroraWorkStep(
    step = WorkStep("preview", ${title.kotlinLiteral()}, WorkStatus.$status, listOf(
        ToolEvent("layout", ${check.kotlinLiteral()}, WorkStatus.$status,
            content = listOf(ToolContent.Text(${output.kotlinLiteral()}))),
        ToolEvent("review", ${review.kotlinLiteral()}, WorkStatus.Completed,
            content = listOf(ToolContent.Code("check()"))),
    ), summary = ${result?.kotlinLiteral() ?: "null"}),
    expanded = open,
    onExpandedChange = { open = it },
)"""
        },
    ) {
        Box(Modifier.widthIn(max = 520.dp).fillMaxWidth().workPreviewSize().heightIn(min = 182.dp)) {
            AuroraWorkStep(step, Modifier.testTag("work-step-demo"), expanded, { expanded = it })
        }
    }
}
