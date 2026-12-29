package ru.aequicor.uikit.pages.animated_collapsing_items

import androidx.compose.foundation.layout.*
import androidx.compose.runtime.*
import ru.aequicor.uikit.components.*
import ru.aequicor.uikit.gallery.forCode
import ru.aequicor.uikit.icons.AuroraIcons
import ru.aequicor.uikit.theme.Aurora
import ru.aequicor.uikit.tokens.AuroraStrings

@Composable
internal fun GroupSelectionExample() {
    val tasks = listOf(AuroraStrings.Today.text, AuroraStrings.ThisWeek.text, AuroraStrings.Later.text)
    var selected by remember(tasks) { mutableStateOf(tasks.first()) }.forCode("selected")
    var expanded by remember { mutableStateOf(true) }.forCode("expanded")
    AnimatedCollapsingItems(
        title = AuroraStrings.Tasks.text,
        icon = AuroraIcons.Tasks,
        items = tasks,
        itemLabel = { it },
        selectedItem = selected,
        onSelect = { selected = it },
        expanded = expanded,
        onExpandedChange = { expanded = it },
    )
}

@Composable
internal fun GroupControlExample() {
    var open by remember { mutableStateOf(emptySet<Int>()) }.forCode("open")
    var selected by remember { mutableStateOf<String?>(null) }.forCode("selected")
    val sections = listOf(
        AuroraStrings.People.text to listOf(AuroraStrings.AllPeople.text, AuroraStrings.Segments.text),
        AuroraStrings.Tasks.text to listOf(AuroraStrings.Today.text, AuroraStrings.Later.text),
    )
    Column(verticalArrangement = Arrangement.spacedBy(Aurora.spacing.small)) {
        sections.forEachIndexed { index, (name, rows) ->
            AnimatedCollapsingItems(
                title = name,
                icon = if (index == 0) AuroraIcons.User else AuroraIcons.Tasks,
                items = rows,
                itemLabel = { it },
                selectedItem = selected,
                onSelect = { selected = it },
                expanded = index in open,
                onExpandedChange = { open = if (it) open + index else open - index },
            )
        }
    }
}
