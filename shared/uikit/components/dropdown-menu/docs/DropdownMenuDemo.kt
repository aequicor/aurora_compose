package ru.aequicor.uikit.gallery.demos

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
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
import ru.aequicor.uikit.components.dropdown.AuroraDropdownMenuTriggerStyle
import ru.aequicor.uikit.components.dropdown.DropdownOffset
import ru.aequicor.uikit.components.dropdown.DropdownTriggerHeight
import ru.aequicor.uikit.components.dropdown.LocalInlineMenu
import ru.aequicor.uikit.gallery.motion.LocalStoryboardWindow
import ru.aequicor.uikit.gallery.motion.rememberExampleValue
import ru.aequicor.uikit.gallery.widestLabel
import ru.aequicor.uikit.icons.AuroraIcons
import ru.aequicor.uikit.motion.LocalMotionFrame
import ru.aequicor.uikit.tokens.AuroraStrings

// Reserve the widest translation, pill insets, gap and chevron for all trigger styles.
@Composable
internal fun optionsWidth() = Modifier.width(AuroraStrings.Options.widestLabel() + 60.dp)

class DropdownMenuSettings {
    var statusBar by mutableStateOf(true)
    var compact by mutableStateOf(false)
    var panel by mutableStateOf("bottom")
}

@Composable
fun DropdownMenuDemo(
    modifier: Modifier = Modifier.fillMaxWidth(),
    open: Boolean? = null,
    onOpenChange: (Boolean) -> Unit = {},
    disabled: Boolean = false,
    style: AuroraDropdownMenuTriggerStyle = AuroraDropdownMenuTriggerStyle.Outlined,
    triggerText: String? = null,
    settings: DropdownMenuSettings = rememberExampleValue("menuSettings", DropdownMenuSettings()).value,
) {

    val inspected = LocalMotionFrame.current != null
    val panelWidth = 224.dp
    val panelHeight = 164.dp
    val panelSize = Modifier.width(panelWidth).then(if (inspected) Modifier.heightIn(max = panelHeight) else Modifier)
    // The zero frame has no panel. Keep the same stage while scrubbing across it.
    val stage = if (LocalStoryboardWindow.current?.layer != null) {
        modifier.width(panelWidth).heightIn(min = DropdownTriggerHeight + DropdownOffset + panelHeight)
    } else modifier
    Column(stage, horizontalAlignment = Alignment.CenterHorizontally) {
        CompositionLocalProvider(LocalInlineMenu provides inspected) {
            AuroraDropdownMenu(open = open, onOpenChange = onOpenChange) {
                AuroraDropdownMenuTrigger(
                    text = triggerText ?: AuroraStrings.Options.text,
                    modifier = (if (triggerText == null) optionsWidth() else Modifier).testTag("menu-trigger"),
                    disabled = disabled,
                    style = style,
                )
                AuroraDropdownMenuContent(modifier = panelSize) {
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
                        checked = settings.statusBar,
                        onCheckedChange = { settings.statusBar = it },
                    )
                    AuroraDropdownMenuCheckboxItem(
                        text = AuroraStrings.CompactRows.text,
                        checked = settings.compact,
                        onCheckedChange = { settings.compact = it },
                    )
                    AuroraDropdownMenuSeparator()
                    AuroraDropdownMenuLabel(text = AuroraStrings.Panel.text)
                    AuroraDropdownMenuRadioGroup(
                        value = settings.panel,
                        onValueChange = { settings.panel = it },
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
}
