@file:OptIn(androidx.compose.ui.test.ExperimentalTestApi::class)

package ru.aequicor

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asSkiaBitmap
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.platform.WindowInfo
import androidx.compose.ui.test.*
import androidx.compose.ui.test.v2.runDesktopComposeUiTest
import androidx.compose.ui.unit.dp
import org.jetbrains.skia.Image
import ru.aequicor.uikit.components.AuroraButton
import ru.aequicor.uikit.components.AuroraText
import ru.aequicor.uikit.components.AuroraTooltip
import ru.aequicor.uikit.gallery.*
import ru.aequicor.uikit.theme.*
import ru.aequicor.uikit.tokens.*
import java.io.File
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.milliseconds

class AuroraTooltipTest {
    @Test
    fun delayedHostLabelKeepsFocusAndClosesAfterEscapeOrWindowDeactivation() =
        runDesktopComposeUiTest(width = 340, height = 260) {
            var activeWindow by mutableStateOf(true)
            var enabled by mutableStateOf(true)
            setContent {
                val parent = LocalWindowInfo.current
                val window = remember(parent) {
                    object : WindowInfo by parent {
                        override val isWindowFocused: Boolean get() = activeWindow
                    }
                }
                CompositionLocalProvider(LocalWindowInfo provides window) {
                    AuroraTheme(ThemeMode.AuroraLight) {
                        Column {
                            AuroraButton("Before", {})
                            AuroraTooltip("Open settings", enabled, label = { AuroraText(it) }) {
                                AuroraButton("Trigger", {})
                            }
                            AuroraButton("After", {})
                        }
                    }
                }
            }
            val anchor = onNodeWithText("Trigger")
            val label = onNodeWithText("Open settings")
            onNodeWithText("Before").requestFocus().performKeyInput { pressKey(Key.Tab) }
            anchor.assertIsFocused()
            mainClock.advanceTimeBy(300)
            label.assertDoesNotExist()
            mainClock.advanceTimeBy(380)
            label.assertIsDisplayed()
            anchor.performKeyInput { pressKey(Key.Escape) }
            mainClock.advanceTimeBy(700)
            label.assertDoesNotExist()
            anchor.assertIsFocused().performKeyInput { pressKey(Key.Tab) }
            onNodeWithText("After").assertIsFocused()
            anchor.performMouseInput { moveTo(center) }
            mainClock.advanceTimeBy(700)
            label.assertIsDisplayed()
            val start = anchor.fetchSemanticsNode().boundsInWindow
            val target = label.fetchSemanticsNode().boundsInWindow
            anchor.performMouseInput { moveTo(target.center - start.topLeft) }
            mainClock.advanceTimeBy(360)
            label.assertIsDisplayed()
            runOnIdle { activeWindow = false }
            label.assertDoesNotExist()
            runOnIdle {
                enabled = false
                activeWindow = true
            }
            anchor.performMouseInput { moveTo(center) }
            mainClock.advanceTimeBy(700)
            label.assertDoesNotExist()
        }

    private fun DesktopComposeUiTest.save(name: String) {
        val image = Image.makeFromBitmap(captureToImage().asSkiaBitmap())
        File("build/visual-check/tooltip").apply { mkdirs() }.resolve("$name.png")
            .writeBytes(image.encodeToData()!!.bytes)
    }

    private fun DesktopComposeUiTest.checkSwatch(fill: Color, surface: Color) {
        val bounds = onNodeWithTag("token-swatch").fetchSemanticsNode().boundsInWindow
        val pixels = captureToImage().toPixelMap()
        assertEquals(fill, pixels[bounds.center.x.toInt(), bounds.center.y.toInt()])
        assertEquals(surface, pixels[bounds.left.toInt(), bounds.top.toInt()])
    }

