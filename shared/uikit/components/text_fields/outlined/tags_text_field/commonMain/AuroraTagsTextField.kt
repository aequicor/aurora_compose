package ru.aequicor.uikit.components.text_fields.outlined

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.input.key.*
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ru.aequicor.uikit.icons.AuroraIcons
import ru.aequicor.uikit.motion.smoothContentSize
import ru.aequicor.uikit.primitives.*
import ru.aequicor.uikit.theme.Aurora
import ru.aequicor.uikit.i18n.fields_outlined.AuroraStrings
import ru.aequicor.uikit.tokens.FieldBorder
import ru.aequicor.uikit.tokens.FieldFocus

@Composable
fun AuroraTagsTextField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    tags: List<String>,
    onTagsChange: (List<String>) -> Unit,
    modifier: Modifier = Modifier,
    placeholder: String = "",
    errorText: String? = null,
    enabled: Boolean = true,
    border: FieldBorder = Aurora.focus.outlinedBorder,
    focusIndicator: FieldFocus = Aurora.focus.fieldFocus,
) {
    val colors = Aurora.colors
    val space = Aurora.spacing
    val focus = rememberFocusVisibility()
    val requester = remember { FocusRequester() }
    // Keep the editor on the same line when typing hides the hint.
    val hintWidth = rememberTextMeasurer().measure(placeholder, Aurora.typography.fieldText, softWrap = false).size.width
    val editorWidth = maxOf(if (placeholder.isEmpty()) 80.dp else 96.dp, with(LocalDensity.current) { hintWidth.toDp() } + space.extraSmall)
    var duplicate by remember(value, tags) { mutableStateOf(false) }
    fun add() {
        val tag = value.trim()
        duplicate = tag.isNotEmpty() && tags.any { it.equals(tag, ignoreCase = true) }
        if (enabled && tag.isNotEmpty() && !duplicate) {
            onTagsChange(tags + tag)
            onValueChange("")
        }
        if (enabled) requester.requestFocus()
    }
    Column(modifier.smoothContentSize()) {
        FieldCaption(label, enabled, errorText != null)
        Row(
            Modifier.fillMaxWidth().testTag("tags-container").smoothContentSize()
                .fieldSurface(border, focus, focusIndicator, enabled, errorText != null, false, Aurora.shapes.medium, true)
                .padding(start = space.small + 1.dp, end = space.tiny).heightIn(min = 48.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            FlowRow(Modifier.weight(1f).padding(vertical = space.tiny),
                horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(0.dp)) {
                tags.forEachIndexed { i, tag ->
                    val ink = if (enabled) colors.fieldAccent else colors.textTertiary
                    val remove = AuroraStrings.FieldRemoveTag.text.replace("{tag}", tag)
                    Row(Modifier.auroraClickable(Aurora.shapes.fieldChip, enabled = enabled) {
                        onTagsChange(tags.filterIndexed { j, _ -> j != i })
                        requester.requestFocus()
                    }.semantics { contentDescription = remove }
                        .padding(vertical = 6.dp).heightIn(min = 32.dp)
                        .background(colors.fieldChip, Aurora.shapes.fieldChip)
                        .padding(start = 9.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text(tag, Modifier.weight(1f, fill = false), style = Aurora.typography.fieldLabel.copy(
                            fontSize = 14.sp, fontWeight = FontWeight.Medium, letterSpacing = 0.sp), color = ink,
                            maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text("×", Modifier.padding(start = 6.dp, end = 9.dp),
                            style = Aurora.typography.fieldText.copy(fontSize = 17.sp), color = ink)
                    }
                }
                AuroraTextInput(value, onValueChange, Modifier.widthIn(min = editorWidth).weight(1f)
                    .then(focus.observer).focusRequester(requester).onPreviewKeyEvent {
                        if (it.key != Key.Enter && it.key != Key.NumPadEnter) return@onPreviewKeyEvent false
                        if (it.type == KeyEventType.KeyDown) add()
                        true
                    }, label, errorText, enabled, textStyle = Aurora.typography.fieldText, fieldStyle = true,
                    focusIndicator = FieldFocus.CaretOnly, border = FieldBorder.None,
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                    keyboardActions = KeyboardActions(onDone = { add() }),
                ) { _, editor ->
                    Box(Modifier.heightIn(min = 44.dp).padding(start = space.extraSmall).testTag("field-content"), contentAlignment = Alignment.CenterStart) {
                        if (value.isEmpty()) Text(placeholder, style = Aurora.typography.fieldText, color = colors.fieldHint)
                        editor()
                    }
                }
            }
            FieldAction(AuroraIcons.FieldAdd, AuroraStrings.FieldAddTag.text, enabled) { add() }
        }
        if (duplicate && enabled) {
            Text(AuroraStrings.FieldDuplicateTag.text, Modifier.padding(top = 6.dp)
                .semantics { liveRegion = LiveRegionMode.Polite },
                style = Aurora.typography.caption, color = colors.danger)
        }
        FieldError(errorText)
    }
}
