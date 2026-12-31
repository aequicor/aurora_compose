# Потоковый текст Aurora

**Компоненты → Потоковый текст** воспроизводит поток при открытии примера. «Повторить» начинает заново. В панели свойств можно отключить Markdown, изменить высоту и выбрать, оставлять ли завершённую историю открытой. В чате тот же компонент доступен в **Виджеты → Агентский чат → Состояние → Потоковый текст**.

## Пример

```kotlin
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp
import kotlin.time.Duration
import ru.aequicor.uikit.components.ai_chat.*

@Composable
fun AgentOutput(
    activity: String,
    answer: String,
    isRunning: Boolean,
    elapsed: Duration,
    openLink: (String) -> Unit,
) {
    androidx.compose.foundation.layout.Column {
        AuroraStreamingText(
            text = activity,
            streaming = isRunning,
            duration = elapsed,
            maxHeight = 180.dp,
            reserveHeight = false,
            onLink = openLink,
        )
        if (answer.isNotEmpty()) {
            AuroraStreamingText(
                text = answer,
                streaming = isRunning,
                presentation = StreamingTextPresentation.Response,
                onLink = openLink,
            )
        }
    }
}
```

- Передавайте в `text` **весь накопленный текст**. Если транспорт выдаёт фрагменты, объединяйте их в модели приложения. На каждом обновлении передавайте новое значение в тот же экземпляр. Для нового запуска с другим идентификатором можно использовать `key(runId)`.
- При `streaming = true` режим `Activity` показывает статус и последние поступившие строки. После завершения открытая история прокручивается вручную. Повторное раскрытие возвращает к первой строке. `reserveHeight = true` заранее выделяет высоту, а `false` позволяет области расти до `maxHeight`.
- Режим `Response` сохраняет итоговую реплику целиком в обычном потоке документа. Высота, заголовок и сворачивание истории применяются только в `Activity`.
- Для внешнего управления передайте `expanded` и `onExpandedChange`. При `expanded = null` начальное раскрытие после завершения определяет `collapseOnComplete`. В режиме сокращённого движения компонент сразу показывает полученную версию и оставляет готовую историю открытой.
- Встроенный Markdown распознаёт выделение, курсив, зачёркивание, заголовки, списки, ссылки, цитаты, код и diff. Форматирование неполных токенов временное, данные приложения сохраняются в исходном виде. Ссылка передаётся в `onLink` только после получения адреса. Для отображения исходника отключите `markdown`.
- Слот `content` получает текущий текст для отображения. В чате он подключает редактору и ответу общие правила выделения, таблицы, код и подключаемый рендерер диаграмм. В самостоятельном варианте для таблиц используется компактное представление по строкам, для диаграмм — код.
- Стили, цвета, длительности и отступы наследуются из `AuroraTheme`. Демонстрационный таймер принадлежит песочнице. Компонент не выполняет сетевых запросов.

## Проверка

[Карта поведения и источник](docs/Reference.md) · [Реализация](commonMain/AuroraStreamingText.kt) · [Переходы](../../../motion/motion/commonMain/streaming/StreamingMotion.kt) · [Стабилизатор в ленте чата](../../../motion/motion/commonMain/chat/DisclosureAnchor.kt)

Из корня Aurora можно запустить тесты с локальным Playwright в `scripts/web-tests`. Команда получения эталона открывает публичный пример в изолированном браузере, записывает текущую демонстрационную строку, PNG, DOM и контрольные суммы. Результаты находятся в `desktopApp/build/visual-gate/streaming-text/`. Для сравнения нужны NumPy и Pillow.

```sh
node scripts/web-tests/streaming-reference.mjs
AURORA_STREAM_CAPTURE=local ./gradlew :shared:jvmTest :desktopApp:test --tests '*DisclosureAnchorTest' --tests '*StreamingTextTest' --tests '*StreamingTextCaptureTest' --rerun
python3 shared/uikit/components/ai_chat/streaming_text/visualTest/check.py --pass-id local
./gradlew :webApp:jsBrowserDistribution :webApp:wasmJsBrowserDistribution :androidApp:assembleDebug
node scripts/web-tests/streaming-text.mjs
```

В Windows перед запуском `gradlew.bat` задайте `$env:AURORA_STREAM_CAPTURE = 'local'` в PowerShell. Для Android используйте `python3 scripts/android-tests/streaming_text.py` с заданным `ANDROID_SERIAL` отдельного эмулятора. Проверка рассчитана на русскую галерею в портретной ориентации с отладочной сборкой Aurora.

Флаг `--control self` сравнивает кадр с собой и должен вернуть 0. `--control shift` сдвигает одну строку на 6 px и должен вернуть 1. Эталонный тест сконфигурирован на Inter 14/20 и цвета оригинала через родительскую тему. Примеры и тесты с системной темой Aurora используют её фактические шрифты и палитры.
