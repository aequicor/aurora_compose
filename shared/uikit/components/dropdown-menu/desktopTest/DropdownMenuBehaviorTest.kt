package ru.aequicor

import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.InternalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.asSkiaBitmap
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.DesktopComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.assertIsFocused
import androidx.compose.ui.test.assertIsOff
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.click
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performKeyInput
import androidx.compose.ui.test.performMouseInput
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.pressKey
import androidx.compose.ui.test.runDesktopComposeUiTest
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.IntSize
import org.jetbrains.skia.EncodedImageFormat
import org.jetbrains.skia.Image
import ru.aequicor.uikit.components.dropdown.AuroraDropdownMenu
import ru.aequicor.uikit.components.dropdown.AuroraDropdownMenuCheckboxItem
import ru.aequicor.uikit.components.dropdown.AuroraDropdownMenuContent
import ru.aequicor.uikit.components.dropdown.AuroraDropdownMenuItem
import ru.aequicor.uikit.components.dropdown.AuroraDropdownMenuLabel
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

@OptIn(ExperimentalTestApi::class, InternalComposeUiApi::class)
class DropdownMenuBehaviorTest {
    private val outputDir = File("build/visual-check").apply { mkdirs() }

    private fun save(image: androidx.compose.ui.graphics.ImageBitmap, name: String) {
        val data = Image.makeFromBitmap(image.asSkiaBitmap())
            .encodeToData(EncodedImageFormat.PNG) ?: error("encode failed")
        File(outputDir, name).writeBytes(data.bytes)
    }

