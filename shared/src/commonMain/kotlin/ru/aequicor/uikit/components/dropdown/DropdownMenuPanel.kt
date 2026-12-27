package ru.aequicor.uikit.components.dropdown

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.focusable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.dropShadow
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.shadow.Shadow
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.PointerType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.semantics.SemanticsPropertyReceiver
import androidx.compose.ui.semantics.disabled
import androidx.compose.ui.semantics.isTraversalGroup
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.style.LineHeightStyle
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntRect
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupPositionProvider
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch
import ru.aequicor.uikit.icons.AuroraIcons
import ru.aequicor.uikit.theme.Aurora
import ru.aequicor.uikit.tokens.AuroraColors
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

// Motion tokens mirroring the beUI dropdown reference.
private val MenuEaseOut = androidx.compose.animation.core.CubicBezierEasing(0.16f, 1f, 0.3f, 1f)
private const val MenuOpenScale = 0.94f
private const val MenuExitScale = 0.97f
private const val MenuOpenTransformMillis = 200
private const val MenuOpenAlphaMillis = 120
private const val MenuExitMillis = 120
private const val MenuReducedOpenMillis = 150
private const val MenuReducedExitMillis = 120
private val MenuOpenTravel = 6.dp
private val MenuExitTravel = 3.dp
internal val DropdownPanelPadding = 9.dp
private val MenuPanelHorizontalInset = DropdownPanelPadding

internal val DropdownLineHeight = LineHeightStyle(
    alignment = LineHeightStyle.Alignment.Center,
    trim = LineHeightStyle.Trim.None,
)

internal val AuroraColors.dropdownBorder: Color
    get() = if (isDark) border else Color(0xFFEEEEEE)

internal val AuroraColors.dropdownMuted: Color
    get() = if (isDark) textSecondary else Color(0xFF636363)

internal val AuroraColors.dropdownText: Color
    get() = if (isDark) textPrimary else Color(0xFF0B0B0B)

private val AuroraColors.dropdownDanger: Color
    get() = if (isDark) danger else Color(0xFFEE343B)
private val MenuItemCornerRadius = 8.dp
private val MenuPanelCornerRadius = 16.dp

// Layout glides: SPRING_LAYOUT { stiffness: 360, damping: 32, mass: 0.6 }
// converted to a unit-mass Compose spring.
private val HighlightGlideSpring = spring<Float>(
    dampingRatio = 1.0886621f,
    stiffness = 600f,
)

// Overlay entrance pops: SPRING_PANEL { stiffness: 420, damping: 40, mass: 0.5 }
// converted to a unit-mass Compose spring.
private val PanelPopSpring = spring<Float>(
    dampingRatio = 1.3801311f,
    stiffness = 840f,
)

@Stable
private class PanelTransitionState {
    val alpha = Animatable(0f)
    val scale = Animatable(MenuOpenScale)
    val travel = Animatable(0f)
    var present by mutableStateOf(false)

    suspend fun snapShown() {
        alpha.snapTo(1f)
        scale.snapTo(1f)
        travel.snapTo(0f)
    }

    suspend fun snapHidden(openTravelPx: Float) {
        alpha.snapTo(0f)
        scale.snapTo(MenuOpenScale)
        travel.snapTo(openTravelPx)
    }

    suspend fun snapReducedHidden() {
        alpha.snapTo(0f)
        scale.snapTo(1f)
        travel.snapTo(0f)
    }
}

@Stable
private class MenuHighlightState {
    val x = Animatable(0f)
    val y = Animatable(0f)
    val width = Animatable(0f)
    val height = Animatable(0f)
}

private class LayoutCoordinatesHolder {
    var coords: LayoutCoordinates? = null
}

private fun MenuPlacement.sideDirection(): Offset = when (side) {
    MenuPlacementSide.Top -> Offset(0f, 1f)
    MenuPlacementSide.Bottom -> Offset(0f, -1f)
    MenuPlacementSide.Left -> Offset(1f, 0f)
    MenuPlacementSide.Right -> Offset(-1f, 0f)
}

