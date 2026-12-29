package ru.aequicor.uikit.pages.dropdown_menu

import androidx.compose.foundation.layout.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import ru.aequicor.uikit.components.dropdown.*
import ru.aequicor.uikit.gallery.forCode
import ru.aequicor.uikit.icons.AuroraIcons
import ru.aequicor.uikit.tokens.AuroraStrings

@Composable
internal fun MenuBasicExample() {
    val order = listOf(AuroraStrings.MenuSortName.text, AuroraStrings.MenuSortDate.text)
    var selected by remember(order) { mutableStateOf(order.first()) }.forCode("selected")
    var open by remember { mutableStateOf(false) }.forCode("open")
    AuroraDropdownMenu(open = open, onOpenChange = { open = it }) {
        AuroraDropdownMenuTrigger(text = selected)
        AuroraDropdownMenuContent(Modifier.width(224.dp)) {
            order.forEach { label ->
                AuroraDropdownMenuItem(text = label, onClick = { selected = label })
            }
        }
    }
}

@Composable
internal fun MenuCommandsExample() {
    val byName = AuroraStrings.MenuSortName.text
    val byDate = AuroraStrings.MenuSortDate.text
    var order by remember(byName, byDate) { mutableStateOf<String?>(null) }.forCode("order")
    var open by remember { mutableStateOf(false) }.forCode("open")
    AuroraDropdownMenu(open = open, onOpenChange = { open = it }) {
        AuroraDropdownMenuTrigger(text = order ?: AuroraStrings.MenuOrder.text)
        AuroraDropdownMenuContent(Modifier.width(224.dp)) {
            AuroraDropdownMenuLabel(AuroraStrings.MenuOrder.text, inset = true)
            AuroraDropdownMenuItem(byName, onClick = { order = byName }, leadingIcon = AuroraIcons.User)
            AuroraDropdownMenuItem(byDate, onClick = { order = byDate }, inset = true)
            AuroraDropdownMenuSeparator()
            AuroraDropdownMenuItem(AuroraStrings.MenuChoiceAction.text, onClick = { order = null })
        }
    }
}

@Composable
internal fun MenuSubExample() {
    val folders = listOf(AuroraStrings.MenuInbox.text, AuroraStrings.MenuArchiveFolder.text)
    var folder by remember(folders) { mutableStateOf(folders.first()) }.forCode("folder")
    var open by remember { mutableStateOf(false) }.forCode("open")
    AuroraDropdownMenu(open = open, onOpenChange = { open = it }) {
        AuroraDropdownMenuTrigger(text = folder)
        AuroraDropdownMenuContent(Modifier.width(224.dp)) {
            AuroraDropdownMenuSub {
                AuroraDropdownMenuSubTrigger(AuroraStrings.MenuMove.text)
                AuroraDropdownMenuSubContent(Modifier.width(192.dp)) {
                    folders.forEach { name ->
                        AuroraDropdownMenuItem(name, onClick = { folder = name })
                    }
                }
            }
        }
    }
}

@Composable
internal fun MenuChoiceExample() {
    var statusBar by remember { mutableStateOf(true) }.forCode("statusBar")
    var panel by remember { mutableStateOf("bottom") }.forCode("panel")
    var open by remember { mutableStateOf(false) }.forCode("open")
    AuroraDropdownMenu(open = open, onOpenChange = { open = it }) {
        AuroraDropdownMenuTrigger(text = AuroraStrings.Options.text)
        AuroraDropdownMenuContent(Modifier.width(224.dp)) {
            AuroraDropdownMenuCheckboxItem(
                text = AuroraStrings.StatusBar.text,
                checked = statusBar,
                onCheckedChange = { statusBar = it },
            )
            AuroraDropdownMenuSeparator()
            AuroraDropdownMenuRadioGroup(panel, onValueChange = { panel = it }) {
                AuroraDropdownMenuRadioItem(AuroraStrings.Bottom.text, "bottom", closeOnSelect = true)
                AuroraDropdownMenuRadioItem(AuroraStrings.Right.text, "right", closeOnSelect = true)
            }
        }
    }
}

