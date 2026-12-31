package ru.aequicor.uikit.components.ai_chat

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.*
import androidx.compose.ui.input.InputMode
import androidx.compose.ui.input.key.*
import androidx.compose.ui.platform.*
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.*
import androidx.compose.ui.window.*
import ru.aequicor.getPlatform
import ru.aequicor.uikit.chat.ChatSettings
import ru.aequicor.uikit.motion.wizardLoading
import ru.aequicor.uikit.components.ai_chat.items.AuroraModelOption
import ru.aequicor.uikit.primitives.LocalFocusNavigation
import ru.aequicor.uikit.theme.Aurora
import ru.aequicor.uikit.i18n.ai_chat.AuroraStrings as S

@Composable
internal expect fun WizardBackHandler(onBack: () -> Unit)

/** Keep the active segment over its panel, even after the header scrolls. */
private class MenuPosition(val anchor: WizardAnchor, val gap: Int, val above: Boolean) : PopupPositionProvider {
    override fun calculatePosition(
        anchorBounds: IntRect, windowSize: IntSize, layoutDirection: LayoutDirection, popupContentSize: IntSize,
    ): IntOffset {
        val delta = anchorBounds.left - anchor.origin
        val start = if (layoutDirection == LayoutDirection.Ltr) anchor.cell.left
            else anchor.cell.right - popupContentSize.width
        val maxX = (windowSize.width - popupContentSize.width).coerceAtLeast(0)
        val left = (delta + anchor.panel.left).coerceIn(0, maxX)
        val right = (delta + anchor.panel.right - popupContentSize.width).coerceIn(left, maxX)
        val y = if (above) anchorBounds.top - gap - popupContentSize.height else anchorBounds.bottom + gap
        return IntOffset((delta + start).coerceIn(left, right), y.coerceIn(0, (windowSize.height - popupContentSize.height).coerceAtLeast(0)))
    }
}

