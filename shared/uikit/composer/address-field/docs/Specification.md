# Поле адреса

[AddressField](../commonMain/AddressField.kt) подходит для строки адреса перед открытием страницы в приложении. Поле проверяет простые признаки HTTPS и даёт убрать адрес целиком. Приложение хранит строку и решает, можно ли переходить по ней. Сетевая проверка и навигация остаются у приложения.

## Ввод и очистка

Используйте этот пример внутри `AuroraTheme`. Параметр `value` определяет отображаемый адрес. Запись в `url` внутри `onValueChange` возвращает полю новое значение при вводе, вставке и очистке.

```kotlin
import androidx.compose.runtime.*
import androidx.compose.foundation.layout.widthIn
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import ru.aequicor.uikit.composer.AddressField

@Composable
fun AddressExample() {
    var url by remember { mutableStateOf("") }
    AddressField(url, { url = it }, "Адрес", "Очистить адрес", "Нужен адрес HTTPS")
}
```

Откройте пример, введите `https://example.org` и нажмите «Очистить адрес». Значение станет пустым. Снова виден пример адреса, а место кнопки остаётся свободным. Если обработчик не сохранит новую строку, при следующей отрисовке поле продолжит показывать полученное значение. Событие очистки поступает как `onValueChange("")` в [AddressField](../commonMain/AddressField.kt).

## Проверка формата в боковой панели

Оставьте импорты первого примера и вызовите `AddressPanelExample()`. Ограничение в 420 dp задаёт этот пример. У самого виджета нет такого предела.

```kotlin
@Composable
fun AddressPanelExample() {
    var url by remember { mutableStateOf("http://example.org") }
    AddressField(
        value = url,
        onValueChange = { url = it },
        label = "Сайт",
        clearLabel = "Убрать адрес",
        invalidLabel = "Начните с https:// и укажите имя сайта",
        modifier = Modifier.widthIn(max = 420.dp),
    )
}
```

| Ввод | Ожидаемый результат |
| --- | --- |
| Пустая строка | Ошибки и кнопки очистки нет. |
| Только пробелы | Правило формата пропускает пустое по смыслу значение. Очистка доступна, пока длина строки больше нуля. |
| `http://example.org`, `https:///path`, `https://example .org` | Отображается `invalidLabel`. Текст остаётся доступным для исправления. |
| `https://example.org/path` | Подпись ошибки исчезает. Доступность сайта поле не проверяет. |

Условие `invalid` в [AddressField](../commonMain/AddressField.kt) проверяет строчную схему `https://`, непустую часть до первого слеша и отсутствие пробельных символов. Поле делегирует ввод [AuroraOutlinedTextField](../../../components/text_fields/outlined/outlined_text_field/commonMain/AuroraOutlinedTextField.kt). Передавайте различимые `label` и `clearLabel`. При переходе по Tab или Shift+Tab в поле остаётся каретка, на кнопке доступна клавиатурная индикация. Enter или пробел на кнопке выполняет очистку. Применяются правила [fieldNavigation](../../../../../uikit/core/src/commonMain/kotlin/ru/aequicor/uikit/primitives/KeyboardFocus.kt).

## Приёмка

**ADDR-01.** В строке зарезервированы 32 dp под очистку и 8 dp между элементами. Высота растёт при переносе ошибки. [WidgetArticleTest.addressKeepsItsTextAndClearButtonInSync](../../../../../desktopApp/src/test/kotlin/ru/aequicor/WidgetArticleTest.kt) на Desktop проверяет начальную ошибку, исправление схемы, исчезновение кнопки после очистки и неизменную ширину. [ContentSizeTest.changingContentResizesWithoutSteps](../../../../../desktopApp/src/test/kotlin/ru/aequicor/ContentSizeTest.kt) проверяет промежуточные размеры. [Исходный пример](../desktopTest/AddressFieldArticleExamples.kt) и [страница каталога](Page.kt) используют один контракт.

## Публичный API

#### `@Composable fun AddressField(value: String, onValueChange: (String) -> Unit, label: String, clearLabel: String, invalidLabel: String, modifier: Modifier): Unit`

[AddressField.kt, строка 15](../commonMain/AddressField.kt#L15).

| Параметр | Назначение | Тип Kotlin | Обязателен | По умолчанию |
| --- | --- | --- | --- | --- |
| `value` | Строка, которую отображает поле. | `String` | Да | — |
| `onValueChange` | Получает всю строку после изменения, включая удаление и вставку. Передайте новое значение в value. | `(String) -> Unit` | Да | — |
| `label` | Подпись и доступное имя поля. | `String` | Да | — |
| `clearLabel` | Доступное имя кнопки очистки. | `String` | Да | — |
| `invalidLabel` | Текст при неверном формате адреса. | `String` | Да | — |
| `modifier` | Задаёт размер, отступы и оформление компонента. | `Modifier` | Нет | `Modifier` |