    private fun DesktopComposeUiTest.setContentInScreen(content: @Composable () -> Unit) {
        setContent {
            AuroraTheme(ThemeMode.AuroraDark) {
                Box(
                    Modifier
                        .fillMaxSize()
                        .background(Aurora.colors.background)
                        .testTag("screen"),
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

    private fun SemanticsNodeInteraction.centerInWindow(): Offset = fetchSemanticsNode().boundsInRoot.center

    private fun DesktopComposeUiTest.waitForHoverOpen() {
        mainClock.advanceTimeBy(400)
        mainClock.advanceTimeBy(400)
        waitForIdle()
    }

    @Composable
    private fun TallSubmenuFixture(
        onMore: () -> Unit = {},
        onBelow: (String) -> Unit = {},
    ) {
        AuroraDropdownMenu {
            AuroraDropdownMenuTrigger(text = "Options")
            AuroraDropdownMenuContent(modifier = Modifier.width(224.dp)) {
                AuroraDropdownMenuLabel(text = "Menu")
                AuroraDropdownMenuItem(text = "Profile", onClick = {})
                AuroraDropdownMenuSub {
                    AuroraDropdownMenuSubTrigger(text = "Share")
                    AuroraDropdownMenuSubContent(modifier = Modifier.width(176.dp)) {
                        AuroraDropdownMenuItem(text = "Email", onClick = {})
                        AuroraDropdownMenuItem(text = "Message", onClick = {})
                        AuroraDropdownMenuItem(text = "Copy link", onClick = {})
                        AuroraDropdownMenuItem(text = "Social", onClick = {})
                        AuroraDropdownMenuItem(text = "Embed", onClick = {})
                        AuroraDropdownMenuItem(text = "More", onClick = onMore)
                    }
                }
                AuroraDropdownMenuSeparator()
                AuroraDropdownMenuItem(text = "Below one", onClick = { onBelow("one") })
                AuroraDropdownMenuItem(text = "Below two", onClick = { onBelow("two") })
                AuroraDropdownMenuItem(text = "Below three", onClick = { onBelow("three") })
                AuroraDropdownMenuItem(text = "Below four", onClick = { onBelow("four") })
                AuroraDropdownMenuItem(text = "Below five", onClick = { onBelow("five") })
            }
        }
    }

    @Test
    fun submenuDiagonalCorridorAndHoverSwitch() = runDesktopComposeUiTest(width = 1000, height = 800) {
        setContentInScreen {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
                TallSubmenuFixture()
            }
        }
        val anchor = onNodeWithText("Options")
        val anchorBounds = anchor.fetchSemanticsNode().boundsInRoot
        clickMouse(anchor, anchorBounds, anchorBounds.center.x, anchorBounds.center.y)
        waitForIdle()

        val shareBounds = onNodeWithText("Share").fetchSemanticsNode().boundsInRoot
        moveMouse(anchor, anchorBounds, shareBounds.center.x, shareBounds.center.y)
        waitForHoverOpen()
        onNodeWithText("Email").assertExists()
        save(captureToImage(), "beh-01-submenu-hover-open.png")

        val moreBounds = onNodeWithText("More").fetchSemanticsNode().boundsInRoot
        println("SHARE=$shareBounds MORE=$moreBounds")
        val start = shareBounds.center
        val end = moreBounds.center
        // Move along the diagonal over the parent rows: the corridor must keep the submenu open.
        for (step in 1..12) {
            val t = step / 12f
            moveMouse(anchor, anchorBounds, start.x + (end.x - start.x) * t, start.y + (end.y - start.y) * t)
            waitForIdle()
            if (step == 6) {
                assertTrue(
                    onAllNodesWithText("More").fetchSemanticsNodes().isNotEmpty(),
                    "submenu stays open while crossing sibling rows on the way to it (step $step)",
                )
                save(captureToImage(), "beh-02-corridor-mid.png")
            }
        }
        waitForIdle()
        onNodeWithText("More").assertExists()
        onNodeWithText("More").assertIsFocused()
        assertTrue(onAllNodesWithText("Email").fetchSemanticsNodes().isNotEmpty(), "submenu remains open")
        save(captureToImage(), "beh-03-corridor-end.png")

        // Moving to a parent row closes the submenu immediately.
        val belowFour = onNodeWithText("Below four").fetchSemanticsNode().boundsInRoot.center
        moveMouse(anchor, anchorBounds, belowFour.x, belowFour.y)
        waitForIdle()
        assertTrue(onAllNodesWithText("Email").fetchSemanticsNodes().isEmpty(), "submenu closes on sibling row")
        onNodeWithText("Below four").assertIsFocused()
        onNodeWithText("Profile").assertExists()
        save(captureToImage(), "beh-04-submenu-closed.png")

        // Reopen by hover, then leave straight down onto a sibling row: submenu closes.
        moveMouse(anchor, anchorBounds, shareBounds.center.x, shareBounds.center.y)
        waitForHoverOpen()
        onNodeWithText("Email").assertExists()
        val belowFive = onNodeWithText("Below five").fetchSemanticsNode().boundsInRoot.center
        for (step in 1..10) {
            val t = step / 10f
            moveMouse(
                anchor,
                anchorBounds,
                shareBounds.center.x + (belowFive.x - shareBounds.center.x) * t,
                shareBounds.center.y + (belowFive.y - shareBounds.center.y) * t,
            )
            waitForIdle()
        }
        waitForIdle()
        assertTrue(
            onAllNodesWithText("Email").fetchSemanticsNodes().isEmpty(),
            "submenu closes when the pointer leaves toward a sibling row",
        )
        onNodeWithText("Below five").assertIsFocused()
    }

    @Test
    fun placementFlipsAndClampsAtWindowEdges() = runDesktopComposeUiTest(width = 1000, height = 700) {
        setContentInScreen {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.BottomEnd) {
                Box(Modifier.padding(12.dp)) {
                    AuroraDropdownMenu {
                        AuroraDropdownMenuTrigger(text = "Options")
                        AuroraDropdownMenuContent(modifier = Modifier.width(224.dp)) {
                            AuroraDropdownMenuLabel(text = "My account")
                            AuroraDropdownMenuItem(text = "Profile", onClick = {})
                            AuroraDropdownMenuItem(text = "Billing", onClick = {})
                            AuroraDropdownMenuSeparator()
                            AuroraDropdownMenuItem(text = "Log out", onClick = {})
                        }
                    }
                }
            }
        }
        val anchor = onNodeWithText("Options")
        val anchorBounds = anchor.fetchSemanticsNode().boundsInRoot
        clickMouse(anchor, anchorBounds, anchorBounds.center.x, anchorBounds.center.y)
        waitForIdle()
        onNodeWithText("Profile").assertExists()
        val profileBounds = onNodeWithText("Profile").fetchSemanticsNode().boundsInRoot
        val logoutBounds = onNodeWithText("Log out").fetchSemanticsNode().boundsInRoot
        println("TRIGGER=$anchorBounds PROFILE=$profileBounds LOGOUT=$logoutBounds")
        assertTrue(profileBounds.bottom <= anchorBounds.top, "menu flips above a trigger near the bottom")
        assertTrue(logoutBounds.right <= 1000f - 8f, "menu is clamped inside the right edge")
        assertTrue(profileBounds.left >= 8f + 8f, "menu is clamped inside the left edge")
        save(captureToImage(), "beh-10-flip-bottom-right.png")
    }

    @Test
    fun smallWindowClampsHeightAndScrolls() = runDesktopComposeUiTest(width = 520, height = 300) {
        setContentInScreen {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
                AuroraDropdownMenu {
                    AuroraDropdownMenuTrigger(text = "Options")
                    AuroraDropdownMenuContent(modifier = Modifier.width(224.dp)) {
                        AuroraDropdownMenuLabel(text = "My account")
                        AuroraDropdownMenuItem(text = "Profile", onClick = {})
                        AuroraDropdownMenuItem(text = "Billing", onClick = {})
                        AuroraDropdownMenuItem(text = "Settings", onClick = {})
                        AuroraDropdownMenuSub {
                            AuroraDropdownMenuSubTrigger(text = "Share")
                            AuroraDropdownMenuSubContent(modifier = Modifier.width(176.dp)) {
                                AuroraDropdownMenuItem(text = "Email", onClick = {})
                            }
                        }
                        AuroraDropdownMenuSeparator()
                        AuroraDropdownMenuItem(text = "One", onClick = {})
                        AuroraDropdownMenuItem(text = "Two", onClick = {})
                        AuroraDropdownMenuItem(text = "Three", onClick = {})
                        AuroraDropdownMenuItem(text = "Four", onClick = {})
                        AuroraDropdownMenuItem(text = "Five", onClick = {})
                        AuroraDropdownMenuItem(text = "Six", onClick = {})
                        AuroraDropdownMenuSeparator()
                        AuroraDropdownMenuItem(text = "Log out", onClick = {})
                    }
                }
            }
        }
        val anchor = onNodeWithText("Options")
        val anchorBounds = anchor.fetchSemanticsNode().boundsInRoot
        clickMouse(anchor, anchorBounds, anchorBounds.center.x, anchorBounds.center.y)
        waitForIdle()
        onNodeWithText("Profile").assertExists()
        save(captureToImage(), "beh-20-small-window-open.png")
        // End jumps to the last row and scrolls it into view inside the panel.
        onNodeWithText("Profile").performKeyInput { pressKey(Key.MoveEnd) }
        waitForIdle()
        onNodeWithText("Log out").assertIsFocused()
        val logoutBounds = onNodeWithText("Log out").fetchSemanticsNode().boundsInRoot
        assertTrue(logoutBounds.top >= 0f && logoutBounds.bottom <= 300f, "focused row is scrolled into view: $logoutBounds")
        save(captureToImage(), "beh-21-small-window-scrolled.png")
    }

    @Test
    fun submenuFlipsToLeftNearRightEdge() = runDesktopComposeUiTest(width = 760, height = 600) {
        setContentInScreen {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.TopEnd) {
                Box(Modifier.padding(12.dp)) {
                    AuroraDropdownMenu {
                        AuroraDropdownMenuTrigger(text = "Options")
                        AuroraDropdownMenuContent(
                            modifier = Modifier.width(224.dp),
                            align = ru.aequicor.uikit.components.dropdown.AuroraDropdownMenuAlign.End,
                        ) {
                            AuroraDropdownMenuLabel(text = "Menu")
                            AuroraDropdownMenuSub {
                                AuroraDropdownMenuSubTrigger(text = "Share")
                                AuroraDropdownMenuSubContent(modifier = Modifier.width(176.dp)) {
                                    AuroraDropdownMenuItem(text = "Email", onClick = {})
                                    AuroraDropdownMenuItem(text = "Message", onClick = {})
                                }
                            }
                        }
                    }
                }
            }
        }
        val anchor = onNodeWithText("Options")
        val anchorBounds = anchor.fetchSemanticsNode().boundsInRoot
        clickMouse(anchor, anchorBounds, anchorBounds.center.x, anchorBounds.center.y)
        waitForIdle()
        val shareBounds = onNodeWithText("Share").fetchSemanticsNode().boundsInRoot
        val shareCenter = shareBounds.center
        moveMouse(anchor, anchorBounds, shareCenter.x, shareCenter.y)
        waitForHoverOpen()
        onNodeWithText("Email").assertExists()
        val emailBounds = onNodeWithText("Email").fetchSemanticsNode().boundsInRoot
        println("SHARE=$shareBounds EMAIL=$emailBounds")
        assertTrue(emailBounds.right <= shareBounds.left, "submenu flips to the left of the panel")
        assertTrue(emailBounds.left >= 8f, "submenu stays inside the left window edge")
        save(captureToImage(), "beh-30-submenu-flip-left.png")
    }

