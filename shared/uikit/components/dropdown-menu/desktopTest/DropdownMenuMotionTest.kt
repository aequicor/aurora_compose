package ru.aequicor

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.asSkiaBitmap
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.state.ToggleableState
import androidx.compose.ui.test.DesktopComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertIsFocused
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertIsNotFocused
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.click
import androidx.compose.ui.test.isPopup
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performKeyInput
import androidx.compose.ui.test.performMouseInput
import androidx.compose.ui.test.pressKey
import androidx.compose.ui.test.runDesktopComposeUiTest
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
class DropdownMenuMotionTest {
    private val outputDir = File("build/visual-check").apply { mkdirs() }

    private fun save(image: androidx.compose.ui.graphics.ImageBitmap, name: String) {
        val data = Image.makeFromBitmap(image.asSkiaBitmap())
            .encodeToData(EncodedImageFormat.PNG) ?: error("encode failed")
        File(outputDir, name).writeBytes(data.bytes)
    }

    private fun DesktopComposeUiTest.setScreen(content: @Composable () -> Unit) {
        setContent {
            AuroraTheme(ThemeMode.AuroraDark) {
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

    @Composable
    private fun Menu(
        reduceMotion: Boolean = false,
        onProfile: () -> Unit = {},
        onBilling: () -> Unit = {},
        onCopyLink: () -> Unit = {},
    ) {
        var checked by remember { mutableStateOf(true) }
        var panel by remember { mutableStateOf("bottom") }
        AuroraDropdownMenu(reduceMotion = reduceMotion) {
            AuroraDropdownMenuTrigger(text = "Options")
            AuroraDropdownMenuContent(modifier = Modifier.width(224.dp)) {
                AuroraDropdownMenuLabel(text = "My account")
                AuroraDropdownMenuItem(text = "Profile", onClick = onProfile)
                AuroraDropdownMenuItem(text = "Billing", onClick = onBilling)
                AuroraDropdownMenuSub {
                    AuroraDropdownMenuSubTrigger(text = "Share")
                    AuroraDropdownMenuSubContent(modifier = Modifier.width(176.dp)) {
                        AuroraDropdownMenuItem(text = "Email", onClick = {})
                        AuroraDropdownMenuItem(text = "Copy link", onClick = onCopyLink)
                    }
                }
                AuroraDropdownMenuCheckboxItem(
                    text = "Status bar",
                    checked = checked,
                    onCheckedChange = { checked = it },
                )
                AuroraDropdownMenuRadioGroup(value = panel, onValueChange = { panel = it }) {
                    AuroraDropdownMenuRadioItem(text = "Bottom", value = "bottom")
                    AuroraDropdownMenuRadioItem(text = "Right", value = "right")
                    AuroraDropdownMenuRadioItem(text = "Hidden", value = "hidden", disabled = true)
                }
            }
        }
    }

    @Test
    fun animatedCloseCanBeInterruptedByReopen() = runDesktopComposeUiTest(width = 1000, height = 800) {
        var billingClicks = 0
        setScreen { Menu(onBilling = { billingClicks++ }) }
        val anchor = onNodeWithText("Options")
        val anchorBounds = anchor.fetchSemanticsNode().boundsInRoot
        clickMouse(anchor, anchorBounds, anchorBounds.center.x, anchorBounds.center.y)
        waitForIdle()
        onNodeWithText("Billing").assertExists()

        val billingCenter = onNodeWithText("Billing").fetchSemanticsNode().boundsInRoot.center
        mainClock.autoAdvance = false
        clickMouse(anchor, anchorBounds, billingCenter.x, billingCenter.y)
        mainClock.advanceTimeByFrame()
        mainClock.advanceTimeBy(40)
        assertEquals(1, billingClicks)
        assertTrue(
            onAllNodesWithText("Status bar").fetchSemanticsNodes().isNotEmpty(),
            "exiting panel stays mounted while its exit animation plays",
        )
        save(captureToImage(), "mot-01-closing-mid.png")

        // Reopen from the trigger while the exit animation is still running.
        clickMouse(anchor, anchorBounds, anchorBounds.center.x, anchorBounds.center.y)
        mainClock.advanceTimeByFrame()
        mainClock.advanceTimeBy(48)
        assertTrue(
            onAllNodesWithText("Status bar").fetchSemanticsNodes().isNotEmpty(),
            "reopened panel remains mounted during the reversed animation",
        )
        save(captureToImage(), "mot-02-reopen-mid.png")
        mainClock.autoAdvance = true
        waitForIdle()
        onNodeWithText("Status bar").assertExists()
        onNodeWithText("Billing").assertExists()
        save(captureToImage(), "mot-03-reopen-end.png")
    }

    @Test
    fun instantKeyboardCloseAndAnimatedPointerClose() = runDesktopComposeUiTest(width = 1000, height = 800) {
        setScreen { Menu() }
        val anchor = onNodeWithText("Options")
        val anchorBounds = anchor.fetchSemanticsNode().boundsInRoot
        // Keyboard open: instant, first row focused, no focus ring left on the trigger.
        onNodeWithText("Options").performKeyInput { pressKey(Key.Tab) }
        waitForIdle()
        onNodeWithText("Options").assertIsFocused()
        onNodeWithText("Options").performKeyInput { pressKey(Key.Enter) }
        waitForIdle()
        onNodeWithText("Profile").assertIsFocused()
        onNodeWithText("Options")
            .assert(SemanticsMatcher.expectValue(SemanticsProperties.StateDescription, "Развёрнуто"))
        onAllNodes(isPopup()).fetchSemanticsNodes().let { assertTrue(it.isNotEmpty(), "menu is exposed as a popup layer") }
        save(captureToImage(), "mot-10-keyboard-open-instant.png")

        mainClock.autoAdvance = false
        onNodeWithText("Profile").performKeyInput { pressKey(Key.Escape) }
        mainClock.advanceTimeByFrame()
        mainClock.advanceTimeByFrame()
        mainClock.advanceTimeBy(16)
        assertTrue(
            onAllNodesWithText("Profile").fetchSemanticsNodes().isEmpty(),
            "Escape removes the menu without playing the exit animation",
        )
        mainClock.autoAdvance = true
        waitForIdle()
        onNodeWithText("Options").assertIsFocused()
        onNodeWithText("Options")
            .assert(SemanticsMatcher.expectValue(SemanticsProperties.StateDescription, "Свёрнуто"))
        save(captureToImage(), "mot-11-closed-focus-restored.png")

        // Pointer selection animates out over ~120 ms.
        clickMouse(anchor, anchorBounds, anchorBounds.center.x, anchorBounds.center.y)
        waitForIdle()
        val profileCenter = onNodeWithText("Profile").fetchSemanticsNode().boundsInRoot.center
        mainClock.autoAdvance = false
        clickMouse(anchor, anchorBounds, profileCenter.x, profileCenter.y)
        mainClock.advanceTimeByFrame()
        mainClock.advanceTimeBy(40)
        assertTrue(
            onAllNodesWithText("Billing").fetchSemanticsNodes().isNotEmpty(),
            "pointer selection still animates out",
        )
        save(captureToImage(), "mot-12-pointer-closing-mid.png")
        mainClock.advanceTimeBy(300)
        mainClock.autoAdvance = true
        waitForIdle()
        assertTrue(
            onAllNodesWithText("Billing").fetchSemanticsNodes().isEmpty(),
            "pointer selection closes after the exit animation",
        )
    }

    @Test
    fun reducedMotionFadesOnly() = runDesktopComposeUiTest(width = 1000, height = 800) {
        setScreen { Menu(reduceMotion = true) }
        val anchor = onNodeWithText("Options")
        val anchorBounds = anchor.fetchSemanticsNode().boundsInRoot
        mainClock.autoAdvance = false
        clickMouse(anchor, anchorBounds, anchorBounds.center.x, anchorBounds.center.y)
        mainClock.advanceTimeByFrame()
        mainClock.advanceTimeBy(40)
        save(captureToImage(), "mot-20-reduced-opening-40ms.png")
        mainClock.advanceTimeBy(80)
        save(captureToImage(), "mot-21-reduced-opening-120ms.png")
        mainClock.advanceTimeBy(200)
        mainClock.autoAdvance = true
        waitForIdle()
        onNodeWithText("Profile").assertExists()
        save(captureToImage(), "mot-22-reduced-open.png")

        // Reduced motion highlight jumps instead of gliding.
        val profileBounds = onNodeWithText("Profile").fetchSemanticsNode().boundsInRoot
        val billingBounds = onNodeWithText("Billing").fetchSemanticsNode().boundsInRoot
        mainClock.autoAdvance = false
        moveMouse(anchor, anchorBounds, profileBounds.center.x, profileBounds.center.y)
        mainClock.advanceTimeByFrame()
        mainClock.advanceTimeByFrame()
        moveMouse(anchor, anchorBounds, billingBounds.center.x, billingBounds.center.y)
        mainClock.advanceTimeByFrame()
        mainClock.advanceTimeBy(16)
        save(captureToImage(), "mot-23-reduced-hover-jump.png")
        mainClock.autoAdvance = true
        waitForIdle()
        onNodeWithText("Billing").assertIsFocused()
    }

    @Test
    fun submenuClickFocusesFirstRowAndSelects() = runDesktopComposeUiTest(width = 1000, height = 800) {
        var copyLinkClicks = 0
        setScreen { Menu(onCopyLink = { copyLinkClicks++ }) }
        val anchor = onNodeWithText("Options")
        val anchorBounds = anchor.fetchSemanticsNode().boundsInRoot
        clickMouse(anchor, anchorBounds, anchorBounds.center.x, anchorBounds.center.y)
        waitForIdle()
        val shareCenter = onNodeWithText("Share").fetchSemanticsNode().boundsInRoot.center
        clickMouse(anchor, anchorBounds, shareCenter.x, shareCenter.y)
        waitForIdle()
        onNodeWithText("Email").assertExists()
        onNodeWithText("Email").assertIsFocused()
        save(captureToImage(), "mot-30-submenu-click-open.png")

        val copyCenter = onNodeWithText("Copy link").fetchSemanticsNode().boundsInRoot.center
        clickMouse(anchor, anchorBounds, copyCenter.x, copyCenter.y)
        waitForIdle()
        assertEquals(1, copyLinkClicks)
        assertTrue(
            onAllNodesWithText("Email").fetchSemanticsNodes().isEmpty(),
            "selecting a submenu row closes the whole menu",
        )
        onNodeWithText("Options").assertIsFocused()
    }

    @Test
    fun passThroughOutsidePressAndMultipleMenus() = runDesktopComposeUiTest(width = 1000, height = 800) {
        var backgroundClicks = 0
        var firstClicks = 0
        var secondClicks = 0
        setContent {
            AuroraTheme(ThemeMode.AuroraDark) {
                Box(
                    Modifier
                        .fillMaxSize()
                        .background(Aurora.colors.background)
                        .testTag("screen"),
                ) {
                    Box(
                        Modifier
                            .align(Alignment.CenterStart)
                            .padding(start = 40.dp)
                            .size(90.dp)
                            .background(Aurora.colors.primaryContainer)
                            .testTag("background-target")
                            .clickable { backgroundClicks++ },
                    )
                    Row(
                        Modifier.align(Alignment.TopCenter).padding(top = 24.dp),
                        horizontalArrangement = Arrangement.spacedBy(16.dp),
                    ) {
                        AuroraDropdownMenu {
                            AuroraDropdownMenuTrigger(text = "First")
                            AuroraDropdownMenuContent(modifier = Modifier.width(200.dp)) {
                                AuroraDropdownMenuItem(text = "Alpha", onClick = { firstClicks++ })
                            }
                        }
                        AuroraDropdownMenu {
                            AuroraDropdownMenuTrigger(text = "Second")
                            AuroraDropdownMenuContent(modifier = Modifier.width(200.dp)) {
                                AuroraDropdownMenuItem(text = "Beta", onClick = { secondClicks++ })
                            }
                        }
                    }
                }
            }
        }
        waitForIdle()
        val screen = onNodeWithTag("screen")
        val screenBounds = screen.fetchSemanticsNode().boundsInRoot
        val firstAnchor = onNodeWithText("First")
        val firstBounds = firstAnchor.fetchSemanticsNode().boundsInRoot
        val secondAnchor = onNodeWithText("Second")
        val secondBounds = secondAnchor.fetchSemanticsNode().boundsInRoot

        // First menu opens; clicking the second trigger switches menus in one press.
        clickMouse(firstAnchor, firstBounds, firstBounds.center.x, firstBounds.center.y)
        waitForIdle()
        onNodeWithText("Alpha").assertExists()
        clickMouse(secondAnchor, secondBounds, secondBounds.center.x, secondBounds.center.y)
        waitForIdle()
        assertTrue(onAllNodesWithText("Alpha").fetchSemanticsNodes().isEmpty(), "first menu closes")
        onNodeWithText("Beta").assertExists()
        save(captureToImage(), "mot-40-second-menu-open.png")

        // Clicking the background control closes the menu and activates that control.
        val backgroundCenter = onNodeWithTag("background-target").fetchSemanticsNode().boundsInRoot.center
        clickMouse(screen, screenBounds, backgroundCenter.x, backgroundCenter.y)
        waitForIdle()
        assertTrue(onAllNodesWithText("Beta").fetchSemanticsNodes().isEmpty(), "outside press closes menu")
        assertEquals(1, backgroundClicks, "outside press passes through to the control underneath")

        // Each instance still opens and selects independently.
        clickMouse(firstAnchor, firstBounds, firstBounds.center.x, firstBounds.center.y)
        waitForIdle()
        val alphaCenter = onNodeWithText("Alpha").fetchSemanticsNode().boundsInRoot.center
        clickMouse(firstAnchor, firstBounds, alphaCenter.x, alphaCenter.y)
        waitForIdle()
        assertEquals(1, firstClicks)
        assertEquals(0, secondClicks)
        clickMouse(secondAnchor, secondBounds, secondBounds.center.x, secondBounds.center.y)
        waitForIdle()
        val betaCenter = onNodeWithText("Beta").fetchSemanticsNode().boundsInRoot.center
        clickMouse(secondAnchor, secondBounds, betaCenter.x, betaCenter.y)
        waitForIdle()
        assertEquals(1, secondClicks)
        assertEquals(1, firstClicks)
    }

    @Test
    fun semanticsRolesStatesAndDismissAction() = runDesktopComposeUiTest(width = 1000, height = 800) {
        setScreen { Menu() }
        val options = onNodeWithText("Options")
        options.assert(SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.Button))
        options.assert(SemanticsMatcher.expectValue(SemanticsProperties.StateDescription, "Свёрнуто"))

        onNodeWithText("Options").performKeyInput { pressKey(Key.Tab) }
        waitForIdle()
        onNodeWithText("Options").performKeyInput { pressKey(Key.DirectionDown) }
        waitForIdle()
        options.assert(SemanticsMatcher.expectValue(SemanticsProperties.StateDescription, "Развёрнуто"))

        onNodeWithText("Profile").assert(SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.Button))
        onNodeWithText("Status bar").assert(SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.Checkbox))
        onNodeWithText("Status bar").assert(
            SemanticsMatcher.expectValue(SemanticsProperties.ToggleableState, ToggleableState.On),
        )
        onNodeWithText("Bottom").assert(SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.RadioButton))
        onNodeWithText("Bottom").assertIsSelected()
        onNodeWithText("Hidden").assertIsNotEnabled()
        onNodeWithText("Share").assert(
            SemanticsMatcher.expectValue(SemanticsProperties.StateDescription, "Свёрнуто"),
        )

