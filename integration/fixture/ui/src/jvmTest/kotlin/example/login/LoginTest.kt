@file:OptIn(androidx.compose.ui.test.ExperimentalTestApi::class)
package example.login

import androidx.compose.ui.graphics.asSkiaBitmap
import androidx.compose.ui.test.*
import androidx.compose.ui.test.v2.runDesktopComposeUiTest
import java.io.File
import kotlin.test.Test
import org.jetbrains.skia.Image

class LoginTest {
    @Test
    fun loginAndReturn() {
        for (width in listOf(320, 960)) runDesktopComposeUiTest(width, 680) {
            setContent { LoginApp() }
            fun capture(stage: String) {
                waitForIdle()
                val dir = File("build/login").apply { mkdirs() }
                Image.makeFromBitmap(captureToImage().asSkiaBitmap()).use { image ->
                    image.encodeToData()!!.use { dir.resolve("$width-$stage.png").writeBytes(it.bytes) }
                }
            }
            fun editor(id: String) = onNode(hasSetTextAction() and
                (hasTestTag(id) or hasAnyAncestor(hasTestTag(id))))
            capture("initial")
            onNodeWithTag("submit").performClick()
            onNodeWithText("Введите имя").assertIsDisplayed()
            editor("name").performTextInput("Ada")
            onNodeWithTag("submit").performClick()
            onNodeWithText("Введите пароль").assertIsDisplayed()
            editor("password").performTextInput("demo")
            capture("ready")
            onNodeWithTag("submit").performClick()
            onNodeWithText("Кабинет").assertIsDisplayed()
            onNodeWithText("Ada").assertIsDisplayed()
            capture("destination")
            onNodeWithTag("logout").performClick()
            onNodeWithText("Вход").assertIsDisplayed()
            editor("name").assertTextContains("Ada")
            kotlin.test.assertEquals("", editor("password").fetchSemanticsNode().config[androidx.compose.ui.semantics.SemanticsProperties.EditableText].text)
        }
    }
}
