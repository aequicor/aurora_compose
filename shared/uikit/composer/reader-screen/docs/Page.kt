package ru.aequicor.uikit.pages.reader_screen

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay
import ru.aequicor.uikit.components.AuroraTabs
import ru.aequicor.uikit.composer.*
import ru.aequicor.uikit.gallery.*
import ru.aequicor.uikit.illustrations.*
import ru.aequicor.uikit.theme.Aurora

internal val page = Page(
    thumbnail = { AuroraBanner(Modifier.fillMaxSize()) },
    section = GallerySection.Composer,
    title = Label("Экран с WebView", "WebView screen"),
    description = Label("В этом примере WebView заменён локальной статьёй. Проверьте загрузку и повтор после ошибки.",
        "A local article stands in for a WebView. Try loading and retrying after an error."),
    stage = Stage.Screen,
    content = { ReaderDemo() },
    snippet = { """
        ReaderScreen(
            title, state, loading, error, retry, onRetry,
            illustration = { EmptyTasksIllustration(Modifier.size(120.dp)) },
            webView = { EmbeddedArticle() },
        )
    """.trimIndent() },
    related = listOf("banner", "illustrations", "button", "address-field"),
)

@Composable
private fun ReaderDemo() {
    var state by remember { mutableStateOf(ReaderState.Error) }
    var retrying by remember { mutableStateOf(false) }
    LaunchedEffect(retrying) {
        if (retrying) {
            delay(850)
            state = ReaderState.Ready
            retrying = false
        }
    }
    Column(Modifier.fillMaxSize().padding(8.dp)) {
        AuroraTabs(listOf(Label("Загрузка", "Loading").text, Label("Статья", "Article").text,
            Label("Ошибка", "Error").text), state.ordinal, {
            retrying = false
            state = ReaderState.entries[it]
        })
        ReaderScreen(
            Label("Журнал Aurora", "Aurora journal").text, state,
            Label("Загружаем статью…", "Loading article…").text,
            Label("Статья недоступна", "Article unavailable").text,
            Label("Повторить", "Retry").text,
            { retrying = true; state = ReaderState.Loading },
            illustration = { EmptyTasksIllustration(Modifier.size(158.dp, 112.dp)) },
        ) {
            Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)) {
                AuroraBanner(Modifier.fillMaxWidth().height(172.dp))
                Text(Label("Как устроено движение", "Designing motion").text, style = Aurora.typography.display)
                for (block in listOf(
                    Label("Короткое изменение цвета подтверждает нажатие. Для перехода между экранами глазу нужно больше времени.",
                        "A quick color change confirms a tap. A transition between screens needs more time to follow."),
                    Label("Если меню закрыть и тут же открыть, панель продолжит движение из текущей точки.",
                        "When you close and immediately reopen a menu, it continues from its current position."),
                    Label("При уменьшенном движении можно сохранить изменение прозрачности и убрать перемещение.",
                        "Reduced motion can preserve fading while avoiding translation."),
                )) Text(block.text, style = Aurora.typography.body)
            }
        }
    }
}
