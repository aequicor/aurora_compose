# AuroraChatCode

Показывает исходный код или патч одного файла в той же панели, что и [правка в результате инструмента](../../tool_result/docs/Specification.md). Для самостоятельного блока вызовите `AuroraChatCode`. Для раскрываемой строки и длинной ленты используйте `auroraToolResult`. Оба используют [ToolOutputFragment](../../items/tool_output/commonMain/ToolOutput.kt).

## Код и копирование

```kotlin
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp
import ru.aequicor.uikit.components.ai_chat.*

@Composable
fun RetrySample() {
    AuroraChatCode(
        source = "val retries = 3\nfun ready(value: Int) = value <= retries",
        language = "kotlin",
    )
}
```

Выделите мышью часть строки. Действие копирования выделения передаёт выделенный текст средствами платформы. Если нажать кнопку справа от кода, в буфер попадёт весь исходник, включая переносы и пробелы. Подтверждение меняет значок на галочку в той же области и объявляется через семантику. Для клавиатуры перейдите к кнопке через Tab и нажмите Enter. Если `source` содержит только пробельные символы, кнопка отключена. При пустом `language` заголовок берёт подпись «Код» из AuroraStrings. Desktop-тест `keyboardCopiesUnmodifiedTextAndReportsCompletion` проверяет вызов обработчика с исходными CRLF и пробелами, а также семантику успешного копирования. [HighlightedCode и ChatCodeCopyButton](../commonMain/ChatCode.kt) · [Desktop-тест](../desktopTest/ChatCodeTest.kt)

## Diff и прокрутка

```kotlin
@Composable
fun RetryDiff(patch: String) {
    AuroraChatCode(source = patch, path = "src/config/Settings.kt", language = "diff", maxHeight = 120.dp)
}
```

Дважды щёлкните по `config`, чтобы выделить слово. Третий щелчок выделит весь путь `src/config/Settings.kt`. Протягивание мышью выделяет часть пути. Ctrl+C или Cmd+C копирует выделение. Кнопка справа копирует сам патч. Если опустить `path`, шапка берёт имя файла из заголовка патча, затем использует подпись языка. [ToolFileHeader](../../items/tool_output/commonMain/ToolFileHeader.kt) показывает путь, счётчики и соотношение добавлений и удалений. [ToolPatch](../../items/tool_output/commonMain/ToolPatch.kt) показывает номера строк для фрагментов с координатами.

В паре строк `- val retries = 1` и `+ val retries = 3` более насыщенная заливка отмечает только `1` и `3`. Если добавился аргумент, выделяются запятая, пробел и сам аргумент. В буфер попадает исходный патч. [Сравнение фрагментов](../../../../composer/agent-chat/commonMain/InlineDiff.kt) и [отрисовка](../../items/tool_output/commonMain/ToolPatch.kt) общие для блока кода и вывода инструмента.

Передайте патч с контекстом и строками, начинающимися с `@@`, `+` и `-`. Заголовки изменений получают информационный цвет. Добавленные и удалённые строки различаются знаком, цветом текста и заливкой. Значение `patch` включает ту же подсветку. Для проверки на узком экране задайте ширину контейнера 320 dp и передайте длинный многострочный патч. Тело прокручивается в пределах `maxHeight`, заголовок остаётся доступным. Длинная строка прокручивается по горизонтали, её границы и форматирование сохраняются. Desktop-тест `additionsAndRemovalsKeepTheirSurfaceColorsInMonochrome` проверяет на растровом снимке обе заливки в светлой и тёмной монохромной теме. [codePreview и AuroraChatCode](../commonMain/ChatCode.kt) · [Desktop-тест](../desktopTest/ChatCodeTest.kt)

На компьютере наведите указатель на кнопку копирования. Подсветится только кнопка, а через 600 мс появится подсказка. Переведите указатель через промежуток на подсказку. Она останется видимой. Если перейти на кнопку клавишей Tab, Escape скроет подсказку и оставит фокус на кнопке. Затем Enter скопирует код. Во время подтверждения подсказка скрыта. [TranscriptAction](../../tool_result/commonMain/ToolControls.kt) · [workTooltipVisible](../../../../motion/motion/commonMain/chat/ToolHoverMotion.kt) · [TooltipAnchor](../../../tooltip/commonMain/AuroraTooltip.kt)

На Desktop [delayedHintFollowsThePointerAcrossTheGapAndBetweenCopyActions и keyboardDismissesTheHintAndCanStillCopy](../desktopTest/TranscriptActionTest.kt) проверяют заливку кнопок в обеих темах, переход между подсказками и копирование после Escape.

## Обработчик копирования

В первом примере замените вызов на следующий и передайте операцию из окружения приложения. Она может приостанавливаться, пока идёт запись. Например, песочница может сохранять полученный текст в переменную состояния.

