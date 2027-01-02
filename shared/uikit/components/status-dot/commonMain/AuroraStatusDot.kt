package ru.aequicor.uikit.components

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.*
import androidx.compose.ui.unit.dp
import ru.aequicor.uikit.motion.ControlMotion
import ru.aequicor.uikit.theme.Aurora
import ru.aequicor.uikit.tokens.AuroraColors

enum class AuroraStatusTone { Info, Success, Warning, Error }

internal fun AuroraStatusTone.ink(colors: AuroraColors): Color = when (this) {
    AuroraStatusTone.Info -> colors.info
    AuroraStatusTone.Success -> colors.success
    AuroraStatusTone.Warning -> colors.warning
    AuroraStatusTone.Error -> colors.danger
}

@Composable
fun AuroraStatusDot(
    label: String,
    tone: AuroraStatusTone,
    modifier: Modifier = Modifier,
    showLabel: Boolean = true,
) {
    val ink by ControlMotion.tint(tone.ink(Aurora.colors))
    Row(modifier.clearAndSetSemantics { contentDescription = label; liveRegion = LiveRegionMode.Polite },
        horizontalArrangement = Arrangement.spacedBy(Aurora.spacing.small),
        verticalAlignment = Alignment.CenterVertically) {
        Spacer(Modifier.size(10.dp).clip(CircleShape).drawBehind { drawRect(ink) })
        if (showLabel) AuroraText(label, style = Aurora.typography.label)
    }
}
