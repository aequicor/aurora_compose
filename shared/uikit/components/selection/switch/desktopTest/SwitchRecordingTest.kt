@file:OptIn(androidx.compose.ui.test.ExperimentalTestApi::class)

package ru.aequicor

import androidx.compose.runtime.*
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.test.*
import ru.aequicor.uikit.components.selection.AuroraSwitch
import ru.aequicor.uikit.tokens.AuroraStrings
import kotlin.test.Test

class SwitchRecordingTest {
    @Test fun press() = record(hover = false)
    @Test fun hover() = record(hover = true)

    private fun record(hover: Boolean) = recordMotion(
        id = "switch",
        scenario = if (hover) "hover" else "press",
        width = 240,
        height = 80,
        steps = 36,
        keyframes = listOf(0, 1, 6, 12, 16, 20, 25, 36),
        content = {
            var checked by remember { mutableStateOf(false) }
            AuroraSwitch(AuroraStrings.SwitchSample.text, checked, { checked = it })
        },
        measure = {
            val track = onNodeWithTag("aurora-switch-track", useUnmergedTree = true)
            val frame = track.fetchSemanticsNode().boundsInRoot
            val thumb = onNodeWithTag("aurora-switch-thumb", useUnmergedTree = true)
                .fetchSemanticsNode().boundsInRoot
            if (hover) {
                val pixels = track.captureToImage().toPixelMap()
                mapOf("luminance" to pixels[pixels.width - 11, pixels.height / 2].luminance())
            } else mapOf("travel" to thumb.left - frame.left)
        },
    ) { index ->
        when (index) {
            1 -> onRoot().performMouseInput {
                moveTo(center)
                if (!hover) press()
            }
            16 -> onRoot().performMouseInput {
                if (hover) moveTo(Offset(1f, 1f)) else release()
            }
        }
    }
}
