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
import kotlin.time.Duration
import ru.aequicor.uikit.tokens.AuroraMotion
import ru.aequicor.uikit.tokens.AuroraSpacing
import org.jetbrains.skia.Image
import ru.aequicor.uikit.chat.*
import ru.aequicor.uikit.components.ai_chat.*
import ru.aequicor.uikit.theme.*
import ru.aequicor.uikit.tokens.AuroraStrings as S

class ChatAttachmentInteractionTest {
    private val file = ChatFile("doc", "report.md", "text/markdown", "# Aurora".encodeToByteArray())

    @Test fun draftActions() {
        for (theme in ThemeMode.entries) exercise(theme, editor = false)
    }

    @Test fun draftInComposer() {
        for (theme in ThemeMode.entries) exercise(theme, editor = true)
    }

    @Test fun hoverFollowsTheHitAreaDuringInterruptedAndReducedMotion() {
        for (theme in ThemeMode.entries) for (reduced in listOf(false, true)) runDesktopComposeUiTest(320, 200) {
            val motion = if (reduced) AuroraMotion(fast = Duration.ZERO) else AuroraMotion()
            var clicks = 0
            setContent {
                AuroraTheme(theme, motion = motion, spacing = AuroraSpacing(extraSmall = 7.dp),
                    palette = AuroraPalette.Monochrome) {
                    AuroraChatAttachment(file, onOpen = { clicks++ }, onRemove = {})
                }
            }
            val row = onNodeWithTag("file-doc")
            val target = onNodeWithTag("open-file-doc")
            val bounds = row.fetchSemanticsNode().boundsInRoot
            val action = target.fetchSemanticsNode().boundsInRoot
            assertEquals(bounds.left, action.left)
            assertEquals(action.right, onNodeWithTag("file-menu-doc").fetchSemanticsNode().boundsInRoot.left)
            mainClock.autoAdvance = false
            fun sample() = row.run {
                mainClock.advanceTimeByFrame()
                val map = captureToImage().toPixelMap()
                val fill = map[map.width / 2, map.height / 2]
                assertEquals(fill, map[0, map.height / 2])
                fill
            }
            val rest = sample()
            row.performMouseInput { moveTo(Offset(1f, center.y)) }
            val enter = List(15) { sample() }
            val hover = enter.last()
            assertNotEquals(rest, hover)
            assertEquals(!reduced, enter.any { it != rest && it != hover })
            row.performMouseInput { moveTo(Offset(1f, 100f)) }
            repeat(5) { sample() }
            row.performMouseInput { moveTo(Offset(1f, center.y)) }
            repeat(15) { sample() }
            assertEquals(hover, sample())
            row.performMouseInput { press(); release(); moveTo(Offset(1f, 100f)) }
            repeat(15) { sample() }
            assertEquals(rest, sample())
            assertEquals(1, clicks)
            mainClock.autoAdvance = true
        }
    }

    @Test fun browserTypography() {
        if (System.getenv("AURORA_ATTACHMENT_CAPTURE") == null) return
        for (theme in ThemeMode.entries) for (scale in 1..2) exercise(theme, false, scale, browser = true)
    }

    @Test fun browserScreenAtNativeResolution() {
        if (System.getenv("AURORA_ATTACHMENT_CAPTURE") == null) return
        for (theme in ThemeMode.entries) for (scale in 1..2) exercise(theme, false, scale, browser = true, screen = true)
    }

