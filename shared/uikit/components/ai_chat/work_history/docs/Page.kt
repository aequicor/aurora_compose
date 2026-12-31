package ru.aequicor.uikit.pages.ai_chat.work_history

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import ru.aequicor.uikit.motion.streamReduced
import ru.aequicor.uikit.tokens.LocalGalleryLanguage
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import ru.aequicor.uikit.components.ai_chat.*
import ru.aequicor.uikit.chat.*
import ru.aequicor.uikit.gallery.*
import ru.aequicor.uikit.gallery.motion.rememberExampleValue
import ru.aequicor.uikit.motion.smoothContentSize
import ru.aequicor.uikit.tokens.AuroraStrings as S

import ru.aequicor.uikit.pages.motion.aiChatHistoryMotion

internal val page = Page(
    addedAt = kotlin.time.Instant.parse("2026-12-31T06:32:38Z"),
    section = aiChat.section,
    group = aiChat,
    title = S.ChatHistory,
    codeName = "AuroraWorkHistory",
    description = S.WorkHistoryDescription,
    searchAliases = S.WorkHistoryKeywords,
    content = { Example() },
    preview = { Compact() },
    includes = listOf(
        "work-step", "tool-call", "thinking", "tool-result",
        "tool-output", "streaming-text",
    ),
    related = listOf("agent-chat", "todo-list"),
    spec = Specification(
        anatomy = S.WorkHistoryAnatomy,
        variants = S.WorkHistoryVariants,
        states = S.WorkHistoryStates,
        behavior = S.WorkHistoryBehavior,
        motion = aiChatHistoryMotion,
        keyboard = S.WorkHistoryKeyboard,
        accessibility = S.WorkHistoryAccessibility,
        sizing = ComponentSizing(S.AiWorkWidth, S.WorkHistoryHeight, S.AiWorkPadding),
        usage = listOf(
            UsageTopic(S.WorkHistoryRevealTitle, S.WorkHistoryRevealGuide, UsageExamples.WorkHistoryRevealExample),
            UsageTopic(S.WorkHistorySummaryTitle, S.WorkHistorySummaryGuide, UsageExamples.WorkHistorySummaryExample),
        ),
        requirements = listOf(
            WidgetRequirement("WORK-01", S.WorkHistoryRevealTitle, S.WorkHistoryRevealCheck),
            WidgetRequirement("WORK-02", S.WorkHistorySummaryTitle, S.WorkHistorySummaryCheck),
            WidgetRequirement("WORK-03", S.NotesCheck, S.NotesCheckRule),
        ),
        api = listOf(
            ApiParameter("steps: List<WorkStep>", S.WorkHistoryStepsApi),
            ApiParameter("modifier: Modifier = Modifier", S.ApiModifier, inOverview = false),
            ApiParameter("title: String? = null", S.WorkHistoryTitleApi),
            ApiParameter("expanded: Boolean? = null", S.AiWorkOpen),
            ApiParameter("onExpandedChange: ((Boolean) → Unit)? = null", S.ApiOnExpandedChange),
            ApiParameter("services: ChatServices = ChatServices()", S.AiWorkServices, inOverview = false),
            ApiParameter("onAction: (ChatAction) → Unit = {}", S.AiWorkAction, inOverview = false),
        ),
        tokens = listOf(Token.Surface, Token.Border, Token.LabelText, Token.Caption, Token.Gap, Token.Fast, Token.Slow),
    ),
)

@Composable
private fun Compact() {
    val steps = listOf(WorkStep("review", S.ChatDemoStepOne.text, WorkStatus.Completed,
        summary = S.ChatDemoDetails.text))
    Box(Modifier.widthIn(max = 310.dp).fillMaxWidth().height(154.dp)) {
        AuroraWorkHistory(steps, expanded = true)
    }
}

