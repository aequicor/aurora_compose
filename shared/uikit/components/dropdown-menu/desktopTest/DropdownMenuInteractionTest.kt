package ru.aequicor

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.asSkiaBitmap
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.test.DesktopComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.assertIsFocused
import androidx.compose.ui.test.assertIsNotFocused
import androidx.compose.ui.test.assertIsOff
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.click
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performKeyInput
import androidx.compose.ui.test.performMouseInput
import androidx.compose.ui.test.pressKey
import androidx.compose.ui.test.runDesktopComposeUiTest
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import org.jetbrains.skia.EncodedImageFormat
import org.jetbrains.skia.Image
import ru.aequicor.uikit.components.dropdown.AuroraDropdownMenu
import ru.aequicor.uikit.components.dropdown.AuroraDropdownMenuCheckboxItem
import ru.aequicor.uikit.components.dropdown.AuroraDropdownMenuContent
import ru.aequicor.uikit.components.dropdown.AuroraDropdownMenuItem
import ru.aequicor.uikit.components.dropdown.AuroraDropdownMenuLabel
import ru.aequicor.uikit.components.dropdown.AuroraDropdownMenuRadioGroup
import ru.aequicor.uikit.components.dropdown.AuroraDropdownMenuRadioItem
import ru.aequicor.uikit.components.dropdown.AuroraDropdownMenuSeparator
import ru.aequicor.uikit.components.dropdown.AuroraDropdownMenuSub
import ru.aequicor.uikit.components.dropdown.AuroraDropdownMenuSubContent
import ru.aequicor.uikit.components.dropdown.AuroraDropdownMenuSubTrigger
import ru.aequicor.uikit.components.dropdown.AuroraDropdownMenuTrigger
import ru.aequicor.uikit.theme.Aurora
import ru.aequicor.uikit.theme.AuroraTheme
import ru.aequicor.uikit.theme.ThemeMode
import java.io.File
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

@OptIn(ExperimentalTestApi::class)
class DropdownMenuInteractionTest {
    private val outputDir = File("build/visual-check").apply { mkdirs() }

    private fun save(image: androidx.compose.ui.graphics.ImageBitmap, name: String) {
        val data = Image.makeFromBitmap(image.asSkiaBitmap())
            .encodeToData(EncodedImageFormat.PNG) ?: error("encode failed")
        File(outputDir, name).writeBytes(data.bytes)
    }

    @Composable
    private fun TestMenu(
        onProfile: () -> Unit = {},
        onBilling: () -> Unit = {},
        onEmail: () -> Unit = {},
        onCopyLink: () -> Unit = {},
        onLogout: () -> Unit = {},
        reduceMotion: Boolean = false,
        controlledOpen: Boolean? = null,
        onOpenChange: (Boolean) -> Unit = {},
        statusBarInitial: Boolean = true,
        compactInitial: Boolean = false,
        panelInitial: String = "bottom",
    ) {
        var statusBar by remember { mutableStateOf(statusBarInitial) }
        var compact by remember { mutableStateOf(compactInitial) }
        var panel by remember { mutableStateOf(panelInitial) }
        AuroraDropdownMenu(
            open = controlledOpen,
            onOpenChange = onOpenChange,
            reduceMotion = reduceMotion,
        ) {
            AuroraDropdownMenuTrigger(text = "Options")
            AuroraDropdownMenuContent(modifier = Modifier.width(224.dp)) {
                AuroraDropdownMenuLabel(text = "My account")
                AuroraDropdownMenuItem(text = "Profile", onClick = onProfile)
                AuroraDropdownMenuItem(text = "Billing", onClick = onBilling)
                AuroraDropdownMenuSub {
                    AuroraDropdownMenuSubTrigger(text = "Share")
                    AuroraDropdownMenuSubContent(modifier = Modifier.width(176.dp)) {
                        AuroraDropdownMenuItem(text = "Email", onClick = onEmail)
                        AuroraDropdownMenuItem(text = "Copy link", onClick = onCopyLink)
                        AuroraDropdownMenuItem(text = "Message", onClick = onLogout)
                    }
                }
                AuroraDropdownMenuSeparator()
                AuroraDropdownMenuLabel(text = "View")
                AuroraDropdownMenuCheckboxItem(
                    text = "Status bar",
                    checked = statusBar,
                    onCheckedChange = { statusBar = it },
                )
                AuroraDropdownMenuCheckboxItem(
                    text = "Compact rows",
                    checked = compact,
                    onCheckedChange = { compact = it },
                )
                AuroraDropdownMenuSeparator()
                AuroraDropdownMenuRadioGroup(
                    value = panel,
                    onValueChange = { panel = it },
                ) {
                    AuroraDropdownMenuRadioItem(text = "Bottom", value = "bottom")
                    AuroraDropdownMenuRadioItem(text = "Right", value = "right")
                    AuroraDropdownMenuRadioItem(text = "Hidden", value = "hidden", disabled = true)
                }
                AuroraDropdownMenuSeparator()
                AuroraDropdownMenuItem(text = "Log out", onClick = onLogout)
            }
        }
    }