@Composable
internal fun MenuPanelHost(
    level: MenuLevelState,
    open: Boolean,
    instant: Boolean,
    reduceMotion: Boolean,
    focusTarget: MenuFocusTarget,
    panelModifier: Modifier,
    side: AuroraDropdownMenuSide,
    align: AuroraDropdownMenuAlign,
    sideOffsetPx: Int,
    isRoot: Boolean,
    submenuState: SubmenuState?,
    onOutsideDismiss: (() -> Unit)?,
    content: @Composable () -> Unit,
) {
    val density = LocalDensity.current
    val openTravelPx = with(density) { MenuOpenTravel.toPx() }
    val exitTravelPx = with(density) { MenuExitTravel.toPx() }
    val transition = remember { PanelTransitionState() }

    LaunchedEffect(open, instant, reduceMotion) {
        if (open) {
            val fresh = !transition.present
            if (fresh) {
                level.prepareForOpen()
                level.placementState.reset()
                if (level.parent == null) level.root.keyRouter.setActive(level)
                when {
                    instant -> transition.snapShown()
                    reduceMotion -> transition.snapReducedHidden()
                    else -> transition.snapHidden(openTravelPx)
                }
                transition.present = true
            }
            if (instant) {
                if (!fresh) transition.snapShown()
                return@LaunchedEffect
            }
            if (reduceMotion) {
                transition.scale.snapTo(1f)
                transition.travel.snapTo(0f)
                transition.alpha.animateTo(1f, tween(MenuReducedOpenMillis, easing = MenuEaseOut))
            } else {
                coroutineScope {
                    launch { transition.alpha.animateTo(1f, tween(MenuOpenAlphaMillis, easing = MenuEaseOut)) }
                    launch { transition.scale.animateTo(1f, tween(MenuOpenTransformMillis, easing = MenuEaseOut)) }
                    launch { transition.travel.animateTo(0f, tween(MenuOpenTransformMillis, easing = MenuEaseOut)) }
                }
            }
        } else {
            if (!transition.present) return@LaunchedEffect
            if (instant) {
                transition.present = false
                return@LaunchedEffect
            }
            if (reduceMotion) {
                transition.scale.snapTo(1f)
                transition.travel.snapTo(0f)
                transition.alpha.animateTo(0f, tween(MenuReducedExitMillis, easing = MenuEaseOut))
            } else {
                coroutineScope {
                    launch { transition.alpha.animateTo(0f, tween(MenuExitMillis, easing = MenuEaseOut)) }
                    launch { transition.scale.animateTo(MenuExitScale, tween(MenuExitMillis, easing = MenuEaseOut)) }
                    launch { transition.travel.animateTo(exitTravelPx, tween(MenuExitMillis, easing = MenuEaseOut)) }
                }
            }
            transition.present = false
        }
    }

    if (!transition.present) return

    val placementState = level.placementState
    val positionProvider = remember(placementState) {
        object : PopupPositionProvider {
            override fun calculatePosition(
                anchorBounds: IntRect,
                windowSize: IntSize,
                layoutDirection: LayoutDirection,
                popupContentSize: IntSize,
            ): IntOffset {
                val placement = placementState.rawPlacement ?: return IntOffset.Zero
                return IntOffset(placement.left.roundToInt(), placement.top.roundToInt())
            }
        }
    }
    val properties = remember(open, isRoot) {
        if (isRoot) {
            dropdownMenuPopupProperties(
                focusable = open,
                dismissOnClickOutside = open,
            )
        } else {
            dropdownMenuPopupProperties(
                focusable = false,
                dismissOnClickOutside = false,
            )
        }
    }

    Popup(
        popupPositionProvider = positionProvider,
        onDismissRequest = if (isRoot) onOutsideDismiss else null,
        properties = properties,
    ) {
        val placed = placementState.placement != null
        LaunchedEffect(open, placed, focusTarget) {
            if (open && placed && focusTarget != MenuFocusTarget.None) {
                level.focusInitial(focusTarget)
            }
        }
        LaunchedEffect(open, placed) {
            if (open && placed) {
                // Let the synthetic pointer update from the layer attach settle first.
                withFrameNanos { }
                if (open) level.hoverReady = true
            }
        }
        MenuPlacementLayout(
            level = level,
            placementState = placementState,
            frozen = !open,
            isRoot = isRoot,
            side = side,
            align = align,
            sideOffsetPx = sideOffsetPx,
            submenuState = submenuState,
        ) {
            MenuPanelSurface(
                level = level,
                transition = transition,
                panelModifier = panelModifier,
                content = content,
            )
        }
    }
}

