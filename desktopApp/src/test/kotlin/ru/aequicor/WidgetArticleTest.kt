@file:OptIn(androidx.compose.ui.test.ExperimentalTestApi::class)

package ru.aequicor

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.test.*
import androidx.compose.ui.test.v2.runDesktopComposeUiTest
import kotlin.test.*
import kotlinx.coroutines.CompletableDeferred
import ru.aequicor.chat.chatCapture
import ru.aequicor.specimens.*
import ru.aequicor.uikit.chat.DiagramRenderer
import ru.aequicor.uikit.gallery.GalleryCatalog
import ru.aequicor.uikit.gallery.GallerySection
import ru.aequicor.uikit.theme.*
import ru.aequicor.uikit.tokens.AuroraStrings as S

/** The Kotlin blocks in every article are extracted from the sources used by these tests. */
class WidgetArticleTest {
    @Test fun publishedExamplesAreTheSameKotlinThatWeCompile() {
        val code = Regex("(?ms)^```kotlin\n(.*?)\n```$")
        val link = Regex("""\]\(([^)]+)\)""")
        val articles = GalleryCatalog.components.filter {
            it.section == GallerySection.Composer || it.page.group?.path?.firstOrNull()?.id == "ai-chat"
        }
        for (widget in articles) {
            val folder = kitFolder(widget.id)
            val article = folder.resolve("docs/Specification.md")
            val text = article.readLines().joinToString("\n")
            val source = folder.resolve("desktopTest").listFiles().orEmpty()
                .single { it.name.endsWith("ArticleExamples.kt") }
            val samples = code.findAll(text).joinToString("\n\n") { it.groupValues[1] }
            assertEquals(source.readLines().drop(1).joinToString("\n").trim(), samples, widget.id)
            for (requirement in requireNotNull(widget.page.spec).requirements) {
                assertContains(text, requirement.id)
            }
            for (match in link.findAll(text)) {
                val path = match.groupValues[1].substringBefore('#')
                if (path.isEmpty() || "://" in path) continue
                assertTrue(article.resolveSibling(path).isFile, "${widget.id} — $path")
            }
        }
    }

    @Test fun addressKeepsItsTextAndClearButtonInSync() = runDesktopComposeUiTest(400, 290) {
        setContent { AuroraTheme(ThemeMode.AuroraLight) { AddressPanelExample() } }
        val field = onNode(hasSetTextAction())
        val before = field.fetchSemanticsNode().size.width
        onNodeWithText("Начните с https:// и укажите имя сайта").assertIsDisplayed()
        field.performTextReplacement("https://example.org")
        waitForIdle()
        onNodeWithText("Начните с https:// и укажите имя сайта").assertDoesNotExist()
        onNodeWithContentDescription("Убрать адрес").performClick()
        waitForIdle()
        assertEquals(before, field.fetchSemanticsNode().size.width)
        onNodeWithContentDescription("Убрать адрес").assertDoesNotExist()
    }

    @Test fun readerGoesThroughLoadingOnceAfterRetry() = runDesktopComposeUiTest(440, 422) {
        setContent { AuroraTheme(ThemeMode.AuroraDark) { RetryExample() } }
        onNodeWithText("Статья недоступна").assertIsDisplayed()
        mainClock.autoAdvance = false
        onNodeWithText("Загрузить статью снова").performClick()
        mainClock.advanceTimeBy(110)
        onNodeWithText("Получаю статью").assertIsDisplayed()
        mainClock.advanceTimeBy(620)
        onNodeWithText("Статья загружена").assertIsDisplayed()
        onNodeWithText("Статья недоступна").assertDoesNotExist()
        mainClock.autoAdvance = true
    }

