@file:OptIn(androidx.compose.ui.test.ExperimentalTestApi::class, androidx.compose.ui.InternalComposeUiApi::class,
    androidx.compose.ui.text.ExperimentalTextApi::class)

package ru.aequicor.chat

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.asSkiaBitmap
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.*
import androidx.compose.ui.test.v2.runDesktopComposeUiTest
import androidx.compose.ui.text.*
import androidx.compose.ui.text.font.*
import androidx.compose.ui.text.platform.FileFont
import androidx.compose.ui.unit.*
import java.io.File
import kotlin.test.*
import org.jetbrains.skia.Image
import ru.aequicor.uikit.chat.*
import ru.aequicor.uikit.components.ai_chat.*
import ru.aequicor.uikit.theme.*
import ru.aequicor.uikit.tokens.AuroraStrings as S

class ChatAttachmentInteractionTest {
    private val file = ChatFile("doc", "report.md", "text/markdown", "# Aurora".encodeToByteArray())

    private val edges = mutableListOf<Boolean>()

    @AfterTest fun leadingEdges() {
        assertTrue(edges.all { it }, "The file action must include the leading edge of the row")
    }

    @Test fun draftActions() {
        for (theme in ThemeMode.entries) exercise(theme, editor = false)
    }

    @Test fun draftInComposer() {
        for (theme in ThemeMode.entries) exercise(theme, editor = true)
    }

    @Test fun browserTypography() {
        if (System.getenv("AURORA_ATTACHMENT_CAPTURE") == null) return
        for (theme in ThemeMode.entries) for (scale in 1..2) exercise(theme, false, scale, browser = true)
    }

    private fun exercise(theme: ThemeMode, editor: Boolean, scale: Int = 2, browser: Boolean = false) =
        runDesktopComposeUiTest(width = 760 * scale, height = 520 * scale) {
            val pass = System.getenv("AURORA_ATTACHMENT_CAPTURE")
            val type = if (editor) "editor" else if (browser) "web" else "native"
            val mode = if (theme.isDark) "dark" else "light"
            val folder = File("build/visual-gate/ai-chat/attachment/$type-$scale/$mode")
            val state = AgentChatState("editor").also { it.attach(file) }
            var opens = 0
            setContent {
                CompositionLocalProvider(LocalDensity provides Density(scale.toFloat(), 1f)) {
                    AuroraTheme(theme) {
                        val typography = if (browser) screenType(theme.isDark, scale) else Aurora.typography
                        CompositionLocalProvider(LocalAuroraTypography provides typography) {
                            Box(Modifier.fillMaxHeight().width(520.dp).background(Aurora.colors.surfaceContainer).padding(40.dp).widthIn(max = 440.dp)) {
                                if (editor) AuroraPromptComposer(state, {})
                                else if (state.draft.files.isNotEmpty()) {
                                    AuroraChatAttachment(file, onOpen = { opens++ }, onRemove = { state.removeFile(it.id) })
                                }
                            }
                        }
                    }
                }
            }
            fun capture(name: String) {
                mainClock.advanceTimeBy(500)
                waitForIdle()
                if (pass == null) return
                folder.mkdirs()
                Image.makeFromBitmap(captureToImage().asSkiaBitmap()).use { image ->
                    checkNotNull(image.encodeToData()).use { folder.resolve("pass-$pass-$name.png").writeBytes(it.bytes) }
                }
            }

            val card = onNodeWithTag("file-doc")
            val open = onNodeWithTag("open-file-doc")
            val menu = onNodeWithTag("file-menu-doc")
            val remove = onNodeWithTag("remove-doc")
            val panel = onNodeWithTag("chat-action-menu")
            fun away() = onRoot().performMouseInput { moveTo(Offset(5f, 5f)) }
            away()
            open.assertHasClickAction().assertTextContains(file.name).assertTextContains("8 B")
            menu.assertContentDescriptionContains(file.name, substring = true)
            remove.assertContentDescriptionContains(file.name, substring = true)
            capture("open")
            val initial = card.captureToImage().toPixelMap()
            open.performMouseInput { moveTo(center) }
            capture("share")
            val active = card.captureToImage().toPixelMap()
            open.performMouseInput { press() }
            capture("press")
            open.performMouseInput { release() }
            capture("release")
            if (editor) {
                onNodeWithTag("file-name").assertIsDisplayed()
                onNodeWithText(S.ChatCancel.ru).performClick()
            } else assertEquals(1, opens)
            away()
            capture("leave")
            menu.performMouseInput { moveTo(center) }
            capture("more")
            menu.performMouseInput { press(); release() }
            panel.assertIsDisplayed()
            capture("menu")
            panel.performKeyInput { pressKey(Key.DirectionDown); pressKey(Key.Escape) }
            panel.assertDoesNotExist()
            menu.assertIsFocused()
            away()
            menu.performKeyInput { withKeyDown(Key.ShiftLeft) { pressKey(Key.Tab) } }
            open.assertIsFocused()
            capture("focus")
            if (!editor) {
                open.performKeyInput { pressKey(Key.Enter) }
                assertEquals(2, opens)
            }
            open.performKeyInput { pressKey(Key.Tab) }
            menu.assertIsFocused().performKeyInput { pressKey(Key.Tab) }
            remove.assertIsFocused().performMouseInput { moveTo(center) }
            capture("remove")
            remove.performTouchInput { click() }
            capture("removed")
            card.assertDoesNotExist()
            assertTrue(state.draft.files.isEmpty())

            val mid = active.height / 2
            assertNotEquals(initial[active.width / 2, mid], active[active.width / 2, mid])
            edges += active[active.width / 2, mid] == active[0, mid]
            assertEquals(initial[active.width - 1, mid], active[active.width - 1, mid])
        }

    // Compose Web uses a different face and line heights. Match that theme only
    // for cross-renderer comparisons. The two interaction tests keep native defaults.
    @Composable
    private fun screenType(dark: Boolean, scale: Int): ru.aequicor.uikit.tokens.AuroraTypography {
        val grade = if (dark) 35 else if (scale == 2) 100 else 120
        val face = remember(grade) {
            FontFamily(listOf(400, 500).map { weight ->
                FileFont(File("../shared/src/webMain/composeResources/font/aurora_screen.ttf"), FontWeight(weight),
                    variationSettings = FontVariation.Settings(FontVariation.weight(weight), FontVariation.grade(grade)))
            })
        }
        val style = PlatformTextStyle(null, PlatformParagraphStyle(FontRasterizationSettings(
            smoothing = FontSmoothing.AntiAlias, hinting = FontHinting.Slight,
            subpixelPositioning = true, autoHintingForced = false,
        )))
        val type = Aurora.typography
        return type.copy(
            label = type.label.copy(fontFamily = face, fontWeight = FontWeight.Medium, platformStyle = style),
            bodySmall = type.bodySmall.copy(fontFamily = face, fontSize = 14.sp, lineHeight = 20.sp, platformStyle = style),
            caption = type.caption.copy(fontFamily = face, fontSize = 13.sp, lineHeight = 18.sp, platformStyle = style),
        )
    }
}
