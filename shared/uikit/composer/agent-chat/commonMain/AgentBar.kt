package ru.aequicor.uikit.chat

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.focusable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.layout.*
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.FocusDirection
import androidx.compose.ui.input.key.*
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupProperties
import androidx.compose.foundation.verticalScroll
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.*
import ru.aequicor.getPlatform
import ru.aequicor.uikit.components.AuroraTooltip
import ru.aequicor.uikit.components.ai_chat.parameters
import ru.aequicor.uikit.effects.hoverAction
import ru.aequicor.uikit.icons.AuroraIcons
import ru.aequicor.uikit.motion.promptResize
import ru.aequicor.uikit.theme.Aurora
import ru.aequicor.uikit.i18n.ai_chat.AuroraStrings as S

/** Optional, host-owned metadata and controls for the current conversation. */
data class ChatHeader(
    val project: String? = null,
    val title: String? = null,
    val contextPercent: Int? = null,
    val onRename: ((String) -> Unit)? = null,
    val engineSettings: (@Composable (String) -> Unit)? = null,
    val mode: ChatAgentMode? = null,
)

/** A confirmed engine value. Omit a fixed mode, or omit onSelect for a read-only one. */
data class ChatAgentMode(
    val engineId: String,
    val selected: String?,
    val choices: Map<String, String>,
    val onSelect: ((String) -> Unit)? = null,
    val pending: String? = null,
    val error: String? = null,
    val descriptions: Map<String, String> = emptyMap(),
)

private enum class Panel { Project, Title, Engine, Agents }

