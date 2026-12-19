package ru.aequicor.uikit.gallery.demos

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import ru.aequicor.uikit.illustrations.AuroraBlobs
import ru.aequicor.uikit.illustrations.EmptyTasksIllustration
import ru.aequicor.uikit.theme.Aurora

@Composable
fun IllustrationsDemo(modifier: Modifier = Modifier) {
    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(Aurora.spacing.small),
    ) {
        AuroraBlobs(
            modifier = Modifier
                .fillMaxWidth()
                .height(76.dp)
                .clip(Aurora.shapes.medium),
        )
        EmptyTasksIllustration(
            modifier = Modifier
                .fillMaxWidth()
                .height(64.dp),
        )
    }
}
