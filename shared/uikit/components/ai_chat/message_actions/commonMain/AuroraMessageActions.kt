package ru.aequicor.uikit.components.ai_chat

import ru.aequicor.uikit.chat.*
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.focusable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.hoverable
import androidx.compose.foundation.indication
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.key.*
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.PointerType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.*
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupProperties
import kotlin.math.ceil
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.launch
import ru.aequicor.getPlatform
import ru.aequicor.uikit.motion.MessageReveal
import ru.aequicor.uikit.motion.popupTransition
import ru.aequicor.uikit.motion.rememberMessageMenuMotion
import ru.aequicor.uikit.motion.retainMenuHover
import ru.aequicor.uikit.components.ai_chat.items.MessageActionRow
import ru.aequicor.uikit.primitives.LocalFocusNavigation
import ru.aequicor.uikit.theme.Aurora
import ru.aequicor.uikit.i18n.ai_chat.AuroraStrings

data class MessageAction(
    val text: String,
    val icon: ImageVector? = null,
    val destructive: Boolean = false,
    val choose: () -> Unit,
)

internal val MessageAction.referenceIcon: Boolean
    get() = icon === ChatIcons.Reply || icon === ChatIcons.ReferenceQuote || icon === ChatIcons.ReferenceCopy

/** A standalone trigger. In a message row the same panel is anchored to the delayed badge. */
@Composable
fun AuroraMessageActions(
    actions: List<MessageAction>,
    modifier: Modifier = Modifier,
    outgoing: Boolean = false,
    title: String = AuroraStrings.ChatMore.text,
) {
    val touch = getPlatform().usesTouchLayout
    Box(Modifier.size(if (touch) MessageTouchTarget else 32.dp)) {
        ActionMenu(
            icon = if (touch) ChatIcons.More else TranscriptIcons.Expand,
            title = title,
            options = actions,
            modifier = modifier,
            message = true,
            outgoing = outgoing,
            canHover = !touch,
            openOnHover = !touch,
        )
    }
}

// The popup covers its trigger. Track the same hit area in both layers so dismissal
// under a stationary pointer does not count as a second entry.
private class TriggerHover {
    private var inside = false
    private var target = IntSize.Zero

    fun update(position: Offset) {
        inside = position.x >= 0 && position.x < target.width && position.y >= 0 && position.y < target.height
    }

    fun observe(controller: ChatMenuState) = Modifier.pointerInput(controller) {
        awaitPointerEventScope {
            while (true) {
                val event = awaitPointerEvent(PointerEventPass.Initial)
                val mouse = event.changes.firstOrNull { it.type == PointerType.Mouse } ?: continue
                val wasInside = inside
                target = size
                update(mouse.position)
                if (!wasInside && inside && event.type == PointerEventType.Enter && !mouse.pressed && !controller.open) {
                    controller.show(byHover = true)
                }
            }
        }
    }

    fun updateFromPanel(position: Offset, anchor: IntOffset) {
        update(position - anchor.toOffset() + target.center.toOffset())
    }
}

