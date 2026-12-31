@file:OptIn(androidx.compose.ui.test.ExperimentalTestApi::class)

package ru.aequicor.chat

import androidx.compose.foundation.layout.Column
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.test.*
import androidx.compose.ui.test.v2.runDesktopComposeUiTest
import kotlin.test.*
import ru.aequicor.uikit.components.ai_chat.*
import ru.aequicor.uikit.chat.*
import ru.aequicor.uikit.theme.AuroraTheme
import ru.aequicor.uikit.theme.ThemeMode
import ru.aequicor.uikit.components.AuroraButton

class ModelPickerTest {
    private val initial = ChatSettings(
        ChatConfiguration("local", "fast", "normal"),
        listOf(
            ChatEngine("local", "Local", listOf(ChatModel("fast", "Fast", listOf("normal", "deep")))),
            ChatEngine("remote", "Remote", listOf(
                ChatModel("mini", "Mini"),
                ChatModel("full", "Full", listOf("deep", "normal")),
            )),
        ),
    )

    @Test fun dependentOptionsApplyAndWaitForAcknowledgment() = runDesktopComposeUiTest(320, 720) {
        var settings by mutableStateOf(initial)
        val sent = mutableListOf<ChatConfiguration>()
        var closed = 0
        setContent {
            AuroraTheme(ThemeMode.AuroraLight) {
                AuroraModelPicker(settings, onApply = { sent += it; settings = settings.copy(pending = it) },
                    onDismiss = { closed++ })
            }
        }
        val opener = onNodeWithTag("picker-engine")
        opener.performClick()
        onNodeWithTag("chat-setting-local").assertIsSelected()
        onNodeWithTag("chat-setting-remote").performClick()
        onNodeWithTag("chat-setting-local").assertDoesNotExist()
        onNodeWithTag("chat-setting-full").performClick()
        onNodeWithTag("chat-setting-deep").performClick()
        onNodeWithTag("model-picker").assertIsDisplayed()
        onNodeWithTag("chat-setting-deep").assertDoesNotExist()
        onNodeWithTag("picker-model").assertTextContains("Fast")
        onNodeWithTag("picker-back").performKeyInput { pressKey(Key.Escape) }
        onNodeWithTag("model-picker").assertIsDisplayed()
        runOnIdle {
            assertEquals(0, closed)
            assertEquals(ChatConfiguration("remote", "full", "deep"), sent.single())
            settings = settings.copy(applied = sent.single(), pending = null)
        }
        onNodeWithTag("model-picker").assertDoesNotExist()
        onNodeWithTag("picker-model").assertTextContains("Full")
        assertEquals(1, closed)
    }

    @Test fun loadAndApplyFailuresDispatchSeparateRetriesAndFixedReasoningSurvivesEngineChange() =
        runDesktopComposeUiTest(320, 720) {
            var settings by mutableStateOf(initial.copy(fixedReasoning = true, error = "Unavailable"))
            var idle by mutableStateOf(false)
            var reloads = 0
            val applied = mutableListOf<ChatConfiguration>()
            setContent {
                AuroraTheme(ThemeMode.AuroraDark) {
                    AuroraModelPicker(settings,
                        onApply = { applied += it; settings = settings.copy(error = "Apply failed") },
                        onRetryLoad = { reloads++; settings = settings.copy(error = null) }, idle = idle)
                }
            }
            onNodeWithTag("picker-engine").assertIsNotEnabled()
            runOnIdle { idle = true }
            onNodeWithTag("picker-engine").performClick()
            onNodeWithTag("retry-settings").performClick()
            onNodeWithTag("chat-setting-remote").performClick()
            onNodeWithTag("chat-setting-mini").assertIsNotEnabled()
            onNodeWithTag("chat-setting-full").performClick()
            onNodeWithTag("chat-setting-normal").assertDoesNotExist()
            onNodeWithTag("apply-settings").performClick()
            onNodeWithText("Apply failed").assertIsDisplayed()
            onNodeWithTag("retry-settings").assertDoesNotExist()
            onNodeWithTag("apply-settings").performClick()
            runOnIdle {
                assertEquals(1, reloads)
                assertEquals(List(2) { ChatConfiguration("remote", "full", "normal") }, applied)
            }
        }

    @Test fun directEntryBackAndEscapeRestoreOpener() = runDesktopComposeUiTest(520, 470) {
        var closed = 0
        setContent {
            AuroraTheme(ThemeMode.AuroraLight) {
                AuroraModelPicker(initial, { fail("Must not submit") }, { closed++ })
            }
        }
        val opener = onNodeWithTag("picker-reasoning")
        opener.requestFocus().performKeyInput { pressKey(Key.Enter) }
        onNodeWithTag("chat-setting-normal").assertIsSelected()
        val back = onNodeWithTag("picker-back")
        back.assertIsFocused().performClick()
        onNodeWithTag("chat-setting-fast").assertIsSelected()
        back.performClick()
        back.performKeyInput { pressKey(Key.DirectionDown) }
        onNodeWithTag("chat-setting-local").assertIsFocused().performKeyInput { pressKey(Key.Escape) }
        onNodeWithTag("model-picker").assertDoesNotExist()
        opener.assertIsFocused()
        assertEquals(1, closed)
    }

