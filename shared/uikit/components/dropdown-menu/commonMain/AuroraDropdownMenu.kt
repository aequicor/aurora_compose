package ru.aequicor.uikit.components.dropdown

import ru.aequicor.uikit.tokens.AuroraInternalApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.focusable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.hoverable
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.layout.wrapContentSize
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.disabled
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.semantics.toggleableState
import androidx.compose.ui.state.ToggleableState
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import ru.aequicor.uikit.motion.smoothContentSize
import ru.aequicor.uikit.icons.AuroraIcons
import ru.aequicor.uikit.motion.triggerInset
import ru.aequicor.uikit.motion.triggerTransition
import ru.aequicor.uikit.primitives.rememberFocusVisibility
import ru.aequicor.uikit.theme.Aurora
import ru.aequicor.uikit.tokens.AuroraDepth
import ru.aequicor.uikit.i18n.menu.AuroraStrings


@AuroraInternalApi
val DropdownTriggerHeight = 40.dp
@AuroraInternalApi
val DropdownOffset = 6.dp

enum class AuroraDropdownMenuSide {
    Top,
    Bottom,
}

enum class AuroraDropdownMenuAlign {
    Start,
    Center,
    End,
}

enum class AuroraDropdownMenuTriggerStyle {
    Outlined,
    Borderless,
    Underlined,
}

enum class AuroraDropdownMenuTone {
    Default,
    Destructive,
}

internal val LocalDropdownMenuRoot = staticCompositionLocalOf<DropdownMenuRootState> {
    error("AuroraDropdownMenu* must be used within AuroraDropdownMenu")
}

internal val LocalDropdownMenuLevel = compositionLocalOf<MenuLevelState> {
    error("AuroraDropdownMenuContent is missing")
}

internal val LocalDropdownSubmenu = compositionLocalOf<SubmenuState> {
    error("AuroraDropdownMenuSubTrigger must be used within AuroraDropdownMenuSub")
}

private data class RadioGroupContext(
    val value: String,
    val onValueChange: (String) -> Unit,
)

private val LocalDropdownRadioGroup = compositionLocalOf<RadioGroupContext> {
    error("AuroraDropdownMenuRadioItem must be used within AuroraDropdownMenuRadioGroup")
}

/**
 * Root of an animated dropdown menu.
 *
 * [open] switches the menu to controlled mode; when it is null the menu keeps its own state
 * starting from [defaultOpen]. When [reduceMotion] is enabled, panels fade without scaling or
 * sliding and the hover highlight jumps instead of gliding. Escape restores the trigger's focus
 * without a focus ring; subsequent Tab navigation shows the keyboard indicator again.
 */
@Composable
fun AuroraDropdownMenu(
    open: Boolean? = null,
    defaultOpen: Boolean = false,
    onOpenChange: (Boolean) -> Unit = {},
    reduceMotion: Boolean = false,
    content: @Composable () -> Unit,
) {
    val currentOnOpenChange by rememberUpdatedState(onOpenChange)
    val currentReduceMotion by rememberUpdatedState(reduceMotion)
    val scope = rememberCoroutineScope()
    val focus = rememberFocusVisibility()
    val state = remember(focus) { DropdownMenuRootState(open, defaultOpen, reduceMotion, scope, focus) }
    SideEffect {
        state.sync(open, currentOnOpenChange, currentReduceMotion)
    }

    val isOpen = state.open
    var previouslyOpen by remember { mutableStateOf(isOpen) }
    LaunchedEffect(isOpen) {
        val wasOpen = previouslyOpen
        previouslyOpen = isOpen
        if (!isOpen && wasOpen) {
            val shouldRestore = state.restoreTriggerFocusOnClose ||
                (!state.suppressTriggerFocusRestore && state.keyRouter.activeLevel != null)
            state.restoreTriggerFocusOnClose = false
            state.suppressTriggerFocusRestore = false
            if (shouldRestore) {
                if (state.restoreFromPointer) state.triggerFocus.hideIndicator()
                state.triggerFocusRequester.requestFocusCatching()
            }
        }
    }

    CompositionLocalProvider(LocalDropdownMenuRoot provides state) {
        content()
    }
}

