@file:OptIn(androidx.compose.ui.test.ExperimentalTestApi::class)

package ru.aequicor

import androidx.compose.foundation.layout.padding
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.*
import androidx.compose.ui.unit.dp
import ru.aequicor.uikit.components.text_fields.material_classic.AuroraMaterialTextField
import kotlin.test.Test

class MaterialFieldRecordingTest {
    @Test
    fun focus() = recordMotion(
        "material-text-field", "focus", 320, 126, 18,
        content = { AuroraMaterialTextField("", {}, "Aurora", Modifier.padding(16.dp)) },
        measure = { mapOf("y" to onNodeWithText("Aurora", useUnmergedTree = true).fetchSemanticsNode().boundsInRoot.top) },
    ) { frame ->
        if (frame == 1) onNode(hasSetTextAction()).performMouseInput { click() }
    }
}