    @Test fun noLevelsNeedExplicitApplyAndDiscardRestoresConfirmedValues() = runDesktopComposeUiTest(320, 450) {
        var settings by mutableStateOf(initial)
        val applied = mutableListOf<ChatConfiguration>()
        setContent {
            AuroraTheme(ThemeMode.AuroraLight) {
                AuroraModelPicker(settings, { applied += it; settings = settings.copy(applied = it) })
            }
        }
        fun openMini() {
            onNodeWithTag("picker-engine").performClick()
            onNodeWithTag("chat-setting-local").assertIsSelected()
            onNodeWithTag("chat-setting-remote").performClick()
            onNodeWithTag("chat-setting-mini").performClick()
        }
        openMini()
        onNodeWithTag("apply-settings").assertIsEnabled()
        onNodeWithTag("picker-back").performKeyInput { pressKey(Key.Escape) }
        assertTrue(applied.isEmpty())
        openMini()
        onNodeWithTag("apply-settings").performTouchInput { click() }
        onNodeWithTag("model-picker").assertDoesNotExist()
        assertEquals(ChatConfiguration("remote", "mini"), applied.single())
        onNodeWithTag("picker-reasoning").assertDoesNotExist()
        onNodeWithTag("picker-model").performClick()
        onNodeWithTag("chat-setting-full").performClick()
        onNodeWithTag("chat-setting-deep").assertIsDisplayed()
    }

    @Test fun fixedFieldsSkipStepsAndProviderNamesStayVisible() = runDesktopComposeUiTest(420, 460) {
        val model = ChatModel("fast", "Fast", listOf("normal", "deep"), provider = "Aurora")
        val engines = initial.engines.map { it.copy(models = listOf(model)) }
        var settings by mutableStateOf(initial.copy(engines = engines, fixedModel = true))
        setContent {
            AuroraTheme(ThemeMode.AuroraDark) { AuroraModelPicker(settings, { fail("Unexpected apply") }) }
        }
        onNodeWithTag("picker-model").assertDoesNotExist()
        onNodeWithTag("picker-engine").performClick()
        onNodeWithTag("chat-setting-remote").performClick()
        onNodeWithTag("chat-setting-deep").assertExists()
        onNodeWithTag("picker-back").performClick()
        onNodeWithTag("chat-setting-remote").assertIsSelected()
        onNodeWithTag("picker-back").performClick()
        runOnIdle { settings = settings.copy(fixedEngine = true, fixedModel = false) }
        onNodeWithTag("picker-engine").assertDoesNotExist()
        onNodeWithTag("picker-model").assertTextContains("Aurora · Fast").performClick()
        onNodeWithText("Aurora").assertIsDisplayed()
        onNodeWithTag("picker-back").performClick()
        onNodeWithTag("model-picker").assertDoesNotExist()
    }

    @Test fun backAfterRejectionCannotApplyTheAbandonedDraft() = runDesktopComposeUiTest(320, 450) {
        var settings by mutableStateOf(initial)
        var draft by mutableStateOf(initial.applied)
        val sent = mutableListOf<ChatConfiguration>()
        setContent {
            AuroraTheme(ThemeMode.AuroraLight) {
                AuroraModelPicker(settings, onApply = {
                    sent += it
                    settings = settings.copy(error = "Rejected")
                }, draft = draft, onDraftChange = { draft = it },
                    onDismiss = { draft = settings.applied })
            }
        }
        onNodeWithTag("picker-engine").performClick()
        onNodeWithTag("chat-setting-remote").performClick()
        onNodeWithTag("chat-setting-full").performClick()
        onNodeWithTag("chat-setting-deep").performClick()
        onNodeWithText("Rejected").assertIsDisplayed()
        onNodeWithTag("picker-back").performClick()
        onNodeWithText("Rejected").assertDoesNotExist()
        onNodeWithTag("apply-settings").assertDoesNotExist()
        runOnIdle { assertEquals(listOf(ChatConfiguration("remote", "full", "deep")), sent) }
        onNodeWithTag("chat-setting-mini").performClick()
        onNodeWithTag("apply-settings").requestFocus().performClick()
        onNodeWithText("Rejected").assertIsDisplayed()
        onNodeWithTag("picker-back").assertIsFocused().performKeyInput { pressKey(Key.Escape) }
        onNodeWithTag("model-picker").assertDoesNotExist()
        onNodeWithTag("picker-engine").assertIsFocused().performClick()
        onNodeWithTag("model-picker").assertIsDisplayed()
        onNodeWithTag("retry-settings").assertDoesNotExist()
        onNodeWithTag("chat-setting-local").assertIsSelected()
        assertEquals(initial.applied, draft)
        assertEquals(listOf(ChatConfiguration("remote", "full", "deep"), ChatConfiguration("remote", "mini")), sent)
    }

