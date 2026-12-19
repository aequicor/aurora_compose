package ru.aequicor.uikit.gallery.demos

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import ru.aequicor.uikit.components.dropdown.AuroraDropdownMenu
import ru.aequicor.uikit.components.dropdown.AuroraDropdownMenuCheckboxItem
import ru.aequicor.uikit.components.dropdown.AuroraDropdownMenuContent
import ru.aequicor.uikit.components.dropdown.AuroraDropdownMenuItem
import ru.aequicor.uikit.components.dropdown.AuroraDropdownMenuLabel
import ru.aequicor.uikit.components.dropdown.AuroraDropdownMenuRadioGroup
import ru.aequicor.uikit.components.dropdown.AuroraDropdownMenuRadioItem
import ru.aequicor.uikit.components.dropdown.AuroraDropdownMenuSeparator
import ru.aequicor.uikit.components.dropdown.AuroraDropdownMenuSub
import ru.aequicor.uikit.components.dropdown.AuroraDropdownMenuSubContent
import ru.aequicor.uikit.components.dropdown.AuroraDropdownMenuSubTrigger
import ru.aequicor.uikit.components.dropdown.AuroraDropdownMenuTone
import ru.aequicor.uikit.components.dropdown.AuroraDropdownMenuTrigger
import ru.aequicor.uikit.icons.AuroraIcons

@Composable
fun DropdownMenuDemo(modifier: Modifier = Modifier) {
    var statusBar by remember { mutableStateOf(true) }
    var compact by remember { mutableStateOf(false) }
    var panel by remember { mutableStateOf("bottom") }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 296.dp)
            .padding(top = 32.dp),
        contentAlignment = Alignment.TopCenter,
    ) {
        AuroraDropdownMenu {
            AuroraDropdownMenuTrigger(text = "Options")
            AuroraDropdownMenuContent(modifier = Modifier.width(224.dp)) {
                AuroraDropdownMenuLabel(text = "My account")
                AuroraDropdownMenuItem(
                    text = "Profile",
                    onClick = {},
                    leadingIcon = AuroraIcons.User,
                    shortcut = "⇧⌘P",
                )
                AuroraDropdownMenuItem(
                    text = "Billing",
                    onClick = {},
                    leadingIcon = AuroraIcons.CreditCard,
                    shortcut = "⌘B",
                )
                AuroraDropdownMenuItem(
                    text = "Settings",
                    onClick = {},
                    leadingIcon = AuroraIcons.Settings,
                    shortcut = "⌘,",
                )
                AuroraDropdownMenuSub {
                    AuroraDropdownMenuSubTrigger(
                        text = "Share",
                        leadingIcon = AuroraIcons.Share,
                    )
                    AuroraDropdownMenuSubContent(modifier = Modifier.width(176.dp)) {
                        AuroraDropdownMenuItem(
                            text = "Email",
                            onClick = {},
                            leadingIcon = AuroraIcons.Mail,
                        )
                        AuroraDropdownMenuItem(
                            text = "Message",
                            onClick = {},
                            leadingIcon = AuroraIcons.MessageSquare,
                        )
                        AuroraDropdownMenuItem(
                            text = "Copy link",
                            onClick = {},
                            leadingIcon = AuroraIcons.Link,
                        )
                    }
                }
                AuroraDropdownMenuSeparator()
                AuroraDropdownMenuLabel(text = "View")
                AuroraDropdownMenuCheckboxItem(
                    text = "Status bar",
                    checked = statusBar,
                    onCheckedChange = { statusBar = it },
                )
                AuroraDropdownMenuCheckboxItem(
                    text = "Compact rows",
                    checked = compact,
                    onCheckedChange = { compact = it },
                )
                AuroraDropdownMenuSeparator()
                AuroraDropdownMenuLabel(text = "Panel")
                AuroraDropdownMenuRadioGroup(
                    value = panel,
                    onValueChange = { panel = it },
                ) {
                    AuroraDropdownMenuRadioItem(text = "Bottom", value = "bottom")
                    AuroraDropdownMenuRadioItem(text = "Right", value = "right")
                    AuroraDropdownMenuRadioItem(
                        text = "Hidden",
                        value = "hidden",
                        disabled = true,
                    )
                }
                AuroraDropdownMenuSeparator()
                AuroraDropdownMenuItem(
                    text = "Log out",
                    onClick = {},
                    leadingIcon = AuroraIcons.LogOut,
                    shortcut = "⇧⌘Q",
                    tone = AuroraDropdownMenuTone.Destructive,
                )
            }
        }
    }
}
