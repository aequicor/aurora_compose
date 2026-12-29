@file:OptIn(androidx.compose.ui.test.ExperimentalTestApi::class)

package ru.aequicor

import androidx.compose.foundation.layout.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.*
import androidx.compose.ui.unit.dp
import ru.aequicor.uikit.components.dropdown.*
import kotlin.test.Test

class MenuRecordingTest {
    @Test
    fun transitions() {
        for (name in listOf("open", "close", "glide", "reopen", "reduced")) {
            // Leave space for both sides of the shadow around the original 264 dp panel.
            recordMotion("dropdown-menu", name, 344, 256, when (name) { "open" -> 18; "close" -> 13; else -> 26 },
                content = {
                    Box(Modifier.fillMaxSize().padding(top = 20.dp), contentAlignment = Alignment.TopCenter) {
                        AuroraDropdownMenu(reduceMotion = name == "reduced") {
                            AuroraDropdownMenuTrigger(text = "Aurora")
                            AuroraDropdownMenuContent(
                                modifier = Modifier.width(264.dp),
                                align = AuroraDropdownMenuAlign.Center,
                            ) {
                                AuroraDropdownMenuItem("Profile", onClick = {})
                                AuroraDropdownMenuItem("Settings", onClick = {})
                                AuroraDropdownMenuItem("Share", onClick = {})
                            }
                        }
                    }
                },
                before = {
                    if (name in listOf("close", "glide", "reopen")) {
                        onNodeWithText("Aurora").performMouseInput { click(center) }
                        mainClock.advanceTimeBy(500)
                    }
                    if (name == "glide") onNodeWithText("Profile").performMouseInput { moveTo(center) }
                },
            ) { frame ->
                if (name == "glide") {
                    if (frame == 1) onNodeWithText("Share").performMouseInput { moveTo(center) }
                } else if (frame == 1 || (frame == 5 && name == "reopen")) {
                    onNodeWithText("Aurora").performMouseInput { moveTo(center); press(); release() }
                }
            }
        }
    }
}
