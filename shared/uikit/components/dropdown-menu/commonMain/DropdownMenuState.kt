package ru.aequicor.uikit.components.dropdown

import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEvent
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.isAltPressed
import androidx.compose.ui.input.key.isCtrlPressed
import androidx.compose.ui.input.key.isMetaPressed
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.key.utf16CodePoint
import androidx.compose.ui.input.pointer.PointerType
import androidx.compose.ui.layout.LayoutCoordinates
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.TimeMark
import kotlin.time.TimeSource
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import ru.aequicor.uikit.primitives.FocusVisibility

internal fun FocusRequester.requestFocusCatching() {
    try {
        requestFocus()
    } catch (_: IllegalStateException) {
        // The target may not be attached or placed yet (for example while a panel is opening).
    }
}

internal enum class MenuFocusTarget {
    First,
    Last,
    Panel,
    None,
}

internal enum class MenuItemKind {
    Item,
    Checkbox,
    Radio,
    SubTrigger,
}

@Stable
internal class MenuItemEntry(val kind: MenuItemKind) {
    val focusRequester = FocusRequester()
    val bringIntoViewRequester = BringIntoViewRequester()
    var textValue: String = ""
    var enabled: Boolean = true
    var onClick: () -> Unit = {}
    var onKeySelect: () -> Unit = {}
    var tone: AuroraDropdownMenuTone = AuroraDropdownMenuTone.Default
    var coords: LayoutCoordinates? = null
}

@Stable
internal class PanelPlacementState {
    var placement by mutableStateOf<MenuPlacement?>(null)
    internal var rawPlacement: MenuPlacement? = null

    internal fun update(next: MenuPlacement) {
        rawPlacement = next
        if (placement != next) placement = next
    }

    internal fun reset() {
        rawPlacement = null
        if (placement != null) placement = null
    }
}

internal class MenuGrace {
    private var polygon: List<Offset> = emptyList()
    private var start: TimeMark? = null

    fun set(points: List<Offset>) {
        polygon = points
        start = TimeSource.Monotonic.markNow()
    }

    fun clear() {
        polygon = emptyList()
        start = null
    }

    fun consumeIfInside(point: Offset): Boolean {
        val mark = start ?: return false
        if (mark.elapsedNow() >= SubmenuGraceDuration) {
            clear()
            return false
        }
        return pointInPolygon(point, polygon)
    }
}

internal val SubmenuOpenDelay = 100.milliseconds
internal val SubmenuGraceDuration = 300.milliseconds
private val TypeaheadResetDuration = 500.milliseconds

@Stable
internal class SubmenuState(
    val id: String,
    val parent: MenuLevelState,
) {
    private val root: DropdownMenuRootState get() = parent.root

    /** Trigger row entry, registered by the submenu trigger composable. */
    var triggerEntry by mutableStateOf<MenuItemEntry?>(null)

    /** Level created by the submenu content; null while the content is not composed. */
    var level: MenuLevelState? = null

    private var hoverJob: Job? = null

    val isOpen: Boolean
        get() = parent.isPresent && parent.openSubId == id

    fun panelWindowRect(): Rect? = level?.placementState?.placement?.toRect()

    fun scheduleHoverOpen() {
        if (hoverJob != null) return
        hoverJob = parent.scope.launch {
            delay(SubmenuOpenDelay)
            hoverJob = null
            if (parent.isPresent && parent.openSubId == null) {
                parent.setOpenSubmenu(id, MenuFocusTarget.None, instant = false)
            }
        }
    }

    fun cancelHover() {
        hoverJob?.cancel()
        hoverJob = null
    }

    fun hasPendingHover(): Boolean = hoverJob != null

    fun setOpen(
        open: Boolean,
        focus: MenuFocusTarget = MenuFocusTarget.None,
        instant: Boolean? = null,
    ) {
        cancelHover()
        if (open) {
            if (!parent.isPresent) return
            val now = instant ?: (focus != MenuFocusTarget.None)
            val alreadyOpen = isOpen
            parent.setOpenSubmenu(id, focus, now)
            if (focus != MenuFocusTarget.None) {
                level?.let { level ->
                    root.keyRouter.setActive(level)
                    if (alreadyOpen) level.focusInitial(focus)
                }
            }
        } else if (isOpen) {
            parent.closeSubmenu(instant ?: false)
        }
    }
}

