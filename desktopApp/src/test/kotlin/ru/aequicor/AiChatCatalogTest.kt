@file:OptIn(androidx.compose.ui.test.ExperimentalTestApi::class)

package ru.aequicor

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.*
import androidx.compose.ui.test.v2.runDesktopComposeUiTest
import androidx.compose.ui.unit.dp
import java.io.File
import kotlin.test.*
import ru.aequicor.chat.*
import ru.aequicor.specimens.*
import ru.aequicor.uikit.gallery.*
import ru.aequicor.uikit.theme.*
import ru.aequicor.uikit.tokens.GalleryLanguage

class AiChatCatalogTest {
    private val entries = GalleryCatalog.components.filter { it.page.group?.path?.firstOrNull()?.id == "ai-chat" }
    private val parents = entries + GalleryCatalog.requireById("agent-chat")

    @Test fun itemPagesAreDiscoverableIndependentlyOfTheirParent() {
        val group = requireNotNull(GalleryCatalog.requireById("streaming-text").page.group)
        val items = entries.filter { it.page.group?.parent == group }
        val included = parents.flatMap { it.page.includes }.toSet()
        assertEquals("ai-chat", group.id)
        assertEquals(group, GalleryCatalog.requireById("todo-list").page.group)
        assertEquals(15, entries.count { it.page.group == group })
        assertTrue("working-bubble" in GalleryCatalog.requireById("agent-chat").page.includes)
        assertEquals(group, GalleryCatalog.requireById("chat-reply").page.group)
        assertTrue("chat-reply" in GalleryCatalog.requireById("prompt-composer").page.includes)
        assertTrue("chat-reply" in GalleryCatalog.requireById("chat-message").page.includes)
        assertEquals(9, items.size)
        assertTrue(items.all { it.id in included })
        for (language in GalleryLanguage.entries) {
            val result = GalleryCatalog.search(group.title.resolve(language), language)
            assertTrue(entries.all { it in result }, language.name)
        }
        for (entry in parents) {
            val article = kitFolder(entry.id).resolve("docs/Specification.md")
            val links = Regex("""\]\(([^)]+/Specification\.md)(?:#[^)]*)?\)""")
                .findAll(article.readText()).map { article.resolveSibling(it.groupValues[1]).canonicalFile }.toSet()
            for (part in entry.page.includes) {
                assertTrue(kitFolder(part).resolve("docs/Specification.md").canonicalFile in links,
                    "${entry.id} must link to $part")
            }
        }
    }

    @Test fun eachPartButtonGoesToTheDeclaredPage() {
        for (width in listOf(320, 1280)) runDesktopComposeUiTest(width, 1060) {
            var displayed by mutableStateOf(parents.first())
            val routes = mutableListOf<String>()
            setContent {
                AuroraTheme(if (width == 320) ThemeMode.AuroraDark else ThemeMode.AuroraLight) {
                    key(displayed.id) {
                        WorkbenchScreen(displayed, { routes += it }, compact = width == 320)
                    }
                }
            }
            for (page in parents.filter { it.page.includes.isNotEmpty() }) {
                runOnIdle { displayed = page }
                waitForIdle()
                val start = routes.size
                for (part in page.page.includes) {
                    onNodeWithTag("part-$part").performScrollTo().assertIsDisplayed().performClick()
                    waitForIdle()
                }
                assertEquals(page.page.includes, routes.drop(start), page.id)
                if (page.id in listOf("agent-chat", "work-history")) chatCapture("composition-${page.id}-$width")
            }
        }
    }

