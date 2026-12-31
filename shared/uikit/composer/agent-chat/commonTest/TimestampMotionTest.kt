package ru.aequicor.uikit.chat

import kotlin.test.*
import ru.aequicor.uikit.motion.TimestampMotion
import ru.aequicor.uikit.motion.timestampMotion

class TimestampMotionTest {
    @Test fun aLastLineThatNeverFitsKeepsTheFooter() {
        for (threshold in listOf(null, 211)) {
            assertEquals(TimestampMotion(185, 0f), timestampMotion(160, 210, threshold, .5f))
            assertEquals(TimestampMotion(210, 0f), timestampMotion(160, 210, threshold, 1f))
        }
        assertEquals(TimestampMotion(160, 1f), timestampMotion(160, 160, 160, 0f))
        assertEquals(TimestampMotion(185, 1f), timestampMotion(160, 210, 137, .5f))
    }

    @Test fun theTimeAlwaysClearsTheLastWordBeforeLiftingEvenWhenTheAvailableSpaceIsTight() {
        for (threshold in listOf(161, 169, 193, 245, 260)) {
            val opening = (0..100).map { timestampMotion(160, 260, threshold, it / 100f) }
            assertEquals(TimestampMotion(160, 0f), opening.first())
            assertEquals(TimestampMotion(260, 1f), opening.last())
            for ((a, b) in opening.zipWithNext()) {
                assertTrue(b.width >= a.width)
                assertTrue(b.lift >= a.lift)
                assertTrue(b.width >= threshold || b.top(28, 5) == 28)
                assertTrue(a.footerHeight(20) - b.footerHeight(20) in 0..1)
                assertTrue(a.top(28, 5) - b.top(28, 5) in 0..1)
                assertTrue(b.top(28, 5) + 16 <= 24 + b.footerHeight(20))
            }
            val reversing = (68 downTo 22).map { timestampMotion(160, 260, threshold, it / 100f) }
            assertEquals(opening.slice(22..68).asReversed(), reversing)
        }
    }
}
