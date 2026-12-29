package ru.aequicor.uikit.composer

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import ru.aequicor.uikit.components.AuroraButton
import ru.aequicor.uikit.theme.Aurora

enum class ReaderState { Loading, Ready, Error }

/** Lifecycle, connectivity and navigation of the actual browser belong to the host. */
@Composable
fun ReaderScreen(
    title: String,
    state: ReaderState,
    loading: String,
    error: String,
    retry: String,
    onRetry: () -> Unit,
    illustration: @Composable () -> Unit,
    modifier: Modifier = Modifier,
    webView: @Composable () -> Unit,
) {
    Column(modifier.fillMaxSize().background(Aurora.colors.background)) {
        Text(title, style = Aurora.typography.titleLarge, modifier = Modifier.padding(Aurora.spacing.large))
        Box(Modifier.fillMaxWidth().weight(1f), contentAlignment = Alignment.Center) {
            when (state) {
                ReaderState.Ready -> webView()
                ReaderState.Loading -> Text(loading, color = Aurora.colors.textSecondary)
                ReaderState.Error -> Column(horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(Aurora.spacing.medium)) {
                    illustration()
                    Text(error, color = Aurora.colors.textPrimary)
                    AuroraButton(retry, onRetry)
                }
            }
        }
    }
}
