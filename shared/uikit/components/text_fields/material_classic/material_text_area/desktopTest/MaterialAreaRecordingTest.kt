@file:OptIn(androidx.compose.ui.test.ExperimentalTestApi::class)

package ru.aequicor

import androidx.compose.foundation.layout.padding
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.*
import androidx.compose.ui.unit.dp
import ru.aequicor.uikit.components.text_fields.material_classic.AuroraMaterialTextArea
import kotlin.test.Test

class MaterialAreaRecordingTest {
    @Test
    fun focus() = recordMotion(
        "material-text-area", "focus", 320, 172, 18,
        content = { AuroraMaterialTextArea("", {}, "Aurora", Modifier.padding(16.dp)) },
        measure = { mapOf("y" to onNodeWithText("Aurora", useUnmergedTree = true).fetchSemanticsNode().boundsInRoot.top) },
    ) { frame ->
        if (frame == 1) onNode(hasSetTextAction()).performMouseInput { click() }
    }
}