    private fun DesktopComposeUiTest.setTestContent(theme: ThemeMode = ThemeMode.AuroraDark, content: @Composable () -> Unit) {
        setContent {
            AuroraTheme(theme) {
                Box(
                    Modifier
                        .fillMaxSize()
                        .background(Aurora.colors.background)
                        .testTag("screen"),
                    contentAlignment = Alignment.TopCenter,
                ) {
                    content()
                }
            }
        }
        waitForIdle()
    }

    private fun DesktopComposeUiTest.moveMouse(
        anchor: SemanticsNodeInteraction,
        anchorBounds: Rect,
        x: Float,
        y: Float,
    ) {
        anchor.performMouseInput {
            moveTo(Offset(x - anchorBounds.left, y - anchorBounds.top))
        }
    }

    private fun DesktopComposeUiTest.clickMouse(
        anchor: SemanticsNodeInteraction,
        anchorBounds: Rect,
        x: Float,
        y: Float,
    ) {
        anchor.performMouseInput {
            click(Offset(x - anchorBounds.left, y - anchorBounds.top))
        }
    }

    @Test
    fun keyboardNavigationAndSubmenu() = runDesktopComposeUiTest(width = 1000, height = 800) {
        var profileClicks = 0
        var emailClicks = 0
        setTestContent {
            TestMenu(
                onProfile = { profileClicks++ },
                onEmail = { emailClicks++ },
            )
        }
        // Focus trigger with the keyboard and open with ArrowDown: first row gets focus.
        onNodeWithText("Options").performMouseInput { moveTo(center) }
        save(captureToImage(), "int-00-trigger-hover.png")
        onNodeWithText("Options").performKeyInput { pressKey(Key.Tab) }
        waitForIdle()
        onNodeWithText("Options").assertIsFocused()
        save(captureToImage(), "int-00b-trigger-focus-ring.png")
        onNodeWithText("Options").performKeyInput { pressKey(Key.Enter) }
        waitForIdle()
        onNodeWithText("Profile").assertIsFocused()
        save(captureToImage(), "int-01-keyboard-open-first.png")

        onNodeWithText("Profile").performKeyInput { pressKey(Key.DirectionDown) }
        waitForIdle()
        onNodeWithText("Billing").assertIsFocused()

        onNodeWithText("Billing").performKeyInput { pressKey(Key.DirectionUp) }
        waitForIdle()
        onNodeWithText("Profile").assertIsFocused()

        onNodeWithText("Profile").performKeyInput { pressKey(Key.MoveEnd) }
        waitForIdle()
        onNodeWithText("Log out").assertIsFocused()

        onNodeWithText("Log out").performKeyInput { pressKey(Key.DirectionUp) }
        waitForIdle()
        onNodeWithText("Right").assertIsFocused() // skips disabled "Hidden"

        // Typeahead to Share: "s" jumps to a row starting with S, "sh" narrows to Share.
        onNodeWithText("Right").performKeyInput { pressKey(Key.S) }
        waitForIdle()
        onNodeWithText("Share").assertIsFocused()
        onNodeWithText("Share").performKeyInput { pressKey(Key.DirectionRight) }
        waitForIdle()
        onNodeWithText("Email").assertIsFocused()
        save(captureToImage(), "int-02-submenu-keyboard.png")

        onNodeWithText("Email").performKeyInput { pressKey(Key.DirectionDown) }
        waitForIdle()
        onNodeWithText("Copy link").assertIsFocused()

        onNodeWithText("Copy link").performKeyInput { pressKey(Key.DirectionLeft) }
        waitForIdle()
        onNodeWithText("Share").assertIsFocused()
        assertTrue(onAllNodesWithText("Email").fetchSemanticsNodes().isEmpty(), "submenu should close on ArrowLeft")
        save(captureToImage(), "int-03-submenu-closed.png")

        // Enter on Share opens the submenu and focuses its first row.
        onNodeWithText("Share").performKeyInput { pressKey(Key.Enter) }
        waitForIdle()
        onNodeWithText("Email").assertIsFocused()
        onNodeWithText("Email").performKeyInput { pressKey(Key.Enter) }
        waitForIdle()
        assertEquals(1, emailClicks)
        assertTrue(onAllNodesWithText("Profile").fetchSemanticsNodes().isEmpty(), "menu should close after select")
        onNodeWithText("Options").assertIsFocused()

        // Reopen with keyboard and Escape closes instantly, restoring focus to the trigger.
        onNodeWithText("Options").performKeyInput { pressKey(Key.Enter) }
        waitForIdle()
        onNodeWithText("Profile").assertIsFocused()
        onNodeWithText("Profile").performKeyInput { pressKey(Key.Escape) }
        waitForIdle()
        assertTrue(onAllNodesWithText("Profile").fetchSemanticsNodes().isEmpty(), "Escape closes menu")
        onNodeWithText("Options").assertIsFocused()

        // Space toggles a checkbox, staying open, and Tab closes.
        onNodeWithText("Options").performKeyInput { pressKey(Key.DirectionDown) }
        waitForIdle()
        // Navigate via typeahead to Status bar.
        onNodeWithText("Profile").performKeyInput { pressKey(Key.S) }
        waitForIdle()
        onNodeWithText("Share").assertIsFocused()
        onNodeWithText("Share").performKeyInput { pressKey(Key.DirectionDown) }
        waitForIdle()
        onNodeWithText("Status bar").assertIsFocused()
        onNodeWithText("Status bar").assertIsOn()
        onNodeWithText("Status bar").performKeyInput { pressKey(Key.Spacebar) }
        waitForIdle()
        onNodeWithText("Status bar").assertIsOff()
        onNodeWithText("Status bar").assertIsFocused()
        onNodeWithText("Status bar").performKeyInput { pressKey(Key.Tab) }
        waitForIdle()
        assertTrue(onAllNodesWithText("Status bar").fetchSemanticsNodes().isEmpty(), "Tab closes menu")
        onNodeWithText("Options").assertIsFocused()
        assertEquals(0, profileClicks)
    }