@Composable
private fun Example() {
    var expanded by rememberExampleValue("state", true)
    var showRun by rememberExampleValue("run", false)
    val language = LocalGalleryLanguage.current
    val run = remember(language) { NotesRun(language) }
    val playback = if (showRun) rememberNotesPlayback(run) else null
    var custom by rememberExampleValue<String?>("title", null)
    var running by rememberExampleValue("running", false)
    var summary by rememberExampleValue("summary", true)
    val title = custom ?: S.ChatHistory.text
    val status = if (running) WorkStatus.Running else WorkStatus.Completed
    val check = S.ChatDemoStepOne.text
    val verify = S.ChatDemoEvent.text
    val result = S.ChatDemoDetails.text
    val summaryText = if (summary) result else null
    val steps = playback?.frame(run, streamReduced())?.steps ?: listOf(
        WorkStep("thinking", run.plan.title, WorkStatus.Completed, listOf(run.plan)),
        WorkStep("build", check, WorkStatus.Completed,
            listOf(ToolEvent("read", S.Inspect.text, WorkStatus.Completed, "build.gradle.kts", tool = ToolKind.Read)),
            summaryText),
        WorkStep("tests", S.ChatDemoStepTwo.text, status, listOf(
            ToolEvent("verify", verify, status, result),
            ToolEvent("task", S.ChatDemoReview.text, WorkStatus.Completed, "check()", OutputKind.Code),
        )),
    )
    StatePreview(
        if (showRun) "notes" else if (expanded) "open" else "closed",
        listOf("open" to S.Expanded, "closed" to S.Collapsed, "notes" to S.NotesMock),
        { mode -> showRun = mode == "notes"; expanded = mode != "closed" },
        properties = {
            PropertyText("title", title) { custom = it }
            PropertyToggle("expanded", expanded) { expanded = it }
            PropertyToggle("running", running, enabled = !showRun) { running = it }
            PropertyToggle("summary", summary, enabled = !showRun) { summary = it }
        },
        code = { historyCode(steps, title, expanded) },
    ) {
        Column(Modifier.widthIn(max = 560.dp).fillMaxWidth().smoothContentSize().heightIn(min = 236.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)) {
            if (playback != null) NotesControls(playback, run)
            key(showRun, playback?.epoch) {
                val viewport = if (showRun) Modifier.heightIn(max = 446.dp).verticalScroll(rememberScrollState()) else Modifier
                Box(viewport) {
                    AuroraWorkHistory(steps, Modifier.testTag("work-history-demo"), title, expanded, { expanded = it })
                }
            }
        }
    }
}

/** The code tab captures the same instant and the same stable identities as the live example. */
private fun historyCode(steps: List<WorkStep>, title: String, expanded: Boolean) = buildString {
    appendLine("var open by remember { mutableStateOf($expanded) }")
    appendLine("AuroraWorkHistory(")
    appendLine("    steps = listOf(")
    for (step in steps) {
        appendLine("        WorkStep(${step.id.kotlinLiteral()}, ${step.title.kotlinLiteral()}, WorkStatus.${step.status},")
        appendLine("            events = listOf(")
        for (event in step.events) {
            appendLine("                ToolEvent(${event.id.kotlinLiteral()}, ${event.title.kotlinLiteral()}, WorkStatus.${event.status},")
            appendLine("                    details = ${event.details.kotlinLiteral()}, kind = OutputKind.${event.kind},")
            event.command?.let { appendLine("                    command = ${it.kotlinLiteral()},") }
            event.subagentId?.let { appendLine("                    subagentId = ${it.kotlinLiteral()},") }
            appendLine("                    tool = ToolKind.${event.tool}),")
        }
        appendLine("            ),")
        step.summary?.let { appendLine("            summary = ${it.kotlinLiteral()},") }
        appendLine("        ),")
    }
    appendLine("    ),")
    appendLine("    title = ${title.kotlinLiteral()},")
    appendLine("    expanded = open,")
    appendLine("    onExpandedChange = { open = it },")
    append(")")
}