@Stable
internal class MenuKeyRouter {
    var rootLevel: MenuLevelState? = null
        private set
    var activeLevel: MenuLevelState? = null
        private set

    fun attachRoot(level: MenuLevelState) {
        rootLevel = level
        activeLevel = level
    }

    fun detachRoot(level: MenuLevelState) {
        if (rootLevel === level) {
            rootLevel = null
            if (activeLevel?.root === level.root) activeLevel = null
        }
    }

    fun setActive(level: MenuLevelState) {
        activeLevel = level
    }

    fun onSubmenuClosed(closed: MenuLevelState?) {
        if (closed == null) return
        val active = activeLevel
        if (active != null && active.isDescendantOrSelfOf(closed)) {
            activeLevel = closed.parent ?: rootLevel
        }
    }

    fun handleKey(event: KeyEvent): Boolean {
        var level = activeLevel ?: rootLevel ?: return false
        while (!level.isPresent) {
            level = level.parent ?: return false
        }
        return level.handleKey(event)
    }
}

@Stable
internal class MenuLevelState(
    val root: DropdownMenuRootState,
    val parent: MenuLevelState?,
    val subId: String?,
    val scope: CoroutineScope,
) {
    val panelFocusRequester = FocusRequester()
    val scrollState = ScrollState(0)
    val placementState = PanelPlacementState()
    val grace = MenuGrace()
    val entries = mutableListOf<MenuItemEntry>()
    val itemBounds = mutableStateMapOf<MenuItemEntry, Rect>()
    val subLevels = mutableMapOf<String, MenuLevelState>()
    val subStates = mutableMapOf<String, SubmenuState>()

    var openSubId by mutableStateOf<String?>(null)
    var subFocus by mutableStateOf(MenuFocusTarget.None)
    var subInstant by mutableStateOf(false)
    var activeEntry by mutableStateOf<MenuItemEntry?>(null)
    var panelFocused by mutableStateOf(false)
    var glide by mutableStateOf(true)
    var verticalPaddingPx: Int = 0
    var hoverReady: Boolean = false
    private var lastHoverUptime: Long = Long.MIN_VALUE

    private var contentCoords: LayoutCoordinates? = null
    private var typeaheadQuery: String = ""
    private var typeaheadMark: TimeMark? = null

    val isPresent: Boolean
        get() = if (parent == null) root.open else parent.isPresent && parent.openSubId == subId

    fun isDescendantOrSelfOf(ancestor: MenuLevelState): Boolean {
        var level: MenuLevelState? = this
        while (level != null) {
            if (level === ancestor) return true
            level = level.parent
        }
        return false
    }

    fun prepareForOpen() {
        activeEntry = null
        panelFocused = false
        glide = true
        openSubId = null
        subFocus = MenuFocusTarget.None
        subInstant = false
        grace.clear()
        typeaheadQuery = ""
        typeaheadMark = null
        hoverReady = false
        lastHoverUptime = Long.MIN_VALUE
    }

    /**
     * Hover updates are delivered as Enter/Move pairs for a real pointer movement, and are also
     * re-sent synthetically by Compose when the panel appears or relayouts under a stationary
     * pointer. Only the first event of a real movement gets a fresh uptime, so duplicates and
     * synthetic updates are dropped instead of stealing keyboard focus from the panel.
     */
    fun shouldProcessHover(uptimeMillis: Long): Boolean {
        if (!hoverReady) {
            lastHoverUptime = uptimeMillis
            return false
        }
        if (uptimeMillis == lastHoverUptime) return false
        lastHoverUptime = uptimeMillis
        return true
    }

    fun registerItem(entry: MenuItemEntry) {
        if (entries.none { it === entry }) {
            entries.add(entry)
            entry.coords?.let { updateItemLayout(entry, it) }
        }
    }

    fun unregisterItem(entry: MenuItemEntry) {
        entries.remove(entry)
        itemBounds.remove(entry)
        if (activeEntry === entry) activeEntry = null
    }

    fun setContentCoords(coords: LayoutCoordinates?) {
        contentCoords = coords
        entries.forEach { recomputeBounds(it) }
        if (coords == null) itemBounds.clear()
    }

    fun updateItemLayout(entry: MenuItemEntry, coords: LayoutCoordinates) {
        entry.coords = coords
        recomputeBounds(entry)
    }

    private fun recomputeBounds(entry: MenuItemEntry) {
        val content = contentCoords ?: return
        val child = entry.coords ?: return
        if (!content.isAttached || !child.isAttached) return
        val rect = try {
            content.localBoundingBoxOf(child, clipBounds = false)
        } catch (_: IllegalStateException) {
            return
        }
        if (itemBounds[entry] != rect) itemBounds[entry] = rect
    }

    fun enabledEntries(): List<MenuItemEntry> {
        val ordered = if (entries.all { itemBounds[it] != null }) {
            entries.sortedBy { itemBounds[it]?.top ?: Float.MAX_VALUE }
        } else {
            entries
        }
        return ordered.filter { it.enabled }
    }

    fun focusEntry(entry: MenuItemEntry, fromKeyboard: Boolean) {
        if (fromKeyboard) glide = false
        panelFocused = false
        activeEntry = entry
        root.keyRouter.setActive(this)
        entry.focusRequester.requestFocusCatching()
    }

    fun focusPanel() {
        activeEntry = null
        panelFocused = true
        root.keyRouter.setActive(this)
        panelFocusRequester.requestFocusCatching()
    }

    fun onPanelFocused() {
        if (!isPresent) return
        if (activeEntry != null) activeEntry = null
        panelFocused = true
        root.keyRouter.setActive(this)
    }

    fun onItemFocused(entry: MenuItemEntry) {
        if (!isPresent) return
        if (!entry.enabled && entry.kind != MenuItemKind.SubTrigger) return
        if (activeEntry !== entry) {
            activeEntry = entry
            panelFocused = false
        }
        root.keyRouter.setActive(this)
    }

    fun focusInitial(target: MenuFocusTarget) {
        if (!isPresent) return
        when (target) {
            MenuFocusTarget.Panel -> focusPanel()
            MenuFocusTarget.First -> {
                val first = enabledEntries().firstOrNull()
                if (first != null) focusEntry(first, fromKeyboard = false) else focusPanel()
            }
            MenuFocusTarget.Last -> {
                val last = enabledEntries().lastOrNull()
                if (last != null) focusEntry(last, fromKeyboard = false) else focusPanel()
            }
            MenuFocusTarget.None -> Unit
        }
    }

    fun setOpenSubmenu(
        subId: String?,
        focus: MenuFocusTarget = MenuFocusTarget.None,
        instant: Boolean = focus != MenuFocusTarget.None,
    ) {
        val previous = openSubId
        subFocus = focus
        subInstant = instant
        openSubId = subId
        if (previous != null && previous != subId) {
            root.keyRouter.onSubmenuClosed(subLevels[previous])
        }
        if (subId != null && focus != MenuFocusTarget.None) {
            subLevels[subId]?.let { root.keyRouter.setActive(it) }
        }
    }

    fun closeSubmenu(instant: Boolean) {
        val previous = openSubId ?: return
        subFocus = MenuFocusTarget.None
        subInstant = instant
        openSubId = null
        root.keyRouter.onSubmenuClosed(subLevels[previous])
    }

    fun onItemHover(entry: MenuItemEntry, windowPosition: Offset) {
        if (!isPresent) return
        if (grace.consumeIfInside(windowPosition)) return
        grace.clear()
        val wasActiveHere = root.keyRouter.activeLevel === this
        if (openSubId != null) closeSubmenuAnimated()
        if (!entry.enabled) {
            if (wasActiveHere && (activeEntry != null || panelFocused)) {
                focusPanel()
            }
            return
        }
        if (activeEntry !== entry || root.keyRouter.activeLevel !== this) {
            glide = true
            focusEntry(entry, fromKeyboard = false)
        }
    }

    fun onSubTriggerHover(entry: MenuItemEntry, submenu: SubmenuState, windowPosition: Offset) {
        if (!isPresent) return
        if (grace.consumeIfInside(windowPosition)) return
        grace.clear()
        if (activeEntry !== entry) {
            glide = true
            if (openSubId != null && openSubId != submenu.id) closeSubmenuAnimated()
            focusEntry(entry, fromKeyboard = false)
        } else {
            root.keyRouter.setActive(this)
        }
        if (openSubId != null && openSubId != submenu.id) closeSubmenuAnimated()
        if (!entry.enabled || submenu.isOpen || submenu.hasPendingHover()) return
        submenu.scheduleHoverOpen()
    }

    fun onSubTriggerLeave(
        submenu: SubmenuState,
        windowPosition: Offset,
        pointerType: PointerType,
        corridorBackPx: Float,
    ) {
        submenu.cancelHover()
        if (pointerType == PointerType.Touch) return
        if (!isPresent || !submenu.isOpen) return
        val rect = submenu.panelWindowRect() ?: return
        val right = rect.left >= windowPosition.x
        val edge = if (right) rect.left else rect.right
        val back = if (right) -corridorBackPx else corridorBackPx
        grace.set(
            listOf(
                Offset(windowPosition.x + back, windowPosition.y),
                Offset(edge, rect.top),
                Offset(edge, rect.bottom),
            ),
        )
    }

    private fun closeSubmenuAnimated() {
        closeSubmenu(instant = false)
    }

    fun onPanelPointerLeave() {
        if (!isPresent) return
        if (openSubId != null) return
        if (root.keyRouter.activeLevel === this && (activeEntry != null || panelFocused)) {
            focusPanel()
        }
    }

    fun submenuAnchorRect(submenu: SubmenuState): Rect? {
        val placement = placementState.placement ?: return null
        val entry = submenu.triggerEntry ?: return null
        val bounds = itemBounds[entry] ?: return null
        val top = placement.top + verticalPaddingPx - scrollState.value + bounds.top
        return Rect(
            left = placement.left,
            top = top,
            right = placement.left + placement.width,
            bottom = top + bounds.height,
        )
    }

    fun handleKey(event: KeyEvent): Boolean {
        if (!isPresent) return false
        if (event.type != KeyEventType.KeyDown) return false
        val key = event.key
        return when {
            key == Key.Escape || key == Key.Tab -> {
                if (key == Key.Escape) root.triggerFocus.hideIndicator()
                root.setOpen(
                    next = false,
                    focus = MenuFocusTarget.First,
                    instant = true,
                    restoreFocus = true,
                )
                true
            }

            key == Key.DirectionDown -> {
                moveFocusBy(1)
                true
            }

            key == Key.DirectionUp -> {
                moveFocusBy(-1)
                true
            }

            key == Key.MoveHome -> {
                focusExtreme(last = false)
                true
            }

            key == Key.MoveEnd -> {
                focusExtreme(last = true)
                true
            }

            key == Key.DirectionRight -> {
                val active = activeEntry
                if (active != null && active.kind == MenuItemKind.SubTrigger && active.enabled) {
                    active.onKeySelect()
                }
                true
            }

            key == Key.DirectionLeft -> {
                if (parent != null) {
                    closeSubmenuAndFocusTrigger()
                }
                true
            }

            key == Key.Enter || key == Key.NumPadEnter || key == Key.Spacebar -> {
                if (key == Key.Spacebar && typeaheadIsActive() && typeaheadQuery.isNotEmpty()) {
                    if (handleTypeahead(event)) {
                        true
                    } else {
                        val active = activeEntry
                        if (active != null && active.enabled) {
                            active.onKeySelect()
                            true
                        } else {
                            false
                        }
                    }
                } else {
                    val active = activeEntry
                    if (active != null && active.enabled) {
                        active.onKeySelect()
                        true
                    } else {
                        false
                    }
                }
            }

            else -> handleTypeahead(event)
        }
    }

    private fun moveFocusBy(step: Int) {
        val items = enabledEntries()
        if (items.isEmpty()) return
        val currentIndex = activeEntry?.let { active -> items.indexOfFirst { it === active } } ?: -1
        val nextIndex = if (currentIndex < 0) {
            if (step > 0) 0 else items.lastIndex
        } else {
            (currentIndex + step + items.size) % items.size
        }
        focusEntry(items[nextIndex], fromKeyboard = true)
    }

    private fun focusExtreme(last: Boolean) {
        val items = enabledEntries()
        if (items.isEmpty()) return
        glide = false
        focusEntry(if (last) items.last() else items.first(), fromKeyboard = true)
    }

    private fun closeSubmenuAndFocusTrigger() {
        val parentLevel = parent ?: return
        val id = subId ?: return
        parentLevel.glide = false
        val submenu = parentLevel.subStates[id]
        parentLevel.closeSubmenu(instant = true)
        val trigger = submenu?.triggerEntry
        if (trigger != null) {
            parentLevel.focusEntry(trigger, fromKeyboard = true)
        } else {
            parentLevel.focusPanel()
        }
    }

    private fun typeaheadIsActive(): Boolean {
        val mark = typeaheadMark ?: return false
        return mark.elapsedNow() < TypeaheadResetDuration
    }

    private fun handleTypeahead(event: KeyEvent): Boolean {
        if (event.isCtrlPressed || event.isMetaPressed || event.isAltPressed) return false
        val isSpace = event.key == Key.Spacebar
        val code = event.utf16CodePoint
        if (!isSpace && (code <= 32 || code == 127)) return false
        val char = if (isSpace) ' ' else code.toChar()
        if (char.isISOControl()) return false
        val now = TimeSource.Monotonic.markNow()
        val activeQuery = if (typeaheadIsActive()) typeaheadQuery else ""
        val typedSoFar = activeQuery + char.lowercaseChar()
        typeaheadQuery = typedSoFar
        typeaheadMark = now
        val items = enabledEntries()
        if (items.isEmpty()) return false
        val currentIndex = activeEntry?.let { active -> items.indexOfFirst { it === active } } ?: -1
        val repeated = typedSoFar.length > 1 && typedSoFar.all { it == typedSoFar[0] }
        val needle = if (repeated) typedSoFar.substring(0, 1) else typedSoFar
        val ordered = buildList {
            for (offset in 1..items.size) {
                add(items[(currentIndex + offset) % items.size])
            }
        }
        val match = ordered.firstOrNull { entry ->
            entry.textValue.trim().lowercase().startsWith(needle)
        } ?: return false
        focusEntry(match, fromKeyboard = true)
        return true
    }
}

