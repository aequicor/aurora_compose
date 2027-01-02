@file:OptIn(androidx.compose.ui.test.ExperimentalTestApi::class)

package ru.aequicor

import androidx.compose.foundation.layout.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.*
import androidx.compose.ui.unit.dp
import kotlin.test.Test
import ru.aequicor.uikit.components.AuroraAvatar
import ru.aequicor.uikit.components.selection.AuroraSwitch
import ru.aequicor.uikit.tokens.AuroraStrings as S

class AvatarRecordingTest {
    @Test
    fun resize() = recordMotion("avatar", "press", 224, 128, 24,
        keyframes = listOf(0, 1, 4, 7, 10, 15, 24),
        content = {
            var large by remember { mutableStateOf(false) }
            Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Box(Modifier.size(56.dp), contentAlignment = Alignment.Center) {
                    AuroraAvatar(S.PortraitSample.text, size = if (large) 56.dp else 40.dp)
                }
                AuroraSwitch(S.PortraitLarge.text, large, { large = it })
            }
        },
        measure = {
            val bounds = onNodeWithContentDescription(S.PortraitSample.ru).fetchSemanticsNode().boundsInRoot
            mapOf("width" to bounds.width, "height" to bounds.height)
        },
    ) { frame ->
        if (frame == 1) onNodeWithText(S.PortraitLarge.ru).performMouseInput { moveTo(center); press() }
        if (frame == 4) onNodeWithText(S.PortraitLarge.ru).performMouseInput { release() }
    }
}
