package ru.aequicor.uikit.pages.ai_chat.work_history

import kotlin.test.*
import ru.aequicor.uikit.chat.*
import ru.aequicor.uikit.tokens.GalleryLanguage

class NotesRunTest {
    @Test fun theTimelineIsCumulativeAndHasNoFutureEvents() {
        val sample = NotesRun(GalleryLanguage.Russian)
        val complete = sample.frame(sample.total, 1f)
        val calls = complete.steps.flatMap { it.events }
        assertEquals(35, calls.size)
        assertEquals(11, complete.steps.size)
        assertEquals(listOf("plan-thought", "empty-thought", "check-thought"),
            calls.filter { it.tool == ToolKind.Reasoning }.map { it.id })
        assertEquals(listOf("failed-test", "check-types"), calls.filter { it.status == WorkStatus.Failed }.map { it.id })
        assertEquals(2, calls.count { it.kind == OutputKind.Diff })
        assertEquals(calls.size, calls.map { it.id }.distinct().size)
        for (language in GalleryLanguage.entries) {
            val run = NotesRun(language)
            for (index in 0 until run.total) {
                val frame = run.frame(index, .41f)
                val shown = frame.steps.flatMap { it.events }
                assertEquals(calls.take(index + 1).map { it.id }, shown.map { it.id })
                assertEquals(1, frame.steps.count { it.status == WorkStatus.Running })
                assertEquals(1, shown.count { it.status == WorkStatus.Running })
                assertTrue(frame.reply.isEmpty())
                assertFalse(frame.finished)
                val started = shown.dropLast(1).filter { it.id.startsWith("start-") }.mapNotNull { it.subagentId }
                assertEquals(started, frame.agents.map { it.id })
                if (shown.last().tool == ToolKind.Reasoning) {
                    val last = run.frame(index, .96f).steps.last().events.last()
                    assertTrue(last.title.startsWith("Thinking"))
                    assertTrue(last.details.startsWith(shown.last().details))
                    assertTrue(last.details.length > shown.last().details.length)
                }
            }
            val result = run.frame(run.total, 1f)
            assertTrue(result.finished)
            assertEquals(2, result.agents.size)
            assertTrue(result.agents.all { it.status == WorkStatus.Completed && !it.history.isNullOrEmpty() })
            assertContains(result.reply, "21/21")
            assertTrue(result.reply.startsWith(run.frame(run.total, .5f).reply))
            assertTrue(result.steps.none { it.status == WorkStatus.Running })
        }
    }

    @Test fun pausedPlaybackDoesNotMoveAndRestartDoesNotReuseThePreviousGeneration() {
        val run = NotesRun(GalleryLanguage.English)
        val player = NotesPlayback(run.total)
        val draft = player.frame(run, false)
        player.advance(600, 300)
        assertEquals(draft, player.frame(run, false))
        player.toggle()
        player.advance(600, 600)
        assertEquals(1, player.position)
        player.pause()
        player.next()
        assertEquals(2, player.position)
        val stepped = player.frame(run, false)
        player.toggle()
        player.advance(100, 1500)
        assertEquals(stepped, player.frame(run, false))
        player.finish()
        assertTrue(player.frame(run, false).finished)
        assertFalse(player.playing)
        val old = player.epoch
        player.restart()
        assertTrue(player.playing)
        assertTrue(player.epoch > old)
        assertEquals(0, player.position)
        assertEquals(draft, player.frame(run, false))
    }
}