    @Test
    fun controlledUncontrolledAndCallbacks() = runDesktopComposeUiTest(width = 1000, height = 800) {
        val openState = mutableStateOf(false)
        var openChanges = 0
        var profileClicks = 0
        setContentInScreen {
            AuroraDropdownMenu(
                open = openState.value,
                onOpenChange = { openChanges++ },
            ) {
                AuroraDropdownMenuTrigger(text = "Options")
                AuroraDropdownMenuContent(modifier = Modifier.width(224.dp)) {
                    AuroraDropdownMenuItem(text = "Profile", onClick = { profileClicks++ })
                    AuroraDropdownMenuItem(text = "Billing", onClick = {})
                }
            }
        }
        assertTrue(onAllNodesWithText("Profile").fetchSemanticsNodes().isEmpty(), "controlled menu starts closed")
        runOnUiThread { openState.value = true }
        waitForIdle()
        onNodeWithText("Profile").assertExists()
        onNodeWithText("Profile").assertIsFocused()

        // Selecting a row reports false but the controlled parent keeps it open.
        val profileBounds = onNodeWithText("Profile").fetchSemanticsNode().boundsInRoot
        val anchor = onNodeWithText("Options")
        val anchorBounds = anchor.fetchSemanticsNode().boundsInRoot
        clickMouse(anchor, anchorBounds, profileBounds.center.x, profileBounds.center.y)
        waitForIdle()
        assertEquals(1, profileClicks)
        assertTrue(openChanges >= 1)
        onNodeWithText("Profile").assertExists()

        runOnUiThread { openState.value = false }
        waitForIdle()
        assertTrue(onAllNodesWithText("Profile").fetchSemanticsNodes().isEmpty(), "controlled close hides menu")
        onNodeWithText("Options").assertIsFocused()
    }

