# AuroraToolOutput

Компонент показывает результат одного вызова инструмента. Используйте его для вывода, который должен оставаться видимым без переключателя, вертикальной оси и истории работы. В [auroraToolResult](../../../tool_result/docs/Specification.md) этот вывод размещён внутри раскрываемой области.

Панель подходит для небольших результатов. Для длинных журналов используйте [расширение списка](../../../tool_result/docs/Specification.md). Оно делит вывод на фрагменты. Автономная панель [ToolOutputBody](../commonMain/ToolOutput.kt) показывает все блоки сразу.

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
        kind = ToolKind.Edit,
        content = listOf(ToolContent.Diff("-val retries = 2\n+val retries = 3", "Settings.kt")),
    ))
}
```

**OUT-01.** Откройте пример diff. Строки добавления и удаления различаются цветами и исходными знаками плюс и минус. [ToolPatch](../commonMain/ToolPatch.kt) отмечает изменённый фрагмент более насыщенным цветом. Кнопка справа от кода копирует весь исходный текст. При вставке сохраняются собственные теги HTML и переводы строк. Служебная разметка в буфер не добавляется. Для обычного текста используйте `ToolContent.Text`, а для исходного кода с подсветкой — `ToolContent.Code`. Длинные строки кода и diff прокручиваются по горизонтали и сохраняют исходные переносы. Текст можно выделить средствами платформы. Desktop-тест `copiesRawDiffFromStandaloneOutput` проверяет отсутствие переключателя, наличие тела и точный текст в буфере обмена. [Рендер и форматы](../commonMain/ToolOutput.kt) · [Desktop-тест](../desktopTest/ToolOutputTest.kt)

## Путь к файлу

Передайте `path` в блоке `Code`, `Text`, `Markdown` или `Diff`. В режиме чтения и правки [ToolFileHeader](../commonMain/ToolFileHeader.kt) выводит путь обычным текстом. Двойной щелчок выделяет слово, третий подряд выделяет весь путь, даже если он перенесён на две строки. Начать выделение можно в свободном месте слева или справа от текста. Чтобы выделить фрагмент, протяните по нему мышью. Нажмите Ctrl+C или Cmd+C для копирования. Путь не открывается. Для патча справа видны два счётчика и пять квадратов. На Desktop [doubleClickSelectsWordAndThirdClickSelectsEntirePath и readPathIsSelectableWithoutOpeningIt](../desktopTest/ToolFileHeaderTest.kt) проверяют выделение и копирование без перехода.

Остальные действия показывают данные без повторения названия операции. При раскрытии «Размышлений» вывод сразу начинается с потокового текста.

## Состав

- [Блок кода](../../../chat_code/docs/Specification.md) подсвечивает исходный код и строки изменений для форматов `Code` и `Diff`.
- [Карточка файла](../../../chat_attachment/docs/Specification.md) появляется на позиции `ToolContent.File`. У `ToolContent.Image` с доступным изображением над карточкой отображается сам рисунок. Нажмите его для просмотра.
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
            content = listOf(
                ToolContent.Markdown("**Проверки пройдены.** [Отчёт](https://example.com/report)"),
                ToolContent.File(ChatFile("report-file", "report.md", "text/markdown", size = 96)),
            ),
        ),
        onAction = onAction,
    )
}
```

Блоки сохраняют порядок `event.content`. В результате появятся форматированный текст, ссылка и отдельная строка файла. При открытии ссылки вызывающая сторона получает действие чата. Для чтения вложений и построения диаграмм передайте `ChatServices` из приложения. При статусе `WorkStatus.Running` Markdown может обновляться по мере получения текста. [Вывод Markdown и файлов](../commonMain/ToolOutput.kt)

## Копирование и пустой результат

**OUT-02.** Нажмите «Копировать» в примере diff и вставьте результат в текстовое поле. Обе строки должны совпасть с `ToolContent.Diff.text`, включая знаки и перенос. Desktop-тест `copiesRawDiffFromStandaloneOutput` проверяет строковое представление буфера. В [превью](Page.kt) выберите «Команда», задайте `command` равным `git diff`. У блока `ToolContent.Console` команда видна в шапке, а кнопка копирует `output`. Очистите поле `content` и нажмите Enter на кнопке. В буфер попадёт `git diff`. В [WorkCopyButton](../../../tool_result/commonMain/ToolControls.kt) строка из одних пробельных символов считается пустой. У непустой строки сохраняются все отступы и переводы строк. После успешного копирования на 1,8 секунды появится галочка. Повторное нажатие продлит подтверждение, смена копируемой строки его сбросит. [copyFeedback](../../../../../motion/motion/commonMain/chat/ToolHoverMotion.kt)

