package ru.aequicor.uikit.pages.ai_chat.work_history

import kotlin.test.*
import ru.aequicor.uikit.chat.*
import ru.aequicor.uikit.tokens.GalleryLanguage

class NotesRunTest {
    @Test fun closingALiveOutputSurvivesNewChunks() {
        val run = NotesRun(GalleryLanguage.English)
        val disclosure = WorkDisclosure(true)
        val first = run.frame(0, .55f).steps.first()
        val more = run.frame(0, .85f).steps.first()
        val event = first.events.single()
        assertTrue(disclosure.expanded(first.id, event, live = true))
        disclosure.events[first.id to event.id] = false
        assertFalse(disclosure.expanded(more.id, more.events.single(), live = true))
        val next = run.frame(1, .55f).steps.first().events.last()
        assertTrue(disclosure.expanded(first.id, next, live = true))
        assertFalse(disclosure.expanded(first.id, next, live = false))
    }

    @Test fun outputArrivesInOrderBeforeExitAndChildReports() {
        val run = NotesRun(GalleryLanguage.Russian)
        val calls = run.frame(run.total, 1f).steps.flatMap { it.events }
        for ((index, complete) in calls.withIndex()) {
            fun at(progress: Float) = run.frame(index, progress).steps.last().events.last()
            val middle = at(.65f)
            val end = at(.95f)
            val result = complete.content.single()
            assertTrue(middle.content.single().body.length in 1 until end.content.single().body.length, complete.id)
            assertTrue(result.body.startsWith(end.content.single().body), complete.id)
            assertEquals(complete.id, middle.id)
            assertEquals(WorkStatus.Running, end.status)
            if (result is ToolContent.Console) {
                assertEquals("", (at(.05f).content.single() as ToolContent.Console).output)
                assertNull((end.content.single() as ToolContent.Console).exitCode)
                assertEquals(if (complete.status == WorkStatus.Failed) 1 else 0, result.exitCode)
            }
        }
        val afterReport = calls.indexOfFirst { it.id == "test-report" } + 1
        val agents = run.frame(afterReport, .5f).agents
        assertEquals(listOf(WorkStatus.Completed, WorkStatus.Running), agents.map { it.status })
        assertEquals(listOf("start-tests", "test-report"), agents.first().history!!.map { it.id })
    }

    @Test fun theTimelineIsCumulativeAndHasNoFutureEvents() {
        val sample = NotesRun(GalleryLanguage.Russian)
        val complete = sample.frame(sample.total, 1f)
        val calls = complete.steps.flatMap { it.events }
        assertEquals(35, calls.size)
        assertEquals(listOf("index", "start-tests", "search-wai", "write-toolbar", "write-styles",
            "first-tests", "new-test", "fix-folder", "fix-types", "open-app", "clear-search"),
            complete.steps.map { it.id })
        assertTrue(complete.steps.dropLast(1).all { !it.summary.isNullOrBlank() })
        assertNull(complete.steps.last().summary)
        assertEquals(listOf("start-tests", "write-styles", "clear-search"),
            complete.steps.filter { step -> step.events.any { it.kind == ToolKind.Think } }.map { it.id })
        assertEquals(listOf("plan-thought", "empty-thought", "check-thought"),
            calls.filter { it.kind == ToolKind.Think }.map { it.id })
        assertEquals(listOf("failed-test", "check-types"), calls.filter { it.status == WorkStatus.Failed }.map { it.id })
        assertEquals(2, calls.count { it.content.any { block -> block is ToolContent.Diff } })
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
                if (shown.last().kind == ToolKind.Think) {
                    val last = run.frame(index, .96f).steps.last().events.last()
                    assertTrue(last.title.startsWith("Thinking"))
                    assertTrue(last.thoughtText.startsWith(shown.last().thoughtText))
                    assertTrue(last.thoughtText.length > shown.last().thoughtText.length)
                }
            }
            val result = run.frame(run.total, 1f)
            assertTrue(result.finished)
            assertEquals(2, result.agents.size)
            assertTrue(result.agents.all { it.status == WorkStatus.Completed && !it.history.isNullOrEmpty() })
            assertContains(result.reply, "21/21")
            val pending = run.frame(run.total, .5f)
            assertEquals("", pending.reply)
            assertTrue(result.reply.startsWith(assertNotNull(pending.steps.last().summary)))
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
