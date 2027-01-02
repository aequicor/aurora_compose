package ru.aequicor.uikit.pages.transfer_row

import androidx.compose.foundation.layout.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import ru.aequicor.uikit.components.*
import ru.aequicor.uikit.composer.AuroraTransferRow
import ru.aequicor.uikit.gallery.*
import ru.aequicor.uikit.gallery.motion.rememberExampleValue
import ru.aequicor.uikit.tokens.AuroraStrings as S

internal val page = Page(
    section = GallerySection.Composer,
    title = S.TransferTitle,
    codeName = "AuroraTransferRow",
    description = S.TransferIntro,
    searchAliases = S.TransferKeys,
    content = { TransferRowDemo() },
    includes = listOf("progress", "status-dot", "icon-button"),
    snippet = { """
        var step by remember { mutableStateOf(0) }
        Column(verticalArrangement = Arrangement.spacedBy(8.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            if (step < 3) AuroraTransferRow("design.pdf", if (step == 2) 1f else .65f,
                onRemove = { step = 3 },
                error = if (step == 0) ${S.TransferNetwork.text.kotlinLiteral()} else null,
                onRetry = { step = 1 })
            if (step == 1) AuroraButton(${S.Done.text.kotlinLiteral()}, { step = 2 })
            if (step >= 2) AuroraButton(${S.Reset.text.kotlinLiteral()}, { step = 0 })
        }
    """.trimIndent() },
    related = listOf("progress", "status-dot", "icon-button"),
    spec = Specification(
        anatomy = S.TransferParts,
        variants = S.TransferError,
        states = S.TransferStates,
        sizing = ComponentSizing(S.FeedbackWidth, S.FeedbackWrapping, S.FeedbackInset),
        behavior = S.TransferGuide,
        accessibility = S.TransferAccess,
        keyboard = S.FeedbackButtons,
        requirements = listOf(WidgetRequirement("TRANSFER-01", S.TransferTitle, S.TransferGuide)),
        api = listOf(
            ApiParameter("fileName: String", S.TransferName),
            ApiParameter("progress: Float?", S.MeterValue),
            ApiParameter("onRemove: () → Unit", S.TransferRemoveApi),
            ApiParameter("modifier: Modifier = Modifier", S.ApiModifier, inOverview = false),
            ApiParameter("error: String? = null", S.TransferError),
            ApiParameter("onRetry: (() → Unit)? = null", S.TransferRetryApi),
        ),
        tokens = listOf(Token.Primary, Token.Text, Token.LabelText, Token.Gap, Token.Fast),
    ),
)

@Composable
private fun TransferRowDemo() {
    var step by rememberExampleValue("step", 0)
    Column(verticalArrangement = Arrangement.spacedBy(8.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        if (step < 3) AuroraTransferRow("design.pdf", if (step == 2) 1f else .65f,
            onRemove = { step = 3 },
            error = if (step == 0) S.TransferNetwork.text else null,
            onRetry = { step = 1 })
        if (step == 1) AuroraButton(S.Done.text, { step = 2 })
        if (step >= 2) AuroraButton(S.Reset.text, { step = 0 })
    }
}
