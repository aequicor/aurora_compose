package ru.aequicor.uikit.pages.text

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import ru.aequicor.uikit.components.*
import ru.aequicor.uikit.gallery.forCode
import ru.aequicor.uikit.theme.Aurora
import ru.aequicor.uikit.tokens.AuroraStrings

@Composable
internal fun TextReadingExample() {
    var details by remember { mutableStateOf(false) }.forCode("details")
    Column(verticalArrangement = Arrangement.spacedBy(Aurora.spacing.small),
        horizontalAlignment = Alignment.CenterHorizontally) {
        AuroraText(if (details) AuroraStrings.TextBehavior.text else AuroraStrings.TextSample.text)
        AuroraButton(if (details) AuroraStrings.Collapse.text else AuroraStrings.Expand.text,
            { details = !details }, style = AuroraButtonStyle.Secondary)
    }
}

@Composable
internal fun TextHeadingExample() {
    var heading by remember { mutableStateOf(true) }.forCode("heading")
    Column(verticalArrangement = Arrangement.spacedBy(Aurora.spacing.small),
        horizontalAlignment = Alignment.CenterHorizontally) {
        AuroraText(AuroraStrings.TextSample.text,
            style = if (heading) Aurora.typography.titleMedium else Aurora.typography.body)
        AuroraButton(AuroraStrings.TextRole.text, { heading = !heading }, style = AuroraButtonStyle.Secondary)
    }
}
