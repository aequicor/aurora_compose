package ru.aequicor.uikit.chat

import ru.aequicor.uikit.tokens.AuroraInternalApi
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.key.*
import androidx.compose.ui.input.pointer.PointerIcon
import androidx.compose.ui.input.pointer.pointerHoverIcon
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.*
import androidx.compose.ui.window.*
import ru.aequicor.getPlatform
import ru.aequicor.uikit.components.ai_chat.*
import ru.aequicor.uikit.components.AuroraTooltip
import ru.aequicor.uikit.effects.hoverAction
import ru.aequicor.uikit.effects.hoverEffect
import ru.aequicor.uikit.icons.AuroraIcons
import ru.aequicor.uikit.motion.Press
import ru.aequicor.uikit.motion.MessageMenuMotion
import ru.aequicor.uikit.motion.MessageReveal
import ru.aequicor.uikit.motion.smoothContentSize
import ru.aequicor.uikit.primitives.auroraClickable
import ru.aequicor.uikit.theme.Aurora
import ru.aequicor.uikit.i18n.ai_chat.AuroraStrings as S

@Composable
@AuroraInternalApi
fun ChatIcon(
    icon: ImageVector, label: String, modifier: Modifier = Modifier,
    enabled: Boolean = true, primary: Boolean = false, selected: Boolean = false,
    iconSize: Dp = 17.dp, size: Dp = 32.dp, sendFace: Boolean = false,
    tint: Color = Color.Unspecified, onClick: () -> Unit,
) {
    val palette = Aurora.colors
    val attach = icon === TranscriptIcons.Attach
    val shape = if (primary) Aurora.shapes.pill else Aurora.shapes.small
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val zoom = Press.Compact.scale(pressed)
    val touch = getPlatform().usesTouchLayout
    val surface = when {
        attach -> palette.chatAttach
        sendFace && !enabled -> Color.Transparent
        sendFace -> if (icon == ChatIcons.Stop) palette.primary else palette.chatSend
        primary && enabled -> palette.primary
        primary -> palette.surfaceInset
        selected -> palette.primaryContainer
        else -> Color.Transparent
    }
    val ink = when {
        !enabled -> palette.textTertiary.copy(alpha = .62f)
        tint != Color.Unspecified -> tint
        attach -> palette.chatAttachInk
        primary -> palette.onPrimary
        selected -> palette.onPrimaryContainer
        else -> palette.textSecondary
    }
    val hover = if (surface.alpha == 0f) palette.navigationHover else ink.copy(alpha = .08f).compositeOver(surface)
    AuroraTooltip(label, visible = if (touch || !enabled) false else null) {
        Box(
            modifier.size(if (touch) maxOf(48.dp, size) else size)
                .graphicsLayer { scaleX = zoom; scaleY = zoom }
                .pointerHoverIcon(if (enabled) PointerIcon.Hand else PointerIcon.Default)
                .hoverEffect(shape, interaction, surface, hover)
                .auroraClickable(shape, interaction, enabled = enabled, onPrimary = primary, onClick = onClick),
            contentAlignment = Alignment.Center,
        ) { Icon(icon, label, Modifier.size(if (attach) 16.dp else iconSize), tint = ink) }
    }
}

