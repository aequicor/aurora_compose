package ru.aequicor.uikit.chat

import ru.aequicor.uikit.tokens.AuroraInternalApi
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.runtime.*
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.unit.IntRect
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.withContext
import ru.aequicor.uikit.i18n.ai_chat.AuroraStrings as S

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
    private val extensions: State<ChatSlots>? = null,
) {
    private val defaults = ChatSlots()
    val slots get() = extensions?.value ?: defaults
    val services get() = dependencies.value
    val editable get() = !slots.readOnly && child == null && state.snapshot.capabilities.inputEnabled

    fun openResult(messageId: String?, file: ChatFile) {
        val owner = file.ownerMessageId ?: messageId
        if (slots.tryOpenFile?.invoke(owner, file) != true) preview = file
    }

    fun disclosureChanged(messageId: String, expanded: Boolean, step: String? = null, event: String? = null) {
        if (child == null) slots.onWorkExpanded?.invoke(messageId, expanded, step, event)
    }
    var visibleBounds by mutableStateOf(IntRect.Zero)
    var barBounds by mutableStateOf(IntRect.Zero)
    var toolbarAtEnd by mutableStateOf(false)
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
    private var choosing by mutableStateOf(false)
    val importing get() = choosing || slots.attachmentImporting
    val canEditFiles get() = editable && !slots.attachmentImporting && state.snapshot.capabilities.attachments
    val acceptsFiles get() = canEditFiles && slots.attachmentEnabled
    var applyingMode by mutableStateOf(false)
    var review by mutableStateOf<List<ChatFile>>(emptyList())
    var preview by mutableStateOf<ChatFile?>(null)
    var editFile by mutableStateOf<ChatFile?>(null)
    private val disclosures = mutableMapOf<Pair<String?, String>, WorkDisclosure>()
    val typing = DraftTyping()
    var protectingDraftSelection = false
    val selection = TranscriptSelection()
    val navigation = ReferenceNavigation()

    // The host may restore an expanded group before any of its rows have
    // entered the viewport. Initialize once, then only apply changed snapshots.
    private var appliedWork: Set<ChatWorkKey>? = slots.expandedWork
    private var groupedWork = appliedWork?.groupBy(ChatWorkKey::messageId)

    fun disclosure(id: String, running: Boolean) =
        disclosures.getOrPut(child to id) {
            WorkDisclosure(running).also { work ->
                if (child == null) groupedWork?.let { work.restore(it[id].orEmpty()) }
            }
        }

    fun syncWork(next: Set<ChatWorkKey>?) {
        if (next == appliedWork) return
        val previous = groupedWork
        val groups = next?.groupBy(ChatWorkKey::messageId)
        groupedWork = groups
        appliedWork = next
        disclosures.forEach { (address, work) ->
            if (address.first != null) return@forEach
            val id = address.second
            if (groups == null) work.controlled = false
            else if (previous == null || previous[id] != groups[id]) work.restore(groups[id].orEmpty())
        }
    }

    val shown = state.snapshot.messages.mapTo(mutableSetOf()) { it.id }

    fun emit(effect: ChatAction?) { if (effect != null) host.value(effect) }
    fun focusInput() { if (editable) input.requestFocus() }

    fun focusAfterMenu() {
        if (!editable) return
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
        if (!editable || applyingMode || importing || review.isNotEmpty()) return
        val effect = state.send(services.clock(), slots.retainDraftOnSend) ?: return
        if (!slots.retainDraftOnSend) owned.clear()
        typing.cancel()
        navigation.cancel()
        selection.clear()
        emit(effect)
        if (!hasFeed) return
        reading.following = true
        scope.launch { feed.scrollToItem(0) }
    }

    fun jump(reference: MessageReference) {
        val open = slots.onOpenSource
        if (child == null && open != null) {
            navigation.cancel()
            open(reference)
        } else reveal(reference)
    }

    fun reveal(reference: MessageReference) {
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
                        if (agent.hasWorkHistory) work.open = true
                        work.interimOpen = true
                    }
                }
                navigation.pending = ReferenceJump(id, reference.target)
            }
        }
    }

    /** Only imports accepted in this editor are ours to release. Reattaching a
     * file from history never transfers ownership of its source to the editor. */
    private val owned = mutableMapOf<String, ChatFile>()

    fun attach(file: ChatFile, imported: ChatFile? = null) {
        if (!acceptsFiles) {
            if (imported != null) discard(imported)
            return
        }
        val host = slots.onFilesAdded
        if (host != null) {
            host(listOf(file))
            return
        }
        if (imported != null) owned[file.id] = imported
        state.attach(file)
    }

    fun removeFile(id: String) {
        if (!canEditFiles) return
        val host = slots.onFileRemoved
        if (host != null) host(id) else {
            state.removeFile(id)
            owned.remove(id)?.let(::discard)
        }
    }

    fun discard(file: ChatFile) {
        val release = services.files?.discard ?: return
        perform { withContext(NonCancellable) { release(file) } }
    }

    fun importFiles(operation: suspend () -> List<ChatFile>) {
        if (importing || !acceptsFiles) return
        choosing = true
        scope.launch {
            try {
                val files = operation()
                if (files.isNotEmpty()) {
                    val host = slots.onFilesAdded
                    when {
                        !acceptsFiles -> files.forEach(::discard)
                        host != null -> host(files)
                        else -> review = review + files
                    }
                }
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: Exception) {
                notice = S.ChatInputFailed
            } finally {
                choosing = false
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

@AuroraInternalApi
val LocalLiveToolOutput = staticCompositionLocalOf { false }

@Stable
@AuroraInternalApi
class WorkDisclosure(initiallyRunning: Boolean) {
    internal val liveHover by lazy { MutableInteractionSource() }

    var open by mutableStateOf(initiallyRunning)
    var running by mutableStateOf(initiallyRunning)
    var interimOpen by mutableStateOf<Boolean?>(null)
    val steps = mutableStateMapOf<String, Boolean>()
    val events = mutableStateMapOf<Pair<String, String>, Boolean>()

    internal var controlled by mutableStateOf(false)

    internal fun restore(keys: List<ChatWorkKey>) {
        controlled = true
        open = running || keys.any { it.stepId == null }
        val activeSteps = mutableSetOf<String>()
        val activeEvents = mutableSetOf<Pair<String, String>>()
        for (key in keys) {
            val step = key.stepId ?: continue
            if (key.eventId == null) activeSteps.add(step) else activeEvents.add(step to key.eventId)
        }
        // Leave identical entries in place. Mutating the entire map on every
        // token would invalidate every observing lazy interval.
        steps.keys.toList().filterNot(activeSteps::contains).forEach(steps::remove)
        events.keys.toList().filterNot(activeEvents::contains).forEach(events::remove)
        activeSteps.forEach { steps[it] = true }
        activeEvents.forEach { events[it] = true }
    }

    fun expanded(step: String, event: ToolEvent, live: Boolean): Boolean =
        events[step to event.id] ?: (!controlled && live && event.status == WorkStatus.Running &&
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
