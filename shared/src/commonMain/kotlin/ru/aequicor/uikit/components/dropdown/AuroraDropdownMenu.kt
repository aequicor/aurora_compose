package ru.aequicor.uikit.components.dropdown

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.focusable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.hoverable
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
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
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.InputMode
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
import androidx.compose.ui.platform.LocalInputModeManager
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ru.aequicor.uikit.icons.AuroraIcons
import ru.aequicor.uikit.theme.Aurora

private val TailwindEase = CubicBezierEasing(0.4f, 0f, 0.2f, 1f)

enum class AuroraDropdownMenuSide {
    Top,
    Bottom,
}

enum class AuroraDropdownMenuAlign {
    Start,
    Center,
    End,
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
 * Root of an animated dropdown menu, ported from the beUI motion dropdown.
 *
 * [open] switches the menu to controlled mode; when it is null the menu keeps its own state
 * starting from [defaultOpen]. [reduceMotion] mirrors the reference's reduced-motion mode:
 * panels fade without scaling or sliding and the hover highlight jumps instead of gliding.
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
    val state = remember { DropdownMenuRootState(open, defaultOpen, reduceMotion, scope) }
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
                state.triggerFocusRequester.requestFocusCatching()
            }
        }
    }

    CompositionLocalProvider(LocalDropdownMenuRoot provides state) {
        content()
    }
}

/**
 * Pill trigger for [AuroraDropdownMenu]: hover tint, rotating chevron and a keyboard-only focus ring.
 */
@Composable
fun AuroraDropdownMenuTrigger(
    text: String,
    modifier: Modifier = Modifier,
    disabled: Boolean = false,
) {
    val root = LocalDropdownMenuRoot.current
    val colors = Aurora.colors
    val interactionSource = root.triggerInteraction
    val isOpen = root.open
    val isHovered by interactionSource.collectIsHoveredAsState()
    val isFocused by interactionSource.collectIsFocusedAsState()
    val inputMode = LocalInputModeManager.current.inputMode
    val focusVisible = isFocused && inputMode == InputMode.Keyboard && !isOpen
    val focusManager = LocalFocusManager.current

    val triggerSurface = if (colors.isDark) colors.surfaceContainer else Color(0xFFF5F5F5)
    val containerColor by animateColorAsState(
        targetValue = if (isHovered && !disabled) {
            triggerSurface.copy(alpha = 0.6f)
        } else {
            triggerSurface
        },
        animationSpec = tween(durationMillis = 150, easing = TailwindEase),
        label = "dropdownTriggerBackground",
    )
    val chevronRotation by animateFloatAsState(
        targetValue = if (isOpen) 180f else 0f,
        animationSpec = tween(durationMillis = 200, easing = TailwindEase),
        label = "dropdownTriggerChevron",
    )

    val shape = Aurora.shapes.pill
    val density = LocalDensity.current
    val ringWidth = with(density) { 2.dp.toPx() }
    val ringInset = with(density) { 1.dp.toPx() }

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
    Row(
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
                        cornerRadius = CornerRadius(size.height / 2f + ringInset),
                        style = Stroke(width = ringWidth),
                    )
                }
            }
            .hoverable(interactionSource = interactionSource, enabled = !disabled)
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
                stateDescription = if (root.open) "Expanded" else "Collapsed"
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
                                    root.setOpen(
                                        next = false,
                                        focus = MenuFocusTarget.First,
                                        instant = false,
                                        restoreFocus = true,
                                    )
                                } else {
                                    root.triggerFocusRequester.requestFocusCatching()
                                }
                            } else if (root.open) {
                                root.setOpen(
                                    next = false,
                                    focus = MenuFocusTarget.First,
                                    instant = false,
                                    restoreFocus = true,
                                )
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
            .border(1.dp, if (colors.isDark) colors.border else Color(0xFFE8E8E8), shape)
            .height(40.dp)
            .padding(start = 21.dp, end = 17.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Text(
            text = text,
            style = Aurora.typography.body.copy(fontWeight = FontWeight.Medium),
            color = colors.dropdownText,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Icon(
            imageVector = AuroraIcons.MenuChevronDown,
            contentDescription = null,
            tint = colors.dropdownMuted,
            modifier = Modifier
                .size(16.dp)
                .graphicsLayer { rotationZ = chevronRotation },
        )
    }
}

@Composable
fun AuroraDropdownMenuContent(
    modifier: Modifier = Modifier,
    side: AuroraDropdownMenuSide = AuroraDropdownMenuSide.Bottom,
    align: AuroraDropdownMenuAlign = AuroraDropdownMenuAlign.Start,
    sideOffset: Dp = 6.dp,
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
                root.setOpen(false, MenuFocusTarget.First, instant = false, restoreFocus = true)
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
                root.setOpen(false, MenuFocusTarget.First, instant = false, restoreFocus = true)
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
                root.setOpen(false, MenuFocusTarget.First, instant = false, restoreFocus = true)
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
                tint = colors.dropdownMuted,
                modifier = Modifier.size(16.dp),
            )
        },
        inset = inset,
        tone = AuroraDropdownMenuTone.Default,
        disabled = disabled,
        semanticsConfig = {
            role = Role.Button
            stateDescription = if (open) "Expanded" else "Collapsed"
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
    sideOffset: Dp = 6.dp,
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
        style = Aurora.typography.label.copy(lineHeightStyle = DropdownLineHeight),
        color = Aurora.colors.dropdownMuted,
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
            .background(Aurora.colors.dropdownBorder),
    )
}

@Composable
fun AuroraDropdownMenuShortcut(
    text: String,
    modifier: Modifier = Modifier,
) {
    val shortcut = remember(text) {
        buildAnnotatedString {
            append(text)
            dropdownShortcutSymbolFont?.let { font ->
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
        style = Aurora.typography.label.copy(
            fontWeight = FontWeight.Normal,
            letterSpacing = 0.3.sp,
            lineHeightStyle = DropdownLineHeight,
        ),
        color = Aurora.colors.dropdownMuted,
        maxLines = 1,
        modifier = modifier,
    )
}