@Composable
@AuroraInternalApi
fun ChatButton(
    label: String, modifier: Modifier = Modifier, enabled: Boolean = true,
    primary: Boolean = false, selected: Boolean = false, icon: ImageVector? = null, onClick: () -> Unit,
) {
    val colors = Aurora.colors
    val shape = Aurora.shapes.small
    val source = remember { MutableInteractionSource() }
    val fill = when {
        primary && enabled -> colors.primary
        selected -> colors.primaryContainer
        else -> colors.surfaceInset
    }
    val ink = when {
        !enabled -> colors.textTertiary
        primary -> colors.onPrimary
        selected -> colors.onPrimaryContainer
        else -> colors.textPrimary
    }
    Row(
        modifier.smoothContentSize().hoverEffect(shape, source, fill, ink.copy(alpha = .075f).compositeOver(fill))
            .auroraClickable(shape, source, enabled, onPrimary = primary, onClick = onClick)
            .padding(horizontal = Aurora.spacing.medium, vertical = 6.dp)
            .heightIn(min = if (getPlatform().usesTouchLayout) 36.dp else 22.dp),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.Center,
    ) {
        if (icon != null) {
            Icon(icon, null, Modifier.size(16.dp), tint = ink)
            Spacer(Modifier.width(Aurora.spacing.extraSmall))
        }
        Text(label, color = ink, style = Aurora.typography.label, fontWeight = FontWeight.Medium)
    }
}

@Composable
internal fun InlineAction(text: String, modifier: Modifier = Modifier, onClick: () -> Unit) {
    Text(text, modifier.hoverAction(Aurora.shapes.small, onClick = onClick)
        .padding(horizontal = Aurora.spacing.small, vertical = Aurora.spacing.extraSmall),
        style = Aurora.typography.bodySmall, color = Aurora.colors.primary, fontWeight = FontWeight.Medium)
}

internal typealias ChatOption = MessageAction

internal class ChatPopupPosition(
    private val cursor: IntOffset? = null,
    private val gap: Int = 4,
    private val alignEnd: Boolean = false,
) : PopupPositionProvider {
    override fun calculatePosition(
        anchorBounds: IntRect,
        windowSize: IntSize,
        layoutDirection: LayoutDirection,
        popupContentSize: IntSize,
    ): IntOffset {
        val x = cursor?.let { anchorBounds.left + it.x }
            ?: if (alignEnd && layoutDirection == LayoutDirection.Ltr) anchorBounds.right - popupContentSize.width
            else anchorBounds.left
        val top = cursor?.let { anchorBounds.top + it.y } ?: anchorBounds.top
        val below = anchorBounds.bottom + gap
        val above = top - popupContentSize.height - gap
        val y = if (cursor != null && above >= 0 || below + popupContentSize.height > windowSize.height) above else below
        return IntOffset(
            x.coerceIn(0, (windowSize.width - popupContentSize.width).coerceAtLeast(0)),
            y.coerceIn(0, (windowSize.height - popupContentSize.height).coerceAtLeast(0)),
        )
    }
}

@Stable
internal class ChatMenuState {
    var open by mutableStateOf(false)
        private set
    var pointer by mutableStateOf<IntOffset?>(null)
        private set
    var hover by mutableStateOf(false)
        private set

    var context by mutableStateOf<MessageContext?>(null)
        private set
    var entered by mutableStateOf(false)
        private set
    // Actions can immediately mutate history. Keep the same labels and width while closing.
    var lastEntries: List<ChatOption> = emptyList()

    fun show(at: IntOffset? = null, byHover: Boolean = false, context: MessageContext? = null) {
        pointer = at
        hover = byHover
        this.context = context
        entered = false
        open = true
    }
    fun visit() { if (open && hover) entered = true }
    fun close() { open = false }
    fun finishExit() {
        if (!open) {
            context = null
            lastEntries = emptyList()
            pointer = null
            hover = false
        }
    }
}

/** Keep the menu attached to the visible 24 dp circle, including when the panel
 * flips vertically or gets clamped horizontally. Never chase a moving row on exit. */
