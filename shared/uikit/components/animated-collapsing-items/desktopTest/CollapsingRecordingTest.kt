@file:OptIn(androidx.compose.ui.test.ExperimentalTestApi::class)

package ru.aequicor

import androidx.compose.foundation.layout.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.*
import androidx.compose.ui.unit.dp
import ru.aequicor.uikit.components.AnimatedCollapsingItems
import ru.aequicor.uikit.icons.AuroraIcons
import kotlin.test.Test

class CollapsingRecordingTest {
    @Test
    fun cascade() = recordMotion(
        "animated-collapsing-items", "cascade", 280, 176, 49,
        probeKey = "collapse", keyframes = listOf(0, 5, 10, 15, 23, 32, 39, 49),
        content = {
            Box(Modifier.fillMaxSize().padding(16.dp), contentAlignment = Alignment.TopCenter) {
                AnimatedCollapsingItems(
                    "People", AuroraIcons.User, listOf("All people", "Recent activity", "Segments"),
                    itemLabel = { it }, onSelect = {}, selectedItem = "Recent activity",
                )
            }
        },
    ) { frame ->
        if (frame == 1 || frame == 28) {
            onNodeWithText("People").performMouseInput { moveTo(center); press(); release() }
        }
    }
}
