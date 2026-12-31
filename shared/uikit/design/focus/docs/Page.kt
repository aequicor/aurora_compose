package ru.aequicor.uikit.pages.focus

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusDirection
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.unit.dp
import ru.aequicor.uikit.components.*
import ru.aequicor.uikit.components.text_fields.material_classic.AuroraMaterialTextField
import ru.aequicor.uikit.components.text_fields.outlined.AuroraOutlinedTextField
import ru.aequicor.uikit.components.text_fields.plain.AuroraPlainTextField
import ru.aequicor.uikit.gallery.*
import ru.aequicor.uikit.icons.AuroraIcons
import ru.aequicor.uikit.primitives.LocalFocusNavigation
import ru.aequicor.uikit.theme.Aurora
import ru.aequicor.uikit.tokens.FieldBorder
import ru.aequicor.uikit.tokens.FieldFocus
import ru.aequicor.uikit.tokens.AuroraStrings

internal val page = Page(
    preview = {
        val focus = LocalFocusManager.current
        AuroraButton(AuroraStrings.TabKey.text, { focus.moveFocus(FocusDirection.Next) },
            leadingIcon = AuroraIcons.ChevronRight)
    },
    section = GallerySection.Design,
    title = AuroraStrings.FocusSelection,
    description = AuroraStrings.FocusDescription,
    searchAliases = AuroraStrings.FocusKeywords,
    content = {
        BoxWithConstraints(Modifier.widthIn(max = 760.dp).fillMaxWidth()) {
            if (maxWidth >= 600.dp) {
                Row(horizontalArrangement = Arrangement.spacedBy(Aurora.spacing.extraLarge)) {
                    Settings(Modifier.weight(1f))
                    Examples(Modifier.weight(1f))
                }
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(Aurora.spacing.extraLarge)) {
                    Settings(Modifier.fillMaxWidth())
                    Examples(Modifier.fillMaxWidth())
                }
            }
        }
    },
    snippet = { """
        AuroraTheme(themeMode, focus = AuroraFocus(ringWidth = 3.dp)) {
            Column {
                AuroraOutlinedTextField(name, onNameChange, "${AuroraStrings.Name.text}")
                AuroraButton("${AuroraStrings.Save.text}", onSave)
            }
        }
    """.trimIndent() },
    spec = Specification(
        anatomy = AuroraStrings.FocusAnatomy,
        variants = AuroraStrings.FocusVariants,
        states = AuroraStrings.FocusStates,
        behavior = AuroraStrings.FocusBehavior,
        keyboard = AuroraStrings.FocusKeyboard,
        accessibility = AuroraStrings.FocusAccessibility,
        api = listOf(
            ApiParameter("AuroraTheme(themeMode, focus = LocalAuroraFocus.current)", AuroraStrings.ApiFocusTheme),
            ApiParameter("Aurora.focus", AuroraStrings.ApiFocusSettings),
            ApiParameter("Modifier.auroraClickable(shape)", AuroraStrings.ApiClickable),
            ApiParameter("Modifier.auroraSelectable(selected, shape)", AuroraStrings.ApiSelectable),
            ApiParameter("border: FieldBorder = Aurora.focus.outlinedBorder", AuroraStrings.ApiOutlinedBorder),
            ApiParameter("border: FieldBorder = Aurora.focus.underlinedBorder", AuroraStrings.ApiUnderlinedBorder),
            ApiParameter("border: FieldBorder = Aurora.focus.materialBorder", AuroraStrings.ApiMaterialBorder),
            ApiParameter("border: FieldBorder = Aurora.focus.plainBorder", AuroraStrings.ApiPlainBorder),
            ApiParameter("border: FieldBorder = FieldBorder.None", AuroraStrings.ApiBorder),
            ApiParameter("focusIndicator: FieldFocus = Aurora.focus.fieldFocus", AuroraStrings.ApiFocusIndicator),
        ),
        tokens = listOf(Token.FocusRing, Token.Primary, Token.Border),
    ),
    related = listOf("outlined-text-field", "underlined-text-field", "plain-text-field", "material-text-field", "button", "hover-effect"),
)

private fun FieldBorder.title() = when (this) {
    FieldBorder.Outline -> AuroraStrings.Outline
    FieldBorder.Underline -> AuroraStrings.Underline
    FieldBorder.None -> AuroraStrings.NoBorder
}

private fun FieldFocus.title() = when (this) {
    FieldFocus.CaretOnly -> AuroraStrings.CaretOnly
    FieldFocus.ClickFill -> AuroraStrings.Fill
}

@Composable
private fun Settings(modifier: Modifier) {
    val focus = Aurora.focus
    val colors = Aurora.colors
    val type = Aurora.typography
    Column(modifier.background(colors.surfaceInset, Aurora.shapes.large).padding(Aurora.spacing.large),
        verticalArrangement = Arrangement.spacedBy(Aurora.spacing.medium)) {
        Text(AuroraStrings.SystemSettings.text, style = type.titleMedium, color = colors.textPrimary)
        Text("Aurora.focus", style = type.code, color = colors.textSecondary)
        val settings = listOf(
            AuroraStrings.ButtonRing to "${focus.ringWidth.value.toString().removeSuffix(".0")} dp",
            AuroraStrings.OutlineSetting to focus.outlinedBorder.title().text,
            AuroraStrings.UnderlinedField to focus.underlinedBorder.title().text,
            AuroraStrings.MaterialSetting to focus.materialBorder.title().text,
            AuroraStrings.PlainSetting to focus.plainBorder.title().text,
            AuroraStrings.FieldTab to FieldFocus.CaretOnly.title().text,
            AuroraStrings.FieldClick to focus.fieldFocus.title().text,
        )
        for ((label, value) in settings) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(label.text, Modifier.weight(1f), style = type.label, color = colors.textSecondary)
                Text(value, style = type.label, color = colors.textPrimary)
            }
        }
        Text(AuroraStrings.FocusInheritance.text,
            style = type.caption, color = colors.textSecondary)
    }
}

@Composable
private fun Examples(modifier: Modifier) {
    var selected by remember { mutableStateOf(false) }
    var name by remember { mutableStateOf("") }
    var plain by remember { mutableStateOf("") }
    var highlighted by remember { mutableStateOf("") }
    val input = when (LocalFocusNavigation.current?.keyboard) {
        true -> AuroraStrings.Keyboard
        false -> AuroraStrings.Pointer
        null -> AuroraStrings.Idle
    }
    Column(modifier, verticalArrangement = Arrangement.spacedBy(Aurora.spacing.medium)) {
        Text(AuroraStrings.TryFocus.text, style = Aurora.typography.titleMedium)
        Text(AuroraStrings.FocusInstructions.text,
            style = Aurora.typography.bodySmall, color = Aurora.colors.textSecondary)
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            AuroraButton(
                text = if (selected) AuroraStrings.Selected.text else AuroraStrings.Select.text,
                onClick = { selected = !selected },
                style = AuroraButtonStyle.Secondary,
                leadingIcon = if (selected) AuroraIcons.Check else null,
            )
            Text(input.text, style = Aurora.typography.caption, color = Aurora.colors.textSecondary)
        }
        AuroraOutlinedTextField(name, { name = it }, AuroraStrings.Name.text)
        AuroraPlainTextField(plain, { plain = it }, AuroraStrings.NoBorder.text,
            placeholder = AuroraStrings.CaretOnly.text)
        AuroraMaterialTextField(highlighted, { highlighted = it }, AuroraStrings.FillOnClick.text,
            focusIndicator = FieldFocus.ClickFill)
    }
}