@Stable
internal class DropdownMenuRootState(
    controlledOpen: Boolean?,
    defaultOpen: Boolean,
    reduceMotion: Boolean,
    val scope: CoroutineScope,
    val triggerFocus: FocusVisibility,
) {
    var controlledOpen by mutableStateOf(controlledOpen)
    var internalOpen by mutableStateOf(defaultOpen)
    var reduceMotion by mutableStateOf(reduceMotion)
    var onOpenChange: (Boolean) -> Unit = {}

    var focusTarget by mutableStateOf(MenuFocusTarget.First)
    var instant by mutableStateOf(false)
    var triggerBounds by mutableStateOf<Rect?>(null)
    var restoreTriggerFocusOnClose by mutableStateOf(false)
    var restoreFromPointer = false
        private set
    var suppressTriggerFocusRestore by mutableStateOf(false)

    val triggerFocusRequester = FocusRequester()
    val triggerInteraction: androidx.compose.foundation.interaction.MutableInteractionSource =
        androidx.compose.foundation.interaction.MutableInteractionSource()
    val keyRouter = MenuKeyRouter()

    private var submenuCounter = 0

    val open: Boolean
        get() = controlledOpen ?: internalOpen

    fun nextSubmenuId(): String = "submenu-${submenuCounter++}"

    fun sync(
        controlledOpen: Boolean?,
        onOpenChange: (Boolean) -> Unit,
        reduceMotion: Boolean,
    ) {
        this.onOpenChange = onOpenChange
        if (this.controlledOpen != controlledOpen) this.controlledOpen = controlledOpen
        if (this.reduceMotion != reduceMotion) this.reduceMotion = reduceMotion
    }

    fun setOpen(
        next: Boolean,
        focus: MenuFocusTarget = MenuFocusTarget.First,
        instant: Boolean = false,
        restoreFocus: Boolean = true,
        fromPointer: Boolean = false,
    ) {
        val currentlyOpen = open
        if (next != currentlyOpen) {
            this.instant = instant
            restoreFromPointer = !next && fromPointer
            if (next) {
                restoreTriggerFocusOnClose = false
                suppressTriggerFocusRestore = false
            } else {
                restoreTriggerFocusOnClose = restoreFocus
                suppressTriggerFocusRestore = !restoreFocus
            }
        }
        if (next) focusTarget = focus
        if (controlledOpen == null) internalOpen = next
        onOpenChange(next)
    }

    /**
     * Pointer presses outside the panel dismiss it on the press, while the same press is still
     * delivered to the control underneath (pass-through). Waiting one beat lets a trigger under
     * the pointer observe that the menu was open when it was pressed.
     */
    fun dismissFromOutside() {
        if (!open) return
        scope.launch {
            // Let the current pointer press finish reaching the control underneath first.
            withFrameNanos { }
            if (open) {
                setOpen(
                    next = false,
                    focus = MenuFocusTarget.First,
                    instant = false,
                    restoreFocus = false,
                )
            }
        }
    }
}
