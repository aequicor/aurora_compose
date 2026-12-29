package ru.aequicor.uikit.pages.dropdown_menu

import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import ru.aequicor.uikit.components.dropdown.*
import ru.aequicor.uikit.gallery.*
import ru.aequicor.uikit.gallery.demos.DropdownMenuDemo
import ru.aequicor.uikit.gallery.demos.DropdownMenuSettings
import ru.aequicor.uikit.gallery.motion.LocalPlayback
import ru.aequicor.uikit.gallery.motion.rememberExampleValue
import ru.aequicor.uikit.pages.motion.popup
import ru.aequicor.uikit.tokens.AuroraStrings

internal val page = Page(
    preview = { DropdownMenuDemo(modifier = Modifier) },
    addedAt = kotlin.time.Instant.parse("2026-12-28T16:10:14.021685Z"),
    spec = Specification(
        usage = menuTopics(),
        parts = menuParts(),
        anatomy = AuroraStrings.MenuAnatomy,
        variants = AuroraStrings.MenuVariants,
        states = AuroraStrings.MenuStates,
        sizing = ComponentSizing(
            width = AuroraStrings.MenuLayoutWidth,
            height = AuroraStrings.MenuLayoutHeight,
            padding = AuroraStrings.MenuLayoutPadding,
        ),
        behavior = AuroraStrings.MenuBehavior,
        accessibility = AuroraStrings.MenuAccessibility,
        keyboard = AuroraStrings.MenuKeyboard,
        placement = AuroraStrings.MenuPlacement,
        motion = popup,
        api = listOf(
            ApiParameter("open: Boolean? = null", AuroraStrings.ApiMenuOpen),
            ApiParameter("defaultOpen: Boolean = false", AuroraStrings.ApiMenuDefaultOpen),
            ApiParameter("onOpenChange: (Boolean) → Unit = {}", AuroraStrings.ApiMenuOnOpenChange),
            ApiParameter("reduceMotion: Boolean = false", AuroraStrings.ApiReduceMotion, inOverview = false),
            ApiParameter("content: @Composable () → Unit", AuroraStrings.ApiMenuContent),
        ),
        overloads = listOf(
            ApiOverload("AuroraDropdownMenuTrigger", listOf(
                ApiParameter("text: String", AuroraStrings.ApiTriggerText),
                ApiParameter("modifier: Modifier = Modifier", AuroraStrings.ApiModifier),
                ApiParameter("disabled: Boolean = false", AuroraStrings.ApiTriggerDisabled),
                ApiParameter("outlined: Boolean = true", AuroraStrings.ApiTriggerOutlined),
            )),
            ApiOverload("AuroraDropdownMenuTrigger", listOf(
                ApiParameter("text: String", AuroraStrings.ApiTriggerText),
                ApiParameter("style: AuroraDropdownMenuTriggerStyle", AuroraStrings.ApiTriggerStyle),
                ApiParameter("modifier: Modifier = Modifier", AuroraStrings.ApiModifier),
                ApiParameter("disabled: Boolean = false", AuroraStrings.ApiTriggerDisabled),
            )),
        ),
        tokens = listOf(Token.Surface, Token.Border, Token.Large, Token.Menu, Token.Pill, Token.LabelText, Token.Gap),
    ),
    related = listOf("button"),
    section = GallerySection.Components,
    title = AuroraStrings.DropdownMenu,
    codeName = "AuroraDropdownMenu",
    keywords = "AuroraDropdownMenuTrigger AuroraDropdownMenuItem",
    searchAliases = AuroraStrings.DropdownKeywords,
    description = AuroraStrings.DropdownMenuDescription,
    content = {
        var state by rememberExampleValue("state", MenuState())
        val settings by rememberExampleValue("menuSettings", DropdownMenuSettings())
        var customText by rememberExampleValue<String?>("text", null)
        val text = customText ?: AuroraStrings.Options.text
        val frame = LocalPlayback.current?.frame
        val shown = if (frame == null) state else MenuState(
            open = frame.properties["alpha"] != 0f,
            style = state.style,
        )
        StatePreview(if (shown.disabled) MenuState(disabled = true) else shown, listOf(
            MenuState() to AuroraStrings.MenuClosed,
            MenuState(open = true) to AuroraStrings.MenuOpen,
            MenuState(style = AuroraDropdownMenuTriggerStyle.Borderless) to AuroraStrings.Borderless,
            MenuState(open = true, style = AuroraDropdownMenuTriggerStyle.Borderless) to AuroraStrings.OpenBorderless,
            MenuState(style = AuroraDropdownMenuTriggerStyle.Underlined) to AuroraStrings.Underlined,
            MenuState(open = true, style = AuroraDropdownMenuTriggerStyle.Underlined) to AuroraStrings.OpenUnderlined,
            MenuState(disabled = true) to AuroraStrings.Disabled,
        ), { state = it }, title = AuroraStrings.Mode, code = {
            menuCode(text, shown, settings)
        }, properties = {
            PropertyText("text", text) { customText = it }
            PropertyChoice("style", shown.style, AuroraDropdownMenuTriggerStyle.entries.map { it to it.name }) {
                state = shown.copy(style = it)
            }
            PropertyToggle("disabled", shown.disabled) { state = shown.copy(disabled = it, open = false) }
        }) {
            DropdownMenuDemo(
                modifier = Modifier,
                triggerText = customText,
                settings = settings,
                open = shown.open,
                onOpenChange = { state = shown.copy(open = it) },
                disabled = shown.disabled,
                style = shown.style,
            )
        }
    },
    setup = true,
    stage = Stage.Popup,
)

