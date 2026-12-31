package ru.aequicor.specimens

import androidx.compose.runtime.*
import androidx.compose.foundation.text.BasicText
import kotlinx.coroutines.delay
import ru.aequicor.uikit.theme.Aurora
import ru.aequicor.uikit.composer.ReaderScreen
import ru.aequicor.uikit.composer.ReaderState

@Composable
private fun SampleLabel(text: String) {
    BasicText(text, style = Aurora.typography.body.copy(color = Aurora.colors.textPrimary))
}

@Composable
fun ArticleExample() {
    ReaderScreen("Журнал", ReaderState.Ready, "Загрузка", "Сбой", "Повторить", {}, {}) {
        SampleLabel("Первый выпуск")
    }
}

@Composable
fun RetryExample() {
    var state by remember { mutableStateOf(ReaderState.Error) }
    LaunchedEffect(state) {
        if (state == ReaderState.Loading) {
            delay(500)
            state = ReaderState.Ready
        }
    }
    ReaderScreen(
        title = "Журнал",
        state = state,
        loading = "Получаю статью",
        error = "Статья недоступна",
        retry = "Загрузить статью снова",
        onRetry = { state = ReaderState.Loading },
        illustration = { SampleLabel("Нет соединения") },
        webView = { SampleLabel("Статья загружена") },
    )
}
