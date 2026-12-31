package ru.aequicor.uikit.pages.agent_chat

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Canvas
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.drawscope.CanvasDrawScope
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import ru.aequicor.uikit.chat.*
import ru.aequicor.uikit.pages.ai_chat.work_history.NotesRun
import ru.aequicor.uikit.tokens.AuroraColors
import ru.aequicor.uikit.tokens.GalleryLanguage
import ru.aequicor.uikit.tokens.AuroraStrings as S

internal enum class Scenario(val label: S) {
    Conversation(S.ChatConversation),
    Empty(S.ChatEmpty),
    Running(S.ChatDemoPending),
    Draft(S.ChatDraft),
    Files(S.ChatFiles),
    Questions(S.ChatQuestion),
    Permission(S.ChatPermission),
    Partial(S.ChatDemoPartial),
    Unknown(S.ChatDemoUnknownState),
    Failure(S.ChatStatusError),
    Stopped(S.ChatDemoStopped),
    Offline(S.ChatDemoOff),
    Child(S.ChatSubagents),
    Settings(S.ChatDemoParams),
    Suggestions(S.ChatDemoAuto),
    Markdown(S.ChatDemoMarkdown),
    Diagram(S.ChatDemoDiagram),
    Source(S.ChatSource),
    Diff(S.ChatDiff),
    Stream(S.StreamingTextTitle),
    FullRun(S.NotesMock),
    SentReply(S.ChatReplySentStage),
}

internal fun reportImage(colors: AuroraColors): ImageBitmap {
    val image = ImageBitmap(600, 320)
    CanvasDrawScope().draw(Density(1f), LayoutDirection.Ltr, Canvas(image), Size(600f, 320f)) {
        drawRect(colors.surfaceContainer)
        for (y in 0..4) drawLine(colors.border, Offset(42f, 40f + y * 60f), Offset(562f, 40f + y * 60f), 2f)
        listOf(142f, 187f, 220f, 194f, 227f, 239f).forEachIndexed { i, h ->
            val x = 51f + i * 88
            drawRect(colors.primaryContainer, Offset(x, 280f - h), Size(64f, h))
            drawRect(colors.primary, Offset(x, 280f - h * .78f), Size(64f, h * .78f))
        }
    }
    return image
}

internal class Examples(val language: GalleryLanguage, val image: ImageBitmap) {
    fun t(label: S) = label.resolve(language)
    val report = ChatFile(
        "report", "Release.md", "text/markdown",
        ("# " + t(S.ChatDemoReportName) + "\n\n" + t(S.ChatDemoSummary) + "\n\n" + t(S.ChatDemoNext)).encodeToByteArray(),
        description = t(S.ChatDemoFileContent), canLink = true,
    )
    val picture = ChatFile("chart", "Results.png", "image/png", image.encodeChatPng(),
        preview = image, description = t(S.ChatDemoChart), canLink = true)
    val settings = ChatSettings(
        ChatConfiguration("studio", "core", t(S.ChatNormal)),
        listOf(
            ChatEngine("studio", "AI Studio", listOf(
                ChatModel("core", "Aurora", listOf(t(S.ChatNormal), t(S.ChatHigh))),
                ChatModel("lite", "Aurora Mini"),
            )),
            ChatEngine("local", t(S.ChatDemoLocal), listOf(ChatModel("local", "Local"))),
        ),
    )
    val questions = AgentRequest(RequestKey("agent", "release"), listOf(
        ChatQuestion("platform", t(S.ChatDemoAsk), listOf("Desktop", "Android", "Web"), multiple = true),
        ChatQuestion("path", t(S.ChatDemoPath)),
        ChatQuestion("notes", t(S.ChatFileDescription), required = false),
    ))
    val permission = AgentRequest(RequestKey("agent", "save"), permission = PermissionDetails(
        t(S.ChatDemoWrite), "reports/Release.md", "write", t(S.ChatDemoOnce),
        linkedMapOf("allow" to t(S.ChatAllowOnce), "deny" to t(S.ChatReject)),
    ))

    val notes by lazy { NotesRun(language) }

