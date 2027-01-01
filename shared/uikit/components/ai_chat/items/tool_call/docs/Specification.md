# Вызов инструмента

`AuroraToolCall` показывает отдельную операцию в истории агента. Строка сообщает статус и запрашивает раскрытие. Родитель решает, какой результат показать. Чтобы вывести код, текст или файлы под заголовком в общей ленте, используйте [LazyListScope.auroraToolResult](../../../tool_result/docs/Specification.md).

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
    val event = ToolEvent("read", "NotesList.tsx", WorkStatus.Completed, kind = ToolKind.Read)
    var open by remember { mutableStateOf(false) }
    Column {
        AuroraToolCall(event, open, onExpandedChange = { open = it })
        if (open) BasicText("Загружено 5 заметок")
    }
}
```

Нажмите название. Пример покажет подпись о загруженных заметках. Уберите условие `if (open)` вместе с подписью. Стрелка по-прежнему повернётся при нажатии. Если заменить обработчик на `{}`, стрелка останется на месте. [AuroraToolCall](../commonMain/AuroraToolCall.kt) запрашивает `!expanded`, а владелец хранит новое значение и показывает содержимое `event.content`.

[ToolKind.callAppearance](../commonMain/AuroraToolCall.kt) выбирает иконку из [AuroraIcons](../../../../../icons/icons/docs/IconsDemo.kt) и подпись по `event.kind`. В свойствах примера выберите `kind` → `delete`. Заголовок «Удаление · cache.tmp» уже содержит действие. Замените `title` на `cache.tmp` и убедитесь, что при достаточной ширине компонент сам добавляет «Удаление» ровно один раз.

| Тип операции | Иконка Aurora | Пример заголовка |
| --- | --- | --- |
| `Read` | `FileText` | `NotesList.tsx` |
| `Edit` | `FilePenLine` | `Settings.kt` |
| `Delete` | `Trash2` | Удаление · `cache.tmp` |
| `Move` | `FolderInput` | `old.kt → new.kt` |
| `Search` | `SearchOutline` | `ToolContent` |
| `Execute` | `Terminal` | `gradle check` |
| `Think` | `Brain` | Размышления |
| `Fetch` | `Globe` | Загрузка документации |
| `SwitchMode` | `ArrowLeftRight` | Переход к планированию |
| `Other` | `Wrench` | Проверка окружения |

[ToolEvent.heading](../commonMain/AuroraToolCall.kt) сохраняет заданное название, включая путь к файлу. Для файлового действия с пустым или общим названием строка берёт имя файла из пути в `Diff`, `File` или `Image`. Из списка файлов нельзя определить направление перемещения, поэтому при переименовании передайте оба имени в заголовке.

Если название уже содержит операцию, строка показывает её один раз. Например, «Удаление · cache.tmp» остаётся без дополнительной подписи слева. При смене языка [правила разбора заголовка](../commonMain/ToolHeading.kt) распознают и прежнюю локализованную подпись, и тип ACP. Название файла `delete-cache.kt` остаётся целым. [ToolHeadingTest](../commonTest/ToolHeadingTest.kt) проверяет разделители и пути, а [titlesAlreadyNamingAnOperationNeverGainASecondLabel](../desktopTest/ToolCallTest.kt) проверяет результат на всех языках.

У `Execute` в заголовок попадает первая непустая строка команды из `Console`. Если команды нет, виден переданный заголовок. У `Execute` текст строки вызова не выделяется. Чтобы выделить команду, раскройте результат. [titlesUseExplicitFileNamesAndTheFirstNonblankCommandLine](../desktopTest/ToolCallTest.kt) проверяет на Desktop оба варианта, имена файлов и отсутствие повторного префикса.

У `Think` один локализованный заголовок «Размышления». При наведении появляется только стрелка. Передайте полный текст в [AuroraThinking](../../thinking/docs/Specification.md) или используйте [результат инструмента](../../../tool_result/docs/Specification.md), чтобы под заголовком появилось двухстрочное превью.

[arrowAndKeyboardRequestExternalStateWithoutRenderingOutput](../desktopTest/ToolCallTest.kt) проверяет на Desktop нажатие в зоне стрелки, повторный запрос с неизменённым внешним значением и отсутствие автоматически созданного вывода.

## TCL-02. Чтение ошибки и узкая ширина

```kotlin
@Composable
fun DisabledCallRow() {
    val event = ToolEvent("check", "Проверить заголовок в панели при ширине 320 dp",
        WorkStatus.Failed, kind = ToolKind.Search)
    AuroraToolCall(event, false, {}, Modifier.width(320.dp), enabled = false)
}
```

Оставьте указатель в стороне. Маркер ошибки виден слева. Наведите указатель, чтобы увидеть статус справа. При `enabled = false` стрелка скрыта и нажатие не отправляет запрос. Поменяйте `Failed` на `Completed`, затем сравните цвет маркера и подписи. В [WorkStatus](../../../../../composer/agent-chat/commonMain/ChatModel.kt) также есть ожидание `Waiting`, выполнение `Running` и остановка `Stopped`. Вспомогательным технологиям статус доступен постоянно, у активной строки они получают и состояние раскрытия.

[ToolLabels](../commonMain/ToolLabels.kt) оставляет одну строку. Если места мало, сначала скрывается префикс операции. У длинного заголовка [fadeOverflow](../commonMain/ToolLabels.kt) плавно снижает непрозрачность текста к правому краю. Заголовок сохраняет исходную строку без многоточия. В раскрытом результате можно прочитать полное название.

При наведении или фокусе с клавиатуры [toolHover](../../../../../motion/motion/commonMain/chat/ToolHoverMotion.kt) сначала выделяет место для самой длинной локализованной подписи статуса и стрелки, затем проявляет их. При уходе указателя порядок обратный. Начало названия и границы строки остаются на месте. При нулевой длительности `Aurora.motion.fast` переход и поворот стрелки происходят сразу.

[ToolCallItem](../commonMain/AuroraToolCall.kt) заполняет ширину родителя. У отдельной строки минимальная высота 24 dp на компьютере и 48 dp на сенсорном экране. Начальный отступ равен 18 или 40 dp соответственно. Под значок отведено 14 dp по ширине. Зазор до названия и конечный отступ следуют `Aurora.spacing.small`. Сенсорная раскладка показывает элементы управления сразу. Изменение размера отдельной строки проходит через [smoothContentSize](../../../../../motion/motion/commonMain/resize/ContentResize.kt).

Откройте вложенный вызов «Проверить макет на 320 dp» в истории шириной 256 dp. [ToolLabels](../commonMain/ToolLabels.kt) оставляет место для названия до измерения статуса. Наведите указатель и откройте результат. Число и единица должны оставаться вместе в названии и коротком результате «320 dp». На Desktop [nestedCallAndOutputKeepTheNumberWithItsUnit](../desktopTest/ToolCallTest.kt) сверяет строки и границы до и после наведения в обеих темах.

## TCL-03. Выделение и клавиатура

В первом примере протяните мышью по названию. [selectableDisclosure](../../../../../composer/agent-chat/commonMain/messages/SelectableDisclosure.kt) отменяет нажатие без выделения текста кнопки. Одиночное нажатие основной кнопкой без перемещения более 2 dp активирует строку при отпускании. Выход за пределы цели отменяет активацию. Сенсорная раскладка использует системное действие Aurora. Клик не добавляет обводку.

Tab и Shift+Tab перемещают фокус между доступными действиями. На компьютере Enter, цифровой Enter и пробел активируют строку один раз при отпускании. Фокус нажатой кнопки компонент самостоятельно не перемещает. Esc и стрелки не переключают состояние. Сенсорная раскладка описана по обработчику. В [Examples.kt](Examples.kt) можно переключить доступность и положение стрелки.

Проверки Desktop охватывают следующие сценарии.

- [narrowFailureKeepsStatusInSemanticsAndDragDoesNotToggle](../desktopTest/ToolCallTest.kt) проверяет состояние ошибки, наведение, отмену и нажатие.
- [scaledTitlesKeepSourceAndOneLineOnHover](../desktopTest/ToolCallTest.kt) сверяет исходный текст, одну строку и её положение при ширине от 320 до 1280 dp и масштабе шрифта от 1 до 1,6.
- [allKindsKeepTheFullSourceAndOnlyThinkingHidesTheHoverStatus](../desktopTest/ToolCallTest.kt) проверяет затухание длинных заголовков без многоточия, единый заголовок размышлений и статус для каждого типа действия.
- [draggingTheButtonDoesNotCopyItsLabel](../desktopTest/ToolCallTest.kt) проверяет, что после перетаскивания по кнопке её название не попадает в буфер обмена.

## TCL-04. Свободная ширина подписи

Наведите указатель сначала на короткое название, затем на свободную часть той же строки. Текст занимает всю область от префикса до места под статус. Когда появляется статус, правый край области сдвигается, а первый символ, иконка, маркер и высота строки остаются на месте. При уходе доступная ширина восстанавливается. Для длинного названия правый край плавно затухает. Скопированный фрагмент сохраняет исходные символы.

Проверьте строку в [результате инструмента](../../../tool_result/docs/Specification.md) на узкой и широкой панели. [MessageHoverCaptureTest](../../../../../composer/agent-chat/desktopTest/MessageHoverCaptureTest.kt) проходит путь между заголовком, вызовом, кнопкой копирования и размышлением. Выделение текста при протягивании сохраняет состояние вызова.

## Публичный API

[AuroraToolCall(event, expanded, onExpandedChange, modifier, enabled)](../commonMain/AuroraToolCall.kt)

| Параметр | Назначение | Тип Kotlin | Обязателен | По умолчанию |
| --- | --- | --- | --- | --- |
| `event` | Данные текущего вызова, в том числе заголовок, тип операции и статус | `ToolEvent` | Да | — |
| `expanded` | Положение стрелки и текущее раскрытие владельца | `Boolean` | Да | — |
| `onExpandedChange` | Запрос противоположного значения при активации | `(Boolean) -> Unit` | Да | — |
| `modifier` | Внешнее размещение и ограничения строки | `Modifier` | Нет | `Modifier` |
| `enabled` | Разрешение на переключение | `Boolean` | Нет | `true` |