@Composable
internal fun AgentBar(ui: ChatUi, header: ChatHeader?, modifier: Modifier) {
    val snapshot = ui.state.snapshot
    val settings = snapshot.settings
    val picker = settings?.parameters()?.isNotEmpty() == true
    val project = header?.project?.takeIf { it.isNotBlank() }
    val title = header?.title?.takeIf { it.isNotBlank() }
    val context = header?.contextPercent?.coerceIn(0, 100)
    val engine = settings?.applied?.engine
    val extra = header?.engineSettings?.takeIf { engine != null }
    val mode = header?.mode?.takeIf { it.engineId == engine && it.choices.isNotEmpty() }
    val hasOptions = extra != null || mode != null
    val agents = snapshot.subagents.takeIf { snapshot.capabilities.showSubagents }.orEmpty()
    val identity = project != null || title != null || agents.isNotEmpty()
    if (!identity && !picker && !hasOptions && context == null) return

    val space = Aurora.spacing
    val colors = Aurora.colors
    val touch = getPlatform().usesTouchLayout
    var panel by remember(ui, engine) { mutableStateOf<Panel?>(null) }
    val close: () -> Unit = { panel = null }
    // Only the occupied area can obstruct the first question as the work header opens.
    val pickerOnly = picker && !identity && context == null && !hasOptions
    val occupied = Modifier.onGloballyPositioned { ui.barBounds = it.boundsInWindow().roundToIntRect() }
    DisposableEffect(ui) { onDispose { ui.barBounds = IntRect.Zero } }
    BoxWithConstraints(modifier.testTag("chat-header").then(if (pickerOnly) Modifier else occupied)) {
        val compact = maxWidth < 640.dp
        val narrow = maxWidth < 480.dp
        val iconOnly = maxWidth < 380.dp
        val projectLimit = maxWidth / 3
        val target = if (touch) 48.dp else 32.dp
        val spacing = space.extraSmall + space.tiny
        @Composable fun Subagents() {
            if (agents.isEmpty()) return
            val label = S.ChatSubagents.text
            val (active, done) = agents.partition { it.status == WorkStatus.Running || it.status == WorkStatus.Waiting }
            val count = "${active.size}/${agents.size}"
            HeaderDropdown(panel == Panel.Agents, close, "header-agents-menu", alignEnd = true, trigger = { anchor ->
                Island("$label · $count", "header-agents", { panel = Panel.Agents }, anchor) {
                    Icon(AuroraIcons.User, null, Modifier.size(16.dp), tint = colors.chatTool)
                    if (!compact) BarText(label)
                    BarText(count)
                    if (!compact) Icon(AuroraIcons.ChevronDown, null, Modifier.size(12.dp), tint = colors.chatTool)
                }
            }) {
                for ((title, group) in listOf(S.ChatActiveGroup to active, S.ChatFinishedGroup to done)) {
                    if (group.isEmpty()) continue
                    MenuLabel(title.text)
                    for (agent in group) key(agent.id) {
                        val status = when (agent.status) {
                            WorkStatus.Waiting -> S.ChatWaiting
                            WorkStatus.Running -> S.ChatToolRunning
                            WorkStatus.Completed -> S.ChatDone
                            WorkStatus.Stopped -> S.ChatStopped
                            WorkStatus.Failed -> S.ChatStatusError
                        }
                        MenuRow(agent.title, status.text, "header-agent-${agent.id}") {
                            close()
                            ui.child = agent.id
                            ui.emit(ChatAction.OpenSubagent(ui.state.chatId, agent.id))
                        }
                    }
                }
            }
        }
        @Composable fun Options() {
            if (!hasOptions || settings == null || engine == null) return
            val current = mode?.let { it.choices[it.selected] ?: it.selected }
            val editable = snapshot.idle && !settings.loading && settings.pending == null
            val label = S.ChatExtraSettings.text
            HeaderDropdown(panel == Panel.Engine, close, "header-engine-menu", trigger = { anchor ->
                val full = current != null && !compact
                Island(listOfNotNull(label, current).joinToString(" · "), "header-engine", { panel = Panel.Engine },
                    anchor.width(if (full) 162.dp else target)) {
                    Icon(AuroraIcons.Settings, null, Modifier.size(16.dp), tint = colors.chatInk)
                    if (full) BarText(requireNotNull(current), Modifier.weight(1f, fill = false))
                }
            }) {
                MenuLabel(settings.engines.firstOrNull { it.id == engine }?.label ?: engine)
                if (!editable) BarDetails(S.ChatConfigLock.text)
                if (mode != null) {
                    MenuLabel(S.ChatModeTitle.text)
                    for ((id, name) in mode.choices) key(id) {
                        MenuRow(name, mode.descriptions[id], "header-mode-$id", selected = mode.selected == id,
                            enabled = editable && mode.pending == null && mode.onSelect != null) {
                            if (id != mode.selected) mode.onSelect?.invoke(id)
                        }
                    }
                    if (mode.pending != null) Text(S.ChatModeApplying.text,
                        Modifier.semantics { liveRegion = LiveRegionMode.Polite }, style = Aurora.typography.caption, color = colors.chatMetadata)
                    mode.error?.let { Text(it, Modifier.semantics { error(it) }, color = colors.danger, style = Aurora.typography.caption) }
                }
                if (extra != null && editable && mode?.pending == null) extra(engine)
            }
        }
        Column(Modifier.fillMaxWidth().promptResize(), verticalArrangement = Arrangement.spacedBy(space.small)) {
            if (identity) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(spacing),
                    verticalAlignment = Alignment.CenterVertically) {
                    if (project != null) Island(project, "header-project", { panel = Panel.Project },
                        if (iconOnly) Modifier.width(target) else Modifier.widthIn(max = projectLimit)) {
                        Icon(ChatIcons.Folder, null, Modifier.size(16.dp), tint = colors.chatTool)
                        if (!iconOnly) BarText(project, Modifier.weight(1f, fill = false))
                    }
                    Box(Modifier.weight(1f)) {
                        if (title != null) Island(title, "header-title", { panel = Panel.Title }, titleStyle = true) {
                            BarText(title, Modifier.weight(1f, fill = false), strong = true)
                            Icon(AuroraIcons.ChevronDown, null, Modifier.size(14.dp), tint = colors.chatTool)
                        }
                    }
                    if (narrow) Options()
                    Subagents()
                }
            }
            if (picker || context != null || hasOptions && (!narrow || !identity)) {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(if (compact) spacing else space.medium)) {
                    Row(Modifier.weight(1f), horizontalArrangement = Arrangement.spacedBy(spacing),
                        verticalAlignment = Alignment.CenterVertically) {
                        if (picker) ChatSettingsPanel(ui, Modifier.weight(1f, fill = false)
                            .then(if (pickerOnly) occupied else Modifier))
                        if (!narrow || !identity) Options()
                    }
                    if (context != null) ContextMeter(context, compact, target)
                }
            }
        }
    }
    when (panel) {
        Panel.Project -> if (project != null) ChatDialog(S.ChatProjectTitle.text, close) { BarDetails(project) }
        Panel.Title -> if (title != null) {
            var name by remember(title) { mutableStateOf(title) }
            val rename = header.onRename
            ChatDialog(S.ChatTitleLabel.text, close, actions = {
                if (rename != null) ChatButton(S.Save.text, Modifier.testTag("header-save-title"),
                    enabled = name.isNotBlank(), primary = true) { rename(name.trim()); close() }
            }) {
                BarDetails(title)
                if (rename != null) LabelledInput(S.ChatTitleLabel.text, name, "header-title-input") { name = it }
            }
        }
        Panel.Engine, Panel.Agents, null -> Unit
    }
}