@Composable
internal fun MenuTriggerExample() {
    val tabs = listOf(AuroraStrings.Profile.text, AuroraStrings.Billing.text)
    var selected by remember(tabs) { mutableStateOf(tabs.first()) }.forCode("selected")
    var open by remember { mutableStateOf(false) }.forCode("open")
    AuroraDropdownMenu(open = open, onOpenChange = { open = it }) {
        AuroraDropdownMenuTrigger(selected, style = AuroraDropdownMenuTriggerStyle.Borderless)
        AuroraDropdownMenuContent(Modifier.width(224.dp)) {
            tabs.forEach { tab ->
                AuroraDropdownMenuItem(tab, onClick = { selected = tab }, disabled = tab == selected)
            }
        }
    }
}

@Composable
internal fun MenuIconsExample() {
    val account = AuroraStrings.Account.text
    val profile = AuroraStrings.Profile.text
    val logout = AuroraStrings.Logout.text
    var destination by remember(account) { mutableStateOf(account) }.forCode("destination")
    var open by remember { mutableStateOf(false) }.forCode("open")
    AuroraDropdownMenu(open = open, onOpenChange = { open = it }) {
        AuroraDropdownMenuTrigger(text = destination)
        AuroraDropdownMenuContent(Modifier.width(224.dp)) {
            AuroraDropdownMenuItem(
                text = profile,
                leadingIcon = AuroraIcons.User,
                shortcut = "⇧⌘P",
                onClick = { destination = profile },
            )
            AuroraDropdownMenuSeparator()
            AuroraDropdownMenuItem(
                text = logout,
                leadingIcon = AuroraIcons.LogOut,
                tone = AuroraDropdownMenuTone.Destructive,
                onClick = { destination = logout },
            )
        }
    }
}

@Composable
internal fun MenuControlExample() {
    var open by remember { mutableStateOf(false) }.forCode("open")
    AuroraDropdownMenu(open = open, onOpenChange = { open = it }) {
        AuroraDropdownMenuTrigger(text = AuroraStrings.Options.text)
        AuroraDropdownMenuContent(Modifier.width(224.dp)) {
            AuroraDropdownMenuItem(AuroraStrings.CloseMenuAction.text, onClick = { open = false })
        }
    }
}

@Composable
internal fun MenuPlaceExample() {
    var compact by remember { mutableStateOf(false) }.forCode("compact")
    var open by remember { mutableStateOf(false) }.forCode("open")
    AuroraDropdownMenu(open = open, onOpenChange = { open = it }) {
        AuroraDropdownMenuTrigger(text = AuroraStrings.Options.text)
        AuroraDropdownMenuContent(Modifier.width(224.dp), align = AuroraDropdownMenuAlign.End, sideOffset = 8.dp) {
            AuroraDropdownMenuCheckboxItem(
                text = AuroraStrings.CompactRows.text,
                checked = compact,
                onCheckedChange = { compact = it },
            )
        }
    }
}

@Composable
internal fun MenuTypeExample() {
    val projects = listOf(AuroraStrings.FieldMobile.text, AuroraStrings.FieldStudio.text)
    var project by remember(projects) { mutableStateOf(projects.first()) }.forCode("project")
    var open by remember { mutableStateOf(false) }.forCode("open")
    AuroraDropdownMenu(open = open, onOpenChange = { open = it }) {
        AuroraDropdownMenuTrigger(text = project)
        AuroraDropdownMenuContent(Modifier.width(224.dp)) {
            projects.forEachIndexed { index, name ->
                AuroraDropdownMenuItem(
                    text = (index + 1).toString() + ". " + name,
                    textValue = name,
                    onClick = { project = name },
                )
            }
        }
    }
}