    private fun exercise(
        theme: ThemeMode, editor: Boolean, scale: Int = 2, browser: Boolean = false, screen: Boolean = false,
    ) =
        runDesktopComposeUiTest(width = 760 * scale, height = 520 * scale) {
            val pass = System.getenv("AURORA_ATTACHMENT_CAPTURE")
            val type = when {
                editor -> "editor"
                screen -> "screen"
                browser -> "web"
                else -> "native"
            }
            val mode = if (theme.isDark) "dark" else "light"
            val folder = File("build/visual-gate/ai-chat/attachment/$type-$scale/$mode")
            val state = AgentChatState("editor").also { it.attach(file) }
            var opens = 0
            setContent {
                CompositionLocalProvider(LocalDensity provides Density(scale.toFloat(), 1f)) {
                    AuroraTheme(theme) {
                        val typography = if (browser) screenType(theme.isDark, scale, screen) else Aurora.typography
                        CompositionLocalProvider(LocalAuroraTypography provides typography) {
                            val backdrop = if (screen) Aurora.colors.background else Aurora.colors.surfaceContainer
                            Box(Modifier.fillMaxSize().background(backdrop).padding(40.dp)) {
                                if (editor) AuroraPromptComposer(state, {}, Modifier.width(440.dp))
                                else if (state.draft.files.isNotEmpty()) {
                                    AuroraChatAttachment(file, onOpen = { opens++ },
                                        modifier = Modifier.width(440.dp), onRemove = { state.removeFile(it.id) })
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

            if (editor) {
                // The composer keeps removal in the file review dialog.
                val tile = onNodeWithTag("draft-file-doc")
                tile.assertHasClickAction().assertTextContains(file.name).assertTextContains("8 B")
                capture("open")
                val idle = tile.captureToImage().toPixelMap()
                tile.performMouseInput { moveTo(center) }
                capture("hover")
                val hover = tile.captureToImage().toPixelMap()
                val y = idle.height / 2
                assertNotEquals(idle[0, y], hover[0, y])
                assertEquals(hover[0, y], hover[hover.width - 1, y])
                tile.performMouseInput { click() }
                onNodeWithTag("file-name").assertIsDisplayed()
                onNodeWithText(S.ChatCancel.ru).performClick()
                tile.requestFocus().performKeyInput { pressKey(Key.Enter) }
                onNodeWithTag("remove-doc").assertIsDisplayed().performTouchInput { click() }
                capture("removed")
                tile.assertDoesNotExist()
                assertTrue(state.draft.files.isEmpty())
                return@runDesktopComposeUiTest
            }

            val card = onNodeWithTag("file-doc")
            val open = onNodeWithTag("open-file-doc")
            val menu = onNodeWithTag("file-menu-doc")
            val remove = onNodeWithTag("remove-doc")
            val panel = onNodeWithTag("chat-action-menu")
            fun away() = card.performMouseInput { moveTo(Offset(-24f, -24f)) }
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
            assertEquals(1, opens)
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
            open.performKeyInput { pressKey(Key.Enter) }
            assertEquals(2, opens)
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
            assertEquals(active[active.width / 2, mid], active[0, mid], "The file action must include the leading edge of the row")
            assertEquals(initial[active.width - 1, mid], active[active.width - 1, mid])
        }

    // Compose Web uses a different face and line heights. Match that theme only
    // for cross-renderer comparisons. The two interaction tests keep native defaults.
    @Composable
    private fun screenType(dark: Boolean, scale: Int, screen: Boolean): ru.aequicor.uikit.tokens.AuroraTypography {
        val grade = if (dark) 35 else if (scale == 2) 100 else 120
        val face = remember(grade) {
            FontFamily(listOf(400, 500).map { weight ->
                FileFont(File("../uikit/core/src/webMain/composeResources/font/aurora_screen.ttf"), FontWeight(weight),
                    variationSettings = FontVariation.Settings(FontVariation.weight(weight), FontVariation.grade(grade)))
            })
        }
        // CoreText adds a second grid fit with Slight. Compare the browser face
        // on the gallery backdrop using its unhinted outlines on Mac. Keep the
        // literal browser settings in browserTypography as a separate control.
        val coreText = System.getProperty("os.name").startsWith("Mac", ignoreCase = true)
        val hinting = if (screen && coreText) FontHinting.None else FontHinting.Slight
        val style = PlatformTextStyle(null, PlatformParagraphStyle(FontRasterizationSettings(
            smoothing = FontSmoothing.AntiAlias, hinting = hinting,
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
