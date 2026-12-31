@file:OptIn(androidx.compose.ui.test.ExperimentalTestApi::class)

package ru.aequicor

import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.*
import kotlin.test.Test
import ru.aequicor.uikit.components.ai_chat.AuroraWorkingBubble

class WorkingBubbleRecordingTest {
    private var take by mutableIntStateOf(0)

    @Test fun hover() = recordMotion(
        "working-bubble", "hover", 80, 64, 90,
        content = { key(take) { AuroraWorkingBubble({}, Modifier.testTag("bubble")) } },
        before = {
            // Compose cancels infinite transitions under the auto-advancing test clock.
            mainClock.autoAdvance = false
            runOnIdle { take++ }
            mainClock.advanceTimeBy(32)
        },
        probeKey = "working-bubble",
        keyframes = listOf(0, 10, 19, 28, 46, 57, 64, 69, 80, 90),
    ) { frame ->
        val bubble = onNodeWithTag("bubble")
        when (frame) {
            46 -> bubble.performMouseInput { moveTo(center) }
            60 -> bubble.performMouseInput { press() }
            64 -> bubble.performMouseInput { release() }
            69 -> bubble.performMouseInput { moveTo(Offset(-12f, -12f)) }
        }
    }
}