    @Test
    fun hoverAndKeyboardLeaveTheAnchorInControl() = runDesktopComposeUiTest(width = 320, height = 240) {
        var clicks = 0
        setContent {
            AuroraTheme(ThemeMode.AuroraDark) {
                Column(Modifier.fillMaxSize().background(Aurora.colors.background),
                    horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
                    AuroraButton("Before", {})
                    AuroraTooltip("Hint") { AuroraButton("Target", { clicks++ }) }
                    AuroraButton("After", {})
                }
            }
        }
        val anchor = onNodeWithText("Target")
        val hint = onNodeWithText("Hint")
        hint.assertDoesNotExist()
        anchor.performMouseInput { moveTo(center) }
        hint.assertIsDisplayed()
        save("above-hover")
        anchor.performMouseInput { moveTo(Offset(center.x, -12f)) }
        hint.assertDoesNotExist()
        save("above-exit")
        anchor.performMouseInput { moveTo(center) }
        hint.assertIsDisplayed()
        anchor.performMouseInput { press() }
        assertEquals(0, clicks)
        anchor.performMouseInput { release(); moveTo(Offset(-40f, center.y)) }
        assertEquals(1, clicks)
        hint.assertDoesNotExist()
        onNodeWithText("Before").requestFocus().performKeyInput { pressKey(Key.Tab) }
        anchor.assertIsFocused()
        hint.assertIsDisplayed()
        anchor.performKeyInput { pressKey(Key.Escape) }
        hint.assertDoesNotExist()
        anchor.assertIsFocused().performKeyInput { pressKey(Key.Tab) }
        onNodeWithText("After").assertIsFocused().performKeyInput { withKeyDown(Key.ShiftLeft) { pressKey(Key.Tab) } }
        anchor.assertIsFocused()
        hint.assertIsDisplayed()
        anchor.performTouchInput { click() }
        assertEquals(2, clicks)
    }

    @Test
    fun edgePlacementAndPointerTravelBetweenHints() = runDesktopComposeUiTest(width = 320, height = 200) {
        var theme by mutableStateOf(ThemeMode.AuroraLight)
        var width by mutableIntStateOf(320)
        var outside = false
        setContent {
            AuroraTheme(theme) {
                Box(Modifier.width(width.dp).fillMaxHeight().background(Aurora.colors.background)) {
                    Row(Modifier.align(Alignment.TopEnd)) {
                        AuroraTooltip("First") { AuroraButton("A", {}) }
                        AuroraTooltip("Second hint") { AuroraButton("B", {}) }
                    }
                    AuroraButton("Outside", { outside = true }, Modifier.align(Alignment.BottomStart))
                }
            }
        }
        val anchor = onNodeWithText("B")
        anchor.performMouseInput { moveTo(center) }
        val hint = onNodeWithText("Second hint")
        val bounds = anchor.fetchSemanticsNode().boundsInWindow
        val label = hint.fetchSemanticsNode().boundsInWindow
        assertTrue(label.top >= bounds.bottom && label.right < 320)
        save("below-hover")
        anchor.performMouseInput { moveTo(Offset(center.x, height + 1f)) }
        hint.assertDoesNotExist()
        save("below-exit")
        anchor.performMouseInput { moveTo(center) }
        hint.assertIsDisplayed()
        anchor.performMouseInput { moveTo(label.center - bounds.topLeft) }
        hint.assertDoesNotExist()
        anchor.performMouseInput { moveTo(center) }
        onNodeWithText("A").performMouseInput { moveTo(center) }
        hint.assertDoesNotExist()
        onNodeWithText("First").assertIsDisplayed()
        runOnUiThread { theme = ThemeMode.AuroraDark; width = 240 }
        onNodeWithText("B").performMouseInput { moveTo(center) }
        hint.assertIsDisplayed()
        save("edge")
        onNodeWithText("Outside").performMouseInput { click() }
        onNode(isPopup()).assertDoesNotExist()
        assertTrue(outside)
    }

