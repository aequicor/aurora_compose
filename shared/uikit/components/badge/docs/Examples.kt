package ru.aequicor.uikit.pages.badge

import androidx.compose.foundation.layout.*
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import ru.aequicor.uikit.components.*
import ru.aequicor.uikit.gallery.forCode
import ru.aequicor.uikit.icons.AuroraIcons
import ru.aequicor.uikit.theme.Aurora
import ru.aequicor.uikit.tokens.AuroraStrings

@Composable
internal fun BadgeMeaningExample() {
    var unread by remember { mutableIntStateOf(99) }.forCode("unread")
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Aurora.spacing.small),
    ) {
        AuroraIconButton(AuroraIcons.Close, AuroraStrings.ReadOne.text, { if (unread > 0) unread-- })
        Text(AuroraStrings.MenuInbox.text)
        if (unread > 0) AuroraBadge(text = if (unread > 99) "99+" else unread.toString())
        AuroraIconButton(AuroraIcons.Add, AuroraStrings.MoreUnread.text, { unread++ })
    }
}

@Composable
internal fun BadgeContrastExample() {
    var done by remember { mutableStateOf(false) }.forCode("done")
    val color = if (done) Aurora.colors.success else Aurora.colors.warning
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(Aurora.spacing.small),
    ) {
        AuroraBadge(
            text = if (done) AuroraStrings.Done.text else AuroraStrings.Review.text,
            containerColor = color.copy(alpha = 0.15f),
            contentColor = color,
        )
        AuroraButton(AuroraStrings.SwitchStatus.text, { done = !done }, style = AuroraButtonStyle.Secondary)
    }
}
