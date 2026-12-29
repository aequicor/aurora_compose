package ru.aequicor.uikit.gallery

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import ru.aequicor.uikit.components.AuroraCard
import ru.aequicor.uikit.theme.Aurora

@Composable
fun ComponentCard(
    component: ComponentSpec,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = Aurora.colors
    AuroraCard(
        modifier = modifier,
        onClick = onClick,
        contentPadding = PaddingValues(Aurora.spacing.medium),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(138.dp)
                .background(colors.surfaceInset, Aurora.shapes.medium)
                .padding(Aurora.spacing.large),
            contentAlignment = Alignment.Center,
        ) {
            val thumbnail = component.page.thumbnail
            if (thumbnail != null) thumbnail() else {
                Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(component.section.icon, null, tint = colors.primary)
                    Text(component.section.title, style = Aurora.typography.label, color = colors.textSecondary)
                }
            }
        }
        Spacer(Modifier.height(Aurora.spacing.medium))
        Text(
            text = component.title,
            style = Aurora.typography.titleMedium,
            color = colors.textPrimary,
            modifier = Modifier.padding(start = 4.dp, bottom = 2.dp),
        )
    }
}