    @Test
    fun pointerOpenHoverAndSelection() = runDesktopComposeUiTest(width = 1000, height = 800) {
        var billingClicks = 0
        setTestContent {
            TestMenu(onBilling = { billingClicks++ })
        }
        val anchor = onNodeWithText("Options")
        val anchorBounds = anchor.fetchSemanticsNode().boundsInRoot
        clickMouse(anchor, anchorBounds, anchorBounds.center.x, anchorBounds.center.y)
        waitForIdle()
        onNodeWithText("Profile").assertExists()
        save(captureToImage(), "int-10-pointer-open.png")

        val billingBounds = onNodeWithText("Billing").fetchSemanticsNode().boundsInRoot
        moveMouse(anchor, anchorBounds, billingBounds.center.x, billingBounds.center.y)
        waitForIdle()
        onNodeWithText("Billing").assertIsFocused()
        save(captureToImage(), "int-11-hover-billing.png")

        val settingsBounds = onNodeWithText("Share").fetchSemanticsNode().boundsInRoot
        // Mid-glide frame after moving to Share.
        mainClock.autoAdvance = false
        moveMouse(anchor, anchorBounds, settingsBounds.center.x, settingsBounds.center.y)
        mainClock.advanceTimeByFrame()
        mainClock.advanceTimeBy(24)
        save(captureToImage(), "int-12-glide-mid.png")
        mainClock.autoAdvance = true
        waitForIdle()
        save(captureToImage(), "int-13-glide-end.png")

        clickMouse(anchor, anchorBounds, billingBounds.center.x, billingBounds.center.y)
        waitForIdle()
        assertEquals(1, billingClicks)
        assertTrue(onAllNodesWithText("Status bar").fetchSemanticsNodes().isEmpty(), "pointer select closes menu")
        onNodeWithText("Options").assertIsFocused()
    }