@Composable
internal fun WizardPopup(
    step: WizardStep,
    anchor: WizardAnchor,
    showing: Boolean,
    subtitle: String,
    options: List<WizardOption>,
    selected: String?,
    settings: ChatSettings,
    canApply: Boolean,
    retryApply: Boolean,
    onBack: () -> Unit,
    onDismiss: () -> Unit,
    onChoose: (String) -> Unit,
    onApply: () -> Unit,
    onRetry: () -> Unit,
) {
    val space = Aurora.spacing
    val colors = Aurora.colors
    val type = Aurora.typography
    val caption = type.bodySmall
    val touch = getPlatform().usesTouchLayout
    val height = if (touch) 48.dp else 40.dp
    val padding = space.medium + space.extraSmall
    val window = LocalWindowInfo.current.containerSize
    val measure = rememberTextMeasurer()
    val density = LocalDensity.current
    val gap = with(density) { space.extraSmall.roundToPx() }
    val count = S.ModelPickerCounter.text.replace("{step}", (step.ordinal + 1).toString())
    // Keep the subtitle centred without letting it reach a localized counter.
    val side = if (!showing) 48.dp else with(density) {
        (measure.measure(count, caption, maxLines = 1).size.width.toDp() + 19.dp + space.extraSmall)
            .coerceAtLeast(48.dp)
    }
    val width = if (!showing) 0.dp else with(density) {
        val max = (window.width - gap * 2).coerceAtLeast(1).toDp().coerceAtMost(480.dp)
        val min = anchor.panel.width.toDp().coerceAtMost(minOf(320.dp, max))
        val row = options.flatMap { listOfNotNull(it.name, it.provider) }.maxOfOrNull {
            measure.measure(it, type.label, maxLines = 1).size.width
        } ?: 0
        val header = maxOf(
            measure.measure(subtitle, caption, maxLines = 1).size.width,
            measure.measure(step.label.text, type.label, maxLines = 1).size.width,
        ).toDp() + side * 2
        maxOf(header, row.toDp() + padding * 2 + 14.dp).coerceIn(min, max)
    }
    val below = window.height - anchor.panel.bottom - gap
    val above = anchor.panel.top - gap
    val upwards = below < with(density) { (56.dp + height).roundToPx() } && above > below
    val maxHeight = with(density) {
        (if (upwards) above else below).coerceAtLeast(1).toDp().coerceAtMost(420.dp)
    }
    val position = remember(anchor, gap, upwards) { MenuPosition(anchor, gap, upwards) }
    Popup(
        popupPositionProvider = position, onDismissRequest = if (showing) onDismiss else null,
        properties = PopupProperties(focusable = showing, dismissOnBackPress = false, dismissOnClickOutside = showing),
    ) {
        if (!showing) return@Popup
        val busy = settings.loading || settings.pending != null
        val failure = settings.error
        // Loading and retry replace the focusable rows. Re-enter the step on
        // Back so Escape and arrow keys still work after the focused row leaves.
        val actionReplaced = failure != null && (!retryApply || options.isEmpty())
        key(step, busy, actionReplaced) {
            WizardBackHandler(onBack)
            val focus = LocalFocusManager.current
            val input = LocalInputModeManager.current
            val navigation = LocalFocusNavigation.current
            val back = remember { FocusRequester() }
            LaunchedEffect(step) { back.requestFocus() }
            Column(Modifier.width(width).heightIn(max = maxHeight)
                .wizardSurface(colors.menuSurface).testTag("model-picker")
                // The popup has its own input root. Observe Tab and pointer presses here too.
                .then(navigation?.observer ?: Modifier)
                .onPreviewKeyEvent {
                    if (it.type != KeyEventType.KeyDown) false
                    else when (it.key) {
                        Key.DirectionDown, Key.DirectionUp -> {
                            // Like Tab, make options focusable on the first key after a tap.
                            input.requestInputMode(InputMode.Keyboard)
                            navigation?.keyboard = true
                            focus.moveFocus(if (it.key == Key.DirectionDown) FocusDirection.Next else FocusDirection.Previous)
                        }
                        Key.Escape -> { onDismiss(); true }
                        Key.Back -> { onBack(); true }
                        else -> false
                    }
                }) {
                Box(Modifier.fillMaxWidth().heightIn(min = 56.dp)) {
                    WizardButton(S.ChatPrevious.text, onBack,
                        // A touchscreen launcher can leave the window in touch input mode.
                        // Keep a focus target so the first external Escape also reaches the menu.
                        Modifier.align(Alignment.CenterStart).focusRequester(back)
                            .focusProperties { canFocus = true }.testTag("picker-back"), height) {
                        WizardText("←", Modifier.padding(horizontal = space.small))
                    }
                    // A long engine/model name must leave room for a selectable
                    // row even in a short window. Only the title needs to scroll.
                    Column(Modifier.align(Alignment.Center).padding(horizontal = side)
                        .heightIn(max = (maxHeight - height - 1.dp).coerceAtLeast(height))
                        .verticalScroll(rememberScrollState()),
                        horizontalAlignment = Alignment.CenterHorizontally) {
                        WizardText(step.label.text, Modifier.semantics { heading() })
                        if (subtitle.isNotBlank()) WizardText(subtitle, style = caption)
                    }
                    WizardText(count,
                        Modifier.align(Alignment.CenterEnd).padding(end = 19.dp), style = caption)
                }
                Spacer(Modifier.fillMaxWidth().padding(horizontal = space.medium).height(1.dp).background(colors.chatPickerLine))
                Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState())) {
                    val hint = Modifier.padding(horizontal = padding, vertical = space.medium)
                        .semantics { liveRegion = LiveRegionMode.Polite }
                    if (!busy && (failure == null || retryApply)) {
                        options.forEachIndexed { index, option ->
                            if (option.provider != null && options.getOrNull(index - 1)?.provider != option.provider) {
                                WizardText(option.provider, Modifier.padding(horizontal = padding, vertical = space.extraSmall)
                                    .semantics { heading() }, colors.chatTool, caption)
                            }
                            AuroraModelOption(
                                name = option.name,
                                selected = selected == option.id,
                                onChoose = { onChoose(option.id) },
                                modifier = Modifier.testTag("chat-setting-${option.id}"),
                                enabled = option.enabled,
                                accessibleLabel = option.label,
                            )
                        }
                    }
                    when {
                        busy -> {
                            WizardText(if (settings.pending != null) S.ModelPickerUpdating.text else S.ChatLoading.text,
                                hint, colors.chatTool)
                            Spacer(Modifier.fillMaxWidth().padding(horizontal = padding, vertical = space.small)
                                .height(3.dp).wizardLoading(colors.chatQuoteReplyAccent))
                        }
                        failure != null -> {
                            WizardText(failure, hint, colors.danger)
                            WizardButton(S.ChatRetry.text, onRetry,
                                Modifier.fillMaxWidth().padding(horizontal = space.extraSmall)
                                    .testTag(if (retryApply) "apply-settings" else "retry-settings"),
                                height, inset = PaddingValues(horizontal = space.medium)) {
                                WizardText(S.ChatRetry.text, color = colors.chatQuoteReplyAccent)
                            }
                        }
                        options.isEmpty() && step == WizardStep.Reasoning -> {
                            WizardText(if (settings.fixedReasoning) S.ModelPickerManaged.text else S.ModelPickerNoLevels.text,
                                hint, colors.chatTool)
                            Spacer(Modifier.fillMaxWidth().padding(horizontal = space.medium).height(1.dp).background(colors.chatPickerLine))
                            Box(Modifier.fillMaxWidth().padding(horizontal = space.medium, vertical = 10.dp),
                                contentAlignment = Alignment.CenterEnd) {
                                WizardButton(S.ChatApply.text, onApply, Modifier.width(110.dp).testTag("apply-settings"),
                                    height = if (touch) 48.dp else 32.dp,
                                    inset = PaddingValues(horizontal = space.medium),
                                    enabled = canApply, fill = if (canApply) colors.chatLink else colors.chatPickerHover,
                                    hover = colors.chatQuoteReplyAccent) {
                                    WizardText(S.ChatApply.text, Modifier.weight(1f),
                                        if (canApply) colors.onPrimary else colors.chatTool,
                                        type.label.copy(fontWeight = FontWeight.SemiBold, textAlign = TextAlign.Center))
                                }
                            }
                        }
                        options.isEmpty() -> {
                            WizardText(if (step == WizardStep.Engine) S.ModelPickerNoEngines.text else S.ModelPickerNoModels.text,
                                hint, colors.chatTool)
                            if (step == WizardStep.Model && !settings.fixedEngine) {
                                WizardButton(S.ModelPickerChangeEngine.text, onBack,
                                    Modifier.fillMaxWidth().padding(horizontal = space.extraSmall), height,
                                    inset = PaddingValues(horizontal = space.medium)) {
                                    WizardText(S.ModelPickerChangeEngine.text, color = colors.chatQuoteReplyAccent)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
