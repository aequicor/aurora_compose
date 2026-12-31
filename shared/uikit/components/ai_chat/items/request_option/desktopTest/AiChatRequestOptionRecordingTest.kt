@file:OptIn(androidx.compose.ui.test.ExperimentalTestApi::class)

package ru.aequicor

import androidx.compose.foundation.layout.width
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.*
import androidx.compose.ui.unit.dp
import kotlin.test.Test
import ru.aequicor.uikit.components.ai_chat.items.AuroraRequestOption
import ru.aequicor.uikit.tokens.AuroraStrings as S

class AiChatRequestOptionRecordingTest {
    @Test fun hoverAndChoose() = recordChatChoice("request-option", "answer") {
        var selected by remember { mutableStateOf(false) }
        AuroraRequestOption(
            S.AiRequestOptionSample.text, selected, onSelect = { selected = true },
            modifier = Modifier.width(272.dp).testTag("answer"),
        )
    }
}

// Measure the composited surface, since transparent hover endpoints can share their RGB.
internal fun recordChatHover(id: String, tag: String, content: @Composable () -> Unit) {
    recordMotion(id, "hover", 304, 88, 26, content,
        keyframes = listOf(0, 5, 12, 18, 26), measure = { captureInk(tag) },
    ) { frame ->
        when (frame) {
            1 -> onNodeWithTag(tag).performMouseInput { moveTo(center) }
            14 -> onRoot().performMouseInput { moveTo(topLeft) }
        }
    }
}

internal fun recordChatChoice(id: String, tag: String, content: @Composable () -> Unit) {
    recordChatHover(id, tag, content)
    recordMotion(id, "press", 304, 88, 32, content,
        keyframes = listOf(0, 7, 12, 19, 32),
    ) { frame ->
        val option = onNodeWithTag(tag)
        when (frame) {
            1 -> option.performMouseInput { moveTo(center); press() }
            8 -> option.performMouseInput { release() }
            20 -> option.assertIsSelected()
        }
    }
}
