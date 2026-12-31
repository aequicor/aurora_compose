package ru.aequicor.uikit.chat

import androidx.compose.ui.unit.*
import kotlin.test.*

class MessageMenuPositionTest {
    private val window = IntSize(500, 300)
    private val popup = IntSize(208, 104)
    private val nearTop = IntRect(236, 40, 268, 72)
    private val nearBottom = IntRect(236, 250, 268, 282)
    private fun MessageMenuPosition.at(anchor: IntRect, direction: LayoutDirection = LayoutDirection.Ltr) =
        calculatePosition(anchor, window, direction, popup)

    @Test fun growsFromTheBadgeAndMirrorsTheDirectionOfTheMessage() {
        val incoming = MessageMenuPosition(null, false, 24, null) { true }
        val outgoing = MessageMenuPosition(null, true, 24, null) { true }
        assertEquals(IntOffset(240, 44), incoming.at(nearTop))
        assertEquals(IntOffset(56, 44), outgoing.at(nearTop))
        assertEquals(incoming.at(nearTop), outgoing.at(nearTop, LayoutDirection.Rtl))
        assertEquals(outgoing.at(nearTop), incoming.at(nearTop, LayoutDirection.Rtl))
        assertEquals(IntOffset(240, 174), incoming.at(nearBottom))
        assertEquals(IntOffset(56, 174), outgoing.at(nearBottom))
    }

    @Test fun clampsAtBothEdgesAndKeepsTheLastPositionWhileClosing() {
        var active = true
        val popupPosition = MessageMenuPosition(null, false, 24, null) { active }
        val end = popupPosition.at(IntRect(472, 240, 504, 272))
        assertEquals(IntOffset(292, 164), end)
        active = false
        assertEquals(end, popupPosition.at(nearTop))
        active = true
        val left = MessageMenuPosition(null, true, 24, null) { true }
        assertEquals(0, left.at(IntRect(8, 240, 40, 272)).x)
        assertNotEquals(end, popupPosition.at(nearTop))
    }

    @Test fun contextStartsAtPointerAndFlipsWithoutCoveringTheClick() {
        val p = MessageMenuPosition(IntOffset(325, 248), true, 24, null) { true }
        assertEquals(IntOffset(292,144), p.at(nearTop))
        val upper = MessageMenuPosition(IntOffset(142, 43), true, 24, null) { true }
        assertEquals(IntOffset(142,43), upper.at(nearBottom))
        assertEquals(IntOffset.Zero, p.calculatePosition(nearTop, IntSize(180,90), LayoutDirection.Ltr, popup))
    }

    @Test fun anEmbeddedChatUsesItsOwnVisibleEdgesWheneverThePanelFits() {
        val bounds = IntRect(18, 94, 303, 258)
        val menu = MessageMenuPosition(null, false, 24, null, bounds) { true }
        assertEquals(IntOffset(95, 154), menu.at(nearBottom))
        assertEquals(IntOffset(95, 94), menu.at(nearTop))
    }
}
