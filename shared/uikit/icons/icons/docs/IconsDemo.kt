package ru.aequicor.uikit.gallery.demos

import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import ru.aequicor.uikit.motion.smoothContentSize
import ru.aequicor.uikit.effects.hoverEffect
import ru.aequicor.uikit.gallery.*
import ru.aequicor.uikit.icons.AuroraIcons
import ru.aequicor.uikit.primitives.auroraSelectable
import ru.aequicor.uikit.theme.Aurora
import ru.aequicor.uikit.primitives.SearchIndex
import ru.aequicor.uikit.primitives.SearchTerms
import ru.aequicor.uikit.tokens.AuroraStrings
import ru.aequicor.uikit.tokens.LocalGalleryLanguage

@Composable
fun IconsDemo(modifier: Modifier = Modifier) {
    var query by remember { mutableStateOf("") }
    var selected by remember { mutableStateOf("Star") }
    val colors = Aurora.colors
    val language = LocalGalleryLanguage.current
    val index = remember(language) {
        SearchIndex(iconIndex(), language) { icon, locale -> SearchTerms(locale, icon.name, icon.aliases) }
    }
    val icons = remember(query, index) { index.search(query) }
    Column(modifier.fillMaxWidth().smoothContentSize(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Search(query, { query = it }, AuroraStrings.SearchIcons.text, "icon-search")
        Text("AuroraIcons.$selected", style = Aurora.typography.code, color = colors.primary)
        if (icons.isEmpty()) Text(AuroraStrings.NoMatches.text)
        FlowRow(modifier = Modifier.selectableGroup(), horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            for ((name, vector) in icons) key(name) {
                IconTile(name, vector, selected == name) { selected = name }
            }
        }
    }
}

@Composable
internal fun IconsPreview() {
    var selected by remember { mutableStateOf("Aurora") }
    Row(Modifier.widthIn(max = 320.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        for ((name, vector) in remember { iconIndex().take(3) }) {
            IconTile(name, vector, name == selected, Modifier.weight(1f)) { selected = name }
        }
    }
}

@Composable
private fun IconTile(name: String, vector: ImageVector, selected: Boolean, modifier: Modifier = Modifier, onSelect: () -> Unit) {
    val colors = Aurora.colors
    val shape = Aurora.shapes.medium
    val interactions = remember { MutableInteractionSource() }
    val base = if (selected) colors.primaryContainer else colors.surfaceInset
    val ink = if (selected) colors.onPrimaryContainer else colors.textPrimary
    Column(
        modifier = modifier.width(112.dp)
            .hoverEffect(shape, interactions, base, colors.primary.copy(alpha = .10f).compositeOver(base))
            .auroraSelectable(selected, shape, interactions, onClick = onSelect)
            .padding(vertical = 14.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Icon(vector, null, tint = ink, modifier = Modifier.size(24.dp))
        Spacer(Modifier.height(8.dp))
        Text(name, style = Aurora.typography.caption, color = if (selected) ink else colors.textSecondary)
    }
}

private data class IconEntry(val name: String, val vector: ImageVector, val aliases: Label)

private fun iconIndex() = listOf(
    IconEntry("Add", AuroraIcons.Add, AuroraStrings.IconAddKeywords),
    IconEntry("Aurora", AuroraIcons.Aurora, AuroraStrings.IconAuroraKeywords),
    IconEntry("Check", AuroraIcons.Check, AuroraStrings.IconCheckKeywords),
    IconEntry("ChevronDown", AuroraIcons.ChevronDown, AuroraStrings.IconChevronDownKeywords),
    IconEntry("ChevronLeft", AuroraIcons.ChevronLeft, AuroraStrings.IconChevronLeftKeywords),
    IconEntry("ChevronRight", AuroraIcons.ChevronRight, AuroraStrings.IconChevronRightKeywords),
    IconEntry("Close", AuroraIcons.Close, AuroraStrings.IconCloseKeywords),
    IconEntry("Code", AuroraIcons.Code, AuroraStrings.IconCodeKeywords),
    IconEntry("Copy", AuroraIcons.Copy, AuroraStrings.IconCopyKeywords),
    IconEntry("CreditCard", AuroraIcons.CreditCard, AuroraStrings.IconCreditCardKeywords),
    IconEntry("GridView", AuroraIcons.GridView, AuroraStrings.IconGridViewKeywords),
    IconEntry("Home", AuroraIcons.Home, AuroraStrings.IconHomeKeywords),
    IconEntry("Image", AuroraIcons.Image, AuroraStrings.IconImageKeywords),
    IconEntry("Link", AuroraIcons.Link, AuroraStrings.IconLinkKeywords),
    IconEntry("LogOut", AuroraIcons.LogOut, AuroraStrings.IconLogOutKeywords),
    IconEntry("Mail", AuroraIcons.Mail, AuroraStrings.IconMailKeywords),
    IconEntry("Menu", AuroraIcons.Menu, AuroraStrings.IconMenuKeywords),
    IconEntry("MessageSquare", AuroraIcons.MessageSquare, AuroraStrings.IconMessageSquareKeywords),
    IconEntry("Moon", AuroraIcons.Moon, AuroraStrings.IconMoonKeywords),
    IconEntry("Palette", AuroraIcons.Palette, AuroraStrings.IconPaletteKeywords),
    IconEntry("Play", AuroraIcons.Play, AuroraStrings.IconPlayKeywords),
    IconEntry("Replay", AuroraIcons.Replay, AuroraStrings.IconReplayKeywords),
    IconEntry("Search", AuroraIcons.Search, AuroraStrings.IconSearchKeywords),
    IconEntry("Settings", AuroraIcons.Settings, AuroraStrings.IconSettingsKeywords),
    IconEntry("Share", AuroraIcons.Share, AuroraStrings.IconShareKeywords),
    IconEntry("Sparkles", AuroraIcons.Sparkles, AuroraStrings.IconSparklesKeywords),
    IconEntry("Star", AuroraIcons.Star, AuroraStrings.IconStarKeywords),
    IconEntry("Sun", AuroraIcons.Sun, AuroraStrings.IconSunKeywords),
    IconEntry("Tasks", AuroraIcons.Tasks, AuroraStrings.IconTasksKeywords),
    IconEntry("Type", AuroraIcons.Type, AuroraStrings.IconTypeKeywords),
    IconEntry("User", AuroraIcons.User, AuroraStrings.IconUserKeywords),
    IconEntry("Widgets", AuroraIcons.Widgets, AuroraStrings.IconWidgetsKeywords),
    IconEntry("FileText", AuroraIcons.FileText, AuroraStrings.IconFileTextKeywords),
    IconEntry("FilePenLine", AuroraIcons.FilePenLine, AuroraStrings.IconFilePenLineKeywords),
    IconEntry("Trash2", AuroraIcons.Trash2, AuroraStrings.IconTrash2Keywords),
    IconEntry("FolderInput", AuroraIcons.FolderInput, AuroraStrings.IconFolderInputKeywords),
    IconEntry("SearchOutline", AuroraIcons.SearchOutline, AuroraStrings.IconSearchOutlineKeywords),
    IconEntry("Terminal", AuroraIcons.Terminal, AuroraStrings.IconTerminalKeywords),
    IconEntry("Brain", AuroraIcons.Brain, AuroraStrings.IconBrainKeywords),
    IconEntry("Globe", AuroraIcons.Globe, AuroraStrings.IconGlobeKeywords),
    IconEntry("ArrowLeftRight", AuroraIcons.ArrowLeftRight, AuroraStrings.IconArrowLeftRightKeywords),
    IconEntry("Wrench", AuroraIcons.Wrench, AuroraStrings.IconWrenchKeywords),
)
