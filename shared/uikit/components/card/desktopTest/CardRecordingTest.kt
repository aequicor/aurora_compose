@file:OptIn(androidx.compose.ui.test.ExperimentalTestApi::class)

package ru.aequicor

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.*
import androidx.compose.ui.unit.dp
import ru.aequicor.uikit.gallery.demos.CardDemo
import kotlin.test.Test

class CardRecordingTest {
    @Test
    fun pressAndExpand() {
        var height = 0
        recordMotion(
            "card", "press-expand", width = 372, height = 184, steps = 54,
            content = {
                Box(Modifier.fillMaxSize().padding(14.dp)) {
                    CardDemo(Modifier.testTag("resize-card").onSizeChanged { height = it.height })
                }
            },
            probeKey = "press",
            // Rest, compressed, opening, expanded, second press, closing, rest.
            keyframes = listOf(0, 6, 13, 27, 33, 40, 54),
            measure = { mapOf("height" to height.toFloat()) },
        ) { frame ->
            val card = onNodeWithTag("resize-card")
            when (frame) {
                1, 28 -> card.performMouseInput { moveTo(center); press() }
                7, 34 -> card.performMouseInput { release() }
            }
        }
    }
}