@Composable
private fun MenuPlacementLayout(
    level: MenuLevelState,
    placementState: PanelPlacementState,
    frozen: Boolean,
    isRoot: Boolean,
    side: AuroraDropdownMenuSide,
    align: AuroraDropdownMenuAlign,
    sideOffsetPx: Int,
    submenuState: SubmenuState?,
    content: @Composable () -> Unit,
) {
    val density = LocalDensity.current
    val metrics = remember(density, sideOffsetPx) {
        with(density) {
            MenuPlacementMetrics(
                viewportPadding = 8.dp.toPx(),
                sideOffset = sideOffsetPx.toFloat(),
                submenuAlignOffset = 9.dp.toPx(),
                submenuStackIndent = 16.dp.toPx(),
                submenuStackGap = 2.dp.toPx(),
            )
        }
    }
    val windowInfo = LocalWindowInfo.current
    val containerSize = windowInfo.containerSize
    Layout(content = content) { measurables, constraints ->
        // The layer's root constraints follow the real window size. LocalWindowInfo is the
        // fallback for platforms that hand the popup loose constraints.
        val windowWidth = constraints.maxWidth
            .takeIf { it != Constraints.Infinity && it > 0 }
            ?: containerSize.width.takeIf { it > 0 }
            ?: 100_000
        val windowHeight = constraints.maxHeight
            .takeIf { it != Constraints.Infinity && it > 0 }
            ?: containerSize.height.takeIf { it > 0 }
            ?: 100_000
        val windowSize = IntSize(windowWidth, windowHeight)
        val padding = metrics.viewportPadding.roundToInt()
        val limitWidth = max(windowWidth - padding * 2, 1)
        val limitHeight = max(windowHeight, 1)
        val child = measurables.first()

        val existing = placementState.rawPlacement
        if (frozen && existing != null) {
            val measured = child.measure(
                Constraints(
                    maxWidth = max(existing.width, 1),
                    maxHeight = max(existing.height, 1),
                ),
            )
            layout(measured.width, measured.height) { measured.place(0, 0) }
        } else {
            // Decide the height allowance before measuring so the content is measured exactly once.
            // The roomier side always has at least as much room as the chosen side, and the chosen
            // side fits whenever the content fits the roomier one.
            val maxHeightLimit = if (isRoot) {
                val trigger = level.root.triggerBounds
                if (trigger != null) {
                    val below = trigger.top + trigger.height + metrics.sideOffset
                    val roomBelow = windowHeight - metrics.viewportPadding - below
                    val roomAbove = trigger.top - metrics.sideOffset - metrics.viewportPadding
                    max(max(roomBelow, roomAbove), 0f).roundToInt()
                } else {
                    limitHeight
                }
            } else {
                max((windowHeight - metrics.viewportPadding * 2f).roundToInt(), 0)
            }
            val first = child.measure(
                Constraints(maxWidth = limitWidth, maxHeight = max(maxHeightLimit, 1)),
            )
            val placement = if (isRoot) {
                level.root.triggerBounds?.let { trigger ->
                    placeVerticalMenu(
                        trigger = trigger,
                        contentSize = IntSize(first.width, first.height),
                        side = side.toPlacementSide(),
                        align = align,
                        offset = metrics.sideOffset,
                        windowSize = windowSize,
                        metrics = metrics,
                    )
                }
            } else {
                val submenu = submenuState
                val parentLevel = level.parent
                val anchor = if (submenu != null && parentLevel != null) {
                    parentLevel.submenuAnchorRect(submenu)
                } else {
                    null
                }
                if (anchor != null) {
                    placeHorizontalMenu(
                        anchor = anchor,
                        contentSize = IntSize(first.width, first.height),
                        offset = metrics.sideOffset,
                        windowSize = windowSize,
                        metrics = metrics,
                    )
                } else {
                    null
                }
            }
            if (placement == null) {
                layout(first.width, first.height) { first.place(0, 0) }
            } else {
                placementState.update(placement)
                val finalHeight = min(first.height, placement.height)
                if (finalHeight <= 0) {
                    layout(first.width, 0) {}
                } else {
                    layout(first.width, finalHeight) { first.place(0, 0) }
                }
            }
        }
    }
}