    @Test fun keyboardSurvivesLoadingAndRemovalOfTheActiveStep() = runDesktopComposeUiTest(320, 450) {
        var settings by mutableStateOf(initial.copy(error = "Offline"))
        var closed = 0
        setContent {
            AuroraTheme(ThemeMode.AuroraDark) {
                AuroraModelPicker(settings, { fail("Unexpected apply") }, onDismiss = { closed++ },
                    onRetryLoad = { settings = settings.copy(loading = true, error = null) })
            }
        }
        val opener = onNodeWithTag("picker-engine")
        opener.performClick()
        onNodeWithTag("retry-settings").requestFocus().performKeyInput { pressKey(Key.Enter) }
        onNodeWithTag("picker-back").assertIsFocused()
        runOnIdle { settings = initial }
        onNodeWithTag("picker-back").assertIsFocused().performKeyInput { pressKey(Key.DirectionDown) }
        onNodeWithTag("chat-setting-local").assertIsFocused()
        runOnIdle { settings = initial.copy(fixedEngine = true) }
        opener.assertDoesNotExist()
        onNodeWithTag("model-picker").assertDoesNotExist()
        runOnIdle { settings = initial }
        onNodeWithTag("model-picker").assertDoesNotExist()
        assertEquals(1, closed)
    }

    @Test fun longSubtitleLeavesRoomForOptionsInShortWindow() = runDesktopComposeUiTest(320, 200) {
        val engine = initial.engines.first().copy(label = "Long engine name ".repeat(40))
        val settings = initial.copy(engines = listOf(engine))
        setContent {
            AuroraTheme(ThemeMode.AuroraLight) {
                AuroraModelPicker(settings, { fail("Unexpected apply") })
            }
        }
        onNodeWithTag("picker-model").performClick()
        onNodeWithTag("chat-setting-fast").assertIsDisplayed().performTouchInput { click() }
        onNodeWithTag("chat-setting-normal").assertIsDisplayed()
        onNodeWithTag("picker-back").performKeyInput { pressKey(Key.Escape) }
        onNodeWithTag("picker-model").assertIsFocused()
    }

    @Test fun switchingChatsDiscardsTheOpenDraftEvenWithIdenticalCatalogs() = runDesktopComposeUiTest(520, 680) {
        val first = AgentChatState(ChatSnapshot("first", settings = initial))
        val second = AgentChatState(ChatSnapshot("second", settings = initial))
        var active by mutableStateOf(first)
        val applies = mutableListOf<ChatAction.ApplySettings>()
        setContent {
            AuroraTheme(ThemeMode.AuroraLight) {
                AuroraAgentChat(active, { if (it is ChatAction.ApplySettings) applies += it })
            }
        }
        onNodeWithTag("picker-engine").performClick()
        onNodeWithTag("chat-setting-remote").performClick()
        onNodeWithTag("chat-setting-full").performClick()
        onNodeWithTag("chat-setting-deep").assertIsDisplayed()
        runOnIdle { active = second }
        onNodeWithTag("model-picker").assertDoesNotExist()
        onNodeWithTag("picker-engine").performClick()
        onNodeWithTag("chat-setting-local").assertIsSelected()
        onNodeWithTag("picker-back").performClick()
        runOnIdle { active = first }
        onNodeWithTag("model-picker").assertDoesNotExist()
        onNodeWithTag("picker-model").performClick()
        onNodeWithTag("chat-setting-fast").assertIsSelected()
        assertTrue(applies.isEmpty())
    }

    @Test fun closedAnchorsDoNotInterceptKeysOrClicksBetweenPickers() = runDesktopComposeUiTest(600, 600) {
        var clicks = 0
        val events = mutableListOf<Int>()
        setContent {
            AuroraTheme(ThemeMode.AuroraLight) {
                Column {
                    AuroraModelPicker(initial, { events += 1 })
                    AuroraButton("Outside", { clicks++ }, Modifier.testTag("outside"))
                    AuroraModelPicker(initial, { events += 2 })
                }
            }
        }
        val first = onAllNodesWithTag("picker-engine").onFirst()
        val second = onAllNodesWithTag("picker-engine").onLast()
        val outside = onNodeWithTag("outside")
        onNodeWithTag("model-picker").assertDoesNotExist()
        onNodeWithTag("picker-back").assertDoesNotExist()
        outside.requestFocus().performKeyInput { pressKey(Key.Escape) }
        outside.assertIsFocused().performMouseInput { click() }
        first.performMouseInput { click() }
        onNodeWithTag("picker-back").assertIsFocused().performKeyInput { pressKey(Key.Escape) }
        first.assertIsFocused()
        second.performMouseInput { click() }
        onNodeWithTag("chat-setting-remote").assertIsDisplayed()
        onNodeWithTag("picker-back").performClick()
        second.assertIsFocused()
        outside.performTouchInput { click() }
        onNodeWithTag("model-picker").assertDoesNotExist()
        assertEquals(2, clicks)
        assertTrue(events.isEmpty())
    }
}
