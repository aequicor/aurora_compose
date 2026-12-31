package ru.aequicor.specimens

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
