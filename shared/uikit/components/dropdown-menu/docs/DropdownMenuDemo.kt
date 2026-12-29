package ru.aequicor.uikit.gallery.demos

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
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
import ru.aequicor.uikit.tokens.AuroraStrings

@Composable
fun DropdownMenuDemo(modifier: Modifier = Modifier) {
    var statusBar by remember { mutableStateOf(true) }
    var compact by remember { mutableStateOf(false) }
    var panel by remember { mutableStateOf("bottom") }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 360.dp)
            .padding(top = 72.dp),
        contentAlignment = Alignment.TopCenter,
    ) {
        AuroraDropdownMenu {
            AuroraDropdownMenuTrigger(text = AuroraStrings.Options.text)
            AuroraDropdownMenuContent(modifier = Modifier.width(224.dp)) {
                AuroraDropdownMenuLabel(text = AuroraStrings.Account.text)
                AuroraDropdownMenuItem(
                    text = AuroraStrings.Profile.text,
                    onClick = {},
                    leadingIcon = AuroraIcons.User,
                    shortcut = "⇧⌘P",
                )
                AuroraDropdownMenuItem(
                    text = AuroraStrings.Billing.text,
                    onClick = {},
                    leadingIcon = AuroraIcons.CreditCard,
                    shortcut = "⌘B",
                )
                AuroraDropdownMenuItem(
                    text = AuroraStrings.Settings.text,
                    onClick = {},
                    leadingIcon = AuroraIcons.Settings,
                    shortcut = "⌘,",
                )
                AuroraDropdownMenuSub {
                    AuroraDropdownMenuSubTrigger(
                        text = AuroraStrings.Share.text,
                        leadingIcon = AuroraIcons.Share,
                    )
                    AuroraDropdownMenuSubContent(modifier = Modifier.widthIn(min = 192.dp).width(IntrinsicSize.Max)) {
                        AuroraDropdownMenuItem(
                            text = AuroraStrings.Email.text,
                            onClick = {},
                            leadingIcon = AuroraIcons.Mail,
                        )
                        AuroraDropdownMenuItem(
                            text = AuroraStrings.Message.text,
                            onClick = {},
                            leadingIcon = AuroraIcons.MessageSquare,
                        )
                        AuroraDropdownMenuItem(
                            text = AuroraStrings.CopyLink.text,
                            onClick = {},
                            leadingIcon = AuroraIcons.Link,
                        )
                    }
                }
                AuroraDropdownMenuSeparator()
                AuroraDropdownMenuLabel(text = AuroraStrings.View.text)
                AuroraDropdownMenuCheckboxItem(
                    text = AuroraStrings.StatusBar.text,
                    checked = statusBar,
                    onCheckedChange = { statusBar = it },
                )
                AuroraDropdownMenuCheckboxItem(
                    text = AuroraStrings.CompactRows.text,
                    checked = compact,
                    onCheckedChange = { compact = it },
                )
                AuroraDropdownMenuSeparator()
                AuroraDropdownMenuLabel(text = AuroraStrings.Panel.text)
                AuroraDropdownMenuRadioGroup(
                    value = panel,
                    onValueChange = { panel = it },
                ) {
                    AuroraDropdownMenuRadioItem(text = AuroraStrings.Bottom.text, value = "bottom")
                    AuroraDropdownMenuRadioItem(text = AuroraStrings.Right.text, value = "right")
                    AuroraDropdownMenuRadioItem(
                        text = AuroraStrings.Hidden.text,
                        value = "hidden",
                        disabled = true,
                    )
                }
                AuroraDropdownMenuSeparator()
                AuroraDropdownMenuItem(
                    text = AuroraStrings.Logout.text,
                    onClick = {},
                    leadingIcon = AuroraIcons.LogOut,
                    shortcut = "⇧⌘Q",
                    tone = AuroraDropdownMenuTone.Destructive,
                )
            }
        }
    }
}