private fun AuroraDropdownMenuSide.toPlacementSide(): MenuPlacementSide = when (this) {
    AuroraDropdownMenuSide.Top -> MenuPlacementSide.Top
    AuroraDropdownMenuSide.Bottom -> MenuPlacementSide.Bottom
}

@Composable
private fun MenuPanelSurface(
    level: MenuLevelState,
    transition: PanelTransitionState,
    panelModifier: Modifier,
    content: @Composable () -> Unit,
) {
    val colors = Aurora.colors
    val density = LocalDensity.current
    level.verticalPaddingPx = with(density) { DropdownPanelPadding.toPx() }.roundToInt()
    val shape = RoundedCornerShape(MenuPanelCornerRadius)

    val activeEntry = level.activeEntry
    val targetRect = activeEntry
        ?.takeIf { it.enabled }
        ?.let { level.itemBounds[it] }
    val glide = level.glide
    val reduceMotion = level.root.reduceMotion
    val highlight = remember { MenuHighlightState() }
    var highlightVisible by remember { mutableStateOf(false) }

    LaunchedEffect(targetRect, glide, reduceMotion) {
        val rect = targetRect
        if (rect == null) {
            highlightVisible = false
            return@LaunchedEffect
        }
        val shouldAnimate = highlightVisible && glide && !reduceMotion
        highlightVisible = true
        if (!shouldAnimate) {
            highlight.x.snapTo(rect.left)
            highlight.y.snapTo(rect.top)
            highlight.width.snapTo(rect.width)
            highlight.height.snapTo(rect.height)
        } else {
            coroutineScope {
                launch { highlight.x.animateTo(rect.left, HighlightGlideSpring) }
                launch { highlight.y.animateTo(rect.top, HighlightGlideSpring) }
                launch { highlight.width.animateTo(rect.width, HighlightGlideSpring) }
                launch { highlight.height.animateTo(rect.height, HighlightGlideSpring) }
            }
        }
    }

    val showHighlight = targetRect != null
    val highlightTone = activeEntry?.tone ?: AuroraDropdownMenuTone.Default
    val parentLevel = level.parent
    val isSubPanel = parentLevel != null

    Box(
        modifier = panelModifier
            .graphicsLayer {
                val placement = level.placementState.placement
                transformOrigin = TransformOrigin(
                    pivotFractionX = placement?.originXFraction ?: 0.5f,
                    pivotFractionY = placement?.originYFraction ?: 0f,
                )
                val direction = placement?.sideDirection() ?: Offset(0f, -1f)
                translationX = transition.travel.value * direction.x
                translationY = transition.travel.value * direction.y
                scaleX = transition.scale.value
                scaleY = transition.scale.value
                alpha = if (placement == null) 0f else transition.alpha.value
            }
            .defaultMinSize(minWidth = 192.dp)
            .dropShadow(
                shape,
                Shadow(
                    radius = 24.dp,
                    spread = (-8).dp,
                    color = Color.Black.copy(alpha = 0.16f),
                    offset = DpOffset(0.dp, 8.dp),
                ),
            )
            .background(if (colors.isDark) colors.background else Color(0xFFFCFCFC), shape)
            .border(1.dp, colors.dropdownBorder, shape)
            .clip(shape)
            .then(
                if (!isSubPanel) {
                    Modifier.onPreviewKeyEvent { event -> level.root.keyRouter.handleKey(event) }
                } else {
                    Modifier
                },
            )
            .onFocusChanged { state -> if (state.isFocused) level.onPanelFocused() }
            .focusRequester(level.panelFocusRequester)
            .focusable()
            .semantics { isTraversalGroup = true }
            .pointerInput(level) {
                awaitPointerEventScope {
                    while (true) {
                        val event = awaitPointerEvent(PointerEventPass.Main)
                        val change = event.changes.firstOrNull() ?: continue
                        if (change.type == PointerType.Touch) continue
                        when (event.type) {
                            PointerEventType.Enter -> {
                                if (parentLevel != null) {
                                    parentLevel.grace.clear()
                                }
                            }

                            PointerEventType.Move -> {
                                level.glide = true
                            }

                            PointerEventType.Exit -> {
                                level.onPanelPointerLeave()
                            }

                            else -> Unit
                        }
                    }
                }
            },
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(level.scrollState),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = DropdownPanelPadding),
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .onGloballyPositioned { level.setContentCoords(it) }
                        .drawBehind {
                            if (showHighlight) {
                                val color = when (highlightTone) {
                                    AuroraDropdownMenuTone.Destructive ->
                                        colors.danger.copy(alpha = 0.10f)

                                    AuroraDropdownMenuTone.Default ->
                                        colors.dropdownText.copy(alpha = 0.07f)
                                }
                                drawRoundRect(
                                    color = color,
                                    topLeft = Offset(highlight.x.value, highlight.y.value),
                                    size = Size(highlight.width.value, highlight.height.value),
                                    cornerRadius = CornerRadius(MenuItemCornerRadius.toPx()),
                                )
                            }
                        },
                ) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        content()
                    }
                }
            }
        }
    }
}

