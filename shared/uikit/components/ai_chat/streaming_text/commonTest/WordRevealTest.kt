package ru.aequicor.uikit.motion

import kotlin.test.*

class WordRevealTest {
    @Test fun appendedWordsShareTheClockAndSuffixesContinueExistingInk() {
        val fade = WordReveal("План", 112)
        fade.submit("План готов")
        assertEquals(5, fade.words.single().start)
        fade.advance(56)
        val halfway = fade.opacity(fade.words.single())
        assertEquals(.5f, halfway)
        fade.submit("План готов. Новая часть уже на экране")
        assertEquals(halfway, fade.opacity(fade.words.first()))
        assertEquals(11, fade.words.first().end)
        // The previous packet was received 56 ms ago. Only the new packet
        // shares the 28 ms stagger, and its first word must start now.
        assertEquals(0L, fade.words.first().at)
        val appended = fade.words.drop(1)
        assertEquals(56L, appended.first().at)
        assertTrue(appended.zipWithNext().all { (a,b) -> b.at - a.at in 0L..28L })
        assertTrue(fade.words.last().at <= 56+90)
        fade.advance(203)
        assertFalse(fade.pending)
        fade.submit("План готов. Новая часть уже на экране!")
        assertFalse(fade.pending)
    }

    @Test fun motionDoesNotSplitComposedCharactersInsideAReceivedChunk() {
        for (cluster in listOf("e\u0301", "👩🏽‍💻", "1\uFE0F\u20E3", "\r\n", "🙂")) {
            val text = "A" + cluster + "B"
            assertEquals(1, text.streamBoundary(1))
            for (offset in 2 until text.length) {
                assertEquals(text.length - 1, text.streamBoundary(offset), "$cluster $offset")
            }
            assertEquals(text.length, text.streamBoundary(text.length))
        }
    }

    @Test fun aPauseAndIdenticalPacketsDoNotReplayAlreadyVisibleWords() {
        val fade = WordReveal("One", 112)
        fade.submit("One two")
        fade.advance(112)
        fade.submit("One two")
        assertFalse(fade.pending)
        fade.submit("One two three")
        assertEquals(WordReveal.Word(8, 13, 112L), fade.words.single())
        fade.submit("")
        assertFalse(fade.pending)
        fade.submit("New")
        assertEquals(WordReveal.Word(0, 3, 112L), fade.words.single())
    }

    @Test fun aLargeBurstKeepsItsPrefixAndARewriteIsImmediatelyComplete() {
        val fade = WordReveal("", 112)
        val text = "метка 🙂 ".repeat(58)
        fade.submit(text)
        assertTrue(fade.pending)
        for (word in fade.words) {
            assertTrue(word.start >= text.length-80)
            assertFalse(text[word.start].isLowSurrogate())
            assertFalse(text[word.end-1].isHighSurrogate())
        }
        fade.submit("Другой результат")
        assertFalse(fade.pending)
    }
}
