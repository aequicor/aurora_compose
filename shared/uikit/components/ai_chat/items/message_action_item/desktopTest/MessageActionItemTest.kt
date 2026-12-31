@file:OptIn(androidx.compose.ui.test.ExperimentalTestApi::class)

package ru.aequicor.chat

import androidx.compose.foundation.layout.width
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.*
import androidx.compose.ui.test.v2.runDesktopComposeUiTest
import androidx.compose.ui.unit.dp
import kotlin.test.*
import kotlin.time.Duration
import ru.aequicor.uikit.components.ai_chat.MessageAction
import ru.aequicor.uikit.components.ai_chat.items.AuroraMessageActionItem
import ru.aequicor.uikit.theme.AuroraTheme
import ru.aequicor.uikit.theme.ThemeMode
import ru.aequicor.uikit.tokens.AuroraMotion

class MessageActionItemTest {
    @Test
    fun itemDispatchesActivation() = runDesktopComposeUiTest(320, 180) {
        var clicks = 0
        setContent {
            AuroraTheme(ThemeMode.AuroraLight) {
                AuroraMessageActionItem(MessageAction("Remove", destructive = true) { clicks++ }, Modifier.testTag("item"))
            }
        }
        onNodeWithTag("item").performClick()
        runOnIdle { assertEquals(1, clicks) }
    }

    @Test
    fun iconlessActionActivatesOnReleaseAndUsesCurrentOverride() = runDesktopComposeUiTest(320, 180) {
        var fallback = 0
        var oldClicks = 0
        var newClicks = 0
        var changed by mutableStateOf(false)
        val label = "Remove this message from the conversation"
        setContent {
            AuroraTheme(ThemeMode.AuroraDark) {
                AuroraMessageActionItem(
                    action = MessageAction(label, destructive = true) { fallback++ },
                    modifier = Modifier.width(120.dp).testTag("item"),
                    onChoose = if (changed) ({ newClicks++ }) else ({ oldClicks++ }),
                )
            }
        }
        val item = onNodeWithTag("item")
        item.assertWidthIsEqualTo(120.dp).assert(hasText(label))
            .assert(SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.Button))
        item.performMouseInput { moveTo(center); press() }
        runOnIdle {
            assertEquals(0, oldClicks)
            changed = true
        }
        item.performMouseInput { release(); exit() }
        item.requestFocus().performKeyInput { pressKey(Key.Enter); pressKey(Key.Spacebar) }
        runOnIdle {
            assertEquals(0, fallback)
            assertEquals(0, oldClicks)
            assertEquals(3, newClicks)
        }
    }

    @Test
    fun compactRowReflectsKeyboardHighlightWithoutChangingHeight() = runDesktopComposeUiTest(320, 180) {
        var active by mutableStateOf(false)
        setContent {
            AuroraTheme(ThemeMode.AuroraLight, motion = AuroraMotion(fast = Duration.ZERO, normal = Duration.ZERO)) {
                AuroraMessageActionItem(
                    MessageAction("Copy") {}, Modifier.width(120.dp).testTag("item"),
                    message = false, keyboardActive = active,
                )
            }
        }
        val item = onNodeWithTag("item")
        fun fill() = item.captureToImage().toPixelMap().let { it[it.width - 5, it.height / 2] }
        val resting = fill()
        val height = item.getUnclippedBoundsInRoot().let { it.bottom - it.top }
        runOnIdle { active = true }
        assertNotEquals(resting, fill())
        item.assertHeightIsEqualTo(height)
        runOnIdle { active = false }
        assertEquals(resting, fill())
    }
}