/**
 * Pill trigger for [AuroraDropdownMenu]. Set [outlined] to false to hide the resting border
 * while keeping the fill, layout and keyboard focus indication.
 */
@Composable
fun AuroraDropdownMenuTrigger(
    text: String,
    modifier: Modifier = Modifier,
    disabled: Boolean = false,
    outlined: Boolean = true,
) {
    AuroraDropdownMenuTrigger(
        text = text,
        style = if (outlined) AuroraDropdownMenuTriggerStyle.Outlined else AuroraDropdownMenuTriggerStyle.Borderless,
        modifier = modifier,
        disabled = disabled,
    )
}

/** Underlined uses a single bottom edge across the label and chevron. */
@Composable
fun AuroraDropdownMenuTrigger(
    text: String,
    style: AuroraDropdownMenuTriggerStyle,
    modifier: Modifier = Modifier,
    disabled: Boolean = false,
) {
    val root = LocalDropdownMenuRoot.current
    val colors = Aurora.colors
    val interactionSource = root.triggerInteraction
    val isOpen = root.open
    val expansion = if (root.open) AuroraStrings.Expanded.text else AuroraStrings.Collapsed.text
    val isHovered by interactionSource.collectIsHoveredAsState()
    val focusVisible = root.triggerFocus.visible && !isOpen
    val focusManager = LocalFocusManager.current

    val underlined = style == AuroraDropdownMenuTriggerStyle.Underlined
    val shape = if (underlined) RectangleShape else Aurora.shapes.pill
    val hovered = isHovered && !disabled
    val surface = if (underlined) {
        colors.navigationHover.copy(alpha = if (hovered) colors.navigationHover.alpha else 0f)
    } else {
        if (hovered) colors.surfaceContainer.copy(alpha = 0.6f) else colors.surfaceContainer
    }
    val (containerColor, chevronRotation) = triggerTransition(isOpen, surface)
    val edge = when (style) {
        AuroraDropdownMenuTriggerStyle.Outlined -> Modifier.border(AuroraDepth.hairline, colors.border, shape)
        AuroraDropdownMenuTriggerStyle.Borderless -> Modifier
        AuroraDropdownMenuTriggerStyle.Underlined -> Modifier.drawBehind {
            val thickness = AuroraDepth.hairline.toPx()
            val y = size.height - thickness / 2
            drawLine(colors.borderStrong, Offset(0f, y), Offset(size.width, y), thickness)
        }
    }
    val density = LocalDensity.current
    val width = Aurora.focus.ringWidth
    val ringWidth = with(density) { width.toPx() }
    val ringInset = ringWidth / 2f

    val openFromKeyboard = {
        if (!disabled) {
            if (root.open) {
                root.setOpen(false, MenuFocusTarget.First, instant = true, restoreFocus = true)
            } else {
                focusManager.clearFocus()
                root.setOpen(true, MenuFocusTarget.First, instant = true)
            }
        }
    }
    val startInset = triggerInset(if (underlined) Aurora.spacing.small else 21.dp)
    val endInset = triggerInset(if (underlined) Aurora.spacing.small else 17.dp)
    val chevronSize = 16.dp
    Box(
        propagateMinConstraints = true,
        modifier = modifier
            .onGloballyPositioned { coords ->
                root.triggerBounds = coords.boundsInWindow(clipBounds = false)
            }
            .graphicsLayer { alpha = if (disabled) 0.5f else 1f }
            .drawBehind {
                if (focusVisible) {
                    drawRoundRect(
                        color = colors.borderStrong,
                        topLeft = Offset(-ringInset, -ringInset),
                        size = Size(size.width + ringInset * 2, size.height + ringInset * 2),
                        cornerRadius = if (underlined) CornerRadius.Zero else CornerRadius(size.height / 2f + ringInset),
                        style = Stroke(width = ringWidth),
                    )
                }
            }
            .hoverable(interactionSource = interactionSource, enabled = !disabled)
            .then(root.triggerFocus.observer)
            .focusRequester(root.triggerFocusRequester)
            .focusable(interactionSource = interactionSource, enabled = !disabled)
            .onPreviewKeyEvent { event ->
                if (disabled) return@onPreviewKeyEvent false
                val key = event.key
                val isActivation = key == Key.Enter || key == Key.NumPadEnter || key == Key.Spacebar
                val isArrow = key == Key.DirectionDown || key == Key.DirectionUp
                if (!isActivation && !isArrow) return@onPreviewKeyEvent false
                if (event.type == KeyEventType.KeyUp) return@onPreviewKeyEvent true
                if (event.type != KeyEventType.KeyDown) return@onPreviewKeyEvent false
                when {
                    isActivation -> openFromKeyboard()
                    key == Key.DirectionDown -> {
                        focusManager.clearFocus()
                        root.setOpen(true, MenuFocusTarget.First, instant = true)
                    }
                    key == Key.DirectionUp -> {
                        focusManager.clearFocus()
                        root.setOpen(true, MenuFocusTarget.Last, instant = true)
                    }
                }
                true
            }
            .semantics(mergeDescendants = true) {
                role = Role.Button
                stateDescription = expansion
                if (disabled) {
                    disabled()
                } else {
                    onClick(label = null) {
                        openFromKeyboard()
                        true
                    }
                }
            }
            .pointerInput(disabled) {
                var pressedWhileOpen = false
                detectTapGestures(
                    onPress = {
                        pressedWhileOpen = root.open
                    },
                    onTap = {
                        if (!disabled) {
                            if (pressedWhileOpen) {
                                pressedWhileOpen = false
                                if (root.open) {
                                    root.setOpen(false, fromPointer = true)
                                } else {
                                    root.triggerFocus.hideIndicator()
                                    root.triggerFocusRequester.requestFocusCatching()
                                }
                            } else if (root.open) {
                                root.setOpen(false, fromPointer = true)
                            } else {
                                focusManager.clearFocus()
                                root.setOpen(true, MenuFocusTarget.Panel, instant = false)
                            }
                        }
                    },
                )
            }
            .clip(shape)
            .background(containerColor)
            .then(edge)
            .height(DropdownTriggerHeight),
    ) {
        // A fixed-width trigger passes its available space to the label immediately.
        // A wrapping trigger animates only the space between the insets and the chevron.
        Text(
            text = text,
            modifier = Modifier
                .padding(start = startInset, end = endInset + chevronSize + 6.dp)
                .smoothContentSize()
                .wrapContentHeight(),
            style = Aurora.typography.label,
            color = colors.textPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Icon(
            imageVector = AuroraIcons.MenuChevronDown,
            contentDescription = null,
            tint = colors.textSecondary,
            modifier = Modifier
                .matchParentSize()
                .wrapContentSize(Alignment.CenterEnd)
                .padding(end = endInset)
                .size(chevronSize)
                .graphicsLayer { rotationZ = chevronRotation },
        )
    }
}

@Composable
fun AuroraDropdownMenuContent(
    modifier: Modifier = Modifier,
    side: AuroraDropdownMenuSide = AuroraDropdownMenuSide.Bottom,
    align: AuroraDropdownMenuAlign = AuroraDropdownMenuAlign.Start,
    sideOffset: Dp = DropdownOffset,
    content: @Composable () -> Unit,
) {
    val root = LocalDropdownMenuRoot.current
    val scope = rememberCoroutineScope()
    val level = remember(root, scope) {
        MenuLevelState(root = root, parent = null, subId = null, scope = scope)
    }
    DisposableEffect(level) {
        root.keyRouter.attachRoot(level)
        onDispose { root.keyRouter.detachRoot(level) }
    }
    val density = LocalDensity.current
    val sideOffsetPx = with(density) { sideOffset.roundToPx() }
    MenuPanelHost(
        level = level,
        open = root.open,
        instant = root.instant,
        reduceMotion = root.reduceMotion,
        focusTarget = root.focusTarget,
        panelModifier = modifier,
        side = side,
        align = align,
        sideOffsetPx = sideOffsetPx,
        isRoot = true,
        submenuState = null,
        onOutsideDismiss = {
            root.dismissFromOutside()
        },
    ) {
        CompositionLocalProvider(LocalDropdownMenuLevel provides level) {
            content()
        }
    }
}

@Composable
private fun rememberMenuItemEntry(
    level: MenuLevelState,
    kind: MenuItemKind,
): MenuItemEntry {
    val entry = remember(level, kind) { MenuItemEntry(kind) }
    DisposableEffect(entry) {
        level.registerItem(entry)
        onDispose { level.unregisterItem(entry) }
    }
    return entry
}

@Composable
fun AuroraDropdownMenuItem(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    leadingIcon: ImageVector? = null,
    shortcut: String? = null,
    disabled: Boolean = false,
    closeOnSelect: Boolean = true,
    tone: AuroraDropdownMenuTone = AuroraDropdownMenuTone.Default,
    inset: Boolean = false,
    textValue: String? = null,
) {
    val level = LocalDropdownMenuLevel.current
    val root = level.root
    val entry = rememberMenuItemEntry(level, MenuItemKind.Item)
    val currentOnClick = rememberUpdatedState(onClick)
    SideEffect {
        entry.textValue = textValue ?: text
        entry.enabled = !disabled
        entry.tone = tone
        entry.onClick = {
            currentOnClick.value()
            if (closeOnSelect) {
                root.setOpen(false, fromPointer = true)
            }
        }
        entry.onKeySelect = {
            currentOnClick.value()
            if (closeOnSelect) {
                root.setOpen(false, MenuFocusTarget.First, instant = true, restoreFocus = true)
            }
        }
    }
    MenuItemRow(
        level = level,
        entry = entry,
        text = text,
        leadingIcon = leadingIcon,
        shortcut = shortcut,
        inset = inset,
        tone = tone,
        disabled = disabled,
        semanticsConfig = { role = Role.Button },
        onHover = { item, position -> level.onItemHover(item, position) },
        onClick = { entry.onClick() },
        modifier = modifier,
    )
}

@Composable
fun AuroraDropdownMenuCheckboxItem(
    text: String,
    checked: Boolean,
    onCheckedChange: ((Boolean) -> Unit)? = null,
    modifier: Modifier = Modifier,
    leadingIcon: ImageVector? = null,
    shortcut: String? = null,
    disabled: Boolean = false,
    closeOnSelect: Boolean = false,
    textValue: String? = null,
) {
    val level = LocalDropdownMenuLevel.current
    val root = level.root
    val entry = rememberMenuItemEntry(level, MenuItemKind.Checkbox)
    val currentOnCheckedChange = rememberUpdatedState(onCheckedChange)
    val currentChecked = rememberUpdatedState(checked)
    SideEffect {
        entry.textValue = textValue ?: text
        entry.enabled = !disabled
        entry.tone = AuroraDropdownMenuTone.Default
        entry.onClick = {
            val next = !currentChecked.value
            currentOnCheckedChange.value?.invoke(next)
            if (closeOnSelect) {
                root.setOpen(false, fromPointer = true)
            }
        }
        entry.onKeySelect = {
            val next = !currentChecked.value
            currentOnCheckedChange.value?.invoke(next)
            if (closeOnSelect) {
                root.setOpen(false, MenuFocusTarget.First, instant = true, restoreFocus = true)
            }
        }
    }
    MenuItemRow(
        level = level,
        entry = entry,
        text = text,
        leadingIcon = leadingIcon,
        shortcut = shortcut,
        trailing = {
            MenuItemCheckMark(visible = checked, reduceMotion = level.root.reduceMotion)
        },
        disabled = disabled,
        semanticsConfig = {
            role = Role.Checkbox
            toggleableState = ToggleableState(checked)
        },
        onHover = { item, position -> level.onItemHover(item, position) },
        onClick = { entry.onClick() },
        modifier = modifier,
    )
}

@Composable
fun AuroraDropdownMenuRadioGroup(
    value: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    val currentOnValueChange by rememberUpdatedState(onValueChange)
    val context = RadioGroupContext(value = value, onValueChange = { currentOnValueChange(it) })
    CompositionLocalProvider(LocalDropdownRadioGroup provides context) {
        Column(modifier = modifier.fillMaxWidth()) {
            content()
        }
    }
}

@Composable
fun AuroraDropdownMenuRadioItem(
    text: String,
    value: String,
    modifier: Modifier = Modifier,
    leadingIcon: ImageVector? = null,
    shortcut: String? = null,
    disabled: Boolean = false,
    closeOnSelect: Boolean = false,
    textValue: String? = null,
) {
    val level = LocalDropdownMenuLevel.current
    val root = level.root
    val group = LocalDropdownRadioGroup.current
    val checked = group.value == value
    val entry = rememberMenuItemEntry(level, MenuItemKind.Radio)
    SideEffect {
        entry.textValue = textValue ?: text
        entry.enabled = !disabled
        entry.tone = AuroraDropdownMenuTone.Default
        entry.onClick = {
            group.onValueChange(value)
            if (closeOnSelect) {
                root.setOpen(false, fromPointer = true)
            }
        }
        entry.onKeySelect = {
            group.onValueChange(value)
            if (closeOnSelect) {
                root.setOpen(false, MenuFocusTarget.First, instant = true, restoreFocus = true)
            }
        }
    }
    MenuItemRow(
        level = level,
        entry = entry,
        text = text,
        leadingIcon = leadingIcon,
        shortcut = shortcut,
        trailing = {
            MenuItemRadioCheck(checked = checked, reduceMotion = level.root.reduceMotion)
        },
        disabled = disabled,
        semanticsConfig = {
            role = Role.RadioButton
            selected = checked
        },
        onHover = { item, position -> level.onItemHover(item, position) },
        onClick = { entry.onClick() },
        modifier = modifier,
    )
}

@Composable
fun AuroraDropdownMenuSub(
    content: @Composable () -> Unit,
) {
    val parent = LocalDropdownMenuLevel.current
    val root = parent.root
    val id = remember { root.nextSubmenuId() }
    val state = remember(id, parent) { SubmenuState(id = id, parent = parent) }
    DisposableEffect(state) {
        parent.subStates[id] = state
        onDispose {
            if (parent.subStates[id] === state) parent.subStates.remove(id)
            state.cancelHover()
        }
    }
    CompositionLocalProvider(LocalDropdownSubmenu provides state) {
        content()
    }
}

@Composable
fun AuroraDropdownMenuSubTrigger(
    text: String,
    modifier: Modifier = Modifier,
    leadingIcon: ImageVector? = null,
    disabled: Boolean = false,
    inset: Boolean = false,
    textValue: String? = null,
) {
    val level = LocalDropdownMenuLevel.current
    val submenu = LocalDropdownSubmenu.current
    val colors = Aurora.colors
    val density = LocalDensity.current
    val corridorBackPx = with(density) { 5.dp.toPx() }
    val entry = rememberMenuItemEntry(level, MenuItemKind.SubTrigger)
    val open = submenu.isOpen
    val expansion = if (open) AuroraStrings.Expanded.text else AuroraStrings.Collapsed.text
    SideEffect {
        entry.textValue = textValue ?: text
        entry.enabled = !disabled
        entry.tone = AuroraDropdownMenuTone.Default
        submenu.triggerEntry = entry
        entry.onClick = {
            if (!disabled) {
                submenu.setOpen(true, MenuFocusTarget.First, instant = false)
            }
        }
        entry.onKeySelect = {
            if (!disabled) {
                submenu.setOpen(true, MenuFocusTarget.First)
            }
        }
    }
    DisposableEffect(submenu, entry) {
        onDispose {
            submenu.cancelHover()
            if (submenu.triggerEntry === entry) submenu.triggerEntry = null
        }
    }
    MenuItemRow(
        level = level,
        entry = entry,
        text = text,
        leadingIcon = leadingIcon,
        shortcut = null,
        trailing = {
            Icon(
                imageVector = AuroraIcons.MenuChevronRight,
                contentDescription = null,
                tint = colors.textSecondary,
                modifier = Modifier.size(16.dp),
            )
        },
        inset = inset,
        tone = AuroraDropdownMenuTone.Default,
        disabled = disabled,
        semanticsConfig = {
            role = Role.Button
            stateDescription = expansion
        },
        onHover = { item, position -> level.onSubTriggerHover(item, submenu, position) },
        onLeave = { _, position, pointerType ->
            level.onSubTriggerLeave(submenu, position, pointerType, corridorBackPx)
        },
        onClick = {
            if (!disabled) {
                submenu.setOpen(true, MenuFocusTarget.First, instant = false)
            }
        },
        modifier = modifier,
    )
}

@Composable
fun AuroraDropdownMenuSubContent(
    modifier: Modifier = Modifier,
    sideOffset: Dp = DropdownOffset,
    content: @Composable () -> Unit,
) {
    val root = LocalDropdownMenuRoot.current
    val parentLevel = LocalDropdownMenuLevel.current
    val submenu = LocalDropdownSubmenu.current
    val scope = rememberCoroutineScope()
    val level = remember(submenu, parentLevel, scope) {
        MenuLevelState(root = root, parent = parentLevel, subId = submenu.id, scope = scope)
    }
    SideEffect { submenu.level = level }
    DisposableEffect(level) {
        parentLevel.subLevels[submenu.id] = level
        onDispose {
            if (parentLevel.subLevels[submenu.id] === level) parentLevel.subLevels.remove(submenu.id)
            if (submenu.level === level) submenu.level = null
            submenu.cancelHover()
        }
    }
    val open = parentLevel.isPresent && parentLevel.openSubId == submenu.id
    val focusTarget = if (parentLevel.openSubId == submenu.id) {
        parentLevel.subFocus
    } else {
        MenuFocusTarget.None
    }
    val density = LocalDensity.current
    val sideOffsetPx = with(density) { sideOffset.roundToPx() }
    MenuPanelHost(
        level = level,
        open = open,
        instant = parentLevel.subInstant,
        reduceMotion = root.reduceMotion,
        focusTarget = focusTarget,
        panelModifier = modifier,
        side = AuroraDropdownMenuSide.Bottom,
        align = AuroraDropdownMenuAlign.Start,
        sideOffsetPx = sideOffsetPx,
        isRoot = false,
        submenuState = submenu,
        onOutsideDismiss = null,
    ) {
        CompositionLocalProvider(LocalDropdownMenuLevel provides level) {
            content()
        }
    }
}

@Composable
fun AuroraDropdownMenuLabel(
    text: String,
    modifier: Modifier = Modifier,
    inset: Boolean = false,
) {
    Text(
        text = text,
        style = Aurora.typography.caption,
        color = Aurora.colors.textSecondary,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        modifier = modifier
            .fillMaxWidth()
            .padding(
                start = DropdownPanelPadding + if (inset) 36.dp else 12.dp,
                end = 20.dp,
                top = 6.dp,
                bottom = 6.dp,
            ),
    )
}

@Composable
fun AuroraDropdownMenuSeparator(
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp)
            .height(1.dp)
            .background(Aurora.colors.border),
    )
}

@Composable
fun AuroraDropdownMenuShortcut(
    text: String,
    modifier: Modifier = Modifier,
) {
    val symbols = Aurora.typography.shortcutSymbols ?: dropdownShortcutSymbolFont
    val shortcut = remember(text, symbols) {
        buildAnnotatedString {
            append(text)
            symbols?.let { font ->
                text.forEachIndexed { index, char ->
                    if (char == '⇧' || char == '⌘') {
                        addStyle(SpanStyle(fontFamily = font), index, index + 1)
                    }
                }
            }
        }
    }
    Text(
        text = shortcut,
        style = Aurora.typography.caption,
        color = Aurora.colors.textSecondary,
        maxLines = 1,
        modifier = modifier,
    )
}
