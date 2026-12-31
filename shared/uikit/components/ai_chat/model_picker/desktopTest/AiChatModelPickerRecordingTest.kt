@file:OptIn(androidx.compose.ui.test.ExperimentalTestApi::class)

package ru.aequicor

import androidx.compose.foundation.layout.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.*
import androidx.compose.ui.unit.dp
import kotlin.test.Test
import ru.aequicor.uikit.chat.*
import ru.aequicor.uikit.components.ai_chat.AuroraModelPicker
import ru.aequicor.uikit.tokens.AuroraStrings as S

class AiChatModelPickerRecordingTest {
    @Test fun openWhileLoading() {
        var loading by mutableStateOf(true)
        recordMotion("model-picker", "open", 376, 216, 44,
            content = {
                val models = listOf(ChatModel("fast", S.ModelPickerDemoFast.text), ChatModel("deep", S.ModelPickerDemoDeep.text))
                val settings = ChatSettings(
                    ChatConfiguration("local", "fast"),
                    listOf(ChatEngine("local", S.ModelPickerDemoLocal.text, models)), loading = loading,
                )
                Box(Modifier.fillMaxSize().padding(14.dp), contentAlignment = Alignment.TopCenter) {
                    AuroraModelPicker(settings, onApply = {})
                }
            },
            before = { loading = true },
            measure = { captureInk() },
            keyframes = listOf(0, 4, 10, 17, 23, 30, 39, 44),
        ) { frame ->
            // Sample every fourth frame to fit the delay and a full shimmer cycle in one atlas.
            mainClock.advanceTimeBy(48)
            when (frame) {
                1 -> onNodeWithTag("picker-model").performClick()
                5 -> onNodeWithTag("model-picker").assertIsDisplayed()
                38 -> loading = false
                44 -> onNodeWithTag("chat-setting-fast").assertIsSelected()
            }
        }
    }
}
