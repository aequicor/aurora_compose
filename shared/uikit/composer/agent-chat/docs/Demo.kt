package ru.aequicor.uikit.pages.agent_chat

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.flow.collect
import ru.aequicor.uikit.pages.ai_chat.work_history.*
import ru.aequicor.uikit.chat.*
import ru.aequicor.uikit.components.ai_chat.WorkEntry
import ru.aequicor.uikit.components.ai_chat.workMessage
import ru.aequicor.uikit.icons.AuroraIcons
import ru.aequicor.uikit.gallery.*
import ru.aequicor.uikit.motion.replayStream
import ru.aequicor.uikit.motion.StageHandoffScenario
import ru.aequicor.uikit.gallery.motion.LocalPlayback
import ru.aequicor.uikit.motion.streamReduced
import ru.aequicor.uikit.theme.Aurora
import ru.aequicor.uikit.tokens.LocalGalleryLanguage
import ru.aequicor.uikit.tokens.AuroraStrings as S

private fun AgentChatState.updateExamples(previous: ChatSnapshot, next: ChatSnapshot, stream: AgentMessage?) {
    val localized = snapshot.messages.map { current ->
        if (stream != null && current is AgentMessage && current.id == stream.id && current.status == stream.status) {
            return@map stream
        }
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
    val examples by rememberUpdatedState(data)
    var thinkingFrame by remember(scenario) { mutableStateOf<ThinkingFrame?>(null) }
    var state by remember(scenario) { mutableStateOf(AgentChatState(seed)) }
    val player = if (scenario == Scenario.FullRun) rememberNotesPlayback(data.notes) else null
    var previous by remember(scenario) { mutableStateOf(seed) }
    if (previous !== seed) SideEffect {
        state.updateExamples(previous, seed, data.streamMessage(scenario, thinkingFrame))
        previous = seed
    }
    val scope = rememberCoroutineScope()
    val files = rememberChatFileAccess()
    var renamed by remember(scenario) { mutableStateOf<String?>(null) }
    val modes = remember(scenario) { mutableStateMapOf<String, String>() }
    val liveOutput = remember(scenario) { mutableStateMapOf<String, Boolean>() }
    val engine = state.snapshot.settings?.applied?.engine
    var pendingMode by remember(state, engine) { mutableStateOf<String?>(null) }
    val selectedMode = modes[engine] ?: "execute"
    LaunchedEffect(state, engine, pendingMode) {
        val request = pendingMode ?: return@LaunchedEffect
        delay(400)
        if (engine != null && state.snapshot.idle && state.snapshot.settings?.applied?.engine == engine) {
            modes[engine] = request
        }
        pendingMode = null
    }

    val reduce = streamReduced()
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
            // Insert the first reply on Play, through the same path as subsequent revisions.
            snapshotFlow {
                if (!player.playing && player.position == 0 && player.elapsed == 0) null
                else player.frame(run, reduce)
            }.collect { frame ->
                if (frame == null) return@collect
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
        if (scenario != Scenario.Stream && scenario != Scenario.DoubleThinking) return@LaunchedEffect
        val turn = state.snapshot.turn ?: return@LaunchedEffect
        var revision = 0L
        fun update(message: AgentMessage) {
            val active = state.snapshot.turn
            if (active?.attempt == turn.attempt && !active.stopping) {
                state.receive(turn.attempt, ++revision, message)
            }
        }
        if (!reduce && scenario == Scenario.DoubleThinking) {
            for (part in ThinkingPart.entries) {
                val text = examples.thinkingText(part)
                replayStream(text) { prefix ->
                    thinkingFrame = ThinkingFrame(part, prefix.length, text.length)
                    update(examples.doubleThinking(thinkingFrame))
                }
            }
        } else if (!reduce) {
            val live = examples.streamReply.copy(text = "", status = ReplyStatus.Running)
            replayStream(live.interim.orEmpty()) { update(live.copy(interim = it)) }
            replayStream(examples.streamReply.text) { update(examples.streamReply.copy(text = it, status = ReplyStatus.Running)) }
        }
        thinkingFrame = null
        update(checkNotNull(examples.streamMessage(scenario, null)))
    }

    fun play(turn: ChatTurn, result: String, planning: Boolean = false) {
        val owner = state
        scope.launch {
            delay(220)
            owner.delivery(turn.attempt)
            fun publish(entries: List<WorkEntry>, done: Boolean = false): Boolean {
                val active = owner.snapshot.turn ?: return false
                if (active.attempt != turn.attempt || active.stopping || state !== owner) return false
                owner.receive(turn.attempt, active.lastRevision + 1, workMessage(
                    turn.replyId, entries, if (done) ReplyStatus.Completed else ReplyStatus.Running,
                    time = if (done) "10:26" else "",
                ))
                return true
            }
            val complete = if (planning) emptyList() else data.items(false, includeChild = false)
            for ((index, item) in complete.withIndex()) {
                val ticks = if (reduce) 1 else 10
                for (tick in 0..ticks) {
                    val partial = item.copy(event = item.event.streaming(tick.toFloat() / ticks))
                    if (!publish(complete.take(index) + partial)) return@launch
                    delay(if (reduce) 600 else 125)
                }
            }
            val parts = result.chunked(5)
            parts.forEachIndexed { index, _ ->
                delay(105)
                if (!publish(complete + WorkEntry.Text("answer", result.take((index + 1) * 5)), index == parts.lastIndex)) return@launch
            }
        }
    }

    fun completeIfReady(text: String) {
        val turn = state.snapshot.turn ?: return
        if (state.requests.pending.isEmpty()) play(turn, text)
    }

    @Composable
    fun Chat(layout: Modifier) {
        CompositionLocalProvider(LocalLiveToolOutput provides (liveOutput[engine] == true)) {
            AuroraAgentChat(state, onAction = { action ->
                when (action) {
                    is ChatAction.Send -> {
                        val planning = selectedMode == "plan"
                        play(action.turn, data.t(if (planning) S.ChatPlanReply else S.ChatDemoReceipt), planning)
                    }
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
            }, modifier = layout, slots = ChatSlots(showDraftFileActions = true), header = ChatHeader(
                project = "Heartbeat-v2",
                title = renamed ?: data.t(S.ChatDemoTitle),
                contextPercent = 20,
                onRename = { renamed = it },
                mode = engine?.let { id ->
                    ChatAgentMode(
                        engineId = id, selected = selectedMode, pending = pendingMode,
                        choices = linkedMapOf("execute" to S.ChatModeExecute.text, "plan" to S.ChatModePlan.text),
                        descriptions = mapOf("execute" to S.ChatExecuteHint.text, "plan" to S.ChatPlanHint.text),
                        onSelect = { choice ->
                            if (pendingMode == null && state.snapshot.idle) pendingMode = choice
                        },
                    )
                },
                engineSettings = { id ->
                    val live = liveOutput[id] == true
                    ChatButton(S.ChatLiveOutput.text, Modifier.fillMaxWidth().testTag("header-live-output").semantics { selected = live }, selected = live,
                        icon = if (live) AuroraIcons.Check else ChatIcons.Square) {
                        liveOutput[id] = !live
                    }
                },
            ), services = ChatServices(
                files = files, completions = data.completions, clock = { "10:26" },
                diagrams = if (scenario == Scenario.Diagram) sampleDiagramRenderer() else null,
            ))
        }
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
    val handoff = LocalPlayback.current?.frame?.takeIf { it.scenario == StageHandoffScenario }
    StatePreview(
        if (handoff == null) scenario else Scenario.DoubleThinking, Scenario.entries.map { it to it.label }, { scenario = it },
        properties = {}, code = { exampleCode }, screen = true,
    ) {
        if (handoff == null) key(scenario) { LocalChat(scenario, Modifier.fillMaxSize()) }
        else {
            val message = workMessage("story", stageHandoffEntries(handoff), ReplyStatus.Running)
            val state = remember { AgentChatState(ChatSnapshot("story", listOf(message))) }
            SideEffect { state.updatePresentation(messages = listOf(message)) }
            AuroraAgentChat(state, {}, Modifier.fillMaxSize(), backdropColor = Aurora.colors.chatBackdrop,
                slots = ChatSlots(readOnly = true, top = {}))
        }
    }
}

@Composable
internal fun AgentChatPreview() {
    LocalChat(Scenario.Empty, Modifier.fillMaxWidth().height(200.dp))
}
