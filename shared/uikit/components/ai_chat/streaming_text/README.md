# Потоковый текст Aurora

**Компоненты → Потоковый текст** воспроизводит поток при открытии примера. «Повторить» начинает заново. В панели свойств можно отключить Markdown, раскрыть текст во время передачи и выбрать, оставлять ли завершённую историю открытой. В чате тот же компонент доступен в **Виджеты → Агентский чат → Состояние → Потоковый текст**.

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
- `Activity` показывает тот же блок «Размышления», что и «Ход работы». Во время передачи видны последние две строки, после завершения — первые две. Раскрытие показывает все строки и сохраняет анимацию новых слов.
- Режим `Response` сохраняет итоговую реплику целиком в обычном потоке документа. Высота, заголовок и сворачивание истории применяются только в `Activity`.
- Для внешнего управления передайте `expanded` и `onExpandedChange`. При `expanded = null` начальное раскрытие после завершения определяет `collapseOnComplete`. В режиме сокращённого движения компонент сразу показывает полученную версию без анимации.
- Встроенный Markdown распознаёт выделение, курсив, зачёркивание, заголовки, списки, ссылки, цитаты, код и diff. Форматирование неполных токенов временное, данные приложения сохраняются в исходном виде. Ссылка передаётся в `onLink` только после получения адреса. Для отображения исходника отключите `markdown`.
- Слот `content` получает текущий текст для отображения. В чате он подключает редактору и ответу общие правила выделения, таблицы, код и подключаемый рендерер диаграмм. В самостоятельном варианте для таблиц используется компактное представление по строкам, для диаграмм — код.
- Стили, цвета, длительности и отступы наследуются из `AuroraTheme`. Демонстрационный таймер принадлежит песочнице. Компонент не выполняет сетевых запросов.

## Проверка

[Карта поведения и источник](docs/Reference.md) · [Реализация](commonMain/AuroraStreamingText.kt) · [Переходы](../../../motion/motion/commonMain/streaming/StreamingMotion.kt) · [Стабилизатор в ленте чата](../../../motion/motion/commonMain/chat/DisclosureAnchor.kt)

Сравнение с нативным «Ходом работы» запускается из корня проекта. Сохраните предоставленный PNG без изменения размера в `desktopApp/build/visual-gate/thinking/original.png`. Скрипт проверяет его SHA-256. Старая проверка beUI предназначена только для сравнения с предыдущим дизайном.

```powershell
$env:AURORA_THINKING_CAPTURE = 'local'
.\gradlew.bat :desktopApp:test --tests '*ThinkingProductionTest' --tests '*ThinkingTest' --tests '*StreamingTextTest' --rerun
python shared/uikit/components/ai_chat/items/thinking/visualTest/check.py local
```

Самосравнение `self` возвращает 0, контрольный сдвиг `shift` на 6 px возвращает 1. В каталоге проверки сохраняются полноразмерные снимки, CSV и карта различий. У раскрытого документа нет отдельного эталона. Его проверяют по фактическим границам текста в тестах Compose.
