@file:OptIn(androidx.compose.ui.test.ExperimentalTestApi::class)

package ru.aequicor

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.*
import androidx.compose.ui.test.v2.runDesktopComposeUiTest
import androidx.compose.ui.unit.dp
import kotlin.test.*
import ru.aequicor.uikit.components.text_fields.filled.AuroraFilledTextField
import ru.aequicor.uikit.components.text_fields.outlined.AuroraPasswordTextField
import ru.aequicor.uikit.components.text_fields.outlined.AuroraPrefixTextField
import ru.aequicor.uikit.components.text_fields.outlined.AuroraTagsTextField
import ru.aequicor.uikit.theme.*
import ru.aequicor.uikit.tokens.*

class FieldActionsTest {
    @Test fun actionsAndInheritedPolicy() {
        for (mode in ThemeMode.entries) runDesktopComposeUiTest(width = 320, height = 780) {
            var city by mutableStateOf("City")
            var domain by mutableStateOf("")
            var draft by mutableStateOf("")
            var tags by mutableStateOf(listOf("UX", "UI"))
            var settings by mutableStateOf(AuroraFocus())
            setContent {
                AuroraTheme(mode, focus = settings, spacing = AuroraSpacing(large = 14.dp)) {
                    Column(Modifier.fillMaxSize().background(Aurora.colors.background).padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        AuroraFilledTextField(city, { city = it }, "Location")
                        AuroraPrefixTextField(domain, { domain = it }, "Site")
                        AuroraPasswordTextField("secret", {}, "Password")
                        AuroraTagsTextField(draft, { draft = it }, "Tags", tags, { tags = it }, Modifier.testTag("tags"))
                    }
                }
            }
            onNodeWithContentDescription("Очистить").performTouchInput { click() }
            assertEquals("", city)
            onNodeWithContentDescription("Location").assertIsFocused()
            val editors = onAllNodes(hasSetTextAction())
            editors[1].performTextInput("https://example.com")
            assertEquals("example.com", domain)
            val password = editors[2]
            onNodeWithContentDescription("Показать пароль").performTouchInput { click() }
            password.assertTextContains("secret")
            onNodeWithContentDescription("Скрыть пароль").performTouchInput { click() }
            onNodeWithContentDescription("Показать пароль").assertIsDisplayed()
            val input = editors[3]
            fun edge() = onNodeWithTag("tags").captureToImage().toPixelMap().let { it[it.width / 2, it.height - 1] }
            val normal = edge()
            input.performMouseInput { moveTo(center); press() }
            assertEquals(normal, edge())
            input.performMouseInput { release() }
            input.performTextInput("  Web  ")
            input.performKeyInput { pressKey(Key.Enter) }
            assertEquals(listOf("UX", "UI", "Web"), tags)
            assertEquals("", draft)
            input.performTextInput("web")
            val add = onNodeWithContentDescription("Добавить тег")
            add.performMouseInput { click() }
            assertEquals(3, tags.size)
            onNodeWithText("Этот тег уже добавлен.").assertIsDisplayed()
            input.performTextReplacement("Mobile")
            add.performMouseInput { click() }
            onNodeWithContentDescription("Удалить тег UI").performMouseInput { click() }
            assertEquals(listOf("UX", "Web", "Mobile"), tags)
            input.assertIsFocused()
            onNodeWithText("Этот тег уже добавлен.").assertDoesNotExist()
            assertEquals(normal, edge())
            runOnUiThread { settings = settings.copy(outlinedBorder = FieldBorder.None) }
            assertNotEquals(normal, edge())
        }
    }
}
