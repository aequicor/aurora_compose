package ru.aequicor

import androidx.compose.foundation.layout.width
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import kotlin.test.Test
import ru.aequicor.uikit.components.ai_chat.items.AuroraModelOption
import ru.aequicor.uikit.tokens.AuroraStrings as S

class AiChatModelOptionRecordingTest {
    @Test fun hoverAvailableOption() = recordChatHover("model-option", "local") {
        AuroraModelOption(S.AiModelOptionSample.text, false, {}, Modifier.width(272.dp).testTag("local"))
    }
}
