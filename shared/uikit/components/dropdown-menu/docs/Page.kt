package ru.aequicor.uikit.pages.dropdown_menu

import androidx.compose.runtime.Composable
import ru.aequicor.uikit.gallery.*
import ru.aequicor.uikit.pages.motion.popup
import ru.aequicor.uikit.gallery.demos.DropdownMenuDemo
import ru.aequicor.uikit.tokens.AuroraStrings

internal val page = Page(
    spec = Specification(
        anatomy = Label("Триггер, панель, группы пунктов, разделители и подменю.", "Trigger, panel, groups, dividers and submenus."),
        variants = Label("Действие, флажок, одиночный выбор и вложенная группа.", "Action, checkbox, single selection and submenu."),
        states = Label("Закрыто, открыто, активный пункт, выбранное значение, недоступный пункт.", "Closed, open, active, checked and disabled."),
        behavior = Label("Откройте меню и наведите на «Поделиться». Переход через зазор к подменю сохраняет его открытым. Нажатие вне меню закрывает его.", "Open and hover Share. Moving across the gap keeps the submenu open. Clicking outside dismisses it."),
        accessibility = Label("Триггер сообщает состояние раскрытия. После закрытия с клавиатуры фокус возвращается к нему.", "The trigger exposes expansion and receives focus after keyboard dismissal."),
        keyboard = Label("Enter открывает меню. ↑ и ↓ выбирают пункт, → открывает подменю, ← возвращает назад. Escape закрывает слой.", "Enter opens, ↑ and ↓ move, → enters a submenu, ← goes back. Escape dismisses a layer."),
        placement = Label("Отступ 6 dp. У края окна панель меняет сторону и ограничивает высоту.", "6 dp gap. Panels flip and limit their height near window edges."),
        motion = popup,
        api = "open: Boolean? · defaultOpen: Boolean · onOpenChange: (Boolean) → Unit · reduceMotion: Boolean · content: @Composable () → Unit",
        tokens = listOf(Token.Surface, Token.Border, Token.Large, Token.Menu),
    ),
    related = listOf("button"),
    thumbnail = { MiniLabel(AuroraStrings.Options.text, ru.aequicor.uikit.icons.AuroraIcons.ChevronDown) },
    section = GallerySection.Components,
    title = label(AuroraStrings.DropdownMenu),
    description = label(AuroraStrings.DropdownMenuDescription),
    content = { DropdownMenuDemo() },
    snippet = { snippet },
    setup = true,
    stage = Stage.Popup,
)

private val snippet: String @Composable get() = """
        var statusBar by remember { mutableStateOf(true) }
        var panel by remember { mutableStateOf("bottom") }

        AuroraDropdownMenu {
            AuroraDropdownMenuTrigger(text = "${AuroraStrings.Options.text}")
            AuroraDropdownMenuContent(modifier = Modifier.width(224.dp)) {
                AuroraDropdownMenuLabel(text = "${AuroraStrings.Account.text}")
                AuroraDropdownMenuItem(
                    text = "${AuroraStrings.Profile.text}",
                    onClick = { },
                    leadingIcon = AuroraIcons.User,
                    shortcut = "⇧⌘P",
                )
                AuroraDropdownMenuSub {
                    AuroraDropdownMenuSubTrigger(
                        text = "${AuroraStrings.Share.text}",
                        leadingIcon = AuroraIcons.Share,
                    )
                    AuroraDropdownMenuSubContent(modifier = Modifier.widthIn(min = 192.dp).width(IntrinsicSize.Max)) {
                        AuroraDropdownMenuItem(text = "${AuroraStrings.Email.text}", onClick = { })
                        AuroraDropdownMenuItem(text = "${AuroraStrings.CopyLink.text}", onClick = { })
                    }
                }
                AuroraDropdownMenuSeparator()
                AuroraDropdownMenuLabel(text = "${AuroraStrings.View.text}")
                AuroraDropdownMenuCheckboxItem(
                    text = "${AuroraStrings.StatusBar.text}",
                    checked = statusBar,
                    onCheckedChange = { statusBar = it },
                )
                AuroraDropdownMenuSeparator()
                AuroraDropdownMenuRadioGroup(
                    value = panel,
                    onValueChange = { panel = it },
                ) {
                    AuroraDropdownMenuRadioItem(text = "${AuroraStrings.Bottom.text}", value = "bottom")
                    AuroraDropdownMenuRadioItem(text = "${AuroraStrings.Right.text}", value = "right")
                }
                AuroraDropdownMenuSeparator()
                AuroraDropdownMenuItem(
                    text = "${AuroraStrings.Logout.text}",
                    onClick = { },
                    leadingIcon = AuroraIcons.LogOut,
                    tone = AuroraDropdownMenuTone.Destructive,
                )
            }
        }
    """.trimIndent()
