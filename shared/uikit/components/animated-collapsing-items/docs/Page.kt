package ru.aequicor.uikit.pages.animated_collapsing_items

import androidx.compose.foundation.layout.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import ru.aequicor.uikit.components.AnimatedCollapsingItems
import ru.aequicor.uikit.gallery.*
import ru.aequicor.uikit.icons.AuroraIcons
import ru.aequicor.uikit.pages.motion.collapsingItems

internal val page = Page(
    section = GallerySection.Components,
    title = Label("Сворачиваемые пункты", "Animated Collapsing Items"),
    description = Label("Раскройте группу и выберите пункт. Повторное нажатие на заголовок скроет список.",
        "Expand a group and select a destination. Press the heading again to collapse its items."),
    keywords = "animated collapsing items sidebar navigation сайдбар навигация разделы аккордеон",
    thumbnail = { MiniLabel(Label("Разделы", "Sections").text, AuroraIcons.ChevronDown) },
    content = { Example() },
    snippet = { """
        val items = listOf("All people", "Recent activity", "Segments")
        var selected by remember { mutableStateOf(items.first()) }
        AnimatedCollapsingItems(
            title = "People", icon = AuroraIcons.User, items = items,
            itemLabel = { it }, selectedItem = selected,
            onSelect = { selected = it },
        )
    """.trimIndent() },
    spec = Specification(
        anatomy = Label("Заголовок, иконка, стрелка и вложенный список с направляющей.", "Heading, icon, disclosure arrow and indented list with a guide."),
        variants = Label("Управляемая или автономная группа. В узкой панели видна иконка.", "Controlled or self-contained group. The rail keeps only its icon."),
        states = Label("Свёрнуто, развёрнуто, активный пункт. Пустая группа недоступна.", "Collapsed, expanded and selected. Empty groups are disabled."),
        behavior = Label("Выбор сохраняется при сворачивании. В каталоге поиск временно раскрывает группы с совпадениями.", "Selection survives collapse. Catalog search temporarily expands matching groups."),
        accessibility = Label("Заголовок сообщает состояние. В свёрнутом виде у иконки остаётся доступное имя.", "The header announces expansion. A rail icon keeps its accessible name."),
        keyboard = Label("Tab перемещает фокус. Enter и пробел переключают раздел. → открывает, ← закрывает. Escape внутри списка возвращает к заголовку.",
            "Tab moves focus. Enter or Space toggles a group, → opens and ← closes. Escape in the list returns to the header."),
        api = "title: String · icon: ImageVector · items: List<T> · itemLabel: @Composable (T) → String · onSelect: (T) → Unit · selectedItem: T? · expanded: Boolean? · defaultExpanded: Boolean · onExpandedChange: (Boolean) → Unit · rail: Boolean · showCount: Boolean · reduceMotion: Boolean · itemKey: (T) → Any",
        tokens = listOf(Token.Pill, Token.Border, Token.Primary, Token.Caption, Token.FocusRing),
        motion = collapsingItems,
    ),
    related = listOf("hover-effect", "motion", "focus"),
)

@Composable
private fun Example() {
    val people = listOf(Label("Все контакты", "All people"), Label("Недавние действия", "Recent activity"), Label("Сегменты", "Segments"))
    val tasks = listOf(Label("Сегодня", "Today"), Label("На неделе", "This week"), Label("Позже", "Later"))
    var open by remember { mutableIntStateOf(0) }
    var selected by remember { mutableStateOf(people.first()) }
    Column(Modifier.widthIn(max = 256.dp).fillMaxWidth().heightIn(min = 180.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
        listOf(people, tasks).forEachIndexed { i, group ->
            AnimatedCollapsingItems(
                title = if (i == 0) Label("Контакты", "People").text else Label("Задачи", "Tasks").text,
                icon = if (i == 0) AuroraIcons.User else AuroraIcons.Tasks,
                items = group, itemLabel = { it.text },
                selectedItem = selected, onSelect = { selected = it },
                expanded = open == i, onExpandedChange = { open = if (it) i else -1 },
            )
        }
    }
}
