# Вызов инструмента

`AuroraToolCall` показывает отдельную операцию в истории агента. Строка сообщает статус и запрашивает раскрытие. Родитель решает, какой результат показать. Если нужно сразу вывести код, текст или файлы под заголовком, используйте [AuroraToolResult](../../../tool_result/docs/Specification.md).

```kotlin
import androidx.compose.runtime.*
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.text.BasicText
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import ru.aequicor.uikit.chat.ToolEvent
import ru.aequicor.uikit.chat.ToolKind
import ru.aequicor.uikit.chat.WorkStatus
import ru.aequicor.uikit.components.ai_chat.items.AuroraToolCall

@Composable
fun StandaloneCallRow() {
    var open by remember { mutableStateOf(false) }
    val event = ToolEvent("call", "Проверить ширину 320 dp", WorkStatus.Completed)
    AuroraToolCall(event, open, { open = it })
}
```

На компьютере наведите указатель на строку. Справа появятся статус и стрелка. Щёлкните стрелку дважды. Её направление следует за `open`, даже если у события нет вывода. Отдельная строка не запускает инструмент.

## TCL-01. Кто управляет раскрытием

```kotlin
@Composable
fun CallWithCustomResult() {
    val event = ToolEvent("read", "NotesList.tsx", WorkStatus.Completed,
        details = "Загружено 5 заметок", tool = ToolKind.Read)
    var open by remember { mutableStateOf(false) }
    Column {
        AuroraToolCall(event, open, onExpandedChange = { open = it })
        if (open) BasicText(event.details)
    }
}
```

Нажмите название. Под ним появится вывод, который добавляет условие в примере. Уберите строку `if (open) BasicText(event.details)`. Стрелка продолжит работать. При пустом обработчике `{}` она сохранит направление, потому что [AuroraToolCall](../commonMain/AuroraToolCall.kt) передаёт `!expanded` до обновления состояния владельцем. Поля `details`, `kind`, `files` и `command` сами по себе не создают панель.

Тип операции задаёт [ToolKind.callAppearance](../commonMain/AuroraToolCall.kt). `Call` показывает общий вызов. `File`, `Read`, `Edit`, `Delete` и `Move` обозначают файл и операции с ним. `Search` и `Command` обозначают поиск и команду. `Reasoning` использует отдельный значок и заголовок без обычного префикса. Для самого текста размышлений есть [AuroraThinking](../../thinking/docs/Specification.md).

[arrowAndKeyboardRequestExternalStateWithoutRenderingOutput](../desktopTest/ToolCallTest.kt) проверяет на Desktop нажатие в зоне стрелки, повторный запрос с неизменённым внешним значением и отсутствие автоматически созданного вывода.

## TCL-02. Чтение ошибки и узкая ширина

```kotlin
@Composable
fun DisabledCallRow() {
    val event = ToolEvent("check", "Проверить переносы в панели при ширине 320 dp",
        WorkStatus.Failed, tool = ToolKind.Search)
    AuroraToolCall(event, false, {}, Modifier.width(320.dp), enabled = false)
}
```

Оставьте указатель в стороне. Ошибка остаётся видимой, нажатие не отправляет запрос. Замените `Failed` на `Completed` и сравните вид при наведении. Остальные значения [WorkStatus](../../../../../composer/agent-chat/commonMain/ChatModel.kt) обозначают ожидание `Waiting`, работу `Running` и остановку `Stopped`. Вспомогательные технологии получают статус и, у доступной строки, состояние раскрытия. Отключённый вызов сохраняет место стрелки, но саму стрелку не показывает. При наведении по-прежнему можно прочитать статус.

[ToolLabels и keepUnitsTogether](../commonMain/ToolLabels.kt) сохраняют исходный пробел при выделении и копировании. Если число и единица разделились при переносе, колонка названия сужается так, чтобы перенести число вместе с единицей. Это работает, пока сама группа помещается по ширине. При недостатке места сначала скрывается префикс операции. Название переносится, а статус выравнивается по первой строке. Для длинного текста заранее резервируется место под самую широкую локализованную подпись статуса. При коротком названии [toolHover](../../../../../motion/motion/commonMain/chat/ToolHoverMotion.kt) сначала выделяет место, затем проявляет действия. При уходе указателя порядок обратный. При нулевой длительности `Aurora.motion.fast` переход и поворот стрелки происходят сразу.

[ToolCallItem](../commonMain/AuroraToolCall.kt) заполняет ширину родителя. Высота от 24 dp на компьютере и 48 dp в сенсорной раскладке. Начальный отступ 18 или 40 dp соответственно. Значок занимает 14 dp по ширине. Стандартный зазор до названия и конечный отступ по 8 dp. На сенсорном экране статус и стрелка доступной операции видны без наведения. При переносе значок и маркер ориентируются на первую строку. Отдельный вызов меняет высоту через [smoothContentSize](../../../../../motion/motion/commonMain/resize/ContentResize.kt). Внешнее расположение задаёт родитель.

## TCL-03. Выделение и клавиатура

В первом примере протяните мышью по названию. [selectableDisclosure](../../../../../composer/agent-chat/commonMain/messages/SelectableDisclosure.kt) оставляет жест выделению. Одиночное нажатие основной кнопкой без перемещения более 2 dp активирует строку при отпускании. Выход за пределы цели отменяет активацию. Сенсорная раскладка использует системное действие Aurora. Клик не добавляет обводку.

Tab и Shift+Tab перемещают фокус между доступными действиями. На компьютере Enter, цифровой Enter и пробел активируют строку один раз при отпускании. Фокус нажатой кнопки компонент самостоятельно не перемещает. Esc и стрелки не переключают состояние. [narrowFailureStaysVisibleAndDragDoesNotToggle](../desktopTest/ToolCallTest.kt) проверяет на Desktop недоступную строку, видимость ошибки, связку числа и единицы, выделение и последующий клик. [scaledTitlesKeepSourceSpacesAndUnitsOnHover](../desktopTest/ToolCallTest.kt) сверяет исходные символы, номера строк начала и конца `320 dp` и границы при наведении в окне Desktop. В тесте ширина меняется от 320 до 1280 dp, масштаб шрифта от 1 до 1,6. [selectionCopiesTheOriginalSpacesAcrossLines](../desktopTest/ToolCallTest.kt) выделяет заголовок мышью и сравнивает содержимое тестового буфера обмена с исходной строкой. Поведение сенсорной раскладки описано по обработчику. В [Examples.kt](Examples.kt) можно переключить доступность и положение стрелки.

## Публичный API

[AuroraToolCall(event, expanded, onExpandedChange, modifier, enabled)](../commonMain/AuroraToolCall.kt)

| Параметр | Назначение | Тип Kotlin | Обязателен | По умолчанию |
| --- | --- | --- | --- | --- |
| `event` | Данные текущего вызова, в том числе заголовок, тип операции и статус | `ToolEvent` | Да | — |
| `expanded` | Положение стрелки и текущее раскрытие владельца | `Boolean` | Да | — |
| `onExpandedChange` | Запрос противоположного значения при активации | `(Boolean) -> Unit` | Да | — |
| `modifier` | Внешнее размещение и ограничения строки | `Modifier` | Нет | `Modifier` |
| `enabled` | Разрешение на переключение | `Boolean` | Нет | `true` |
