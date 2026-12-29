@file:OptIn(androidx.compose.ui.test.ExperimentalTestApi::class)

package ru.aequicor

import androidx.compose.foundation.Image
import androidx.compose.foundation.hoverable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.test.*
import androidx.compose.ui.unit.dp
import ru.aequicor.uikit.effects.hoverEffect
import ru.aequicor.uikit.icons.AuroraIcons
import ru.aequicor.uikit.theme.Aurora
import kotlin.test.Test

class HoverRecordingTest {
    @Test
    fun hover() = recordMotion("hover-effect", "hover", 160, 104, 24, content = {
        val source = remember { MutableInteractionSource() }
        Box(Modifier.size(64.dp).hoverEffect(CircleShape, source, Aurora.colors.surfaceInset, Aurora.colors.primaryContainer)
            .hoverable(source), contentAlignment = Alignment.Center) {
            Image(AuroraIcons.Star, null, Modifier.size(24.dp), colorFilter = ColorFilter.tint(Aurora.colors.primary))
        }
    }) { frame ->
        if (frame == 1) onRoot().performMouseInput { moveTo(center) }
        if (frame == 13) onRoot().performMouseInput { moveTo(topLeft) }
    }
}
