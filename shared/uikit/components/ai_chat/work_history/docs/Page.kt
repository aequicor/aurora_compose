package ru.aequicor.uikit.pages.ai_chat.work_history

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import ru.aequicor.uikit.motion.AnswerHandoffScenario
import ru.aequicor.uikit.motion.LongAnswerHandoffScenario
import ru.aequicor.uikit.motion.ThinkingCompletionScenario
import ru.aequicor.uikit.motion.StageHandoffScenario
import ru.aequicor.uikit.motion.MotionFrame
import ru.aequicor.uikit.motion.thinkingTail
import ru.aequicor.uikit.motion.streamReduced
import ru.aequicor.uikit.tokens.LocalGalleryLanguage
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import ru.aequicor.uikit.components.ai_chat.*
import ru.aequicor.uikit.chat.*
import ru.aequicor.uikit.gallery.*
import ru.aequicor.uikit.gallery.motion.LocalPlayback
import ru.aequicor.uikit.gallery.motion.rememberExampleValue
import ru.aequicor.uikit.motion.workPreviewSize
import ru.aequicor.uikit.tokens.AuroraStrings as S

import ru.aequicor.uikit.pages.motion.aiChatHistoryMotion

private val historyOptions = listOf(
    ApiParameter("modifier: Modifier = Modifier", S.ApiModifier, inOverview = false),
    ApiParameter("title: String? = null", S.WorkHistoryTitleApi),
    ApiParameter("expanded: Boolean? = null", S.AiWorkOpen),
    ApiParameter("onExpandedChange: ((Boolean) → Unit)? = null", S.ApiOnExpandedChange),
    ApiParameter("services: ChatServices = ChatServices()", S.AiWorkServices, inOverview = false),
    ApiParameter("onAction: (ChatAction) → Unit = {}", S.AiWorkAction, inOverview = false),
)

internal val page = Page(
    addedAt = kotlin.time.Instant.parse("2026-12-31T06:32:38Z"),
    section = aiChat.section,
    group = aiChat,
    title = S.AgentResponseTitle,
    codeName = "AuroraAgentResponse",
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
            WidgetRequirement("WORK-04", S.WorkBoundaryTitle, S.WorkBoundaryRule),
            WidgetRequirement("WORK-05", S.ChatTimelineSpacingTitle, S.ChatTimelineSpacingRule),
        ),
        api = listOf(
            ApiParameter("message: AgentMessage", S.ChatMessageApiMessage),
        ) + historyOptions,
        parts = listOf(
            ApiOverload("AuroraWorkHistory", listOf(
                ApiParameter("steps: List<WorkStep>", S.WorkHistoryStepsApi),
            ) + historyOptions),
            ApiOverload("AuroraWorkHistoryWithAnswer", listOf(
                ApiParameter("message: AgentMessage", S.ChatMessageApiMessage),
            ) + historyOptions),
            ApiOverload("workMessage", listOf(
                ApiParameter("id: String", S.WorkReplyIdApi),
                ApiParameter("entries: List<WorkEntry>", S.WorkEntriesApi),
                ApiParameter("status: ReplyStatus = ReplyStatus.Completed", S.WorkReplyStatusApi),
                ApiParameter("time: String = \"\"", S.WorkTimeApi),
            )),
            ApiOverload("WorkEntry.Item", listOf(
                ApiParameter("event: ToolEvent", S.AiToolOutputApiEvent),
                ApiParameter("stageTitle: String = event.title", S.WorkStepApiTitle),
            )),
            ApiOverload("WorkEntry.Text", listOf(
                ApiParameter("id: String", S.TodoApiId),
                ApiParameter("text: String", S.ThinkingApiText),
            )),
        ),
        tokens = listOf(Token.Surface, Token.Border, Token.LabelText, Token.Caption, Token.Gap, Token.Fast, Token.Slow),
    ),
)

@Composable
private fun Compact() {
    val review = ToolEvent("review", S.ChatDemoReview.text, WorkStatus.Completed,
        content = listOf(ToolContent.Text(S.ChatDemoDetails.text)))
    val message = workMessage("history", listOf(WorkEntry.Item(review, S.ChatDemoStepOne.text),
        WorkEntry.Text("answer", S.ChatDemoReady.text)))
    Box(Modifier.widthIn(max = 310.dp).fillMaxWidth().heightIn(min = 154.dp).workPreviewSize()) {
        var open by remember { mutableStateOf(true) }
        AuroraAgentResponse(message, expanded = open, onExpandedChange = { open = it })
    }
}

