# AuroraToolOutput

Компонент показывает результат одного вызова инструмента. Используйте его для вывода, который должен оставаться видимым без переключателя, вертикальной оси и истории работы. В [AuroraToolResult](../../../tool_result/docs/Specification.md) этот вывод размещён внутри раскрываемой области.

## Diff

```kotlin
import androidx.compose.runtime.Composable
import ru.aequicor.uikit.chat.*
import ru.aequicor.uikit.components.ai_chat.items.AuroraToolOutput

@Composable
fun SettingsToolOutput() {
    AuroraToolOutput(ToolEvent(
        id = "settings",
        title = "Settings.kt",
        status = WorkStatus.Completed,
        details = "-val retries = 2\n+val retries = 3",
        kind = OutputKind.Diff,
        tool = ToolKind.Edit,
    ))
}
```

**OUT-01.** Откройте пример diff. Строки добавления и удаления различаются цветами и исходными знаками плюс и минус. Кнопка в шапке копирует исходный текст. Для обычного текста используйте `OutputKind.Text`, а для исходного кода с подсветкой — `OutputKind.Code`. Длинные строки кода и diff прокручиваются по горизонтали и сохраняют исходные переносы. Текст можно выделить средствами платформы. Desktop-тест `copiesRawDiffFromStandaloneOutput` проверяет отсутствие переключателя, наличие тела и точный текст в буфере обмена. [Рендер и форматы](../commonMain/ToolOutput.kt) · [Desktop-тест](../desktopTest/ToolOutputTest.kt)

## Состав

- [Блок кода](../../../chat_code/docs/Specification.md) подсвечивает исходный код и строки изменений для форматов `Code` и `Diff`.
- [Карточка файла](../../../chat_attachment/docs/Specification.md) появляется под выводом для каждого вложения из `event.files`.
- [Потоковый текст](../../../streaming_text/docs/Specification.md) показывает Markdown по мере поступления данных, пока статус вызова равен `Running`.

## Markdown и вложение

```kotlin
@Composable
fun ReportToolOutput(onAction: (ChatAction) -> Unit) {
    AuroraToolOutput(
        event = ToolEvent(
            id = "report",
            title = "Отчёт о проверке",
            status = WorkStatus.Completed,
            details = "**Проверки пройдены.** [Отчёт](https://example.com/report)",
            kind = OutputKind.Markdown,
            files = listOf(ChatFile("report-file", "report.md", "text/markdown", size = 96)),
        ),
        onAction = onAction,
    )
}
```

В результате появятся форматированный текст, ссылка и отдельная строка файла. При открытии ссылки вызывающая сторона получает действие чата. Для чтения вложений и построения диаграмм передайте `ChatServices` из приложения. При статусе `WorkStatus.Running` Markdown может обновляться по мере получения текста. [Вывод Markdown и файлов](../commonMain/ToolOutput.kt)

## Копирование и пустой результат

**OUT-02.** Нажмите «Копировать» в примере diff и вставьте результат в текстовое поле. Обе строки должны совпасть с `details`, включая знаки и перенос. Desktop-тест `copiesRawDiffFromStandaloneOutput` проверяет строковое представление буфера. В [превью](Page.kt) задайте `command` равным `git diff`. Команда заменит название в шапке, а кнопка продолжит копировать `details`. Очистите `details` и нажмите Enter на кнопке. В буфер попадёт `git diff`. В [WorkCopyButton](../../../tool_result/commonMain/ToolControls.kt) строка из одних пробельных символов считается пустой. У непустой строки сохраняются все отступы и переводы строк. После успешного копирования на 1,8 секунды появится галочка. Повторное нажатие продлит подтверждение, смена копируемой строки его сбросит. [copyFeedback](../../../../../motion/motion/commonMain/chat/ToolHoverMotion.kt)

Очистите команду. Когда в `ToolEvent` нет текста, команды и файлов, компонент показывает пустое состояние. Выберите вариант с файлом. Вложение займёт место пустого состояния. Без текста и команды кнопка копирования отключена. При успешном копировании кнопка сообщает результат вспомогательным технологиям. Tab переводит фокус к доступному действию. Desktop-тест `emptyOutputShowsStatusAndDisablesCopy` проверяет пустое состояние и отключённую кнопку. [Desktop-тест](../desktopTest/ToolOutputTest.kt) · [Копирование](../../../tool_result/commonMain/ToolControls.kt)

## Размеры и обновления

[ToolOutputBody](../commonMain/ToolOutput.kt) занимает ширину родителя. Отступы по умолчанию составляют 8 dp в начале и снизу, 4 dp сверху и в конце. Высоту определяют строки заголовка, текст и вложения. [TranscriptAction](../../../tool_result/commonMain/ToolControls.kt) отводит под копирование 24 dp на компьютере и 48 dp на сенсорном экране. В самостоятельной панели [smoothContentSize](../../../../../motion/motion/commonMain/resize/ContentResize.kt) сглаживает смену размера. Для обновлений одного результата сохраняйте `event.id`. Новый идентификатор создаёт новое состояние панели и диалогов вложений.

## API

### `AuroraToolOutput(event, modifier, services, onAction)`

| Параметр | Тип Kotlin | Обязательный | По умолчанию | Назначение |
| --- | --- | --- | --- | --- |
| `event` | `ToolEvent` | Да | — | Вызов с текущим статусом, операцией, форматом, текстом и файлами. |
| `modifier` | `Modifier` | Нет | `Modifier` | Модификатор внешнего блока вывода. |
| `services` | `ChatServices` | Нет | `ChatServices()` | Сервисы приложения для вложений и диаграмм. |
| `onAction` | `(ChatAction) -> Unit` | Нет | `{}` | Получает действия, которые требуют обработки приложением. |

[Объявление](../commonMain/ToolOutput.kt)