private data class MenuState(
    val open: Boolean = false,
    val style: AuroraDropdownMenuTriggerStyle = AuroraDropdownMenuTriggerStyle.Outlined,
    val disabled: Boolean = false,
)

@Composable
private fun menuCode(text: String, state: MenuState, settings: DropdownMenuSettings) = """
    var open by remember { mutableStateOf(${state.open}) }
    AuroraDropdownMenu(open = open, onOpenChange = { open = it }) {
        AuroraDropdownMenuTrigger(
            text = ${text.kotlinLiteral()},
            style = AuroraDropdownMenuTriggerStyle.${state.style.name},
            disabled = ${state.disabled},
        )
        var statusBar by remember { mutableStateOf(${settings.statusBar}) }
        var compact by remember { mutableStateOf(${settings.compact}) }
        var panel by remember { mutableStateOf(${settings.panel.kotlinLiteral()}) }
        AuroraDropdownMenuContent(modifier = Modifier.width(224.dp)) {
            AuroraDropdownMenuLabel(text = ${AuroraStrings.Account.text.kotlinLiteral()})
            AuroraDropdownMenuItem(
                text = ${AuroraStrings.Profile.text.kotlinLiteral()},
                onClick = {},
                leadingIcon = AuroraIcons.User,
                shortcut = "⇧⌘P",
            )
            AuroraDropdownMenuItem(
                text = ${AuroraStrings.Billing.text.kotlinLiteral()},
                onClick = {},
                leadingIcon = AuroraIcons.CreditCard,
                shortcut = "⌘B",
            )
            AuroraDropdownMenuItem(
                text = ${AuroraStrings.Settings.text.kotlinLiteral()},
                onClick = {},
                leadingIcon = AuroraIcons.Settings,
                shortcut = "⌘,",
            )
            AuroraDropdownMenuSub {
                AuroraDropdownMenuSubTrigger(
                    text = ${AuroraStrings.Share.text.kotlinLiteral()},
                    leadingIcon = AuroraIcons.Share,
                )
                AuroraDropdownMenuSubContent(modifier = Modifier.widthIn(min = 192.dp).width(IntrinsicSize.Max)) {
                    AuroraDropdownMenuItem(
                        text = ${AuroraStrings.Email.text.kotlinLiteral()},
                        onClick = {},
                        leadingIcon = AuroraIcons.Mail,
                    )
                    AuroraDropdownMenuItem(
                        text = ${AuroraStrings.Message.text.kotlinLiteral()},
                        onClick = {},
                        leadingIcon = AuroraIcons.MessageSquare,
                    )
                    AuroraDropdownMenuItem(
                        text = ${AuroraStrings.CopyLink.text.kotlinLiteral()},
                        onClick = {},
                        leadingIcon = AuroraIcons.Link,
                    )
                }
            }
            AuroraDropdownMenuSeparator()
            AuroraDropdownMenuLabel(text = ${AuroraStrings.View.text.kotlinLiteral()})
            AuroraDropdownMenuCheckboxItem(
                text = ${AuroraStrings.StatusBar.text.kotlinLiteral()},
                checked = statusBar,
                onCheckedChange = { statusBar = it },
            )
            AuroraDropdownMenuCheckboxItem(
                text = ${AuroraStrings.CompactRows.text.kotlinLiteral()},
                checked = compact,
                onCheckedChange = { compact = it },
            )
            AuroraDropdownMenuSeparator()
            AuroraDropdownMenuLabel(text = ${AuroraStrings.Panel.text.kotlinLiteral()})
            AuroraDropdownMenuRadioGroup(
                value = panel,
                onValueChange = { panel = it },
            ) {
                AuroraDropdownMenuRadioItem(text = ${AuroraStrings.Bottom.text.kotlinLiteral()}, value = "bottom")
                AuroraDropdownMenuRadioItem(text = ${AuroraStrings.Right.text.kotlinLiteral()}, value = "right")
                AuroraDropdownMenuRadioItem(
                    text = ${AuroraStrings.Hidden.text.kotlinLiteral()},
                    value = "hidden",
                    disabled = true,
                )
            }
            AuroraDropdownMenuSeparator()
            AuroraDropdownMenuItem(
                text = ${AuroraStrings.Logout.text.kotlinLiteral()},
                onClick = {},
                leadingIcon = AuroraIcons.LogOut,
                shortcut = "⇧⌘Q",
                tone = AuroraDropdownMenuTone.Destructive,
            )
        }
    }
""".trimIndent()
