package ru.aequicor.uikit.pages.dropdown_menu

import ru.aequicor.uikit.gallery.ApiOverload
import ru.aequicor.uikit.gallery.ApiParameter
import ru.aequicor.uikit.tokens.AuroraStrings

internal fun menuParts(): List<ApiOverload> {
    val modifier = ApiParameter("modifier: Modifier = Modifier", AuroraStrings.ApiModifier)
    val text = ApiParameter("text: String", AuroraStrings.ApiMenuItemText)
    val icon = ApiParameter("leadingIcon: ImageVector? = null", AuroraStrings.ApiMenuIcon)
    val shortcut = ApiParameter("shortcut: String? = null", AuroraStrings.ApiMenuShortcut)
    val disabled = ApiParameter("disabled: Boolean = false", AuroraStrings.ApiMenuDisabled)
    val stayOpen = ApiParameter("closeOnSelect: Boolean = false", AuroraStrings.ApiMenuClose)
    val inset = ApiParameter("inset: Boolean = false", AuroraStrings.ApiMenuInset)
    val match = ApiParameter("textValue: String? = null", AuroraStrings.ApiMenuMatch)
    val items = ApiParameter("content: @Composable () → Unit", AuroraStrings.ApiMenuPanelItems)
    return listOf(
        ApiOverload("AuroraDropdownMenuContent", listOf(
            modifier,
            ApiParameter("side: AuroraDropdownMenuSide = AuroraDropdownMenuSide.Bottom", AuroraStrings.ApiMenuSide),
            ApiParameter("align: AuroraDropdownMenuAlign = AuroraDropdownMenuAlign.Start", AuroraStrings.ApiMenuAlign),
            ApiParameter("sideOffset: Dp = DropdownOffset", AuroraStrings.ApiMenuOffset),
            items,
        )),
        ApiOverload("AuroraDropdownMenuItem", listOf(
            text, ApiParameter("onClick: () → Unit", AuroraStrings.ApiMenuClick),
            modifier, icon, shortcut, disabled,
            ApiParameter("closeOnSelect: Boolean = true", AuroraStrings.ApiMenuClose),
            ApiParameter("tone: AuroraDropdownMenuTone = AuroraDropdownMenuTone.Default", AuroraStrings.ApiMenuTone),
            inset, match,
        )),
        ApiOverload("AuroraDropdownMenuCheckboxItem", listOf(
            text,
            ApiParameter("checked: Boolean", AuroraStrings.ApiMenuChecked),
            ApiParameter("onCheckedChange: ((Boolean) → Unit)? = null", AuroraStrings.ApiMenuCheckChange),
            modifier, icon, shortcut, disabled, stayOpen, match,
        )),
        ApiOverload("AuroraDropdownMenuRadioGroup", listOf(
            ApiParameter("value: String", AuroraStrings.ApiMenuSelection),
            ApiParameter("onValueChange: (String) → Unit", AuroraStrings.ApiMenuSelect),
            modifier, ApiParameter("content: @Composable () → Unit", AuroraStrings.ApiMenuRadioItems),
        )),
        ApiOverload("AuroraDropdownMenuRadioItem", listOf(
            text, ApiParameter("value: String", AuroraStrings.ApiMenuRadioValue),
            modifier, icon, shortcut, disabled, stayOpen, match,
        )),
        ApiOverload("AuroraDropdownMenuSub", listOf(
            ApiParameter("content: @Composable () → Unit", AuroraStrings.ApiMenuSubChildren),
        )),
        ApiOverload("AuroraDropdownMenuSubTrigger", listOf(text, modifier, icon, disabled, inset, match)),
        ApiOverload("AuroraDropdownMenuSubContent", listOf(
            modifier, ApiParameter("sideOffset: Dp = DropdownOffset", AuroraStrings.ApiSubOffset), items,
        )),
        ApiOverload("AuroraDropdownMenuLabel", listOf(
            ApiParameter("text: String", AuroraStrings.ApiMenuGroupLabel), modifier, inset,
        )),
        ApiOverload("AuroraDropdownMenuSeparator", listOf(modifier)),
        ApiOverload("AuroraDropdownMenuShortcut", listOf(
            ApiParameter("text: String", AuroraStrings.ApiMenuShortcut), modifier,
        )),
    )
}
