package ru.aequicor.uikit.pages.button

import androidx.compose.foundation.layout.*
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import ru.aequicor.uikit.components.*
import ru.aequicor.uikit.components.text_fields.outlined.AuroraOutlinedTextField
import ru.aequicor.uikit.gallery.forCode
import ru.aequicor.uikit.icons.AuroraIcons
import ru.aequicor.uikit.theme.Aurora
import ru.aequicor.uikit.tokens.AuroraStrings

@Composable
internal fun ButtonPriorityExample() {
    val initial = AuroraStrings.FieldStudio.text
    var saved by remember(initial) { mutableStateOf(initial) }.forCode("saved")
    var draft by remember { mutableStateOf(saved) }.forCode("draft")
    Column(verticalArrangement = Arrangement.spacedBy(Aurora.spacing.small)) {
        AuroraOutlinedTextField(draft, { draft = it }, label = AuroraStrings.FieldProject.text)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(Aurora.spacing.small)) {
            AuroraButton(
                text = AuroraStrings.ButtonCancel.text,
                style = AuroraButtonStyle.Secondary,
                onClick = { draft = saved },
            )
            AuroraButton(text = AuroraStrings.Save.text, onClick = { saved = draft })
        }
    }
}

@Composable
internal fun ButtonLabelExample() {
    var expanded by remember { mutableStateOf(false) }.forCode("expanded")
    Column(verticalArrangement = Arrangement.spacedBy(Aurora.spacing.small)) {
        AuroraButton(
            text = if (expanded) AuroraStrings.Collapse.text else AuroraStrings.Expand.text,
            leadingIcon = if (expanded) AuroraIcons.ChevronDown else AuroraIcons.ChevronRight,
            onClick = { expanded = !expanded },
        )
        if (expanded) Text(AuroraStrings.CardDetailSample.text)
    }
}

@Composable
internal fun ButtonBusyExample() {
    var busy by remember { mutableStateOf(false) }.forCode("busy")
    Column(verticalArrangement = Arrangement.spacedBy(Aurora.spacing.small)) {
        AuroraButton(AuroraStrings.Save.text, { busy = true }, enabled = true, busy = busy)
        AuroraButton(AuroraStrings.ButtonCancel.text, { busy = false }, enabled = busy, style = AuroraButtonStyle.Ghost)
    }
}
