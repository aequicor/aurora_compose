@file:OptIn(androidx.compose.ui.test.ExperimentalTestApi::class)

package ru.aequicor

import androidx.compose.foundation.layout.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.*
import androidx.compose.ui.unit.dp
import kotlin.test.Test
import ru.aequicor.uikit.components.AuroraAlert
import ru.aequicor.uikit.components.AuroraStatusTone
import ru.aequicor.uikit.tokens.AuroraStrings as S

class AlertRecordingTest {
    @Test fun open() = capture(opening = true)

    @Test fun close() = capture(opening = false)

    private fun capture(opening: Boolean) {
        var visible by mutableStateOf(!opening)
        recordMotion("alert", if (opening) "open" else "close", 320, 124, if (opening) 18 else 21,
            keyframes = if (opening) listOf(0, 4, 6, 8, 10, 12, 15, 18)
                else listOf(0, 1, 4, 8, 10, 12, 14, 16, 18, 21),
            content = {
                Box(Modifier.width(288.dp).testTag("bounds")) {
                    AuroraAlert(S.NoticeSample.text, S.NoticeDetail.text,
                        tone = AuroraStatusTone.Success, visible = visible, onDismiss = { visible = false })
                }
            },
            before = { runOnIdle { visible = !opening }; mainClock.advanceTimeBy(400) },
            measure = { mapOf("height" to onNodeWithTag("bounds").fetchSemanticsNode().boundsInRoot.height) },
        ) { frame ->
            if (opening) {
                if (frame == 1) runOnUiThread { visible = true }
            } else {
                if (frame == 1) onNodeWithContentDescription(S.FeedbackDismiss.ru).performMouseInput { moveTo(center); press() }
                if (frame == 4) onNodeWithContentDescription(S.FeedbackDismiss.ru).performMouseInput { release() }
            }
        }
    }
}
