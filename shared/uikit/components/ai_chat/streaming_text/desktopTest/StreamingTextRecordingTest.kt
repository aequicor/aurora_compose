@file:OptIn(androidx.compose.ui.test.ExperimentalTestApi::class)

package ru.aequicor

import androidx.compose.foundation.layout.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.*
import androidx.compose.ui.unit.dp
import kotlin.test.Test
import kotlin.time.Duration.Companion.seconds
import ru.aequicor.uikit.components.ai_chat.*
import ru.aequicor.uikit.theme.*
import ru.aequicor.uikit.tokens.AuroraStrings as S

class StreamingTextRecordingTest {
    @Test fun openAndCloseText() {
        for (palette in AuroraPalette.entries) recordMotion(
            id = "streaming-text",
            scenario = if (palette == AuroraPalette.Classic) "streaming-text" else "streaming-text-mono",
            probeKey = "streaming-text",
            width = 368, height = 214, steps = 44,
            keyframes = listOf(0, 4, 8, 14, 22, 27, 33, 44),
            content = {
                val mode = if (Aurora.colors.isDark) ThemeMode.AuroraDark else ThemeMode.AuroraLight
                AuroraTheme(mode, palette = palette) {
                    Box(Modifier.fillMaxSize().padding(10.dp), contentAlignment = Alignment.TopStart) {
                        AuroraStreamingText(
                            S.StreamingTextDemoA.text + "\n" + S.StreamingTextDemoB.text + "\n" + S.StreamingTextDemoC.text,
                            streaming = false, duration = 9.seconds, maxHeight = 164.dp,
                        )
                    }
                }
            },
            measure = {
                val box = onNodeWithTag("streaming-text").fetchSemanticsNode()
                mapOf("height" to box.size.height.toFloat())
            },
        ) { i ->
            val trigger = onNodeWithTag("stream-toggle")
            when (i) {
                1, 23 -> trigger.performMouseInput { moveTo(center); press() }
                5, 27 -> trigger.performMouseInput { release() }
            }
        }
    }
}
