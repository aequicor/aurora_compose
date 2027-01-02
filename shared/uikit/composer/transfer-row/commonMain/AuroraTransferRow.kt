package ru.aequicor.uikit.composer

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import ru.aequicor.getPlatform
import ru.aequicor.uikit.components.*
import ru.aequicor.uikit.i18n.controls.AuroraStrings as S
import ru.aequicor.uikit.icons.AuroraIcons
import ru.aequicor.uikit.motion.smoothContentSize
import ru.aequicor.uikit.theme.Aurora
import ru.aequicor.uikit.theme.LocalAuroraPreferences

/** A single file. The application performs all I/O and owns retries and removal. */
@Composable
fun AuroraTransferRow(
    fileName: String,
    progress: Float?,
    onRemove: () -> Unit,
    modifier: Modifier = Modifier,
    error: String? = null,
    onRetry: (() -> Unit)? = null,
) {
    val colors = Aurora.colors
    val gap = Aurora.spacing.small
    val touch = LocalAuroraPreferences.current.touchLayout ?: getPlatform().usesTouchLayout
    val button = Modifier.size(if (touch) 48.dp else 32.dp)
    Column(modifier.fillMaxWidth().smoothContentSize()
        .background(colors.surfaceContainer, Aurora.shapes.medium).padding(Aurora.spacing.medium),
        verticalArrangement = Arrangement.spacedBy(gap)) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(gap)) {
            Icon(AuroraIcons.FileText, null, Modifier.size(20.dp), tint = colors.textSecondary)
            AuroraText(fileName, Modifier.weight(1f), style = Aurora.typography.label)
            if (error != null && onRetry != null) {
                AuroraIconButton(AuroraIcons.Replay, "${S.Retry.text} · $fileName", onRetry, button)
            }
            AuroraIconButton(AuroraIcons.Close, "${S.TransferRemove.text} · $fileName", onRemove, button)
        }
        when {
            error != null -> AuroraStatusDot(error.ifBlank { S.Error.text }, AuroraStatusTone.Error)
            progress != null && progress.isFinite() && progress >= 1f ->
                AuroraStatusDot(S.Done.text, AuroraStatusTone.Success)
            else -> AuroraProgress(S.Loading.text, progress)
        }
    }
}