        // Typeahead to Share and open with ArrowRight.
        onNodeWithText("Profile").performKeyInput { pressKey(Key.S) }
        waitForIdle()
        onNodeWithText("Share").assertIsFocused()
        onNodeWithText("Share").performKeyInput { pressKey(Key.DirectionRight) }
        waitForIdle()
        onNodeWithText("Email").assertIsFocused()
        onNodeWithText("Share").assert(
            SemanticsMatcher.expectValue(SemanticsProperties.StateDescription, "Развёрнуто"),
        )
    }

    @Test
    fun keyboardOpenKeepsFocusOnFirstRowWhenPointerRestsOverPanelArea() = runDesktopComposeUiTest(width = 1000, height = 800) {
        setScreen { Menu() }
        val anchor = onNodeWithText("Options")
        val anchorBounds = anchor.fetchSemanticsNode().boundsInRoot
        // Rest the pointer where the second row (Billing) will appear once the menu opens.
        moveMouse(anchor, anchorBounds, anchorBounds.center.x, anchorBounds.bottom + 90f)
        waitForIdle()
        onNodeWithText("Options").performKeyInput { pressKey(Key.Tab) }
        waitForIdle()
        onNodeWithText("Options").performKeyInput { pressKey(Key.Enter) }
        waitForIdle()
        onNodeWithText("Profile").assertIsFocused()
        onNodeWithText("Billing").assertIsNotFocused()
        save(captureToImage(), "mot-50-keyboard-open-pointer-rest.png")
    }
}
