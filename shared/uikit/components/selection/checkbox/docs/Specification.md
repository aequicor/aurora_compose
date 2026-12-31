# Флажок AuroraCheckbox

Флажок позволяет отметить один файл или сразу несколько пунктов. Если часть группы уже выбрана, общий флажок показывает черту. Владелец экрана хранит данные, а [AuroraCheckbox](../commonMain/AuroraCheckbox.kt) сообщает ему следующее значение.

```kotlin
import androidx.compose.runtime.*
import androidx.compose.ui.unit.dp
import ru.aequicor.uikit.components.selection.AuroraCheckbox

@Composable
fun IncludeFiles() {
    var includeFiles by remember { mutableStateOf(false) }
    AuroraCheckbox("Включить файлы", includeFiles, { includeFiles = it })
}
```

Нажмите подпись или сам квадрат. Появится галочка. Повторное нажатие снимет её. До передачи нового значения через `checked` отметка сохраняет прежнее состояние. Этот порядок проверяет [mixedAlwaysRequestsOnAndWaitsForTheOwner](../desktopTest/AuroraCheckboxTest.kt) на Compose Desktop.

## Выбор группы

В этом примере используются импорты из первого блока. Начальное состояние группы частичное. Нажмите «Все файлы», затем снимите отметку с одного из двух пунктов. Сначала оба пункта получат галочки, затем на месте общей галочки снова появится черта.

```kotlin
@Composable
fun FileSelection() {
    var images by remember { mutableStateOf(true) }
    var documents by remember { mutableStateOf(false) }
    androidx.compose.foundation.layout.Column {
        AuroraCheckbox(
            label = "Все файлы",
            checked = images && documents,
            onCheckedChange = {
                images = it
                documents = it
            },
            indeterminate = images != documents,
        )
        AuroraCheckbox("Изображения", images, { images = it })
        AuroraCheckbox("Документы", documents, { documents = it })
    }
}
```

[Обработчик triStateToggleable](../commonMain/AuroraCheckbox.kt) передаёт `true` для пустой и частичной отметок, `false` для полной. Частичная отметка имеет приоритет при любом значении `checked`. Логика изменения дочерних пунктов находится в [CheckboxGroupExample](Examples.kt).

## Когда выбор недоступен

В первом примере замените вызов на `AuroraCheckbox("Включить файлы", includeFiles, { includeFiles = it }, enabled = false, targetSize = 48.dp)`. Отключённая строка сохраняет значение и приглушает подпись. Нажатие не вызывает обработчик. В [CheckboxLockExample](Examples.kt) доступность второго пункта зависит от первого.

Строка образует одну цель с ролью флажка. Диктор получает подпись, доступность и состояние выбора. Tab и Shift+Tab пропускают отключённый пункт. Пробел и Enter активируют доступный пункт. Нажатие мышью и касание не добавляют рамку. Клавиатурный индикатор поставляет тема. Это проверяют тесты Desktop [tabSkipsDisabledRowAndKeyboardActivationFiresOnce и pointerLeavesRowEdgeUntouchedWhileTabShowsKeyboardFocus](../desktopTest/AuroraCheckboxTest.kt).

## Размеры и движение

Квадрат занимает 18 × 18 dp, знак внутри него 12 × 12 dp. Базовый промежуток перед подписью составляет 8 dp, поля сверху и снизу по 4 dp. Текст переносится по доступной ширине, строка растёт по высоте. В [демонстрации](Page.kt) отведено место под самый длинный перевод. Ширина этой области может превышать ширину самого флажка.

[CheckboxMark](../commonMain/AuroraCheckbox.kt) использует форму `small`, палитру темы и стандартный контур пустого квадрата. При наведении на подпись или знак [ControlMotion.tint](../../../../motion/motion/commonMain/controls/ControlMotion.kt) меняет только заливку внутри знака. Для пустого флажка используется основной цвет текста, для выбранного и частичного — цвет галочки. При наведении непрозрачность слоя составляет 8%, при нажатии — 16%. При уходе указателя возвращается прежняя заливка. У отключённой строки реакции нет. Проверка [hoverOverLabelChangesOnlyTheMarkAndRestoresItsFill](../desktopTest/AuroraCheckboxTest.kt) сравнивает цвет знака и размеры строки в обеих темах.

При удержании [Press.Compact](../../../../motion/motion/commonMain/press/Press.kt) уменьшает знак до 90% без сдвига подписи. При сокращённом движении знак сохраняет размер. В [themeControlsShapeSpacingAndTouchHeightWithoutPerRowOverrides](../desktopTest/AuroraCheckboxTest.kt) смена темы и настроек родителя меняет палитру, отступы и минимальную высоту сразу для нескольких строк.

## Параметры AuroraCheckbox

[Сигнатура и реализация](../commonMain/AuroraCheckbox.kt)

| Параметр | Тип | Обязателен | По умолчанию | Назначение |
| --- | --- | --- | --- | --- |
| `label` | `String` | Да | — | Видимая подпись и доступное имя строки. |
| `checked` | `Boolean` | Да | — | Текущее значение владельца. |
| `onCheckedChange` | `(Boolean) -> Unit` | Да | — | Получает предложенное значение при активации. |
| `modifier` | `Modifier` | Нет | `Modifier` | Ограничения, внешние отступы и семантика строки. |
| `indeterminate` | `Boolean` | Нет | `false` | Показывает частичный выбор вместо значения `checked`. |
| `enabled` | `Boolean` | Нет | `true` | Разрешает нажатие и клавиатурную активацию. |
| `targetSize` | `Dp` | Нет | `if (LocalAuroraPreferences.current.touchLayout ?: getPlatform().usesTouchLayout) 48.dp else 32.dp` | Минимальная высота строки. При отсутствии настройки используется режим платформы. |
