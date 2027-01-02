@file:OptIn(androidx.compose.ui.test.ExperimentalTestApi::class)

package ru.aequicor

import androidx.compose.foundation.layout.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.*
import androidx.compose.ui.unit.dp
import kotlin.test.Test
import ru.aequicor.uikit.components.*
import ru.aequicor.uikit.tokens.AuroraStrings as S

class FeedbackRecordingTest {
    @Test
    fun completion() = recordMotion("progress", "press", 320, 124, 28,
        keyframes = listOf(0, 1, 4, 8, 12, 18, 28),
        content = {
            var done by remember { mutableStateOf(false) }
            Column(Modifier.width(272.dp), horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)) {
                AuroraProgress(S.Loading.text, if (done) 1f else .25f, Modifier.testTag("bar"))
                AuroraButton(S.Done.text, { done = true })
            }
        },
        measure = {
            val pixels = onNodeWithTag("bar").captureToImage().toPixelMap()
            val y = pixels.height - 6
            val filled = pixels[12, y]
            mapOf("width" to (0 until pixels.width).count { pixels[it, y] == filled }.toFloat())
        },
    ) { frame ->
        if (frame == 1) onNodeWithText(S.Done.ru).performMouseInput { moveTo(center); press() }
        if (frame == 4) onNodeWithText(S.Done.ru).performMouseInput { release() }
    }

    @Test
    fun tone() = recordMotion("status-dot", "press", 220, 120, 22,
        keyframes = listOf(0, 1, 4, 6, 10, 16, 22),
        content = {
            var failed by remember { mutableStateOf(false) }
            Column(horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)) {
                AuroraStatusDot(if (failed) S.Error.text else S.Done.text,
                    if (failed) AuroraStatusTone.Error else AuroraStatusTone.Success, Modifier.testTag("signal"))
                AuroraButton(S.Next.text, { failed = true })
            }
        },
        measure = {
            val pixels = onNodeWithTag("signal").captureToImage().toPixelMap()
            mapOf("luminance" to pixels[10, pixels.height / 2].luminance())
        },
    ) { frame ->
        if (frame == 1) onNodeWithText(S.Next.ru).performMouseInput { moveTo(center); press() }
        if (frame == 4) onNodeWithText(S.Next.ru).performMouseInput { release() }
    }
}