internal class MessageMenuPosition(
    private val cursor: IntOffset?, private val outgoing: Boolean, private val badge: Int,
    private val motion: MessageMenuMotion?, private val viewport: IntRect? = null,
    private val isOpen: () -> Boolean,
) : PopupPositionProvider {
    private var last: IntOffset? = null

    override fun calculatePosition(
        anchorBounds: IntRect, windowSize: IntSize, layoutDirection: LayoutDirection, popupContentSize: IntSize,
    ): IntOffset {
        last?.takeUnless { isOpen() }?.let { return it }
        val center = cursor ?: anchorBounds.center
        val r = if (cursor == null) badge / 2 else 0
        val down = center.y - r
        val up = center.y + r
        // A chat can occupy only one pane inside a larger window. Keep its
        // popup off sibling panes whenever the visible chat can contain it.
        val safe = viewport?.intersect(IntRect(IntOffset.Zero, windowSize))
        val horizontal = safe?.takeIf { it.width >= popupContentSize.width }
        val vertical = safe?.takeIf { it.height >= popupContentSize.height }
        val left = horizontal?.left ?: 0
        val rightEdge = horizontal?.right ?: windowSize.width
        val top = vertical?.top ?: 0
        val bottom = vertical?.bottom ?: windowSize.height
        val below = bottom - down
        val y = if (popupContentSize.height <= below || below >= up - top) down else up - popupContentSize.height
        val right = (layoutDirection == LayoutDirection.Rtl) != (outgoing && cursor == null)
        val x = if (right) center.x + r - popupContentSize.width else center.x - r
        val result = IntOffset(x.coerceIn(left, (rightEdge - popupContentSize.width).coerceAtLeast(left)),
            y.coerceIn(top, (bottom - popupContentSize.height).coerceAtLeast(top)))
        motion?.anchorInPanel = center - result
        last = result
        return result
    }
}

@Composable
internal fun ChatMenu(
    icon: ImageVector, title: String, options: List<ChatOption>, modifier: Modifier = Modifier,
    size: Dp = 32.dp, controller: ChatMenuState = remember { ChatMenuState() },
    message: Boolean = false, outgoing: Boolean = false, canHover: Boolean = false,
    holdForActions: Boolean = false,
    badge: MessageReveal = MessageReveal.Visible,
) {
    val row = LocalMessageInteraction.current
    val preview = message && !getPlatform().usesTouchLayout && !outgoing && row != null &&
        row.ui.state.snapshot.messages.lastOrNull { it is AgentMessage }?.id == row.id
    ActionMenu(icon, title, options, modifier, size, controller, message, outgoing, canHover, holdForActions,
        badge, preview) { row?.ui?.visibleBounds }
}

/** A modal owned by the widget. Dialog keeps focus and system Back inside its own window. */
@Composable
internal fun ChatDialog(
    title: String, dismiss: () -> Unit, width: Dp = 460.dp,
    actions: (@Composable () -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    Dialog(onDismissRequest = dismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        val shape = Aurora.shapes.large
        val colors = Aurora.colors
        val space = Aurora.spacing
        val first = remember { FocusRequester() }
        val close by rememberUpdatedState(dismiss)
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Box(Modifier.matchParentSize().pointerInput(Unit) { detectTapGestures { close() } })
            Column(
                Modifier.padding(space.medium).widthIn(max = width).fillMaxWidth().fillMaxHeight(.94f).wrapContentHeight()
                    .chatIsland(shape, colors.surfaceContainer, raised = true)
                    .onPreviewKeyEvent {
                        if (it.key == Key.Escape && it.type == KeyEventType.KeyDown) { dismiss(); true } else false
                    }.padding(space.large).testTag("chat-dialog"),
                verticalArrangement = Arrangement.spacedBy(space.medium),
            ) {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Text(title, Modifier.weight(1f).semantics { heading() }, color = colors.textPrimary,
                        style = Aurora.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                    ChatIcon(AuroraIcons.Close, S.Close.text, Modifier.focusRequester(first), onClick = dismiss)
                }
                Column(
                    Modifier.weight(1f, fill = false).fillMaxWidth().verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(space.small),
                    content = content,
                )
                actions?.let { FlowRow(horizontalArrangement = Arrangement.spacedBy(space.small),
                    verticalArrangement = Arrangement.spacedBy(space.small)) { it() } }
            }
            LaunchedEffect(Unit) { first.requestFocus() }
        }
    }
}