/** Scrub the same ordered events in the chat and the standalone history. */
@Composable
internal fun stageHandoffEntries(frame: MotionFrame): List<WorkEntry> {
    val title = S.ChatToolReason.text
    val first = S.StreamingTextDemoB.text
    val second = S.StreamingTextDemoD.text
    val summary = S.ChatThinkingSummary.text
    fun thought(id: String, text: String, stageTitle: String) = WorkEntry.Item(
        ToolEvent(id, title, WorkStatus.Completed, ToolKind.Think, listOf(ToolContent.Markdown(text))), stageTitle)
    return buildList {
        add(thought("layout", first, S.ChatThinkingLayout.text))
        if (frame.progress > 0f) add(WorkEntry.Text("summary", summary))
        if (frame.properties.getValue("nextStage") > 0f) add(thought("themes", second, S.ChatThinkingThemes.text))
    }
}

@Composable
fun answerEntries() = listOf(
    WorkEntry.Item(ToolEvent("layout", S.ChatDemoEvent.text, WorkStatus.Completed)),
    WorkEntry.Text("layout-result", S.ChatDemoDetails.text),
    WorkEntry.Item(ToolEvent("review", S.ChatDemoReview.text, WorkStatus.Completed)),
    WorkEntry.Text("review-result", S.ChatDemoAfter.text),
    WorkEntry.Item(ToolEvent("report", S.ChatDemoReportName.text, WorkStatus.Completed)),
    WorkEntry.Text("answer", S.ChatDemoReady.text),
)

@Composable
fun longAnswerEntries(): List<WorkEntry> {
    val report = listOf(
        "**${S.NotesFinal1.text}**",
        "## ${S.WorkAnswerChanges.text}",
        listOf(S.NotesFinal2.text, S.NotesFinal3.text, S.NotesFinal4.text, S.NotesFinal5.text,
            S.NotesFinal6.text).joinToString("\n"),
        "## ${S.NotesReproduce.text}",
        S.NotesFinal7.text,
        "## ${S.NotesRetest.text}",
        "```sh\nnpm test -- searchNotes\n```",
        S.NotesFinal8.text,
    ).joinToString("\n\n")
    return listOf(
        WorkEntry.Item(ToolEvent("mobile", S.NotesMobile.text, WorkStatus.Completed)),
        WorkEntry.Text("mobile-result", S.ChatDemoDetails.text),
        WorkEntry.Item(ToolEvent("tests", S.NotesTests.text, WorkStatus.Completed)),
        WorkEntry.Text("tests-result", S.ChatDemoAfter.text),
        WorkEntry.Item(ToolEvent("build", S.NotesDelivery.text, WorkStatus.Completed)),
        WorkEntry.Text("answer", report),
    )
}

