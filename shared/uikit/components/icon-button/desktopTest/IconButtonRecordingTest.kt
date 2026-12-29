@file:OptIn(androidx.compose.ui.test.ExperimentalTestApi::class)

package ru.aequicor

import androidx.compose.ui.test.*
import ru.aequicor.uikit.components.*
import ru.aequicor.uikit.icons.AuroraIcons
import ru.aequicor.uikit.theme.Aurora
import kotlin.test.Test

class IconButtonRecordingTest {
    @Test
    fun press() = recordMotion("icon-button", "press", 208, 96, 36, content = { AuroraIconButton(AuroraIcons.Star, "Star", {}) }) { frame ->
        if (frame == 1) onRoot().performMouseInput { moveTo(center); press() }
        if (frame == 15) onRoot().performMouseInput { release() }
    }
}
