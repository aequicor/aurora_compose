# Шаблоны экранов Aurora

Используйте [CatalogTemplate](../commonMain/CatalogTemplate.kt) для ленты разделов, [DetailTemplate](../commonMain/DetailTemplate.kt) для одной страницы с вкладками и [NavigationShellTemplate](../commonMain/NavigationShellTemplate.kt) для общей шапки и навигации. Каркасы работают отдельно и совместно. Каждый получает от родителя конечную высоту. Импорты сохранены после размещения реализаций в папке виджета.

## Каталог

Вызовите `CatalogExample()` внутри `AuroraTheme`. Под заголовком и пояснением появятся два выпуска. Для проверки длинной страницы повторите `item` с разными названиями и прокрутите список.

```kotlin
import androidx.compose.runtime.*
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import ru.aequicor.uikit.gallery.templates.*
import ru.aequicor.uikit.components.AuroraButton
import ru.aequicor.uikit.theme.Aurora

@Composable
private fun SampleLabel(text: String) {
    BasicText(text, style = Aurora.typography.body.copy(color = Aurora.colors.textPrimary))
}

@Composable
fun CatalogExample() {
    CatalogTemplate("Статьи", "Последние выпуски") {
        item { SampleLabel("Декабрь") }
        item { SampleLabel("Январь") }
    }
}
```

У [CatalogTemplate](../commonMain/CatalogTemplate.kt) содержимое строится в `LazyListScope`. Параметр `eyebrow` добавляет поясняющую подпись. Описание ограничено 576 dp. Установите `compact = true` в вызове перед замыкающим блоком, чтобы уменьшить боковые отступы с 32 до 16 dp. Вертикальные отступы сверху и снизу составляют 16 и 32 dp.

## Страница с вкладками

Сохраните импорты и функцию `SampleLabel` из первого примера. Вызовите `DetailExample()`. Нажмите «Автор». Вкладка и текст «Редакция» меняются вместе, подписи выпуска и подвала остаются на месте.

```kotlin
@Composable
fun DetailExample() {
    var index by remember { mutableIntStateOf(0) }
    DetailTemplate(
        tabs = listOf("Статья", "Автор"),
        selectedTabIndex = index,
        onTabSelected = { index = it },
        compact = true,
        actions = { SampleLabel("Выпуск 12") },
        footer = { SampleLabel("Конец выпуска") },
    ) {
        SampleLabel(if (index == 0) "Текст статьи" else "Редакция")
    }
}
```

**LAY-02.** [DetailTemplate](../commonMain/DetailTemplate.kt) передаёт индекс в `onTabSelected`. Выбор определяется значением `selectedTabIndex`, которое вернул экран. При пустом `tabs` строка вкладок вместе с `actions` скрыта. Слот `footer` остаётся под содержимым. Ширины подписей можно передать через `tabLabelWidths`, чтобы смена языка не сдвигала соседние элементы. Страница занимает до 1088 dp и прокручивается по вертикали.

## Панель рядом с содержимым или поверх него

Оставьте импорты и `SampleLabel`. Вызовите `NavigationExample()` в области с изменяемой шириной. В этой функции хранятся два независимых значения, поэтому узкая полоса на большом экране и выдвижное меню на маленьком управляются раздельно.

```kotlin
@Composable
fun NavigationExample() {
    var drawer by remember { mutableStateOf(false) }
    var rail by remember { mutableStateOf(false) }
    NavigationShellTemplate(
        isDrawerOpen = drawer,
        onDrawerOpenChange = { drawer = it },
        sidebar = { compact ->
            Column(Modifier.width(228.dp).fillMaxHeight().background(Aurora.colors.surface)) {
                if (compact) AuroraButton("Закрыть", { drawer = false })
                else SampleLabel(if (rail) "А" else "Архив")
            }
        },
        topBar = { compact ->
            AuroraButton("Меню", { if (compact) drawer = !drawer else rail = !rail })
        },
        rail = rail,
        onRailChange = { rail = it },
    ) { compact ->
        CatalogTemplate("Архив", "Выпуски", compact = compact) {
            item { SampleLabel("Декабрь") }
        }
    }
}
```

**LAY-01.** На ширине от 768 dp проверьте `rail` и `onRailChange`. Обычная ширина панели задаётся `Aurora.spacing.sidebarWidth` и равна 272 dp в стандартной теме. На ширине 320 dp нажмите «Меню» и выберите «Закрыть», нажмите Escape или щёлкните по затемнённой области. Все три пути должны вызвать запрос закрытия. Экран обновляет `drawer`. Содержание основного экрана сохраняется при изменении ширины.

В [NavigationShellTemplate](../commonMain/NavigationShellTemplate.kt) Ctrl+B или ⌘B переключает режим панели на широком экране и меню на узком. Когда фокус у редактора Markdown, смена ширины сохраняет каретку и выделение, а сочетание меняет начертание текста. В остальных случаях при смене режима и перед обработкой сочетания фокус получает оболочка. У переданных интерактивных элементов должны быть доступные имена. Tab и Shift+Tab переводят фокус между ними. Внешнее приложение отвечает за состояние панели и переключение текущей страницы.

