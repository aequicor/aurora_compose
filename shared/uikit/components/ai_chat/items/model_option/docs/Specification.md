# AuroraModelOption

Строка выбора движка, модели или уровня рассуждения. Используйте эту строку внутри [родительского компонента](../../../model_picker/docs/Specification.md) или собственной области выбора.

## Основной сценарий

```kotlin
import androidx.compose.runtime.*
import ru.aequicor.uikit.components.ai_chat.items.AuroraModelOption

@Composable
internal fun ModelOptionExample() {
    val label = "Локальная модель"
    var selected by remember { mutableStateOf(false) }
    AuroraModelOption(name = label, selected = selected, onChoose = { selected = !selected }, enabled = true)
}
```

**MOP-01.** Нажмите «Локальная модель». После обновления `selected` появятся заливка и галочка. Desktop-тест `itemDispatchesActivation` проверяет изменение семантического состояния выбора. [Тест](../desktopTest/ModelOptionTest.kt) Вызывающая сторона обновляет выбранный вариант сразу после `onChoose`. [Исходник](../commonMain/AuroraModelOption.kt)

## Второй сценарий

```kotlin
@Composable
internal fun ModelOptionAlternativeExample() {
    val label = "Управляемая модель"
    var selected by remember { mutableStateOf(true) }
    AuroraModelOption(name = label, selected = selected, onChoose = { selected = !selected }, enabled = false)
}
```

**MOP-02.** Откройте пример «Управляемая модель». Выбор сохраняется при `enabled = false`, а строка становится недоступной для активации. Desktop-тест `itemDispatchesActivation` проверяет сохранение выбора после отключения. Если видимого имени недостаточно для идентификации, передайте полное `accessibleLabel`. Desktop-тест `wrappedOptionKeepsItsHeightAndSkipsDisabledInput` проверяет доступное имя и отсутствие вызовов при клике и касании выключенной строки. [Тесты](../desktopTest/ModelOptionTest.kt)

## Размеры и клавиатура

Подпись переносится в доступной ширине. Если появление галочки может вызвать перенос, строка заранее отводит под неё 14 dp. При смене выбора сохраняются переносы и высота. Цвет, отступы и текст наследуются из `AuroraTheme`. Нажмите Tab для перехода к доступной строке и активируйте её клавишей Enter или пробелом. Desktop-тест `wrappedOptionKeepsItsHeightAndSkipsDisabledInput` проверяет высоту строки с длинной подписью до и после активации мышью и пробелом. [Тест](../desktopTest/ModelOptionTest.kt) [Исходник](../commonMain/AuroraModelOption.kt)

## API

### `AuroraModelOption(name, selected, onChoose, modifier, enabled, accessibleLabel)`

| Параметр | Тип Kotlin | Обязательный | По умолчанию | Назначение |
| --- | --- | --- | --- | --- |
| `name` | `String` | Да | — | Отображаемый текст. |
| `selected` | `Boolean` | Да | — | Указывает текущий выбор. |
| `onChoose` | `() -> Unit` | Да | — | Действие при активации. |
| `modifier` | `Modifier` | Нет | `Modifier` | Модификатор строки. |
| `enabled` | `Boolean` | Нет | `true` | Разрешает активацию. |
| `accessibleLabel` | `String` | Нет | `name` | Название для вспомогательных технологий. |

[Объявление](../commonMain/AuroraModelOption.kt)