@Composable
internal fun ActionMenu(
    icon: ImageVector, title: String, options: List<MessageAction>, modifier: Modifier = Modifier,
    size: Dp = 32.dp, controller: ChatMenuState = remember { ChatMenuState() },
    message: Boolean = false, outgoing: Boolean = false, canHover: Boolean = false,
    holdForActions: Boolean = false,
    badge: MessageReveal = MessageReveal.Visible,
    preview: Boolean = false,
    openOnHover: Boolean = false,
    visibleBounds: () -> IntRect? = { null },
) {
    // An updated message can lose its last action while the popup is visible.
    // Revoke the hit target immediately, but finish drawing the original menu.
    val available = options.isNotEmpty()
    if (!available) {
        if (controller.open) SideEffect { controller.close() }
        if (controller.lastEntries.isEmpty()) return
    }
    val open = available && controller.open
    val context = controller.context
    val touch = getPlatform().usesTouchLayout
    val anchor = remember { FocusRequester() }
    val trigger = remember { MutableInteractionSource() }
    val menu = remember { MutableInteractionSource() }
    val onTrigger by trigger.collectIsHoveredAsState()
    val onMenu by menu.collectIsHoveredAsState()
    var current by remember { mutableIntStateOf(0) }
    fun close(restore: Boolean = true) {
        controller.close()
        if (restore && !holdForActions && controller.pointer == null && !controller.hover) anchor.requestFocus()
    }
    LaunchedEffect(onMenu, open) {
        if (onMenu) controller.visit()
    }
    retainMenuHover(open && controller.hover, onTrigger || onMenu, controller.entered) { controller.close() }
    val desktopMessage = message && !touch
    val hover = if (openOnHover && available) remember { TriggerHover() } else null
    val reveal = if (desktopMessage) rememberMessageMenuMotion(open, context == null, preview) else null
    val transition = if (desktopMessage) null else popupTransition(
        open, instant = Aurora.motion.normal.inWholeMilliseconds == 0L, reduceMotion = false,
    ) {}
    val present = if (reveal != null) open || reveal.visible else transition?.present == true
    val latestOpen by rememberUpdatedState(open)
    if (!present && !open) SideEffect {
        controller.finishExit()
        reveal?.anchorInPanel = null
    }
    if (!available && !present) return
    val entries = if (open) options.toList() else controller.lastEntries
    if (open) SideEffect { controller.lastEntries = entries }
    Box {
        val toggle: () -> Unit = {
            if (open && !controller.hover) close() else if (!message || touch || canHover) {
                current = 0
                controller.show()
            }
        }
        if (holdForActions || !available) {
            // A passive popup anchor must not overlap the file actions or the last line.
            Spacer(Modifier)
        } else if (message) {
            val shape = Aurora.shapes.pill
            // The invisible shortcut stays available to the keyboard and accessibility.
            // It must not consume a drag that starts inside the last line of text.
            val tapped by rememberUpdatedState(toggle)
            val pointer = if (touch || canHover) Modifier.hoverable(trigger).pointerInput(controller) {
                detectTapGestures { tapped() }
            } else Modifier
            var armed by remember { mutableStateOf<Key?>(null) }
            Box(modifier.fillMaxSize().then(hover?.observe(controller) ?: Modifier).then(pointer).focusRequester(anchor)
                .onFocusChanged { if (!it.isFocused) armed = null }
                .semantics(mergeDescendants = true) {
                    role = Role.Button
                    contentDescription = title
                    onClick { controller.show(); true }
                }
                .onPreviewKeyEvent { event ->
                    when (event.key) {
                        Key.Enter, Key.NumPadEnter, Key.Spacebar -> {
                            if (event.type == KeyEventType.KeyDown) armed = event.key
                            if (event.type == KeyEventType.KeyUp && armed == event.key) {
                                armed = null
                                controller.show()
                            }
                            true
                        }
                        else -> false
                    }
                }.indication(trigger, LocalIndication.current).focusable(interactionSource = trigger),
                contentAlignment = Alignment.Center) {
                // A popup can take one extra frame to join the scene. While it
                // has no measured anchor, leave the circle under the new panel.
                // The independent keyboard target stays in the tree throughout.
                val replacing = present && reveal?.replacesBadge == true
                if (badge.drawn && (!replacing || reveal.anchorInPanel == null)) {
                    val face = if (touch) Modifier else Modifier.size(24.dp).background(Aurora.colors.chatBadge, shape)
                    Box(Modifier.graphicsLayer { alpha = badge.opacity }.then(face), contentAlignment = Alignment.Center) {
                        if (!replacing) Icon(icon, null, Modifier.size(if (touch) 15.dp else 12.dp), tint = Aurora.colors.chatInk)
                    }
                }
            }
        } else ChatIcon(icon, title, modifier.focusRequester(anchor),
            selected = open, size = size, iconSize = if (icon === TranscriptIcons.Attach) 22.dp else 17.dp, onClick = toggle)
        val density = LocalDensity.current
        val viewport = if (message && present) visibleBounds() else null
        val position = remember(message, outgoing, controller.pointer, density, reveal, viewport) {
            with(density) {
                if (message) MessageMenuPosition(controller.pointer, outgoing, 24.dp.roundToPx(), reveal, viewport) { latestOpen }
                else ChatPopupPosition(gap = 4.dp.roundToPx())
            }
        }
        if (present && entries.isNotEmpty()) Popup(
            popupPositionProvider = position,
            onDismissRequest = { close(false) },
            properties = PopupProperties(focusable = open && !controller.hover, dismissOnClickOutside = open),
        ) {
            // A replacement in the same slot must not inherit a pending press. Callback
            // instances may change on every recomposition, so use the visible command.
            val focus = entries.map { item ->
                remember(item.text, item.icon, item.destructive) { FocusRequester() }
            }
            // A mouse-opened popup has its own focus owner. Arrow navigation
            // must highlight the active row even without a preceding Tab in the host.
            var keyboardActive by remember(controller.hover, context) { mutableStateOf(false) }
            val navigation = LocalFocusNavigation.current
            // On Android an ordinary clickable cannot take focus while the
            // popup is still in touch mode. Give the first key a destination
            // without highlighting a row on pointer or touch input.
            val keyTarget = if (touch) Modifier.focusProperties { canFocus = true } else Modifier
            val shape = if (message) Aurora.shapes.small else Aurora.shapes.medium
            val colors = Aurora.colors
            val type = Aurora.typography.label
            val text = rememberTextMeasurer()
            val width = with(LocalDensity.current) {
                val contentWidth = entries.maxOf {
                    text.measure(it.text, type, softWrap = false).size.width + if (it.referenceIcon) 2.dp.roundToPx() else 0
                }.toDp() + 48.dp
                when {
                    message && context != null && !touch && context.files.isEmpty() -> 224.dp
                    message -> (ceil(contentWidth.value / 4f) * 4f).dp.coerceIn(112.dp, 280.dp)
                    else -> contentWidth.coerceIn(124.dp, 252.dp)
                }
            }
            val surface = when {
                !message -> colors.menuSurface
                context != null && !touch -> colors.surfaceContainer
                else -> colors.chatBadge
            }
            val trackHover = if (open && (controller.hover || hover != null)) Modifier.pointerInput(controller) {
                awaitPointerEventScope {
                    while (true) {
                        val event = awaitPointerEvent(PointerEventPass.Initial)
                        val mouse = event.changes.firstOrNull { it.type == PointerType.Mouse } ?: continue
                        reveal?.anchorInPanel?.let { hover?.updateFromPanel(mouse.position, it) }
                        when (event.type) {
                            PointerEventType.Enter, PointerEventType.Move -> controller.visit()
                            PointerEventType.Exit -> if (controller.hover && controller.entered) controller.close()
                        }
                    }
                }
            } else Modifier
            val frame = if (reveal != null) {
                val line = colors.chatActionTint.copy(alpha = 64f / 255)
                val face = if (context != null) Modifier.background(surface, shape).border(1.dp, line, shape)
                    else Modifier.messageSurface(shape, surface, line)
                Modifier.width(width).heightIn(max = 280.dp).then(trackHover).hoverable(menu).testTag("chat-action-menu")
                    .then(reveal.surface).shadow(Aurora.spacing.small, shape, clip = false)
                    .then(face).clip(shape).then(reveal.items)
            } else {
                val motion = requireNotNull(transition)
                val height = if (message) Modifier.heightIn(max = 280.dp)
                    else Modifier.commandMenuHeight(touch, type.lineHeight)
                Modifier.padding(4.dp).width(width).then(height)
                    .hoverable(menu).testTag("chat-action-menu")
                    .graphicsLayer {
                        alpha = motion.alpha.value
                        scaleX = motion.scale.value
                        scaleY = motion.scale.value
                        translationY = motion.travel.value
                    }
                    .chatIsland(shape, surface)
            }
            val scroll = rememberScrollState()
            val scope = rememberCoroutineScope()
            fun focusCommand(index: Int) {
                current = index
                focus[index].requestFocus()
                // Browser focus scrolling can stop a few pixels short or be
                // interrupted by the next key. Pin the two known endpoints.
                if (!message && (index == 0 || index == focus.lastIndex)) {
                    scope.launch(start = CoroutineStart.UNDISPATCHED) {
                        scroll.scrollTo(if (index == 0) 0 else scroll.maxValue)
                    }
                }
            }
            val content = if (message) Modifier.verticalScroll(scroll).padding(4.dp)
                else Modifier.commandMenuScroll(scroll, colors.chatTool.copy(alpha = .65f))
            Column(
                frame.then(if (open) Modifier else Modifier.clearAndSetSemantics { })
                    .onPreviewKeyEvent { event ->
                        if (!open || !controller.open || event.type != KeyEventType.KeyDown) return@onPreviewKeyEvent false
                        when (event.key) {
                            Key.Escape -> close()
                            Key.Tab -> {
                                if (!event.isCtrlPressed && !event.isMetaPressed && !event.isAltPressed) keyboardActive = true
                                return@onPreviewKeyEvent false
                            }
                            Key.MoveHome, Key.MoveEnd -> {
                                keyboardActive = true
                                focusCommand(if (event.key == Key.MoveHome) 0 else focus.lastIndex)
                            }
                            Key.Enter, Key.NumPadEnter, Key.Spacebar -> {
                                val item = entries[current.coerceIn(entries.indices)]
                                close(false)
                                item.choose()
                            }
                            Key.DirectionDown, Key.DirectionUp -> {
                                keyboardActive = true
                                focusCommand((current + if (event.key == Key.DirectionDown) 1 else -1).mod(focus.size))
                            }
                            else -> return@onPreviewKeyEvent false
                        }
                        true
                    }.then(content),
            ) {
                entries.forEachIndexed { idx, item ->
                    key(open, focus[idx]) {
                        // A stationary pointer can remain over another command during
                        // key navigation. Resume hover only on a real pointer gesture.
                        // A hover-opened menu must leave focus in the draft editor.
                        val followPointer = if (controller.hover) Modifier else Modifier.pointerInput(focus[idx]) {
                            awaitPointerEventScope {
                                // For an unpressed mouse Skiko can report the current
                                // position as previousPosition on every hover event.
                                var last = Offset.Unspecified
                                while (true) {
                                    val event = awaitPointerEvent(PointerEventPass.Initial)
                                    if (!open || !controller.open) continue
                                    val pointer = event.changes.firstOrNull() ?: continue
                                    val moved = pointer.type == PointerType.Mouse &&
                                        (event.type == PointerEventType.Enter || event.type == PointerEventType.Move) &&
                                        pointer.position != last && !pointer.pressed
                                    last = if (event.type == PointerEventType.Exit) Offset.Unspecified else pointer.position
                                    if (moved || event.type == PointerEventType.Press) {
                                        keyboardActive = false
                                        navigation?.keyboard = false
                                        if (moved && current != idx) focus[idx].requestFocus()
                                    }
                                }
                            }
                        }
                        MessageActionRow(
                            action = item,
                            modifier = Modifier.fillMaxWidth().then(followPointer).focusRequester(focus[idx]).then(keyTarget)
                                .onFocusChanged { if (it.isFocused) current = idx },
                            message = message,
                            keyboardActive = keyboardActive && current == idx,
                            allowHover = !keyboardActive,
                            surface = surface,
                            onChoose = { if (open && controller.open) { close(false); item.choose() } },
                        )
                    }
                }
            }
            LaunchedEffect(open, focus, controller.hover) {
                if (open && !controller.hover) {
                    keyboardActive = navigation?.keyboard == true
                    current = 0
                    focus.first().requestFocus()
                }
            }
        }
    }
}