[WidgetArticleTest.detailSwitchesAndNavigationCloses](../../../../../desktopApp/src/test/kotlin/ru/aequicor/WidgetArticleTest.kt) на Desktop подтверждает смену вкладки и закрытие меню по Escape. Проверка [WidgetSpecificationTest.templateExamplesShareTheSameFixedSelector](../../../../../desktopApp/src/test/kotlin/ru/aequicor/WidgetSpecificationTest.kt) проходит каталог, описание и оболочку в песочнице и сверяет границы селектора. Сочетания оболочки и обработка клика по затемнению описаны по коду. [Примеры](../desktopTest/TemplatesArticleExamples.kt) и [интерактивная страница](Page.kt) используют те же три функции.

## Публичный API

#### `@Composable fun CatalogTemplate(title: String, description: String, modifier: Modifier, eyebrow: String?, compact: Boolean, content: LazyListScope.() -> Unit): Unit`

[CatalogTemplate.kt, строка 23](../commonMain/CatalogTemplate.kt#L23).

| Параметр | Назначение | Тип Kotlin | Обязателен | По умолчанию |
| --- | --- | --- | --- | --- |
| `title` | Заголовок каталога. | `String` | Да | — |
| `description` | Текст под заголовком. | `String` | Да | — |
| `modifier` | Задаёт размер, отступы и оформление компонента. | `Modifier` | Нет | `Modifier` |
| `eyebrow` | Необязательная подпись раздела. | `String?` | Нет | `null` |
| `compact` | Включает компактные отступы. | `Boolean` | Нет | `false` |
| `content` | Элементы прокручиваемого списка. | `LazyListScope.() -> Unit` | Да | — |

#### `@Composable fun DetailTemplate(tabs: List<String>, selectedTabIndex: Int, onTabSelected: (Int) -> Unit, modifier: Modifier, compact: Boolean, actions: @Composable () -> Unit, footer: @Composable ColumnScope.() -> Unit, tabLabelWidths: List<Dp>, content: @Composable ColumnScope.() -> Unit): Unit`

[DetailTemplate.kt, строка 25](../commonMain/DetailTemplate.kt#L25).

| Параметр | Назначение | Тип Kotlin | Обязателен | По умолчанию |
| --- | --- | --- | --- | --- |
| `tabs` | Подписи вкладок по порядку. | `List<String>` | Да | — |
| `selectedTabIndex` | Выбранная вкладка, начиная с нуля. | `Int` | Да | — |
| `onTabSelected` | Возвращает выбранный индекс. | `(Int) -> Unit` | Да | — |
| `modifier` | Задаёт размер, отступы и оформление компонента. | `Modifier` | Нет | `Modifier` |
| `compact` | Включает компактные отступы. | `Boolean` | Нет | `false` |
| `actions` | Действия рядом с вкладками. | `@Composable () -> Unit` | Нет | `{}` |
| `footer` | Нижняя часть страницы. | `@Composable ColumnScope.() -> Unit` | Нет | `{}` |
| `tabLabelWidths` | Заранее измеренные ширины подписей. | `List<Dp>` | Нет | `emptyList()` |
| `content` | Содержимое выбранной вкладки. | `@Composable ColumnScope.() -> Unit` | Да | — |

#### `@Composable fun NavigationShellTemplate(isDrawerOpen: Boolean, onDrawerOpenChange: (Boolean) -> Unit, sidebar: @Composable (compact: Boolean) -> Unit, topBar: @Composable (compact: Boolean) -> Unit, modifier: Modifier, rail: Boolean, onRailChange: (Boolean) -> Unit, content: @Composable (compact: Boolean) -> Unit): Unit`

[NavigationShellTemplate.kt, строка 28](../commonMain/NavigationShellTemplate.kt#L28).

| Параметр | Назначение | Тип Kotlin | Обязателен | По умолчанию |
| --- | --- | --- | --- | --- |
| `isDrawerOpen` | Видимость выдвижного меню. | `Boolean` | Да | — |
| `onDrawerOpenChange` | Запрос на открытие или закрытие. | `(Boolean) -> Unit` | Да | — |
| `sidebar` | Боковая панель. Получает признак узкого экрана. | `@Composable (compact: Boolean) -> Unit` | Да | — |
| `topBar` | Верхняя панель с признаком узкого экрана. | `@Composable (compact: Boolean) -> Unit` | Да | — |
| `modifier` | Задаёт размер, отступы и оформление компонента. | `Modifier` | Нет | `Modifier` |
| `rail` | Режим полосы значков на широком экране. | `Boolean` | Нет | `false` |
| `onRailChange` | Запрос на смену режима панели. | `(Boolean) -> Unit` | Нет | `{}` |
| `content` | Основная область с признаком узкого экрана. | `@Composable (compact: Boolean) -> Unit` | Да | — |