    @Test
    fun checkboxRadioTriggerToggleAndOutsideClose() = runDesktopComposeUiTest(width = 1000, height = 800) {
        setTestContent {
            TestMenu()
        }
        val anchor = onNodeWithText("Options")
        val anchorBounds = anchor.fetchSemanticsNode().boundsInRoot
        val screen = onNodeWithTag("screen")
        val screenBounds = screen.fetchSemanticsNode().boundsInRoot

        clickMouse(anchor, anchorBounds, anchorBounds.center.x, anchorBounds.center.y)
        waitForIdle()
        onNodeWithText("Status bar").assertIsOn()

        val statusBarBounds = onNodeWithText("Status bar").fetchSemanticsNode().boundsInRoot
        clickMouse(anchor, anchorBounds, statusBarBounds.center.x, statusBarBounds.center.y)
        waitForIdle()
        onNodeWithText("Status bar").assertIsOff()
        onNodeWithText("Status bar").assertIsFocused()
        onNodeWithText("Profile").assertExists() // stays open

        val compactBounds = onNodeWithText("Compact rows").fetchSemanticsNode().boundsInRoot
        clickMouse(anchor, anchorBounds, compactBounds.center.x, compactBounds.center.y)
        waitForIdle()
        onNodeWithText("Compact rows").assertIsOn()
        onNodeWithText("Profile").assertExists()

        val rightBounds = onNodeWithText("Right").fetchSemanticsNode().boundsInRoot
        clickMouse(anchor, anchorBounds, rightBounds.center.x, rightBounds.center.y)
        waitForIdle()
        onNodeWithText("Right").assertIsSelected()
        onNodeWithText("Bottom").assertExists()
        save(captureToImage(), "int-20-checkbox-radio.png")

        // Disabled radio row blocks selection; menu stays open.
        val hiddenBounds = onNodeWithText("Hidden").fetchSemanticsNode().boundsInRoot
        clickMouse(anchor, anchorBounds, hiddenBounds.center.x, hiddenBounds.center.y)
        waitForIdle()
        onNodeWithText("Right").assertIsSelected()
        onNodeWithText("Right").assertExists()

        // Clicking the trigger while open closes the menu and does not reopen it.
        clickMouse(anchor, anchorBounds, anchorBounds.center.x, anchorBounds.center.y)
        waitForIdle()
        assertTrue(onAllNodesWithText("Status bar").fetchSemanticsNodes().isEmpty(), "trigger click closes")

        // Reopen and dismiss by clicking outside.
        clickMouse(anchor, anchorBounds, anchorBounds.center.x, anchorBounds.center.y)
        waitForIdle()
        onNodeWithText("Status bar").assertExists()
        clickMouse(screen, screenBounds, 30f, 30f)
        waitForIdle()
        assertTrue(onAllNodesWithText("Status bar").fetchSemanticsNodes().isEmpty(), "outside click closes")
    }
}
