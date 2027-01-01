package ru.aequicor.uikit.components.ai_chat

import kotlin.test.*
import ru.aequicor.uikit.chat.*
import ru.aequicor.uikit.components.ai_chat.WorkEntry.Item
import ru.aequicor.uikit.components.ai_chat.WorkEntry.Text

class WorkEntryTest {
    private val thought = Item(ToolEvent("think", "Thinking", WorkStatus.Completed, ToolKind.Think))
    private val tool = Item(ToolEvent("read", "Read", WorkStatus.Completed, content = listOf(ToolContent.Text("v1"))), "Inspect")
    private val first = Text("a", "First")
    private val second = Text("b", "Second")
    private val last = Text("c", "Answer")

    @Test fun onlyTextSeparatesItemsAndOnlyTheLastEntryCanBeTheAnswer() {
        val events = listOf(thought, tool, first, second, thought.copy(event = thought.event.copy(id = "more")))
        val live = workMessage("r", events)
        assertEquals(listOf("think", "more"), live.steps.map { it.id })
        assertEquals(listOf(thought.event, tool.event), live.steps.first().events)
        assertEquals("Inspect", live.steps.first().title)
        assertEquals("First\n\nSecond", live.steps.first().summary)
        assertEquals(ToolKind.Think, live.steps.last().events.single().kind)
        assertNull(live.steps.last().summary)
        assertEquals("", live.text)
        val complete = workMessage("r", events + last)
        assertEquals(live.steps, complete.steps)
        assertEquals("Answer", complete.text)
    }

    @Test fun batchBoundariesCannotSplitConsecutiveItems() {
        val tail = tool.event.copy(id = "tail")
        val batches = listOf(
            WorkStep("one", "Thinking", WorkStatus.Completed, listOf(thought.event), "  "),
            WorkStep("two", "Inspect", WorkStatus.Completed, listOf(tool.event), "First"),
            WorkStep("three", tail.title, WorkStatus.Running, listOf(tail)),
        )
        val reply = AgentMessage("r", steps = batches, status = ReplyStatus.Running)
        val ordered = workMessage("r", listOf(thought, tool, first, Item(tail)), ReplyStatus.Running)
        assertEquals(ordered.steps, reply.workSteps)
        val done = reply.copy(status = ReplyStatus.Completed, text = "Answer",
            steps = batches.take(2) + batches.last().copy(status = WorkStatus.Completed, summary = "Last"))
        assertEquals("Last", done.workSteps.last().summary)
        assertEquals("Answer", done.text)
    }

    @Test fun consecutiveRepliesDoNotCreateEmptyStepsOrLeakIntoTheFinalText() {
        val entries = listOf(first, tool, second, last, Text("blank", "  "))
        val reply = workMessage("r", entries)
        assertEquals("First", reply.interim)
        assertEquals("Second", reply.steps.single().summary)
        assertEquals("Answer", reply.text)
        for (state in ReplyStatus.entries - ReplyStatus.Completed) {
            val pending = workMessage("r", entries, state)
            assertEquals("", pending.text)
            assertEquals("Second\n\nAnswer", pending.steps.single().summary)
        }
        val direct = workMessage("r", listOf(first, second, last))
        assertTrue(direct.steps.isEmpty())
        assertEquals("First\n\nSecond", direct.interim)
        assertEquals("Answer", direct.text)
        assertEquals(AgentMessage("r"), workMessage("r", emptyList()))
    }

    @Test fun revisionsKeepTheirPositionAndTheLiveTailRetainsItsId() {
        val single = workMessage("r", listOf(tool), ReplyStatus.Running)
        assertEquals(WorkStatus.Running, single.steps.single().status)
        val late = tool.copy(event = tool.event.copy(content = listOf(ToolContent.Text("v2")), status = WorkStatus.Failed))
        val revised = workMessage("r", listOf(tool, first, thought, last, late, first.copy(text = "Updated")))
        assertEquals(single.steps.single().id, revised.steps.first().id)
        assertEquals(listOf(late.event), revised.steps.first().events)
        assertEquals(WorkStatus.Failed, revised.steps.first().status)
        assertEquals("Updated", revised.steps.first().summary)
        assertEquals("Answer", revised.text)
    }
}
