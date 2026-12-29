package ru.aequicor.uikit.pages.elevation

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.material3.Text
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.unit.dp
import ru.aequicor.uikit.gallery.*
import ru.aequicor.uikit.theme.Aurora
import ru.aequicor.uikit.tokens.AuroraDepth

internal val page = Page(
    section = GallerySection.Design,
    related = listOf("focus"),
    title = Label("Границы и тени", "Borders and shadows"),
    description = Label("Толщина контура и высота поверхности.", "Outline width and surface elevation."),
    snippet = { "Modifier.shadow(AuroraDepth.raised, Aurora.shapes.medium)" },
    content = {
        FlowRow(horizontalArrangement = Arrangement.spacedBy(20.dp), verticalArrangement = Arrangement.spacedBy(20.dp)) {
            val shape = Aurora.shapes.medium
            with(AuroraDepth) {
                for ((name, amount) in listOf("hairline" to hairline, "focusRing" to focusRing, "raised" to raised, "overlay" to overlay)) {
                    val effect = if (amount <= focusRing) Modifier.border(amount, Aurora.colors.primary, shape)
                        else Modifier.shadow(amount, shape)
                    Text("$name  ${amount.value.toInt()} dp", style = Aurora.typography.label,
                        modifier = effect.background(Aurora.colors.surfaceContainer, shape).padding(18.dp))
                }
            }
        }
    },
)
