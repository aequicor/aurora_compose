package ru.aequicor.uikit.pages.card

import androidx.compose.foundation.layout.*
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import ru.aequicor.uikit.components.*
import ru.aequicor.uikit.gallery.forCode
import ru.aequicor.uikit.theme.Aurora
import ru.aequicor.uikit.tokens.AuroraStrings

@Composable
internal fun CardActionExample() {
    var paid by remember { mutableStateOf<Boolean?>(null) }.forCode("paid")
    AuroraCard(onClick = null) {
        Text(AuroraStrings.DemoOrder.text)
        Spacer(Modifier.height(Aurora.spacing.small))
        if (paid == null) {
            FlowRow(horizontalArrangement = Arrangement.spacedBy(Aurora.spacing.small)) {
                AuroraButton(AuroraStrings.MarkPaid.text, { paid = true })
                AuroraButton(AuroraStrings.ButtonCancel.text, { paid = false }, style = AuroraButtonStyle.Secondary)
            }
        } else {
            Text(if (paid == true) AuroraStrings.Paid.text else AuroraStrings.OrderCancelled.text)
        }
    }
}

@Composable
internal fun CardDetailsExample() {
    var expanded by remember { mutableStateOf(false) }.forCode("expanded")
    AuroraCard(
        contentPadding = PaddingValues(16.dp),
        onClick = { expanded = !expanded },
    ) {
        Text(AuroraStrings.FieldMobile.text)
        AuroraBadge(AuroraStrings.Review.text)
        if (expanded) Text(AuroraStrings.CardDetailSample.text)
    }
}
