package ru.aequicor

import androidx.compose.foundation.layout.width
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import kotlin.test.Test
import ru.aequicor.uikit.components.ai_chat.MessageAction
import ru.aequicor.uikit.components.ai_chat.items.AuroraMessageActionItem
import ru.aequicor.uikit.icons.AuroraIcons
import ru.aequicor.uikit.tokens.AuroraStrings as S

class AiChatMessageActionItemRecordingTest {
    @Test fun compactActionHover() = recordChatHover("message-action-item", "save") {
        AuroraMessageActionItem(
            MessageAction(S.AiMessageActionItemSample.text, AuroraIcons.Star) {},
            Modifier.width(272.dp).testTag("save"), message = false,
        )
    }
}