Выберите пустое состояние. Когда в `ToolEvent` нет текста, команды и файлов, компонент показывает пустое состояние. Выберите вариант с файлом. Вложение займёт место пустого состояния. Без текста и команды кнопка копирования отключена. При успешном копировании кнопка сообщает результат вспомогательным технологиям. Tab переводит фокус к доступному действию. Desktop-тест `emptyOutputShowsStatusAndDisablesCopy` проверяет пустое состояние и отключённую кнопку. [Desktop-тест](../desktopTest/ToolOutputTest.kt) · [Копирование](../../../tool_result/commonMain/ToolControls.kt)

## Консоль

Выберите «Команда». Задайте команду и результат. В шапке появится команда, под ней — моноширинный вывод. Для завершённого примера передан код возврата 0, для ошибки — 1. Если `exitCode` отсутствует, в конце нет строки кода. Текст команды в шапке можно выделить отдельно от вывода. Рабочий каталог `workingDirectory` в шапке не отображается. [ToolOutputFragment](../commonMain/ToolOutput.kt) не запускает процесс и не определяет статус по содержимому журнала.

На компьютере наведите указатель на доступную кнопку копирования. [TranscriptAction](../../../tool_result/commonMain/ToolControls.kt) подсветит кнопку, сохранив заливку заголовка. Дождитесь подсказки и переведите на неё указатель через промежуток. Подсказка останется открытой. На Desktop [delayedHintFollowsThePointerAcrossTheGapAndBetweenCopyActions](../../../chat_code/desktopTest/TranscriptActionTest.kt) проверяет этот переход у кнопки вывода внутри результата и неизменность её границ.

## Размеры и обновления

[ToolOutputBody](../commonMain/ToolOutput.kt) занимает ширину родителя. Отступы по умолчанию составляют 8 dp в начале и снизу, 4 dp сверху и в конце. Высоту определяют строки заголовка, текст и вложения. [TranscriptAction](../../../tool_result/commonMain/ToolControls.kt) отводит под копирование 24 dp на компьютере и 48 dp на сенсорном экране. В самостоятельной панели [smoothContentSize](../../../../../motion/motion/commonMain/resize/ContentResize.kt) сглаживает смену размера. Для обновлений одного результата сохраняйте `event.id`. Новый идентификатор создаёт новое состояние панели и диалогов вложений.

В узкой панели заголовок «Проверить макет на 320 dp» остаётся в строке вызова. В результате «320 dp» число и единица помещаются на одной строке. [nestedCallAndOutputKeepTheNumberWithItsUnit](../../tool_call/desktopTest/ToolCallTest.kt) проверяет это на Desktop в обеих темах.

## OUT-03. Подпись текстового результата

Передайте `ToolEvent` с `detailLabel = "Файл: report.md"` и первым блоком `ToolContent.Text("Готово")`. В одной панели сверху видны подпись, кнопка копирования и разделитель по нижнему краю строки. При стандартных настройках Desktop сверху 4 dp, область кнопки 24 dp, под последней строкой 8 dp. Две строки результата высотой по 20 dp вместе с подписью занимают 76 dp. Длинная подпись переносится рядом с кнопкой.

Нажмите кнопку и вставьте текст в редактор. Ожидается только `Готово`. Подпись можно выделить отдельно. Явный `path` выводится как выделяемый текст. В режиме `Read` поддерживается прежняя запись из двух текстовых блоков, если первый содержит только имя файла с расширением, а второй содержит текст. Эти блоки дают такую же панель. Две самостоятельные строки результата, путь с отдельными метаданными или другие виды операций сохраняют собственные панели.

Сверьте [ToolOutputTest](../desktopTest/ToolOutputTest.kt) и повторите с длинным [выводом](../../../tool_result/docs/Specification.md).

## API

### `AuroraToolOutput(event, modifier, services, onAction)`

| Параметр | Тип Kotlin | Обязательный | По умолчанию | Назначение |
| --- | --- | --- | --- | --- |
| `event` | `ToolEvent` | Да | — | Вызов с текущим статусом и упорядоченными блоками [ToolContent](../../../tool_result/docs/Specification.md). |
| `modifier` | `Modifier` | Нет | `Modifier` | Модификатор внешнего блока вывода. |
| `services` | `ChatServices` | Нет | `ChatServices()` | Сервисы приложения для вложений и диаграмм. |
| `onAction` | `(ChatAction) -> Unit` | Нет | `{}` | Получает действия, которые требуют обработки приложением. |

[Объявление](../commonMain/ToolOutput.kt)
