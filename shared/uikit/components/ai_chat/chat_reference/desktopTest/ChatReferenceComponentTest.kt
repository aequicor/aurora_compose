@file:OptIn(androidx.compose.ui.test.ExperimentalTestApi::class, androidx.compose.ui.ExperimentalComposeUiApi::class)

package ru.aequicor.chat

import androidx.compose.runtime.*
import androidx.compose.ui.test.*
import androidx.compose.ui.test.v2.runDesktopComposeUiTest
import androidx.compose.ui.unit.dp
import kotlin.test.*
import ru.aequicor.uikit.components.ai_chat.*
import ru.aequicor.uikit.chat.*
import ru.aequicor.uikit.theme.*
import ru.aequicor.uikit.tokens.AuroraSpacing

class ChatReferenceComponentTest {
    @Test fun controlsDispatchIndependentlyAndFollowKeepsTheFullTarget() = runDesktopComposeUiTest(320, 460) {
        val quote = MessageReference(
            "message", "One\nTwo\nThree\nFour", "Agent",
            MessageTarget(MessagePart.Output, "step", "output"), OutputKind.Text,
        )
        val follows = mutableListOf<MessageReference>()
        var present by mutableStateOf(true)
        var open by mutableStateOf(false)
        setContent {
            AuroraTheme(ThemeMode.AuroraDark, spacing = AuroraSpacing(small = 11.dp)) {
                if (present) AuroraChatReference(
                    quote, selected = true, expanded = open, onExpandedChange = { open = it },
                    onFollow = { follows.add(it) }, onRemove = { present = false },
                )
            }
        }
        val card = onNodeWithTag("quote-card")
        card.assertIsSelected()
        val before = card.fetchSemanticsNode().size.height
        onNodeWithText("One\nTwo\nThree…", useUnmergedTree = true).assertExists()
        onNodeWithTag("quote-toggle").performTouchInput { click() }
        mainClock.advanceTimeBy(720)
        assertTrue(open)
        assertTrue(card.fetchSemanticsNode().size.height > before)
        onNodeWithText(quote.text, useUnmergedTree = true).assertExists()
        assertTrue(follows.isEmpty())
        onNodeWithTag("quote-follow").performClick()
        onNodeWithTag("quote-remove").performClick()
        card.assertDoesNotExist()
        assertEquals(listOf(quote), follows)
    }

    @Test fun automaticDisclosureResetsWhenTheReferenceChanges() = runDesktopComposeUiTest(480, 420) {
        var content by mutableStateOf("a".repeat(128))
        setContent {
            AuroraTheme(ThemeMode.AuroraLight) {
                AuroraChatReference(MessageReference(null, content, format = OutputKind.Text), outgoing = true)
            }
        }
        val toggle = onNodeWithTag("quote-toggle")
        toggle.assertDoesNotExist()
        onNodeWithTag("quote-follow").assertDoesNotExist()
        onNodeWithTag("quote-remove").assertDoesNotExist()
        runOnIdle { content += "b" }
        onNodeWithText("a".repeat(128) + "…").assertExists()
        toggle.performClick()
        onNodeWithText(content).assertExists()
        runOnIdle { content = "a\nb\nc" }
        toggle.assertDoesNotExist()
        runOnIdle { content += "\nd" }
        toggle.assertExists()
        onNodeWithText("a\nb\nc…").assertExists()
    }

    @Test fun collapsedQuoteKeepsSurrogatePairsAndTheFullSource() = runDesktopComposeUiTest(320, 540) {
        val prefix = "a".repeat(127)
        val source = prefix + "🧭" + "\r\nlast".repeat(10000)
        var followed: String? = null
        setContent {
            AuroraTheme(ThemeMode.AuroraLight) {
                AuroraChatReference(MessageReference(null, source, format = OutputKind.Text),
                    onFollow = { followed = it.text })
            }
        }
        onNodeWithText(prefix + "…", useUnmergedTree = true).assertExists()
        onNodeWithTag("quote-toggle").assertExists()
        onNodeWithTag("quote-follow").performClick()
        assertEquals(source, followed)
    }

    @Test fun aReplacementQuoteDoesNotInheritAPendingRemoval() = runDesktopComposeUiTest(320, 220) {
        var quote by mutableStateOf(MessageReference("first", "First"))
        var removed: String? = null
        setContent {
            AuroraTheme(ThemeMode.AuroraDark) {
                AuroraChatReference(quote, onRemove = { removed = quote.sourceId })
            }
        }
        val remove = onNodeWithTag("quote-remove")
        remove.performTouchInput { down(center) }
        runOnIdle { quote = MessageReference("second", "Second") }
        onNodeWithText("Second").assertExists()
        remove.performTouchInput { up() }
        assertNull(removed)
        remove.performTouchInput { click() }
        assertEquals("second", removed)
    }
}