@Composable
private fun Example() {
    var expanded by rememberExampleValue("state", true)
    val transport = LocalPlayback.current
    val inspected = transport?.frame
    val answer = inspected?.takeIf {
        it.scenario == LongAnswerHandoffScenario || it.scenario == AnswerHandoffScenario
    }
    // Touching the preview releases the player before the scroll gesture is recognised.
    // Keep the selected document and its completion state under manual control.
    var retainedReport by rememberExampleValue("retainedReport", false)
    val longAnswer = answer?.scenario == LongAnswerHandoffScenario ||
        (inspected == null && transport?.scenario == LongAnswerHandoffScenario && retainedReport)
    val handoff = inspected?.takeIf { it.scenario == StageHandoffScenario }
    val completion = inspected?.takeIf { it.scenario == ThinkingCompletionScenario }
    inspected?.takeIf { it.scenario == "cascade" }?.let { frame ->
        SideEffect { expanded = frame.progress >= .5f }
    }
    var showRun by rememberExampleValue("run", false)
    val language = LocalGalleryLanguage.current
    val run = remember(language) { NotesRun(language) }
    val showNotes = showRun && answer == null && completion == null && handoff == null
    val player = if (showRun) rememberNotesPlayback(run) else null
    LaunchedEffect(player, showNotes) {
        if (!showNotes) player?.pause()
    }
    val playback = player?.takeIf { showNotes }
    val answerRunning = answer?.properties?.get("handoff") == 0f
    val open = if (answer != null) answerRunning else completion != null || handoff != null || expanded
    var custom by rememberExampleValue<String?>("title", null)
    var running by rememberExampleValue("running", false)
    var summary by rememberExampleValue("summary", true)
    if (answer?.scenario == LongAnswerHandoffScenario) SideEffect {
        retainedReport = true
        showRun = false
        expanded = answerRunning
        running = answerRunning
    }
    val frame = playback?.frame(run, streamReduced())
    val working = if (answer != null) answerRunning else completion != null || handoff != null || running
    val status = if (working) WorkStatus.Running else WorkStatus.Completed
    val entries = if (longAnswer) longAnswerEntries()
    else if (answer != null) answerEntries()
    else if (handoff != null) stageHandoffEntries(handoff)
    else if (completion != null) {
        val thought = if (completion.thinkingTail == 1f) WorkStatus.Running else WorkStatus.Completed
        listOf(
            WorkEntry.Item(ToolEvent("read", "NotesList.tsx", WorkStatus.Completed, ToolKind.Read), S.NotesFilters.text),
            WorkEntry.Item(ToolEvent("thinking", S.ChatToolReason.text, thought, ToolKind.Think,
                listOf(ToolContent.Markdown(S.ThinkingDemoPlan.text)))),
            WorkEntry.Item(ToolEvent("edit", "searchNotes.ts", WorkStatus.Waiting, ToolKind.Edit)),
        )
    } else frame?.entries ?: buildList {
        add(WorkEntry.Item(run.plan))
        if (summary) add(WorkEntry.Text("plan", S.ChatDemoAfter.text))
        add(WorkEntry.Item(ToolEvent("read", S.Inspect.text, WorkStatus.Completed, ToolKind.Read,
            content = listOf(ToolContent.Text("build.gradle.kts"))), S.ChatDemoStepOne.text))
        add(WorkEntry.Item(ToolEvent("verify", S.ChatDemoEvent.text, status, content = listOf(ToolContent.Text(S.ChatDemoDetails.text)))))
        add(WorkEntry.Item(ToolEvent("task", S.ChatDemoReview.text, status, content = listOf(ToolContent.Code("check()")))))
        if (!running || summary) add(WorkEntry.Text("answer", S.ChatDemoReady.text))
    }
    val message = frame?.history ?: workMessage("history", entries,
        if (working) ReplyStatus.Running else ReplyStatus.Completed)
    val title = custom ?: workTitle(message.steps.size)
    StatePreview(
        if (showNotes) "notes" else if (open) "open" else "closed",
        listOf("open" to S.Expanded, "closed" to S.Collapsed, "notes" to S.NotesMock),
        { mode ->
            retainedReport = false
            showRun = mode == "notes"
            expanded = mode != "closed"
        },
        properties = {
            PropertyText("title", title) { custom = it }
            PropertyToggle("expanded", open) { expanded = it }
            PropertyToggle("running", working, enabled = !showNotes) {
                running = it
                if (summary) expanded = it
            }
            PropertyToggle("summary", completion == null && summary, enabled = !showNotes) { summary = it }
        },
        code = { historyCode(entries, message, title, open) },
    ) {
        Column(Modifier.widthIn(max = 560.dp).fillMaxWidth().workPreviewSize().heightIn(min = 236.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)) {
            if (playback != null) NotesControls(playback, run)
            key(showNotes, playback?.epoch, completion != null, handoff != null, longAnswer, answer?.scenario == AnswerHandoffScenario) {
                val viewport = if (showNotes) Modifier.heightIn(max = 446.dp).verticalScroll(rememberScrollState()) else Modifier
                Box(viewport) {
                    AuroraAgentResponse(message, Modifier.testTag("work-history-demo"), title, if (answer != null || showNotes) null else open, { expanded = it })
                }
            }
        }
    }
}

/** The code tab captures the same instant and the same stable identities as the live example. */
private fun historyCode(entries: List<WorkEntry>, message: AgentMessage, title: String, expanded: Boolean) = buildString {
    appendLine("var open by remember { mutableStateOf($expanded) }")
    appendLine("val entries = listOf(")
    for (entry in entries) when (entry) {
        is WorkEntry.Text -> appendLine("    WorkEntry.Text(${entry.id.kotlinLiteral()}, ${entry.text.kotlinLiteral()}),")
        is WorkEntry.Item -> {
            val event = entry.event
            appendLine("    WorkEntry.Item(")
            appendLine("        ToolEvent(${event.id.kotlinLiteral()}, ${event.title.kotlinLiteral()}, WorkStatus.${event.status},")
            appendLine("            kind = ToolKind.${event.kind},")
            if (event.content.isNotEmpty()) {
                appendLine("            content = listOf(")
                for (block in event.content) {
                    val value = when (block) {
                        is ToolContent.Console -> "Console(${block.command.kotlinLiteral()}, ${block.output.kotlinLiteral()})"
                        is ToolContent.Markdown -> "Markdown(${block.text.kotlinLiteral()})"
                        is ToolContent.Diff -> "Diff(${block.text.kotlinLiteral()})"
                        is ToolContent.Text -> "Text(${block.text.kotlinLiteral()})"
                        is ToolContent.Code -> "Code(${block.text.kotlinLiteral()}, ${block.language.kotlinLiteral()})"
                        else -> error("Unexpected block in the offline transcript")
                    }
                    appendLine("                ToolContent.$value,")
                }
                appendLine("            ),")
            }
            event.subagentId?.let { appendLine("            subagentId = ${it.kotlinLiteral()},") }
            appendLine("        ),")
            appendLine("        stageTitle = ${entry.stageTitle.kotlinLiteral()},")
            appendLine("    ),")
        }
    }
    appendLine(")")
    appendLine("val message = workMessage(${message.id.kotlinLiteral()}, entries, ReplyStatus.${message.status}, ${message.time.kotlinLiteral()})")
    appendLine("AuroraAgentResponse(")
    appendLine("    message, title = ${title.kotlinLiteral()},")
    appendLine("    expanded = open, onExpandedChange = { open = it },")
    append(")")
}