    fun steps(running: Boolean, includeChild: Boolean = true): List<WorkStep> {
        val last = if (running) WorkStatus.Running else WorkStatus.Completed
        return listOf(
            WorkStep("build", t(S.ChatDemoStepOne), WorkStatus.Completed, listOf(
                ToolEvent("compile", "Gradle", WorkStatus.Completed, ToolKind.Execute,
                    content = listOf(ToolContent.Console("./gradlew :androidApp:assembleDebug", "BUILD SUCCESSFUL"))),
            )),
            WorkStep("tests", t(S.ChatDemoStepTwo), last, listOf(
                ToolEvent("test", "Compose UI", last, ToolKind.Execute,
                    content = listOf(ToolContent.Console("./gradlew :desktopApp:test"), ToolContent.Diff("+ Android\n+ Desktop\n+ Web"))),
                ToolEvent("inspect", t(S.ChatDemoEvent), last,
                    content = listOf(ToolContent.Markdown(t(S.ChatDemoDetails))),
                    subagentId = if (includeChild) "inspector" else null),
            )),
            WorkStep("thinking", notes.plan.title, WorkStatus.Completed, listOf(notes.plan)),
        )
    }

    fun sample(scenario: Scenario): ChatSnapshot {
        val user = UserMessage("question", ChatDraft(t(S.ChatDemoPrompt)), "10:24")
        val answer = AgentMessage("result", t(S.ChatDemoSummary) + "\n\n" + t(S.ChatDemoNext), "10:25", steps = steps(false))
        val child = ChatSubagent("inspector", t(S.ChatDemoSub), WorkStatus.Completed,
            history = listOf(AgentMessage("report-child", t(S.ChatDemoDetails), "10:25", files = listOf(picture))))
        val snapshot = ChatSnapshot(
            "sandbox", listOf(user, answer), settings = settings, subagents = listOf(child),
            capabilities = ChatCapabilities(allowDeferredReading = true, inlineImageBytes = 1_048_576),
        )
        fun working() = snapshot.copy(
            messages = listOf(user, answer.copy(status = ReplyStatus.Running, text = "", interim = t(S.ChatDemoWorkBody),
                steps = steps(true))), turn = ChatTurn(ChatAttempt(snapshot.chatId, 0), user.id, answer.id),
        )
        return when (scenario) {
            Scenario.Conversation -> snapshot
            Scenario.SentReply -> {
                val status = answer.copy(text = t(S.ChatReplyJumpSource))
                val source = MessageReference(status.id, status.text, t(S.ChatAgent))
                fun request(id: String, time: String, text: String) = UserMessage(id, ChatDraft(text), time)
                snapshot.copy(messages = listOf(
                    user, status,
                    request("prepare", "10:26", t(S.ChatDemoReport)),
                    AgentMessage("platforms", t(S.ChatDemoAsk), "10:27"),
                    request("targets", "10:28", "Desktop, Android, Web"),
                    AgentMessage("plan", t(S.ChatPlanReply), "10:29"),
                    request("narrow", "10:30", t(S.ChatReplyJumpPrompt)),
                    AgentMessage("screen", t(S.ChatDemoDetails), "10:31"),
                    request("compare", "10:32", t(S.ChatReplyJumpCheck)),
                    AgentMessage("chart", t(S.ChatDemoReady), "10:33", files = listOf(picture.copy(name = "UI.png"), report)),
                    UserMessage("sent", ChatDraft(t(S.ChatReplyJumpBody), replyTo = source), "10:34"),
                ))
            }
            Scenario.FullRun -> snapshot.copy(
                messages = listOf(user.copy(content = ChatDraft(notes.question))),
                subagents = emptyList(),
                turn = ChatTurn(ChatAttempt(snapshot.chatId, 0), user.id, "notes-result"),
            )
            Scenario.Stream -> snapshot.copy(
                messages = listOf(user, AgentMessage("result", status = ReplyStatus.Running, interim = "")),
                turn = ChatTurn(ChatAttempt(snapshot.chatId, 0), user.id, answer.id),
            )
            Scenario.Diff -> snapshot.copy(messages = listOf(
                user.copy(content = ChatDraft(t(S.ChatDiffRequest))),
                AgentMessage("patch", "```diff\n@@ build.gradle.kts @@\n- retries = 0\n+ retries = 2\n  verbose = true\n```",
                    "10:25", status = ReplyStatus.Failed, error = t(S.ChatDiffError), retryAllowed = true),
            ))
            Scenario.Empty -> snapshot.copy(messages = emptyList())
            Scenario.Failure -> snapshot.copy(messages = listOf(user.copy(
                delivery = Delivery.Failed, retryAllowed = true, error = t(S.ChatDemoFail),
            )))
            Scenario.Running -> working()
            Scenario.Offline -> working().copy(disconnected = t(S.ChatDisconnected))
            Scenario.Stopped -> snapshot.copy(messages = listOf(user, answer.copy(status = ReplyStatus.Stopped,
                canContinue = true, text = t(S.ChatDemoSummary))))
            Scenario.Child -> snapshot.copy(messages = listOf(user, answer.copy(
                text = t(S.ChatDemoDetails), steps = listOf(
                    WorkStep("agent", child.title, WorkStatus.Completed, listOf(
                        ToolEvent("child", t(S.ChatDemoEvent), WorkStatus.Completed, subagentId = child.id),
                    )),
                ),
            )))
            Scenario.Settings -> snapshot.copy(settings = settings.copy(error = t(S.ChatDemoConfigError)))
            Scenario.Draft -> {
                val draft = ChatDraft(t(S.ChatDemoInput) + "\n").quote(MessageReference("result", t(S.ChatDemoSummary), t(S.ChatAgent)))
                snapshot.copy(draft = draft.replace(draft.selection, t(S.ChatDemoSource)))
            }
            Scenario.Files -> snapshot.copy(
                messages = listOf(user, answer.copy(text = t(S.ChatDemoReady), files = listOf(report, picture))),
                draft = ChatDraft(files = listOf(picture)),
            )
            Scenario.Questions -> working().copy(requests = RequestQueue(listOf(questions, permission)))
            Scenario.Permission -> working().copy(requests = RequestQueue(listOf(permission)))
            Scenario.Partial, Scenario.Unknown -> {
                val state = AgentChatState(working())
                state.enqueue(questions.copy(questions = questions.questions.take(2)))
                state.choose(AnswerKey(questions.key, "platform"), "Desktop")
                state.goTo(1)
                state.answer(AnswerKey(questions.key, "path"), "./reports")
                val action = checkNotNull(state.submit())
                state.receipt(action.attempt, mapOf(
                    action.answers.first().key to AnswerResult(RequestOutcome.Accepted),
                    action.answers.last().key to if (scenario == Scenario.Partial)
                        AnswerResult(RequestOutcome.Rejected, t(S.ChatDemoPathError), true)
                    else AnswerResult(RequestOutcome.Unknown),
                ))
                state.snapshot
            }
            Scenario.Suggestions -> snapshot.copy(draft = ChatDraft("@"))
            Scenario.Markdown -> {
                val table = "| ${t(S.ChatDemoStep)} | ${t(S.ChatDemoProgress)} |\n| --- | --- |\n" +
                    "| ${t(S.ChatDemoBuild)} | 100% |\n| ${t(S.ChatDemoChecks)} | 80% |"
                val code = "```kotlin\nval targets = listOf(\"Android\", \"Web\")\n```"
                snapshot.copy(messages = listOf(user, answer.copy(text = "$table\n\n$code")),
                    draft = ChatDraft("$table\n\n"))
            }
            Scenario.Diagram, Scenario.Source -> {
                val diagram = "```mermaid\ngraph LR\nBuild --> Test\n```"
                snapshot.copy(messages = listOf(user, answer.copy(text = diagram)),
                    draft = ChatDraft("$diagram\n\n"))
            }
        }
    }

    val completions = listOf(
        CompletionSource(setOf('@', '#', '№', '/')) { query ->
            val items = when (query.trigger) {
                '@' -> listOf(
                    CompletionItem("readme", "README.md", t(S.ChatProjectFiles), CompletionAction.Link("project:README.md")),
                    CompletionItem("notes", "Notes.md", t(S.ChatSessionFiles), CompletionAction.Link("session:Notes.md")),
                    CompletionItem("chart", picture.name, t(S.ChatSavedFiles), CompletionAction.Attach(picture)),
                )
                '#' , '№' -> listOf(
                    CompletionItem("review", t(S.ChatDemoReview), t(S.ChatSkills), CompletionAction.Link("skill:review")),
                    CompletionItem("summary", t(S.ChatDemoReportName), t(S.ChatSnippets), CompletionAction.Insert(t(S.ChatDemoReport))),
                )
                else -> listOf(CompletionItem("summary", t(S.ChatDemoReportName), t(S.ChatCommands),
                    CompletionAction.Custom("report", t(S.ChatDemoReport))))
            }
            items.filter { it.title.contains(query.term, ignoreCase = true) || it.id.contains(query.term, ignoreCase = true) }
        },
    )
}
