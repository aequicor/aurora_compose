@file:OptIn(androidx.compose.ui.test.ExperimentalTestApi::class)

package ru.aequicor

import androidx.compose.ui.test.*
import ru.aequicor.uikit.components.*
import ru.aequicor.uikit.icons.AuroraIcons
import ru.aequicor.uikit.theme.Aurora
import kotlin.test.Test

class ButtonRecordingTest {
    @Test
    fun hover() = recordMotion("button", "hover", 208, 96, 24, content = {
        AuroraButton("Aurora", {}, style = AuroraButtonStyle.Secondary)
    }) { frame ->
        if (frame == 1) onRoot().performMouseInput { moveTo(center) }
        if (frame == 13) onRoot().performMouseInput { moveTo(topLeft) }
    }

    @Test
    fun press() = recordMotion("button", "press", 208, 96, 36, content = { AuroraButton("Aurora", {}) }) { frame ->
        if (frame == 1) onRoot().performMouseInput { moveTo(center); press() }
        if (frame == 15) onRoot().performMouseInput { release() }
    }
}