    @Test
    fun tokenClickNavigatesInTheGallery() = runDesktopComposeUiTest(width = 1280, height = 840) {
        setContent { TestGallery() }
        onNodeWithTag("catalog-search").performTextInput("tooltip")
        onAllNodesWithText("Tooltip").onFirst().performClick()
        onNodeWithTag("catalog-search").performTextClearance()
        val swatch = onNodeWithText("colors.primary")
        swatch.performMouseInput { moveTo(center) }
        onNode(hasText("#176244") and hasAnyAncestor(isPopup())).assertIsDisplayed()
        checkSwatch(auroraLightColors().primary, auroraLightColors().textPrimary)
        save("light-hover")
        swatch.performMouseInput { click() }
        onNodeWithTag("token-colors.primary").assertIsDisplayed().assertIsFocused()
        onNodeWithTag("toolbar-title").assertTextEquals(AuroraStrings.Colors.en)
        onNode(isPopup()).assertDoesNotExist()
        save("light-target")
    }

    @Test
    fun eachTokenOpensTheExactSampleInACompactViewport() = runDesktopComposeUiTest(width = 320, height = 490) {
        val pages = GalleryCatalog.components.filter { it.page.spec != null }
        var page by mutableStateOf(GalleryCatalog.requireById("button"))
        var target by mutableStateOf<Token?>(null)
        setContent {
            AuroraTheme(
                ThemeMode.AuroraDark,
                shapes = AuroraShapes(small = RoundedCornerShape(11.dp)),
                spacing = AuroraSpacing(small = 9.5.dp, large = 19.dp),
                focus = AuroraFocus(ringWidth = 3.dp),
                motion = AuroraMotion(fast = 172.milliseconds),
            ) {
                Box(Modifier.fillMaxSize().background(Aurora.colors.background)) {
                    key(page.id) {
                        WorkbenchScreen(page, { page = GalleryCatalog.requireById(it) },
                            compact = true, targetToken = target,
                            onOpenToken = { token ->
                                target = token
                                page = GalleryCatalog.requireById(token.pageId)
                            })
                    }
                }
            }
        }
        val expected = mapOf(
            Token.Primary to "#94DAB4", Token.Fast to "172ms", Token.Small to "11 dp", Token.Pill to "50%",
            Token.Padding to "19 dp", Token.Gap to "9.5 dp", Token.FocusRing to "3 dp", Token.Body to "15 / 22 sp",
        )
        for (token in Token.entries) {
            runOnUiThread {
                target = null
                // The menu case checks its tooltip against the surface swatch above it.
                // Other components can use this motion token without listing that swatch.
                page = if (token == Token.Menu) GalleryCatalog.requireById("dropdown-menu")
                    else pages.first { token in it.page.spec!!.tokens }
            }
            val link = onNodeWithText(token.path).performScrollTo()
            link.performMouseInput { moveTo(center) }
            onNode(isPopup()).assertIsDisplayed()
            expected[token]?.let { onNode(hasText(it) and hasAnyAncestor(isPopup())).assertIsDisplayed() }
            if (token == Token.Primary) checkSwatch(auroraDarkColors().primary, auroraDarkColors().textPrimary)
            if (token in listOf(Token.Error, Token.Body, Token.Spring, Token.Pill, Token.Padding)) {
                save("hover-${token.name}")
            }
            if (token == Token.Menu) {
                val popup = onNode(hasText("200 ms", substring = true) and hasAnyAncestor(isPopup())).fetchSemanticsNode().boundsInWindow
                val first = onNodeWithText(Token.Surface.path).fetchSemanticsNode().boundsInWindow
                assertTrue(popup.bottom <= first.top, "Tooltip covers the previous row: $popup / $first")
                save("compact-hover")
            }
            when (token) {
                Token.Body -> link.performTouchInput { click() }
                Token.Fast -> link.requestFocus().performKeyInput { pressKey(Key.Enter) }
                else -> link.performMouseInput { click() }
            }
            assertEquals(token, target)
            onNodeWithTag("token-${token.path}").assertIsFocused().assertIsDisplayed()
            if (token in listOf(Token.Error, Token.Menu, Token.Large, Token.Caption)) save("compact-${token.name}")
        }
    }
}
