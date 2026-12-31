package ru.aequicor.uikit.pages.agent_chat

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.flow.collect
import ru.aequicor.uikit.pages.ai_chat.work_history.*
import ru.aequicor.uikit.chat.*
import ru.aequicor.uikit.gallery.*
import ru.aequicor.uikit.motion.replayStream
import ru.aequicor.uikit.motion.streamReduced
import ru.aequicor.uikit.theme.Aurora
import ru.aequicor.uikit.tokens.LocalGalleryLanguage
import ru.aequicor.uikit.tokens.AuroraStrings as S

private fun AgentChatState.updateExamples(previous: ChatSnapshot, next: ChatSnapshot) {
    val localized = snapshot.messages.map { current ->
        val original = previous.messages.find { it.id == current.id }
        val replacement = next.messages.find { it.id == current.id }
        if (replacement == null || current != original) current else replacement
    }
    val requests = snapshot.requests.pending.map { old ->
        next.requests.pending.find { it.key == old.key } ?: old
    }
    updatePresentation(messages = localized, subagents = next.subagents, requests = requests,
        settings = if (snapshot.settings == previous.settings) next.settings else snapshot.settings)
}

@Composable
private fun LocalChat(scenario: Scenario, modifier: Modifier) {
    val language = LocalGalleryLanguage.current
    val colors = Aurora.colors
    val image = remember(colors) { reportImage(colors) }
    val data = remember(language, image) { Examples(language, image) }
    val seed = remember(data, scenario) { data.sample(scenario) }
    var state by remember(scenario) { mutableStateOf(AgentChatState(seed)) }
    val player = if (scenario == Scenario.FullRun) rememberNotesPlayback(data.notes) else null
    var previous by remember(scenario) { mutableStateOf(seed) }
    if (previous !== seed) SideEffect { state.updateExamples(previous, seed); previous = seed }
    val scope = rememberCoroutineScope()
    val files = rememberChatFileAccess()

    val reduce = streamReduced()
    val examples by rememberUpdatedState(data)
    if (player != null) {
        val turn = state.snapshot.turn?.takeIf { it.replyId == "notes-result" }
        LaunchedEffect(state, data, turn?.attempt, reduce, player) {
            val run = data.notes
            if (turn == null) {
                // Changing locale after completion must not restart the run.
                if (player.finished) {
                    val final = run.frame(run.total, 1f)
                    state.updatePresentation(
                        messages = state.snapshot.messages.map {
                            if (it.id == "notes-result") final.message(it.id) else it
                        },
                        subagents = final.agents,
                    )
                }
                return@LaunchedEffect
            }
            snapshotFlow { player.frame(run, reduce) }.collect { frame ->
                val active = state.snapshot.turn
                if (active?.attempt != turn.attempt || active.stopping) return@collect
                if (state.snapshot.subagents != frame.agents) {
                    state.updatePresentation(subagents = frame.agents)
                }
                state.receive(active.attempt, active.lastRevision + 1, frame.message(active.replyId))
            }
        }
    }
    LaunchedEffect(state, scenario) {
        if (scenario != Scenario.Stream) return@LaunchedEffect
        val turn = state.snapshot.turn ?: return@LaunchedEffect
        var revision = 0L
        val log = listOf(S.StreamingTextDemoA, S.StreamingTextDemoB, S.StreamingTextDemoC,
            S.StreamingTextDemoD, S.StreamingTextDemoE, S.StreamingTextDemoF)
        fun activity() = log.joinToString("\n", transform = examples::t)
        fun update(interim: String, text: String = "", done: Boolean = false) {
            val active = state.snapshot.turn
            if (active?.attempt == turn.attempt && !active.stopping) {
                state.receive(turn.attempt, ++revision, AgentMessage(turn.replyId, text, "10:26",
                    status = if (done) ReplyStatus.Completed else ReplyStatus.Running,
                    interim = interim))
            }
        }
        if (!reduce) {
            replayStream(activity()) { update(it) }
            replayStream(examples.t(S.StreamingTextDemoG)) { update(activity(), it) }
        }
        update(activity(), examples.t(S.StreamingTextDemoG), done = true)
    }

    fun play(turn: ChatTurn, result: String) {
        scope.launch {
            delay(220)
            state.delivery(turn.attempt)
            val parts = result.chunked(5)
            parts.forEachIndexed { index, _ ->
                delay(105)
                val current = state.snapshot.turn
                if (current?.attempt != turn.attempt || current.stopping) return@launch
                val finished = index == parts.lastIndex
                state.receive(turn.attempt, current.lastRevision + 1, AgentMessage(
                    turn.replyId, result.take((index + 1) * 5), "10:26", steps = data.steps(!finished),
                    status = if (finished) ReplyStatus.Completed else ReplyStatus.Running,
                ))
            }
        }
    }

    fun completeIfReady(text: String) {
        val turn = state.snapshot.turn ?: return
        if (state.requests.pending.isEmpty()) play(turn, text)
    }

    @Composable
    fun Chat(layout: Modifier) {
        AuroraAgentChat(state, onAction = { action ->
            when (action) {
                is ChatAction.Send -> play(action.turn, data.t(S.ChatDemoReceipt))
                is ChatAction.Resume -> if (player != null && action.turn.replyId == "notes-result") {
                    if (!player.playing) player.toggle()
                } else play(action.turn, data.t(S.ChatDemoResume) + "\n" + data.t(S.ChatDemoNext))
                is ChatAction.Stop -> scope.launch {
                    val turn = state.snapshot.turn ?: return@launch
                    if (turn.replyId == "notes-result") player?.pause()
                    delay(260)
                    if (state.snapshot.turn?.attempt == action.attempt) {
                        state.requests.pending.forEach { state.closeRequest(it.key) }
                        state.receive(action.attempt, Long.MAX_VALUE,
                            AgentMessage(turn.replyId, status = ReplyStatus.Stopped, canContinue = true))
                    }
                }
                is ChatAction.Submit -> scope.launch {
                    delay(380)
                    state.receipt(action.attempt, action.answers.associate { it.key to AnswerResult(RequestOutcome.Accepted) })
                    val decision = action.answers.firstOrNull()?.decision
                    completeIfReady(data.t(when (decision) {
                        "allow" -> S.ChatDemoApproval
                        "deny" -> S.ChatDemoRejected
                        else -> S.ChatDemoAfter
                    }))
                }
                is ChatAction.CheckAnswer -> {
                    state.resolve(action.key, AnswerResult(RequestOutcome.Accepted))
                    completeIfReady(data.t(S.ChatDemoAfter))
                }
                is ChatAction.ApplySettings -> scope.launch { delay(250); state.settingsApplied(action.attempt) }
                is ChatAction.LoadSettings -> state.settingsLoaded(data.settings)
                is ChatAction.Reconnect -> { state.connection(null); completeIfReady(data.t(S.ChatDemoResume)) }
                is ChatAction.RetryAttachment -> state.attach(action.file.copy(error = null, progress = null))
                is ChatAction.OpenLink -> if (action.url.startsWith("project:") || action.url.startsWith("session:")) {
                    state.attach(data.report.copy(id = action.url, name = action.url.substringAfter(':')))
                }
                is ChatAction.OpenSource, is ChatAction.OpenSubagent, is ChatAction.Completion -> Unit
            }
        }, modifier = layout, services = ChatServices(
            files = files, completions = data.completions, clock = { "10:26" },
            diagrams = if (scenario == Scenario.Diagram) sampleDiagramRenderer() else null,
        ))
    }
    if (player == null) Chat(modifier) else {
        Column(modifier.background(colors.background), verticalArrangement = Arrangement.spacedBy(Aurora.spacing.extraSmall)) {
            val snapshot = state.snapshot
            val active = snapshot.turn
            val allowed = snapshot.settings?.pending == null && (active == null ||
                active.replyId == "notes-result" && !active.stopping)
            NotesControls(player, data.notes, Modifier.padding(horizontal = Aurora.spacing.small), enabled = allowed,
                canSeek = allowed && active != null, onStart = {
                when {
                    player.finished -> {
                        val next = seed.copy(draft = state.draft, settings = snapshot.settings)
                        state = AgentChatState(next)
                        player.restart()
                    }
                    active == null -> {
                        if (state.resume("notes-result") != null) player.toggle()
                    }
                    else -> player.toggle()
                }
            })
            Chat(Modifier.fillMaxWidth().weight(1f))
        }
    }
}

@Composable
internal fun AgentChatDemo() {
    var scenario by remember { mutableStateOf(Scenario.Conversation) }
    StatePreview(
        scenario, Scenario.entries.map { it to it.label }, { scenario = it },
        properties = {}, code = { exampleCode }, screen = true,
    ) {
        key(scenario) { LocalChat(scenario, Modifier.fillMaxSize()) }
    }
}

@Composable
internal fun AgentChatPreview() {
    LocalChat(Scenario.Empty, Modifier.fillMaxWidth().height(200.dp))
}