@Composable
internal fun MenuItemRow(
    level: MenuLevelState,
    entry: MenuItemEntry,
    text: String,
    modifier: Modifier = Modifier,
    leadingIcon: ImageVector?,
    shortcut: String?,
    trailing: (@Composable () -> Unit)? = null,
    inset: Boolean = false,
    tone: AuroraDropdownMenuTone = AuroraDropdownMenuTone.Default,
    disabled: Boolean = false,
    semanticsConfig: SemanticsPropertyReceiver.() -> Unit,
    onHover: (MenuItemEntry, Offset) -> Unit,
    onLeave: ((MenuItemEntry, Offset, PointerType) -> Unit)? = null,
    onClick: () -> Unit,
) {
    val colors = Aurora.colors
    val density = LocalDensity.current
    val coordsHolder = remember { LayoutCoordinatesHolder() }
    val currentOnHover = rememberUpdatedState(onHover)
    val currentOnLeave = rememberUpdatedState(onLeave)
    val currentOnClick = rememberUpdatedState(onClick)

    val isActive = level.activeEntry === entry
    LaunchedEffect(isActive) {
        if (isActive) {
            try {
                entry.bringIntoViewRequester.bringIntoView()
            } catch (_: IllegalStateException) {
                // The row may already be detached when the panel starts exiting.
            }
        }
    }

    val textColor = when (tone) {
        AuroraDropdownMenuTone.Default -> colors.dropdownText
        AuroraDropdownMenuTone.Destructive -> colors.dropdownDanger
    }
    val iconColor = when (tone) {
        AuroraDropdownMenuTone.Default -> colors.dropdownMuted
        AuroraDropdownMenuTone.Destructive -> colors.dropdownDanger
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = MenuPanelHorizontalInset),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .graphicsLayer { alpha = if (disabled) 0.5f else 1f }
                .onGloballyPositioned { coords ->
                    coordsHolder.coords = coords
                    level.updateItemLayout(entry, coords)
                }
                .semantics(mergeDescendants = true) {
                    semanticsConfig()
                    if (disabled) {
                        disabled()
                    } else {
                        onClick(label = null) {
                            currentOnClick.value()
                            true
                        }
                    }
                }
                .onFocusChanged { state -> if (state.isFocused) level.onItemFocused(entry) }
                .focusRequester(entry.focusRequester)
                .focusable(enabled = !disabled)
                .bringIntoViewRequester(entry.bringIntoViewRequester)
                .pointerInput(entry, level) {
                    awaitPointerEventScope {
                        while (true) {
                            val event = awaitPointerEvent(PointerEventPass.Main)
                            val change = event.changes.firstOrNull() ?: continue
                            val pointerType = change.type
                            if (pointerType == PointerType.Touch) continue
                            when (event.type) {
                                PointerEventType.Move, PointerEventType.Enter -> {
                                    val coords = coordsHolder.coords ?: continue
                                    if (level.isPresent) {
                                        if (level.shouldProcessHover(change.uptimeMillis)) {
                                            currentOnHover.value(entry, coords.localToWindow(change.position))
                                        }
                                    }
                                }

                                PointerEventType.Exit -> {
                                    val coords = coordsHolder.coords
                                    if (coords != null && level.isPresent) {
                                        currentOnLeave.value?.invoke(
                                            entry,
                                            coords.localToWindow(change.position),
                                            pointerType,
                                        )
                                    }
                                }

                                else -> Unit
                            }
                        }
                    }
                }
                .pointerInput(entry, level, disabled) {
                    detectTapGestures {
                        if (level.isPresent && !disabled) {
                            level.glide = true
                            level.focusEntry(entry, fromKeyboard = false)
                            currentOnClick.value()
                        }
                    }
                }
                .padding(
                    start = if (inset) 36.dp else 12.dp,
                    end = 12.dp,
                    top = 6.dp,
                    bottom = 6.dp,
                ),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            if (leadingIcon != null) {
                Icon(
                    imageVector = leadingIcon,
                    contentDescription = null,
                    tint = iconColor,
                    modifier = Modifier.size(16.dp),
                )
            }
            Text(
                text = text,
                style = Aurora.typography.body.copy(
                    fontSize = 13.875.sp,
                    lineHeightStyle = DropdownLineHeight,
                ),
                color = textColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
            if (shortcut != null) {
                AuroraDropdownMenuShortcut(
                    text = shortcut,
                    modifier = Modifier.padding(start = 16.dp),
                )
            }
            if (trailing != null) {
                Box(
                    modifier = Modifier.size(16.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    trailing()
                }
            }
        }
    }
}

