package ru.aequicor.uikit.chat

import androidx.compose.runtime.*
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.unit.IntRect
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import ru.aequicor.uikit.tokens.AuroraStrings as S

/** An embedded part keeps its own transient UI state without owning a conversation feed. */
@Composable
internal fun rememberStandaloneChatUi(
    state: AgentChatState,
    onAction: (ChatAction) -> Unit,
    services: ChatServices,
): ChatUi = key(state) {
    val scope = rememberCoroutineScope()
    val actions = rememberUpdatedState(onAction)
    val dependencies = rememberUpdatedState(services)
    remember(state, scope, actions, dependencies) {
        ChatUi(state, scope, actions, dependencies, hasFeed = false)
    }
}

/** Presentation-only state scoped to the visible instance, not serialized with the conversation. */
@Stable
internal class ChatUi(
    val state: AgentChatState,
    val scope: CoroutineScope,
    private val host: State<(ChatAction) -> Unit>,
    private val dependencies: State<ChatServices>,
    private val hasFeed: Boolean = true,
) {
    val services get() = dependencies.value
    var visibleBounds by mutableStateOf(IntRect.Zero)
    var barBounds by mutableStateOf(IntRect.Zero)
    val input = FocusRequester()
    var menuFocusRequest by mutableIntStateOf(0)
        private set
    val reading = ReadingPosition()
    val feed get() = reading.list
    private var childId by mutableStateOf<String?>(null)
    var child: String?
        get() = childId
        set(value) {
            if (value != childId) navigation.cancel()
            childId = value
        }
    var notice by mutableStateOf<S?>(null)
    var importing by mutableStateOf(false)
    var applyingMode by mutableStateOf(false)
    var review by mutableStateOf<List<ChatFile>>(emptyList())
    var preview by mutableStateOf<ChatFile?>(null)
    var editFile by mutableStateOf<ChatFile?>(null)
    private val disclosures = mutableMapOf<Pair<String?, String>, WorkDisclosure>()
    val typing = DraftTyping()
    var protectingDraftSelection = false
    val selection = TranscriptSelection()
    val navigation = ReferenceNavigation()

    fun disclosure(id: String, running: Boolean) =
        disclosures.getOrPut(child to id) { WorkDisclosure(running) }

    val shown = state.snapshot.messages.mapTo(mutableSetOf()) { it.id }

    fun emit(effect: ChatAction?) { if (effect != null) host.value(effect) }
    fun focusInput() { if (child == null) input.requestFocus() }

    fun focusAfterMenu() {
        if (child != null) return
        input.requestFocus()
        menuFocusRequest++
    }

    /** Dismiss just the uppermost source. Preserve typed text, selection, and attachments. */
    fun dismissDraftContext() {
        val draft = state.draft
        when {
            draft.replyTo != null -> state.editDraft(draft.copy(replyTo = null))
            draft.editingId != null -> state.editDraft(draft.copy(editingId = null))
            else -> return
        }
        focusInput()
    }

    fun send() {
        if (applyingMode || importing || review.isNotEmpty()) return
        val effect = state.send(services.clock()) ?: return
        typing.cancel()
        navigation.cancel()
        selection.clear()
        emit(effect)
        if (!hasFeed) return
        reading.following = true
        scope.launch { feed.scrollToItem(0) }
    }

    fun jump(reference: MessageReference) {
        navigation.cancel()
        val id = reference.sourceId
        // Message ids are local to a transcript. A child can contain the
        // same key as its parent and must not navigate the parent by mistake.
        val messages = if (child == null) state.snapshot.messages
            else state.snapshot.subagents.firstOrNull { it.id == child }?.history.orEmpty()
        val destination = messages.firstOrNull { it.id == id }
        when {
            id == null -> notice = S.ChatUnavailable
            !hasFeed -> emit(ChatAction.OpenSource(state.chatId, id))
            destination == null -> {
                notice = S.ChatUnavailable
                emit(ChatAction.OpenSource(state.chatId, id))
            }
            else -> {
                selection.clear()
                val agent = destination as? AgentMessage
                if (agent != null) {
                    val work = disclosure(id, agent.status == ReplyStatus.Running)
                    // The reply may have finished while its row was offscreen.
                    // Apply the automatic fold before the user's explicit reveal.
                    work.update(agent.status == ReplyStatus.Running)
                    work.reveal(reference.target)
                    if (reference.target.part == MessagePart.Interim) {
                        if (agent.steps.isNotEmpty()) work.open = true
                        work.interimOpen = true
                    }
                }
                navigation.pending = ReferenceJump(id, reference.target)
            }
        }
    }

    fun importFiles(operation: suspend () -> List<ChatFile>) {
        if (importing || !state.snapshot.capabilities.attachments) return
        importing = true
        scope.launch {
            try {
                val files = operation()
                if (files.isNotEmpty() && state.snapshot.capabilities.attachments) review = review + files
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: Exception) {
                notice = S.ChatInputFailed
            } finally {
                importing = false
            }
        }
    }

    fun perform(operation: suspend () -> Unit) {
        scope.launch {
            try { operation() }
            catch (cancelled: CancellationException) { throw cancelled }
            catch (_: Exception) { notice = S.ChatInputFailed }
        }
    }
}

internal val LocalLiveToolOutput = staticCompositionLocalOf { false }

@Stable
internal class WorkDisclosure(initiallyRunning: Boolean) {
    var open by mutableStateOf(initiallyRunning)
    var running by mutableStateOf(initiallyRunning)
    var interimOpen by mutableStateOf<Boolean?>(null)
    val steps = mutableStateMapOf<String, Boolean>()
    val events = mutableStateMapOf<Pair<String, String>, Boolean>()

    fun expanded(step: String, event: ToolEvent, live: Boolean): Boolean =
        events[step to event.id] ?: (live && event.status == WorkStatus.Running &&
            event.kind != ToolKind.Think && event.hasOutput)

    fun fullyExpanded(history: List<WorkStep>, touch: Boolean): Boolean = open && history.all { step ->
        val visible = step.standalone(touch) || !step.expandable || steps[step.id] == true ||
            (step.status == WorkStatus.Running && steps[step.id] == null)
        visible && step.events.all { !it.disclosable || events[step.id to it.id] == true }
    }

    fun setAll(history: List<WorkStep>, value: Boolean) {
        if (running) return
        open = value
        for (step in history) {
            if (step.expandable) steps[step.id] = value
            for (event in step.events) {
                if (event.disclosable) events[step.id to event.id] = value
            }
        }
    }

    fun reveal(target: MessageTarget) {
        if (target.part == MessagePart.History || target.stepId != null) open = true
        val step = target.stepId ?: return
        steps[step] = true
        if (target.eventId != null && target.part != MessagePart.Tool) events[step to target.eventId] = true
    }

    /** Keep manual choices, not the transient "currently active" expansion. */
    fun update(active: Boolean) {
        if (active != running) {
            running = active
            open = active
            if (active) interimOpen = null
        }
    }
}

internal val WorkStep.expandable get() = events.isNotEmpty()
internal fun WorkStep.standalone(touch: Boolean) =
    !touch && events.size == 1 && status != WorkStatus.Running
internal val ToolEvent.hasOutput get() = content.any { it is ToolContent.File || it is ToolContent.Image || it is ToolContent.Console || it.body.isNotEmpty() }
internal val ToolEvent.disclosable get() = hasOutput || (kind != ToolKind.Think && subagentId == null)