    @Test fun aManuallyClosedTodoStaysClosedWhileTheAutomaticOneReopens() =
        runDesktopComposeUiTest(460, 510) {
            setContent { AuroraTheme(ThemeMode.AuroraLight) { TodoProgressExample() } }
            val item = onNodeWithText("Проверить ссылки")
            item.assertIsDisplayed()
            onNodeWithText("Завершить").performClick()
            waitForIdle()
            item.assertDoesNotExist()
            onNodeWithText("Вернуть в работу").performClick()
            waitForIdle()
            item.assertIsDisplayed()
            onNodeWithText("Публикация").performClick()
            waitForIdle()
            item.assertDoesNotExist()
            // Manually re-opening and closing a completed list takes ownership from auto-collapse.
            onNodeWithText("Завершить").performClick()
            waitForIdle()
            onNodeWithText("Публикация").performClick()
            waitForIdle()
            item.assertIsDisplayed()
            onNodeWithText("Публикация").performClick()
            waitForIdle()
            onNodeWithText("Вернуть в работу").performClick()
            waitForIdle()
            item.assertDoesNotExist()
        }

    @Test fun detailSwitchesAndNavigationCloses() {
        runDesktopComposeUiTest(600, 520) {
            setContent { AuroraTheme(ThemeMode.AuroraLight) { DetailExample() } }
            onNodeWithText("Текст статьи").assertIsDisplayed()
            onNodeWithText("Автор").performClick()
            onNodeWithText("Редакция").assertIsDisplayed()
            onNodeWithText("Текст статьи").assertDoesNotExist()
        }
        runDesktopComposeUiTest(600, 520) {
            setContent { AuroraTheme(ThemeMode.AuroraLight) { NavigationExample() } }
            onNodeWithText("Меню").performClick()
            waitForIdle()
            onNodeWithText("Закрыть").assertIsDisplayed().performKeyInput { pressKey(Key.Escape) }
            waitForIdle()
            onNodeWithText("Закрыть").assertDoesNotExist()
            onNodeWithText("Декабрь").assertIsDisplayed()
        }
    }

    @Test fun agentExampleAcceptsAndAnswersOnce() = runDesktopComposeUiTest(720, 640) {
        setContent { AuroraTheme(ThemeMode.AuroraLight) { AgentExample() } }
        val editor = onNodeWithTag("chat-input")
        editor.performClick().performTextInput("Вопрос")
        editor.performKeyInput { pressKey(Key.Enter) }
        mainClock.advanceTimeBy(980)
        onAllNodesWithText("Принято").assertCountEquals(1)
    }

    @Test fun answeringDoesNotSilentlyGrantPermission() = runDesktopComposeUiTest(880, 750) {
        setContent { AuroraTheme(ThemeMode.AuroraLight) { RequestExample() } }
        onNodeWithTag("answer-option-0").performClick()
        onNodeWithTag("question-submit").performClick()
        waitForIdle()
        onNodeWithTag("decision-deny").assertIsDisplayed().performClick()
        waitForIdle()
        onNodeWithTag("chat-request").assertDoesNotExist()
    }

    @Test fun diagramKeepsItsSourceWhileRenderingAndAfterARetry() = runDesktopComposeUiTest(810, 630) {
        val render = CompletableDeferred<ImageBitmap>()
        val calls = mutableListOf<Pair<String, String>>()
        val backend = DiagramRenderer { language, source ->
            calls += language to source
            if (calls.size == 1) error("Схема недоступна")
            render.await()
        }
        setContent { AuroraTheme(ThemeMode.AuroraLight) { DiagramExample(backend) } }
        fun code() = onNodeWithText("A --> B", substring = true, useUnmergedTree = true)
        fun image() = onNodeWithContentDescription(S.ChatDiagram.ru)
        val toggle = onNodeWithTag("block-source")
        onNodeWithText(S.ChatDiagramError.ru).assertIsDisplayed()
        code().assertIsDisplayed()
        image().assertDoesNotExist()
        onNodeWithText(S.ChatRetry.ru).performClick()
        onNodeWithText(S.ChatLoading.ru).assertIsDisplayed()
        val editor = onNodeWithTag("chat-input")
        editor.performClick().performTextInput("Черновик")
        editor.assertTextContains("Черновик")
        render.complete(ImageBitmap(64, 24))
        waitForIdle()
        image().assertIsDisplayed()
        onNodeWithText(S.ChatDiagramError.ru).assertDoesNotExist()
        val top = toggle.fetchSemanticsNode().boundsInRoot.top
        chatCapture("diagram-rendered")
        toggle.performMouseInput { moveTo(center); click() }
        mainClock.advanceTimeBy(400)
        waitForIdle()
        chatCapture("diagram-source")
        code().assertIsDisplayed()
        image().assertDoesNotExist()
        assertEquals(top, toggle.fetchSemanticsNode().boundsInRoot.top)
        toggle.performMouseInput { moveTo(center); click() }
        mainClock.advanceTimeBy(400)
        waitForIdle()
        image().assertIsDisplayed()
        code().assertDoesNotExist()
        editor.assertTextContains("Черновик")
        assertTrue(calls.size >= 2)
        assertTrue(calls.all { (lang, code) -> lang == "mermaid" && code.trimEnd() == "flowchart LR\nA --> B" })
    }

