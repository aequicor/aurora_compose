package ru.aequicor.uikit.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Icon
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.dropShadow
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.shadow.Shadow
import androidx.compose.ui.input.key.*
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.*
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupPositionProvider
import ru.aequicor.uikit.components.dropdown.dropdownMenuPopupProperties
import ru.aequicor.uikit.effects.hoverAction
import ru.aequicor.uikit.icons.AuroraIcons
import ru.aequicor.uikit.motion.popupTransition
import ru.aequicor.uikit.primitives.*
import ru.aequicor.uikit.primitives.GalleryText as Text
import ru.aequicor.uikit.theme.Aurora
import ru.aequicor.uikit.tokens.AuroraStrings
import ru.aequicor.uikit.tokens.FieldBorder
import ru.aequicor.uikit.tokens.FieldFocus
import ru.aequicor.uikit.tokens.LocalGalleryLanguage

@Composable
fun AuroraSearchTextField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    modifier: Modifier = Modifier,
    placeholder: String = "",
    errorText: String? = null,
    enabled: Boolean = true,
    border: FieldBorder = FieldBorder.None,
    focusIndicator: FieldFocus = Aurora.focus.fieldFocus,
    suggestions: List<String> = emptyList(),
    onSelect: (String) -> Unit = onValueChange,
    initiallyExpanded: Boolean = false,
) {
    val editor = rememberFieldValue(value)
    val focusRequester = remember { FocusRequester() }
    var expanded by remember { mutableStateOf(initiallyExpanded) }
    var focused by remember { mutableStateOf(false) }
    val language = LocalGalleryLanguage.current
    val search = remember(suggestions, language) {
        SearchIndex(suggestions, language) { name, locale -> SearchTerms(locale, name) }
    }
    val matches = remember(value, search) { search.search(value).take(5) }
    var index by remember(value, matches) { mutableIntStateOf(-1) }
    val open = enabled && expanded
    fun close() {
        expanded = false
        index = -1
    }
    fun choose(i: Int) {
        val match = matches.getOrNull(i) ?: return
        // Acceptance also resets selection for an already selected name.
        editor.value = TextFieldValue(match, selection = TextRange(match.length))
        focusRequester.requestFocus()
        onSelect(match)
        close()
    }
    BoxWithConstraints(modifier) {
        FieldInput(
            editor.value, {
                val changed = editor.value.text != it.text
                editor.value = it
                if (changed) {
                    expanded = true
                    onValueChange(it.text)
                }
            }, label, Modifier, placeholder, errorText, enabled,
            border, focusIndicator, filled = true, showLabel = false, shape = Aurora.shapes.pill,
            editorModifier = Modifier.focusRequester(focusRequester).onFocusChanged {
                if (focused && !it.isFocused) close()
                if (it.isFocused) expanded = true
                focused = it.isFocused
            }.pointerInput(enabled) {
                awaitPointerEventScope {
                    while (enabled) if (awaitPointerEvent(PointerEventPass.Initial).type == PointerEventType.Press) expanded = true
                }
            }.onPreviewKeyEvent {
                if (it.type != KeyEventType.KeyDown) return@onPreviewKeyEvent false
                when (it.key) {
                    Key.DirectionDown, Key.DirectionUp -> {
                        expanded = true
                        if (matches.isNotEmpty()) index = when {
                            it.key == Key.DirectionDown -> (index + 1) % matches.size
                            index <= 0 -> matches.lastIndex
                            else -> index - 1
                        }
                    }
                    Key.Enter, Key.NumPadEnter -> if (open) choose(index.coerceAtLeast(0)) else return@onPreviewKeyEvent false
                    Key.Escape -> if (open) close() else return@onPreviewKeyEvent false
                    else -> return@onPreviewKeyEvent false
                }
                true
            }.semantics {
                matches.getOrNull(index)?.let { stateDescription = it }
            },
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
            keyboardActions = KeyboardActions(onSearch = { choose(index.coerceAtLeast(0)) }),
            leading = {
                Icon(AuroraIcons.FieldSearch, null, Modifier.padding(start = 17.dp, end = 9.dp).size(20.dp),
                    tint = Aurora.colors.fieldLabel)
            },
        )
        val transition = popupTransition(open, instant = false, reduceMotion = false, onPrepare = {})
        if (transition.present) {
            val gap = with(LocalDensity.current) { 6.dp.roundToPx() }
            val panelWidth = maxWidth
            Popup(
                popupPositionProvider = remember(gap) { SuggestionPosition(gap) },
                properties = dropdownMenuPopupProperties(focusable = false, dismissOnClickOutside = open),
                onDismissRequest = { close() },
            ) {
                val shape = Aurora.shapes.suggestions
                val colors = Aurora.colors
                val style = Aurora.typography.fieldText
                MenuTextLayer(shape, { transition.alpha.value }) { mask ->
                    Column(
                        Modifier.width(panelWidth).testTag("field-results").graphicsLayer {
                            alpha = transition.alpha.value
                            scaleX = transition.scale.value
                            scaleY = scaleX
                            translationY = transition.travel.value
                        }.then(mask)
                            .dropShadow(shape, Shadow(32.dp, colors.fieldText.copy(alpha = .125f), offset = DpOffset(0.dp, 12.dp)))
                            .background(colors.background, shape).border(1.dp, colors.fieldDivider, shape)
                            .padding(7.dp),
                    ) {
                        if (matches.isEmpty()) {
                            Text(AuroraStrings.FieldNoProjects.text, Modifier.fillMaxWidth()
                                .semantics { liveRegion = LiveRegionMode.Polite }.padding(horizontal = 10.dp, vertical = 10.dp),
                                style = style, color = colors.fieldText)
                        }
                        matches.forEachIndexed { i, match ->
                            Text(match, Modifier.fillMaxWidth().semantics { selected = i == index }
                                .hoverAction(Aurora.shapes.small,
                                    if (i == index) colors.fieldChip else colors.background) { choose(i) }
                                .padding(10.dp), maxLines = 1, overflow = TextOverflow.Ellipsis,
                                style = style, color = colors.fieldText)
                        }
                    }
                }
            }
        }
    }
}

private class SuggestionPosition(val gap: Int) : PopupPositionProvider {
    override fun calculatePosition(
        anchorBounds: IntRect, windowSize: IntSize, layoutDirection: LayoutDirection, popupContentSize: IntSize,
    ): IntOffset {
        val below = anchorBounds.bottom + gap
        val above = anchorBounds.top - popupContentSize.height - gap
        val y = if (below + popupContentSize.height > windowSize.height && above >= 0) above else below
        return IntOffset(anchorBounds.left.coerceIn(0, (windowSize.width - popupContentSize.width).coerceAtLeast(0)),
            y.coerceIn(0, (windowSize.height - popupContentSize.height).coerceAtLeast(0)))
    }
}