@Composable
internal fun MenuItemCheckMark(
    visible: Boolean,
    reduceMotion: Boolean,
) {
    val colors = Aurora.colors
    val enter = if (reduceMotion) {
        fadeIn(tween(100))
    } else {
        fadeIn(PanelPopSpring) + scaleIn(PanelPopSpring, initialScale = 0.6f)
    }
    val exit = if (reduceMotion) {
        fadeOut(tween(100))
    } else {
        fadeOut(PanelPopSpring) + scaleOut(PanelPopSpring, targetScale = 0.6f)
    }
    AnimatedVisibility(
        visible = visible,
        enter = enter,
        exit = exit,
    ) {
        Icon(
            imageVector = AuroraIcons.MenuCheck,
            contentDescription = null,
            tint = colors.dropdownMuted,
            modifier = Modifier.size(14.dp),
        )
    }
}

@Composable
internal fun MenuItemRadioCheck(
    checked: Boolean,
    reduceMotion: Boolean,
) {
    val colors = Aurora.colors
    val spec = if (reduceMotion) tween<Float>(100) else PanelPopSpring
    val alphaState = animateFloatAsState(
        targetValue = if (checked) 1f else 0f,
        animationSpec = spec,
        label = "radioCheckAlpha",
    )
    val scaleState = animateFloatAsState(
        targetValue = if (checked) 1f else 0.6f,
        animationSpec = spec,
        label = "radioCheckScale",
    )
    Icon(
        imageVector = AuroraIcons.MenuCheck,
        contentDescription = null,
        tint = colors.dropdownMuted,
        modifier = Modifier
            .size(14.dp)
            .graphicsLayer {
                alpha = alphaState.value
                if (!reduceMotion) {
                    scaleX = scaleState.value
                    scaleY = scaleState.value
                }
            },
    )
}