    @Test
    fun defaultOpenShowsMenuAndFocusesFirstRow() = runDesktopComposeUiTest(width = 800, height = 600) {
        setContentInScreen {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
                AuroraDropdownMenu(defaultOpen = true) {
                    AuroraDropdownMenuTrigger(text = "Options")
                    AuroraDropdownMenuContent(modifier = Modifier.width(224.dp)) {
                        AuroraDropdownMenuItem(text = "Profile", onClick = {})
                        AuroraDropdownMenuItem(text = "Billing", onClick = {})
                    }
                }
            }
        }
        onNodeWithText("Profile").assertExists()
        onNodeWithText("Profile").assertIsFocused()
        save(captureToImage(), "beh-40-default-open.png")
    }

    @Test
    fun scrollablePageKeepsMenuAnchoredToTrigger() = runDesktopComposeUiTest(width = 1000, height = 800) {
        val scrollState = ScrollState(0)
        setContentInScreen {
            Box(
                Modifier
                    .fillMaxSize()
                    .verticalScroll(scrollState)
                    .testTag("scroll"),
            ) {
                Column(Modifier.fillMaxWidth()) {
                    Spacer(Modifier.height(300.dp))
                    Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.TopCenter) {
                        AuroraDropdownMenu {
                            AuroraDropdownMenuTrigger(text = "Options")
                            AuroraDropdownMenuContent(modifier = Modifier.width(224.dp)) {
                                AuroraDropdownMenuLabel(text = "Menu")
                                AuroraDropdownMenuItem(text = "Profile", onClick = {})
                                AuroraDropdownMenuItem(text = "Billing", onClick = {})
                            }
                        }
                    }
                    Spacer(Modifier.height(1400.dp))
                }
            }
        }
        val anchor = onNodeWithText("Options")
        val anchorBoundsBefore = anchor.fetchSemanticsNode().boundsInRoot
        clickMouse(anchor, anchorBoundsBefore, anchorBoundsBefore.center.x, anchorBoundsBefore.center.y)
        waitForIdle()
        val profileBefore = onNodeWithText("Profile").fetchSemanticsNode().boundsInRoot
        println("BEFORE trigger=$anchorBoundsBefore profile=$profileBefore")

        runOnUiThread { scrollState.dispatchRawDelta(140f) }
        waitForIdle()
        val anchorBoundsAfter = anchor.fetchSemanticsNode().boundsInRoot
        val profileAfter = onNodeWithText("Profile").fetchSemanticsNode().boundsInRoot
        println("AFTER trigger=$anchorBoundsAfter profile=$profileAfter")
        assertEquals(
            expected = anchorBoundsBefore.top - anchorBoundsAfter.top,
            actual = profileBefore.top - profileAfter.top,
            message = "popup follows the trigger while the page scrolls",
        )
        save(captureToImage(), "beh-50-scrolled-anchor.png")
    }

    @Test
    fun wheelScrollingPageWhileOpenKeepsMenuAnchored() = runDesktopComposeUiTest(width = 1000, height = 800) {
        val scrollState = ScrollState(0)
        setContentInScreen {
            Box(
                Modifier
                    .fillMaxSize()
                    .verticalScroll(scrollState)
                    .testTag("scroll"),
            ) {
                Column(Modifier.fillMaxWidth()) {
                    Spacer(Modifier.height(300.dp))
                    Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.TopCenter) {
                        AuroraDropdownMenu {
                            AuroraDropdownMenuTrigger(text = "Options")
                            AuroraDropdownMenuContent(modifier = Modifier.width(224.dp)) {
                                AuroraDropdownMenuLabel(text = "Menu")
                                AuroraDropdownMenuItem(text = "Profile", onClick = {})
                                AuroraDropdownMenuItem(text = "Billing", onClick = {})
                            }
                        }
                    }
                    Spacer(Modifier.height(1400.dp))
                }
            }
        }
        val anchor = onNodeWithText("Options")
        val anchorBoundsBefore = anchor.fetchSemanticsNode().boundsInRoot
        clickMouse(anchor, anchorBoundsBefore, anchorBoundsBefore.center.x, anchorBoundsBefore.center.y)
        waitForIdle()
        val profileBefore = onNodeWithText("Profile").fetchSemanticsNode().boundsInRoot
        val scrollNode = onNodeWithTag("scroll")
        val scrollBounds = scrollNode.fetchSemanticsNode().boundsInRoot
        scrollNode.performMouseInput {
            moveTo(Offset(60f, 420f))
            scroll(-3f)
        }
        waitForIdle()
        println("WHEEL scroll=${scrollState.value}")
        if (scrollState.value == 0) {
            scrollNode.performMouseInput { scroll(3f) }
            waitForIdle()
            println("WHEEL retry scroll=${scrollState.value}")
        }
        assertTrue(scrollState.value != 0, "wheel scrolls the page under the open menu: ${scrollBounds}")
        val anchorBoundsAfter = anchor.fetchSemanticsNode().boundsInRoot
        val profileAfter = onNodeWithText("Profile").fetchSemanticsNode().boundsInRoot
        println("WHEEL before=$anchorBoundsBefore/$profileBefore after=$anchorBoundsAfter/$profileAfter")
        onNodeWithText("Profile").assertExists()
        assertEquals(
            expected = anchorBoundsBefore.top - anchorBoundsAfter.top,
            actual = profileBefore.top - profileAfter.top,
            message = "menu follows its trigger while the page scrolls under it",
        )
    }

    @Test
    fun touchTapOpensTogglesAndSelectsWithoutHover() = runDesktopComposeUiTest(width = 1000, height = 800) {
        var profileClicks = 0
        setContentInScreen {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
                AuroraDropdownMenu {
                    AuroraDropdownMenuTrigger(text = "Options")
                    AuroraDropdownMenuContent(modifier = Modifier.width(224.dp)) {
                        AuroraDropdownMenuItem(text = "Profile", onClick = { profileClicks++ })
                        AuroraDropdownMenuLabel(text = "View")
                        var statusBar by remember { mutableStateOf(true) }
                        AuroraDropdownMenuCheckboxItem(
                            text = "Status bar",
                            checked = statusBar,
                            onCheckedChange = { statusBar = it },
                        )
                        AuroraDropdownMenuCheckboxItem(
                            text = "Compact rows",
                            checked = false,
                            onCheckedChange = {},
                        )
                    }
                }
            }
        }
        val screen = onNodeWithTag("screen")
        val screenBounds = screen.fetchSemanticsNode().boundsInRoot
        fun tap(x: Float, y: Float) {
            screen.performTouchInput {
                click(Offset(x - screenBounds.left, y - screenBounds.top))
            }
        }
        val anchorBounds = onNodeWithText("Options").fetchSemanticsNode().boundsInRoot
        tap(anchorBounds.center.x, anchorBounds.center.y)
        waitForIdle()
        onNodeWithText("Status bar").assertExists()

        val statusCenter = onNodeWithText("Status bar").fetchSemanticsNode().boundsInRoot.center
        tap(statusCenter.x, statusCenter.y)
        waitForIdle()
        onNodeWithText("Status bar").assertIsOff()
        onNodeWithText("Status bar").assertIsFocused()
        onNodeWithText("Profile").assertExists()
        save(captureToImage(), "beh-60-touch-toggle.png")

        val profileCenter = onNodeWithText("Profile").fetchSemanticsNode().boundsInRoot.center
        tap(profileCenter.x, profileCenter.y)
        waitForIdle()
        assertEquals(1, profileClicks)
        assertTrue(
            onAllNodesWithText("Status bar").fetchSemanticsNodes().isEmpty(),
            "touch tap on a plain row closes the menu",
        )
    }

    @Test
    fun submenuStacksBelowRowWhenNeitherSideFits() = runDesktopComposeUiTest(width = 460, height = 620) {
        setContentInScreen {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
                AuroraDropdownMenu {
                    AuroraDropdownMenuTrigger(text = "Options")
                    AuroraDropdownMenuContent(modifier = Modifier.width(224.dp)) {
                        AuroraDropdownMenuLabel(text = "Menu")
                        AuroraDropdownMenuItem(text = "Profile", onClick = {})
                        AuroraDropdownMenuSub {
                            AuroraDropdownMenuSubTrigger(text = "Share")
                            AuroraDropdownMenuSubContent(modifier = Modifier.width(176.dp)) {
                                AuroraDropdownMenuItem(text = "Email", onClick = {})
                                AuroraDropdownMenuItem(text = "Message", onClick = {})
                            }
                        }
                        AuroraDropdownMenuItem(text = "Below", onClick = {})
                    }
                }
            }
        }
        val anchor = onNodeWithText("Options")
        val anchorBounds = anchor.fetchSemanticsNode().boundsInRoot
        clickMouse(anchor, anchorBounds, anchorBounds.center.x, anchorBounds.center.y)
        waitForIdle()
        val shareBounds = onNodeWithText("Share").fetchSemanticsNode().boundsInRoot
        moveMouse(anchor, anchorBounds, shareBounds.center.x, shareBounds.center.y)
        waitForHoverOpen()
        onNodeWithText("Email").assertExists()
        val emailBounds = onNodeWithText("Email").fetchSemanticsNode().boundsInRoot
        println("STACKED SHARE=$shareBounds EMAIL=$emailBounds")
        assertTrue(emailBounds.top >= shareBounds.bottom, "stacked submenu sits below its trigger row")
        assertTrue(emailBounds.left >= shareBounds.left + 15f, "stacked submenu is indented")
        assertTrue(emailBounds.right <= 460f - 8f, "stacked submenu stays inside the window")
        save(captureToImage(), "beh-61-submenu-stacked.png")
    }

    @Test
    fun resizingSceneRepositionsAndClampsOpenMenu() = runDesktopComposeUiTest(width = 1000, height = 700) {
        setContentInScreen {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
                TallSubmenuFixture()
            }
        }
        val anchor = onNodeWithText("Options")
        val anchorBounds = anchor.fetchSemanticsNode().boundsInRoot
        clickMouse(anchor, anchorBounds, anchorBounds.center.x, anchorBounds.center.y)
        waitForIdle()
        onNodeWithText("Profile").assertExists()
        save(captureToImage(), "beh-70-before-resize.png")

        runOnUiThread { scene.size = IntSize(520, 300) }
        waitForIdle()
        onNodeWithText("Profile").assertExists()
        val triggerAfter = onNodeWithText("Options").fetchSemanticsNode().boundsInRoot
        val profileAfter = onNodeWithText("Profile").fetchSemanticsNode().boundsInRoot
        println("RESIZE trigger=$triggerAfter profile=$profileAfter")
        assertTrue(profileAfter.left >= 16f, "menu stays inside the left edge after resize")
        assertTrue(profileAfter.right <= 520f - 16f, "menu stays inside the right edge after resize")
        assertTrue(profileAfter.top >= triggerAfter.bottom, "menu remains below its trigger after resize")
        save(captureToImage(), "beh-71-after-resize.png")
    }
}