    @Test fun theOtherArticlesRenderTheirPublishedExamples() {
        val examples = listOf<Pair<String, @Composable () -> Unit>>(
            "address" to { AddressExample() },
            "article" to { ArticleExample() },
            "plan" to { TodoExample() },
            "empty" to { TodoEmptyExample() },
            "icons" to { TodoIconExample() },
            "catalog" to { CatalogExample() },
            "history" to { HistoryExample() },
            "quote" to { QuoteExample() },
            "stream" to { StreamExample() },
            "services" to { EditorServicesExample() },
            "diagram" to { DiagramExample() },
            "file" to { FilesExample() },
            "settings" to { SettingsExample() },
            "child" to { SubagentExample() },
            "reduced" to { ReducedExample() },
        )
        for ((name, example) in examples) runDesktopComposeUiTest(912, 640) {
            setContent {
                AuroraTheme(ThemeMode.AuroraLight) {
                    Box(Modifier.fillMaxSize()) { example() }
                }
            }
            mainClock.advanceTimeBy(1160)
            waitForIdle()
            when (name) {
                "address" -> onNode(hasSetTextAction()).assertIsDisplayed()
                "article" -> onNodeWithText("Первый выпуск").assertIsDisplayed()
                "plan" -> onNodeWithText("Проверить результат").assertIsDisplayed()
                "empty" -> {
                    onNodeWithText("Входящие").performClick()
                    onNodeWithText(S.NoTasks.ru).assertIsDisplayed()
                }
                "catalog" -> onNodeWithText("Январь").assertIsDisplayed()
                "history", "reduced" -> {
                    onNodeWithTag("message-reply").performMouseInput { moveTo(center) }
                    mainClock.advanceTimeBy(900)
                    onNodeWithTag("toggle-work-reply").performClick()
                    onNodeWithTag("step-review").performClick()
                    waitForIdle()
                    onNodeWithTag("tool-thought").performClick()
                    mainClock.advanceTimeBy(385)
                    onNodeWithTag("tool-output-thought").assertIsDisplayed()
                }
                "quote" -> onNodeWithTag("quote-card").assertIsDisplayed()
                "stream" -> onNodeWithText("Осталось ревью.", substring = true).assertIsDisplayed()
                "services" -> {
                    val input = onNodeWithTag("chat-input")
                    onNodeWithTag("suggestion-doc").assertDoesNotExist()
                    input.requestFocus()
                    mainClock.advanceTimeBy(400)
                    onNodeWithTag("suggestion-doc").assertIsDisplayed()
                    input.performKeyInput { pressKey(Key.Enter) }
                    onNodeWithTag("suggestion-doc").assertDoesNotExist()
                    input.assertIsFocused()
                }
                "diagram" -> {
                    onNodeWithText("A --> B", substring = true, useUnmergedTree = true).assertIsDisplayed()
                    onNodeWithTag("block-source").assertDoesNotExist()
                }
                "file" -> onNodeWithText("note.md").assertIsDisplayed()
                "settings" -> onNodeWithTag("chat-settings").assertIsDisplayed()
                "child" -> {
                    onNodeWithTag("message-answer").performMouseInput { moveTo(center) }
                    mainClock.advanceTimeBy(900)
                    onNodeWithTag("toggle-work-answer").performClick()
                    onNodeWithTag("step-step").assertDoesNotExist()
                    onNodeWithTag("subagent-sub").assertIsDisplayed()
                    onNodeWithTag("subagent-sub").performClick()
                    onNodeWithText("Все адреса доступны.").assertIsDisplayed()
                }
            }
            waitForIdle()
            chatCapture("article-$name")
        }
    }
}