@Composable
private fun HeaderDropdown(
    open: Boolean, close: () -> Unit, tag: String, alignEnd: Boolean = false, trigger: @Composable (Modifier) -> Unit,
    content: @Composable ColumnScope.() -> Unit,
) {
    val anchor = remember { FocusRequester() }
    Box {
        trigger(Modifier.focusRequester(anchor))
        if (open) Popup(
            popupPositionProvider = remember(alignEnd) { ChatPopupPosition(alignEnd = alignEnd) },
            onDismissRequest = close,
            properties = PopupProperties(focusable = true),
        ) {
            val focus = LocalFocusManager.current
            val menuFocus = remember { FocusRequester() }
            Column(Modifier.padding(4.dp).width(292.dp).heightIn(max = 360.dp)
                .chatIsland(Aurora.shapes.medium, Aurora.colors.menuSurface, raised = true)
                .testTag(tag).onPreviewKeyEvent {
                    if (it.type != KeyEventType.KeyDown) return@onPreviewKeyEvent false
                    when (it.key) {
                        Key.Escape -> { close(); anchor.requestFocus(); true }
                        Key.DirectionDown -> focus.moveFocus(FocusDirection.Next)
                        Key.DirectionUp -> focus.moveFocus(FocusDirection.Previous)
                        else -> false
                    }
                }.focusRequester(menuFocus).focusable()
                .verticalScroll(rememberScrollState()).padding(Aurora.spacing.small),
                verticalArrangement = Arrangement.spacedBy(Aurora.spacing.extraSmall), content = content)
            LaunchedEffect(Unit) {
                // A read-only menu can have no focusable rows and must still receive Escape.
                menuFocus.requestFocus()
                focus.moveFocus(FocusDirection.Next)
            }
        }
    }
}

@Composable
private fun MenuLabel(text: String) {
    Text(text, Modifier.padding(horizontal = Aurora.spacing.small, vertical = Aurora.spacing.extraSmall)
        .semantics { heading() }, style = Aurora.typography.caption, color = Aurora.colors.chatMetadata)
}

@Composable
private fun MenuRow(
    title: String, detail: String?, tag: String, selected: Boolean? = null, enabled: Boolean = true, action: () -> Unit,
) {
    val shape = Aurora.shapes.small
    val colors = Aurora.colors
    Row(Modifier.fillMaxWidth().testTag(tag).semantics(mergeDescendants = true) {
        if (selected != null) this.selected = selected
        if (!enabled) disabled()
    }.then(if (enabled) Modifier.hoverAction(shape, onClick = action) else Modifier)
        .heightIn(min = if (getPlatform().usesTouchLayout) 48.dp else 36.dp).padding(Aurora.spacing.small),
        verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text(title, style = Aurora.typography.label, color = if (enabled) colors.chatInk else colors.textTertiary)
            if (detail != null) Text(detail, style = Aurora.typography.caption, color = colors.chatMetadata)
        }
        if (selected == true) Icon(AuroraIcons.Check, null, Modifier.size(16.dp), tint = colors.primary)
    }
}