```kotlin
@Composable
fun CustomCode(copy: suspend (String) -> Unit) {
    AuroraChatCode(
        source = "val retries = 3",
        language = "kotlin",
        onCopy = { original -> copy(original) },
    )
}
```

Пусть обработчик при первом вызове выбрасывает обычное исключение, а при втором завершится успешно. В первом случае появится сообщение об ошибке, а повторное нажатие позволит скопировать текст снова. Пока операция ожидает завершения, кнопка отключена. После успеха ошибка скрыта. При отмене корутины сообщение об ошибке не появляется. Desktop-тест `blankDisablesCopyAndFailureCanBeRetried` проверяет недоступность кнопки для пустого блока, видимость ошибки и её исчезновение после повтора. [Управление копированием](../commonMain/ChatCode.kt) · [Desktop-тест](../desktopTest/ChatCodeTest.kt)

## Размеры и движение

Моноширинный текст, рамка и обычная заливка наследуются от Aurora. Вывод ошибки меняет высоту блока через общую пружину Motion. При нулевой длительности `Aurora.motion.normal` высота обновляется сразу. Галочка подтверждает копирование на месте кнопки. Таймер подтверждения общий с другими действиями чата. [Рамка и статус](../commonMain/ChatCode.kt) · [Переход размера](../../../../motion/motion/commonMain/chat/DecisionPanelMotion.kt) · [Обратная связь копирования](../../../../motion/motion/commonMain/chat/ToolHoverMotion.kt)

## Условия приёмки

- **CODE-01.** Откройте изменение в обеих палитрах. Добавления и удаления сохраняют цвет и знак. На Desktop [additionsAndRemovalsKeepTheirSurfaceColorsInMonochrome](../desktopTest/ChatCodeTest.kt) сравнивает пиксели строк в монохромном режиме.
- **CODE-02.** Скопируйте код с клавиатуры и сравните с исходником, включая переводы строк. Для пустого блока действие недоступно. [keyboardCopiesUnmodifiedTextAndReportsCompletion и blankDisablesCopyAndFailureCanBeRetried](../desktopTest/ChatCodeTest.kt) проверяют эти сценарии на Desktop.
- **CODE-03.** Откройте многострочный пример в узком окне и прокрутите текст до конца. Шапка и кнопка копирования остаются на месте. Область прокрутки задаёт [ToolOutputFragment](../../items/tool_output/commonMain/ToolOutput.kt).
- **CODE-04.** Дважды щёлкните по слову, затем щёлкните ещё раз, чтобы выделить весь путь. [doubleClickSelectsWordAndThirdClickSelectsEntirePath](../../items/tool_output/desktopTest/ToolFileHeaderTest.kt) проверяет содержимое буфера после второго и третьего щелчков и отсутствие перехода на Desktop.

## API

### `AuroraChatCode(source, modifier, language, maxHeight, onCopy)`

| Параметр | Тип Kotlin | Обязательный | По умолчанию | Назначение |
| --- | --- | --- | --- | --- |
| `source` | `String` | Да | — | Исходник для отображения, выделения и передачи кнопкой копирования. |
| `modifier` | `Modifier` | Нет | `Modifier` | Модификатор блока, включая область сообщения об ошибке. |
| `language` | `String` | Нет | `""` | Подпись языка. Значения `diff` и `patch` включают подсветку изменений без учёта регистра. |
| `maxHeight` | `Dp` | Нет | `280.dp` | Верхний предел высоты прокручиваемой области без заголовка. |
| `onCopy` | `(suspend (String) -> Unit)?` | Нет | `null` | Операция записи всего исходника. При `null` компонент использует системный буфер. Возврат подтверждает успех, а исключение показывает ошибку. |

[Объявление AuroraChatCode](../commonMain/ChatCode.kt)

### [`AuroraChatCode(source, path, modifier, language, maxHeight, onCopy)`](../commonMain/ChatCode.kt)

| Параметр | Тип Kotlin | Обязательный | По умолчанию | Назначение |
| --- | --- | --- | --- | --- |
| `source` | `String` | Да | — | Исходник для отображения, выделения и передачи кнопкой копирования. |
| `path` | `String` | Да | — | Путь в шапке. Если строка пустая, используется имя из заголовка патча или подпись языка. |
| `modifier` | `Modifier` | Нет | `Modifier` | Модификатор блока, включая область сообщения об ошибке. |
| `language` | `String` | Нет | `""` | Подпись языка. Значения `diff` и `patch` включают подсветку изменений без учёта регистра. |
| `maxHeight` | `Dp` | Нет | `280.dp` | Верхний предел высоты прокручиваемой области без заголовка. |
| `onCopy` | `(suspend (String) -> Unit)?` | Нет | `null` | Операция записи всего исходника. При `null` компонент использует системный буфер. Возврат подтверждает успех, а исключение показывает ошибку. |