    @Test fun thePublishedKotlinExamplesRender() {
        val examples = linkedMapOf<String, @Composable () -> Unit>(
            "SummaryQuestion" to { SummaryQuestion() },
            "RequestQuestionnaire" to { RequestQuestionnaire() },
            "PermissionRequest" to { PermissionRequest() },
            "TextAttachmentExample" to { TextAttachmentExample() },
            "DraftAttachmentExample" to { DraftAttachmentExample() },
            "ResultAttachmentExample" to { ResultAttachmentExample() },
            "RetryAttachmentExample" to { RetryAttachmentExample() },
            "RetrySample" to { RetrySample() },
            "RetryDiff" to { RetryDiff("- old\n+ new") },
            "CustomCode" to { CustomCode { } },
            "LatestReply" to { LatestReply() },
            "MessageSourceExample" to { MessageSourceExample() },
            "RetryMessageExample" to { RetryMessageExample() },
            "MessageReportExample" to { MessageReportExample() },
            "QuoteInPromptExample" to { QuoteInPromptExample() },
            "TwoSourcesInDraft" to { TwoSourcesInDraft() },
            "ReplyReadOnlySample" to { ReplyReadOnlySample() },
            "PinnedReplySample" to { PinnedReplySample() },
            "EditPinnedReplySample" to { EditPinnedReplySample() },
            "ControlledReplySample" to { ControlledReplySample() },
            "SentSourceExample" to { SentSourceExample() },
            "ReplyHistoryExample" to { ReplyHistoryExample() },
            "ReplyQuote" to { ReplyQuote() },
            "LongQuoteExample" to { LongQuoteExample() },
            "ControlledQuoteExample" to { ControlledQuoteExample() },
            "FollowQuoteExample" to { FollowQuoteExample() },
            "RemoveQuoteExample" to { RemoveQuoteExample() },
            "CommandPanelExample" to { CommandPanelExample() },
            "GroupedPanelExample" to { GroupedPanelExample() },
            "SearchRetryPanelExample" to { SearchRetryPanelExample() },
            "MentionPanelExample" to { MentionPanelExample() },
            "LongSuggestionPanelExample" to { LongSuggestionPanelExample() },
            "MessageActionItemExample" to { MessageActionItemExample() },
            "MessageActionItemAlternativeExample" to { MessageActionItemAlternativeExample() },
            "ModelOptionExample" to { ModelOptionExample() },
            "ModelOptionAlternativeExample" to { ModelOptionAlternativeExample() },
            "RequestOptionExample" to { RequestOptionExample() },
            "RequestOptionAlternativeExample" to { RequestOptionAlternativeExample() },
            "CommandSuggestionRow" to { CommandSuggestionRow() },
            "InsertSuggestionRow" to { InsertSuggestionRow() },
            "FileSuggestionRow" to { FileSuggestionRow() },
            "ThinkingPlanExample" to { ThinkingPlanExample() },
            "ControlledThinkingExample" to { ControlledThinkingExample() },
            "StreamingThinkingExample" to { StreamingThinkingExample() },
            "ReadOnlyTaskRow" to { ReadOnlyTaskRow() },
            "ToggleTaskRow" to { ToggleTaskRow() },
            "TaskFractionRow" to { TaskFractionRow() },
            "NarrowTaskRow" to { NarrowTaskRow() },
            "StandaloneCallRow" to { StandaloneCallRow() },
            "CallWithCustomResult" to { CallWithCustomResult() },
            "DisabledCallRow" to { DisabledCallRow() },
            "SettingsToolOutput" to { SettingsToolOutput() },
            "ReportToolOutput" to { ReportToolOutput { } },
            "WorkStepSummaryExample" to { WorkStepSummaryExample() },
            "WorkStepOutputExample" to { WorkStepOutputExample() },
            "WorkStepCompletionExample" to { WorkStepCompletionExample() },
            "WorkStepNestedStreamExample" to { WorkStepNestedStreamExample() },
            "ControlledWorkStepExample" to { ControlledWorkStepExample() },
            "SaveReply" to { SaveReply() },
            "RevokeReplyExample" to { RevokeReplyExample() },
            "ReplyCommandsExample" to { ReplyCommandsExample() },
            "ModelSettings" to { ModelSettings() },
            "FixedEngineWizardExample" to { FixedEngineWizardExample() },
            "ControlledModelSettings" to { ControlledModelSettings() },
            "ModelSettingsTransport" to { ModelSettingsTransport() },
            "LocalPromptExample" to { LocalPromptExample() },
            "StoppablePromptExample" to { StoppablePromptExample() },
            "PeoplePromptExample" to { PeoplePromptExample() },
            "FilePromptExample" to { FilePromptExample() },
            "QuotedPromptExample" to { QuotedPromptExample() },
            "ReturnToLatest" to {
                val history = rememberLazyListState(initialFirstVisibleItemIndex = 6)
                LazyColumn(Modifier.size(240.dp, 160.dp), state = history, reverseLayout = true) {
                    items(20) { Spacer(Modifier.height(40.dp)) }
                }
                ReturnToLatest(history)
            },
            "ReadyStreamArticleExample" to { ReadyStreamArticleExample() },
            "WordStreamArticleExample" to { WordStreamArticleExample() },
            "LinkedStreamArticleExample" to { LinkedStreamArticleExample() },
            "ActivityStreamArticleExample" to { ActivityStreamArticleExample() },
            "ControlledStreamArticleExample" to { ControlledStreamArticleExample() },
            "ReducedStreamArticleExample" to { ReducedStreamArticleExample() },
            "CustomStreamArticleExample" to { CustomStreamArticleExample() },
            "TodoExample" to { TodoExample() },
            "TodoProgressExample" to { TodoProgressExample() },
            "TodoEmptyExample" to { TodoEmptyExample() },
            "TodoIconExample" to { TodoIconExample() },
            "CommandOutputExample" to { CommandOutputExample() },
            "ControlledOutputExample" to { ControlledOutputExample() },
            "FileOutputExample" to { FileOutputExample() },
            "FailedDiffExample" to { FailedDiffExample() },
            "ReasoningResultExample" to { ReasoningResultExample() },
            "CompletedHistoryExample" to { CompletedHistoryExample() },
            "ControlledHistoryExample" to { ControlledHistoryExample() },
            "LiveHistoryExample" to { LiveHistoryExample() },
            "NestedHistoryExample" to { NestedHistoryExample() },
            "OrderedHistoryExample" to { OrderedHistoryExample() },
        )
        val declared = entries.flatMap { component ->
            val file = kitFolder(component.id).resolve("desktopTest").listFiles().orEmpty()
                .single { it.name.endsWith("ArticleExamples.kt") }
            Regex("""(?m)^(?:internal )?fun (\w+)\(""").findAll(file.readText()).map { it.groupValues[1] }.toList()
        }
        assertEquals(declared.sorted(), examples.keys.sorted())
        val result = File("build/visual-check/ai-examples.tsv")
        result.parentFile.mkdirs()
        result.writeText("example\twidth\theight\n")
        runDesktopComposeUiTest(608, 630) {
            var active by mutableStateOf(examples.keys.first())
            setContent {
                AuroraTheme(ThemeMode.AuroraLight) {
                    Box(Modifier.fillMaxSize().background(Aurora.colors.background)) {
                        key(active) { Box(Modifier.testTag("sample-$active")) { examples.getValue(active)() } }
                    }
                }
            }
            for (name in examples.keys) {
                runOnIdle { active = name }
                mainClock.advanceTimeBy(500)
                waitForIdle()
                val size = onNodeWithTag("sample-$name").assertIsDisplayed().fetchSemanticsNode().size
                if (name == "ReturnToLatest") {
                    val jump = onNode(hasClickAction() and hasAnyAncestor(hasTestTag("sample-$name")))
                    jump.assertIsDisplayed().performClick()
                    jump.assertDoesNotExist()
                }
                assertTrue(size.width > 0 && size.height > 0, name)
                result.appendText("$name\t${size.width}\t${size.height}\n")
            }
        }
    }
}
