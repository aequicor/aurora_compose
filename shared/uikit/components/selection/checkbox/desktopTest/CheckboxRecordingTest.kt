@file:OptIn(androidx.compose.ui.test.ExperimentalTestApi::class)

package ru.aequicor

import androidx.compose.runtime.*
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.test.*
import ru.aequicor.uikit.components.selection.AuroraCheckbox
import ru.aequicor.uikit.tokens.AuroraStrings
import kotlin.test.Test

class CheckboxRecordingTest {
    @Test
    fun hover() = recordMotion(
        id = "checkbox",
        scenario = "hover",
        width = 240,
        height = 80,
        steps = 36,
        keyframes = listOf(0, 1, 6, 12, 16, 20, 25, 36),
        content = { AuroraCheckbox(AuroraStrings.CheckboxFiles.text, false, {}) },
        measure = {
            val mark = onNodeWithTag("aurora-checkbox-mark", useUnmergedTree = true)
            val pixels = mark.captureToImage().toPixelMap()
            mapOf("luminance" to pixels[pixels.width / 2, pixels.height / 2].luminance())
        },
    ) { index ->
        when (index) {
            1 -> onRoot().performMouseInput { moveTo(center) }
            16 -> onRoot().performMouseInput { moveTo(Offset(1f, 1f)) }
        }
    }

    @Test
    fun press() = recordMotion(
        id = "checkbox",
        scenario = "press",
        width = 240,
        height = 80,
        steps = 36,
        keyframes = listOf(0, 1, 7, 14, 15, 22, 36),
        content = {
            var checked by remember { mutableStateOf(false) }
            AuroraCheckbox(AuroraStrings.CheckboxFiles.text, checked, { checked = it })
        },
    ) { frame ->
        when (frame) {
            1 -> onRoot().performMouseInput { moveTo(center); press() }
            15 -> onRoot().performMouseInput { release() }
        }
    }
}