@Composable
private fun Island(
    label: String, tag: String, action: () -> Unit, modifier: Modifier = Modifier,
    enabled: Boolean = true, titleStyle: Boolean = false, content: @Composable RowScope.() -> Unit,
) {
    val shape = Aurora.shapes.small
    val touch = getPlatform().usesTouchLayout
    AuroraTooltip(label, visible = if (touch) false else null) {
        Row(modifier.testTag(tag).chatIsland(shape, glass = true)
            .semantics(mergeDescendants = true) {
                contentDescription = label
                if (!enabled) disabled()
            }.then(if (enabled) Modifier.hoverAction(shape, onClick = action) else Modifier)
            .heightIn(min = if (touch) 48.dp else 32.dp)
            .padding(horizontal = if (titleStyle) Aurora.spacing.medium else Aurora.spacing.small),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(
                if (titleStyle) Aurora.spacing.small + Aurora.spacing.tiny else Aurora.spacing.extraSmall,
                Alignment.CenterHorizontally),
            content = content)
    }
}

@Composable
private fun BarText(text: String, modifier: Modifier = Modifier, strong: Boolean = false) {
    val scroll = rememberScrollState()
    val overflow = Modifier.graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }.drawWithCache {
        val fade = minOf(18.dp.toPx(), size.width / 2)
        val left = Brush.horizontalGradient(listOf(Color.Transparent, Color.Black), 0f, fade)
        val right = Brush.horizontalGradient(listOf(Color.Black, Color.Transparent), size.width - fade, size.width)
        onDrawWithContent {
            drawContent()
            if (scroll.canScrollBackward) drawRect(left, blendMode = BlendMode.DstIn)
            if (scroll.canScrollForward) drawRect(right, blendMode = BlendMode.DstIn)
        }
    }
    Text(text, modifier.then(overflow).horizontalScroll(scroll), style = Aurora.typography.label, color = Aurora.colors.chatInk,
        fontWeight = if (strong) FontWeight.Medium else FontWeight.Normal, maxLines = 1, softWrap = false)
}

@Composable
private fun BarDetails(value: String) {
    Text(value, style = Aurora.typography.body, color = Aurora.colors.textPrimary)
}

@Composable
private fun ContextMeter(percent: Int, compact: Boolean, target: Dp) {
    val colors = Aurora.colors
    val label = S.ChatContextLabel.text
    val description = "$label $percent%"
    AuroraTooltip(description) {
        Row(Modifier.testTag("header-context").chatIsland(Aurora.shapes.small, glass = true)
            .semantics(mergeDescendants = true) {
                contentDescription = description
                progressBarRangeInfo = ProgressBarRangeInfo(percent.toFloat(), 0f..100f)
            }.heightIn(min = target).padding(horizontal = Aurora.spacing.small),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(Aurora.spacing.extraSmall + Aurora.spacing.tiny)) {
            if (!compact) Text(label, style = Aurora.typography.label, color = colors.chatMetadata)
            Canvas(Modifier.size(16.dp)) {
                val stroke = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round)
                val radius = (size.minDimension - stroke.width) / 2
                drawCircle(colors.chatPickerTrack, radius, style = stroke)
                if (percent > 0) drawArc(if (percent >= 90) colors.danger else colors.warning, -90f,
                    3.6f * percent, false, topLeft = center - androidx.compose.ui.geometry.Offset(radius, radius),
                    size = androidx.compose.ui.geometry.Size(radius * 2, radius * 2), style = stroke)
            }
            Text("$percent%", Modifier.widthIn(min = 37.dp), style = Aurora.typography.label,
                color = colors.chatInk, textAlign = androidx.compose.ui.text.style.TextAlign.End)
        }
    }
}
