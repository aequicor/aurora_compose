@file:OptIn(androidx.compose.ui.test.ExperimentalTestApi::class)

package ru.aequicor

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.test.*
import kotlin.test.Test
import ru.aequicor.uikit.chat.*
import ru.aequicor.uikit.theme.*

class AgentChatRecordingTest {
    @Test fun revealHistory() {
        for (palette in AuroraPalette.entries) recordMotion(
            id = "agent-chat", scenario = if (palette == AuroraPalette.Classic) "chat-history" else "chat-history-mono",
            probeKey = "chat-history", width = 386, height = 224, steps = 44,
            content = {
                val state = remember { AgentChatState(ChatSnapshot(
                    chatId = "motion",
                    messages = listOf(AgentMessage("response", "Файлы проверены.", "10:25",
                        steps = listOf(WorkStep("check", "Проверить файлы", WorkStatus.Completed)))),
                )) }
                val mode = if (Aurora.colors.isDark) ThemeMode.AuroraDark else ThemeMode.AuroraLight
                AuroraTheme(mode, palette = palette) {
                    AuroraAgentChat(state, {}, Modifier.fillMaxSize(), backdropColor = Aurora.colors.chatBackdrop)
                }
            },
            before = {
                onNodeWithTag("message-response").performMouseInput { moveTo(center) }
                mainClock.advanceTimeBy(900)
            },
            measure = {
                val size = onNodeWithTag("message-response").fetchSemanticsNode().size
                mapOf("width" to size.width.toFloat(), "height" to size.height.toFloat())
            },
            keyframes = listOf(0, 4, 10, 22, 27, 33, 44),
        ) { frame ->
            val title = onNodeWithTag("toggle-work-response")
            when (frame) {
                1, 24 -> title.performMouseInput { moveTo(center); press() }
                5, 28 -> title.performMouseInput { release() }
            }
        }
    }

    @Test fun badgeEntranceAndExit() {
        for (palette in AuroraPalette.entries) {
            val suffix = if (palette == AuroraPalette.Monochrome) "-mono" else ""
            recordMotion(
                id = "agent-chat", scenario = "chat-badge$suffix", probeKey = "chat-badge",
                width = 404, height = 144, steps = 69,
                keyframes = listOf(0, 31, 35, 38, 46, 52, 57, 69),
                content = {
                    val state = remember { AgentChatState(ChatSnapshot("badge", listOf(
                        AgentMessage("sample", "Проверки пройдены.", "14:06"),
                    ))) }
                    val mode = if (Aurora.colors.isDark) ThemeMode.AuroraDark else ThemeMode.AuroraLight
                    AuroraTheme(mode, palette = palette) {
                        AuroraAgentChat(state, {}, Modifier.fillMaxSize(), backdropColor = Aurora.colors.chatBackdrop)
                    }
                },
            ) { frame ->
                when (frame) {
                    1 -> onNodeWithTag("message-sample").performMouseInput { moveTo(center, delayMillis = 0) }
                    51 -> onNodeWithTag("agent-chat").performMouseInput { moveTo(Offset(2f, 15f), delayMillis = 0) }
                }
            }
        }
    }

    @Test fun hoverControls() {
        for (scenario in listOf("chat-menu", "chat-tool")) for (palette in AuroraPalette.entries) {
            val menu = scenario == "chat-menu"
            val suffix = if (palette == AuroraPalette.Monochrome) "-mono" else ""
            recordMotion(
                id = "agent-chat", scenario = scenario + suffix, probeKey = scenario,
                width = 404, height = 216, steps = 44,
                keyframes = if (menu) listOf(0, 3, 5, 9, 17, 24, 31, 39)
                    else listOf(0, 5, 10, 14, 19, 29, 36, 44),
                content = {
                    val state = remember { AgentChatState(ChatSnapshot("hover", listOf(
                        AgentMessage("item", "Готово.", "14:06", steps = listOf(
                            WorkStep("s", "Проверка", WorkStatus.Completed, listOf(
                                ToolEvent("action", "Сборка", WorkStatus.Completed,
                                    content = listOf(ToolContent.Text("BUILD SUCCESSFUL"))),
                            )),
                        )),
                    ))) }
                    val mode = if (Aurora.colors.isDark) ThemeMode.AuroraDark else ThemeMode.AuroraLight
                    AuroraTheme(mode, palette = palette) {
                        AuroraAgentChat(state, {}, Modifier.fillMaxSize(), backdropColor = Aurora.colors.chatBackdrop)
                    }
                },
                before = {
                    onNodeWithTag("message-item").performMouseInput { moveTo(center) }
                    mainClock.advanceTimeBy(850)
                    if (!menu) onNodeWithTag("toggle-work-item").performClick()
                    mainClock.advanceTimeBy(650)
                },
            ) { frame ->
                when {
                    frame == 1 -> onNodeWithTag(if (menu) "message-menu-item" else "tool-action")
                        .performMouseInput { moveTo(center, delayMillis = 0) }
                    menu && frame == 18 -> onNodeWithText("Развернуть полностью")
                        .performMouseInput { moveTo(center, delayMillis = 0) }
                    frame == (if (menu) 28 else 23) -> onNodeWithTag("agent-chat")
                        .performMouseInput { moveTo(Offset(8f, 32f), delayMillis = 0) }
                }
            }
        }
    }
}
