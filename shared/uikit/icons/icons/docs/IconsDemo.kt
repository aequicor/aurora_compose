package ru.aequicor.uikit.gallery.demos

import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import ru.aequicor.uikit.effects.hoverEffect
import ru.aequicor.uikit.gallery.*
import ru.aequicor.uikit.icons.AuroraIcons
import ru.aequicor.uikit.primitives.keyboardFocusRing
import ru.aequicor.uikit.theme.Aurora

@Composable
fun IconsDemo(modifier: Modifier = Modifier) {
    var query by remember { mutableStateOf("") }
    var selected by remember { mutableStateOf("Star") }
    val colors = Aurora.colors
    val icons = remember { iconIndex() }.filter { it.first.contains(query.trim(), ignoreCase = true) }
    Column(modifier, verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Search(query, { query = it }, Label("Поиск иконок", "Search icons").text, "icon-search")
        Text("AuroraIcons.$selected", style = Aurora.typography.code, color = colors.primary)
        if (icons.isEmpty()) Text(Label("Нет совпадений", "No matches").text)
        FlowRow(modifier = Modifier.selectableGroup(), horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            for ((name, vector) in icons) key(name) {
                IconTile(name, vector, selected == name) { selected = name }
            }
        }
    }
}

@Composable
private fun IconTile(name: String, vector: ImageVector, selected: Boolean, onSelect: () -> Unit) {
    val colors = Aurora.colors
    val shape = Aurora.shapes.medium
    val interactions = remember { MutableInteractionSource() }
    val base = if (selected) colors.primaryContainer else colors.surfaceInset
    val ink = if (selected) colors.onPrimaryContainer else colors.textPrimary
    Column(
        modifier = Modifier.width(112.dp)
            .hoverEffect(shape, interactions, base, colors.primary.copy(alpha = .10f).compositeOver(base))
            .keyboardFocusRing(shape)
            .selectable(selected, interactions, indication = null, role = Role.RadioButton, onClick = onSelect)
            .padding(vertical = 14.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Icon(vector, null, tint = ink, modifier = Modifier.size(24.dp))
        Spacer(Modifier.height(8.dp))
        Text(name, style = Aurora.typography.caption, color = if (selected) ink else colors.textSecondary)
    }
}

private fun iconIndex(): List<Pair<String, ImageVector>> = listOf(
    "Add" to AuroraIcons.Add,
    "Aurora" to AuroraIcons.Aurora,
    "Check" to AuroraIcons.Check,
    "ChevronDown" to AuroraIcons.ChevronDown,
    "ChevronLeft" to AuroraIcons.ChevronLeft,
    "ChevronRight" to AuroraIcons.ChevronRight,
    "Close" to AuroraIcons.Close,
    "Code" to AuroraIcons.Code,
    "Copy" to AuroraIcons.Copy,
    "CreditCard" to AuroraIcons.CreditCard,
    "GridView" to AuroraIcons.GridView,
    "Home" to AuroraIcons.Home,
    "Image" to AuroraIcons.Image,
    "Link" to AuroraIcons.Link,
    "LogOut" to AuroraIcons.LogOut,
    "Mail" to AuroraIcons.Mail,
    "Menu" to AuroraIcons.Menu,
    "MessageSquare" to AuroraIcons.MessageSquare,
    "Moon" to AuroraIcons.Moon,
    "Palette" to AuroraIcons.Palette,
    "Play" to AuroraIcons.Play,
    "Replay" to AuroraIcons.Replay,
    "Search" to AuroraIcons.Search,
    "Settings" to AuroraIcons.Settings,
    "Share" to AuroraIcons.Share,
    "Sparkles" to AuroraIcons.Sparkles,
    "Star" to AuroraIcons.Star,
    "Sun" to AuroraIcons.Sun,
    "Tasks" to AuroraIcons.Tasks,
    "Type" to AuroraIcons.Type,
    "User" to AuroraIcons.User,
    "Widgets" to AuroraIcons.Widgets,
)
