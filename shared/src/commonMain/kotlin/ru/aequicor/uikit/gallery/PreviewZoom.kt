package ru.aequicor.uikit.gallery

import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.input.key.*
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import ru.aequicor.uikit.components.AuroraIconButton
import ru.aequicor.uikit.effects.hoverAction
import ru.aequicor.uikit.icons.AuroraIcons
import ru.aequicor.uikit.primitives.CanvasOverlay
import ru.aequicor.uikit.theme.Aurora
import ru.aequicor.uikit.tokens.AuroraStrings

@Composable
internal fun PreviewZoom(size: DpSize, onDismiss: () -> Unit, content: @Composable () -> Unit) {
    val colors = Aurora.colors
    CanvasOverlay()
    var scale by remember { mutableIntStateOf(2) }
    val close = remember { FocusRequester() }
    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        BoxWithConstraints {
            // Keep the window stable when the example changes size or the zoom changes.
            val width = (size.width * 3 + 64.dp).coerceIn(380.dp, 1280.dp).coerceAtMost((maxWidth - 24.dp).coerceAtLeast(0.dp))
            val height = (size.height * 3 + 124.dp).coerceIn(260.dp, 860.dp).coerceAtMost((maxHeight - 32.dp).coerceAtLeast(0.dp))
            Column(
                Modifier.size(width, height).testTag("preview-zoom-dialog")
                    .clip(Aurora.shapes.large).background(colors.background)
                    .onPreviewKeyEvent {
                        if (it.key == Key.Escape && it.type == KeyEventType.KeyDown) {
                            onDismiss()
                            true
                        } else false
                    },
            ) {
                Row(Modifier.fillMaxWidth().padding(start = 16.dp, end = 10.dp, top = 10.dp, bottom = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(AuroraStrings.PreviewTab.text, Modifier.weight(1f), color = colors.textPrimary,
                        style = Aurora.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold))
                    for (factor in 1..3) {
                        val active = scale == factor
                        Box(
                            Modifier.size(36.dp).testTag("preview-zoom-$factor")
                                .semantics { selected = active }
                                .hoverAction(Aurora.shapes.small, if (active) colors.primaryContainer else colors.background) {
                                    scale = factor
                                },
                            contentAlignment = Alignment.Center,
                        ) {
                            Text("$factor×", style = Aurora.typography.label,
                                color = if (active) colors.onPrimaryContainer else colors.textSecondary)
                        }
                    }
                    AuroraIconButton(AuroraIcons.Close, AuroraStrings.CloseZoomPreview.text, onDismiss,
                        Modifier.testTag("preview-zoom-close").focusRequester(close))
                    LaunchedEffect(close) { close.requestFocus() }
                }
                val density = LocalDensity.current
                val horizontal = rememberScrollState()
                val vertical = rememberScrollState()
                Box(
                    Modifier.fillMaxSize().previewDots().verticalScroll(vertical).horizontalScroll(horizontal)
                        .padding(20.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    // Remeasure the same Compose content and its hit targets at native resolution.
                    CompositionLocalProvider(LocalDensity provides Density(density.density * scale, density.fontScale)) {
                        Box(Modifier.width(size.width).testTag("preview-zoom-content"), contentAlignment = Alignment.Center) {
                            content()
                        }
                    }
                }
            }
        }
    }
}
