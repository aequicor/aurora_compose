# Экран чтения

[ReaderScreen](../commonMain/ReaderScreen.kt) нужен, когда при загрузке и возможной ошибке заголовок страницы должен оставаться на месте. Встраивайте в слот `webView` реальный веб-контент или свою разметку. Владельцем `ReaderState` и жизненного цикла браузера остаётся приложение.

## Готовая статья

Поместите пример в область с заданной высотой внутри `AuroraTheme`. В состоянии `Ready` должен быть виден «Первый выпуск». Функции отображения ошибки и повтора в этом состоянии не вызываются.

```kotlin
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
```

## Повтор после ошибки

В том же файле оставьте импорты и `SampleLabel`. Вызовите `RetryExample()`. Таймер здесь имитирует работу источника. В приложении вместо задержки передавайте результат фактической загрузки.

```kotlin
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
```

| Состояние | Что видно | Что переводит дальше |
| --- | --- | --- |
| `Error` | Иллюстрация, причина и кнопка повтора | Клик, касание или активация кнопки с клавиатуры вызывает `onRetry`. |
| `Loading` | Заголовок и строка ожидания | Приложение передаёт `Ready` или возвращает `Error`. Старую кнопку нажать повторно нельзя. |
| `Ready` | Заголовок и содержимое слота | Встроенное представление управляет своей прокруткой, фокусом и переходами. |

Проверьте отказ повторной загрузки. Замените `state = ReaderState.Ready` после `delay(500)` на `state = ReaderState.Error`. Снова появится кнопка. Сам [ReaderScreen](../commonMain/ReaderScreen.kt) вызывает обработчик и показывает переданное состояние. Кнопка [AuroraButton](../../../components/button/commonMain/AuroraButton.kt) получает имя из `retry`. Для клавиатуры используйте Tab и Shift+Tab для обхода, Enter или пробел для повтора. У нового встроенного документа нет автоматического требования перехватить фокус.

## Встраивание и приёмка

Высота заголовка определяется текстом с отступом 16 dp вокруг. Слот получает оставшуюся высоту. У ошибки расстояние между элементами составляет 12 dp. В [ReaderDemo](Page.kt) над виджетом находятся вкладки проверки трёх состояний, а в качестве веб-контента используется локальная статья.

**READ-01.** [WidgetArticleTest.readerGoesThroughLoadingOnceAfterRetry](../../../../../desktopApp/src/test/kotlin/ru/aequicor/WidgetArticleTest.kt) на Desktop нажимает на повтор, проверяет промежуточное состояние через 110 мс, затем видимость статьи и отсутствие ошибки. [Исходные примеры](../desktopTest/ReaderScreenArticleExamples.kt) демонстрируют оба варианта. Загрузку внешней страницы, разрешения и историю переходов проверяют с конкретной реализацией `webView`.

## Публичный API

### Значения перечислений

`ReaderState` — `Loading`, `Ready`, `Error`. [ReaderScreen.kt, строка 12](../commonMain/ReaderScreen.kt#L12).

#### `@Composable fun ReaderScreen(title: String, state: ReaderState, loading: String, error: String, retry: String, onRetry: () -> Unit, illustration: @Composable () -> Unit, modifier: Modifier, webView: @Composable () -> Unit): Unit`

[ReaderScreen.kt, строка 16](../commonMain/ReaderScreen.kt#L16).

| Параметр | Назначение | Тип Kotlin | Обязателен | По умолчанию |
| --- | --- | --- | --- | --- |
| `title` | Заголовок во всех состояниях. | `String` | Да | — |
| `state` | Определяет содержимое экрана. | `ReaderState` | Да | — |
| `loading` | Текст ожидания. | `String` | Да | — |
| `error` | Описание ошибки. | `String` | Да | — |
| `retry` | Подпись кнопки повтора. | `String` | Да | — |
| `onRetry` | Запускает повтор по запросу пользователя. | `() -> Unit` | Да | — |
| `illustration` | Иллюстрация состояния ошибки. | `@Composable () -> Unit` | Да | — |
| `modifier` | Задаёт размер, отступы и оформление компонента. | `Modifier` | Нет | `Modifier` |
| `webView` | Содержимое для состояния Ready. | `@Composable () -> Unit` | Да | — |
