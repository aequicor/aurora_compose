@file:OptIn(androidx.compose.ui.test.ExperimentalTestApi::class)

package ru.aequicor

import androidx.compose.foundation.layout.padding
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.*
import androidx.compose.ui.unit.dp
import ru.aequicor.uikit.components.text_fields.outlined.AuroraFloatingTextField
import kotlin.test.Test

class FloatingFieldRecordingTest {
    @Test
    fun focus() = recordMotion(
        "floating-text-field", "focus", 320, 126, 18,
        content = { AuroraFloatingTextField("", {}, "Aurora", Modifier.padding(16.dp)) },
        measure = { mapOf("y" to onNodeWithText("Aurora", useUnmergedTree = true).fetchSemanticsNode().boundsInRoot.top) },
    ) { frame ->
        if (frame == 1) onNode(hasSetTextAction()).performMouseInput { click() }
    }
}
