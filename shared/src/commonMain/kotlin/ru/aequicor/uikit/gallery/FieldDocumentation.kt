package ru.aequicor.uikit.gallery

import ru.aequicor.uikit.motion.RevealDetails
import ru.aequicor.uikit.gallery.motion.rememberExampleValue
import androidx.compose.foundation.layout.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import ru.aequicor.uikit.theme.Aurora
import ru.aequicor.uikit.tokens.AuroraStrings

internal data class FieldOptions(
    val prefix: String = "https://",
    val leadingIcon: Boolean = true,
    val clearable: Boolean = true,
    val tagState: MutableState<List<String>>? = null,
)

internal typealias FieldExample = @Composable FieldOptions.(String, (String) -> Unit, String, Modifier, String, String?, Boolean) -> Unit

private enum class FieldState { All, Empty, Filled, Error, Disabled }

internal val textFields = GalleryGroup(GallerySection.Components, "text-fields", AuroraStrings.TextFields)

// Group by the default appearance. A local border override never moves a catalog page.
private enum class FieldFamily(id: String, title: Label, val borderDefault: String) {
    Outlined("outlined", AuroraStrings.OutlinedGroup, "Aurora.focus.outlinedBorder"),
    Underlined("underlined", AuroraStrings.UnderlinedGroup, "Aurora.focus.underlinedBorder"),
    Material("material-classic", AuroraStrings.MaterialClassic, "Aurora.focus.materialBorder"),
    Plain("plain", AuroraStrings.PlainGroup, "Aurora.focus.plainBorder"),
    Filled("filled", AuroraStrings.FilledTextFieldTitle, "FieldBorder.None");

    val group = textFields.child(id, title)
}

internal enum class FieldStyle(
    family: FieldFamily,
    val aliases: Label,
) {
    Outlined(FieldFamily.Outlined, AuroraStrings.OutlinedInputKeywords),
    Floating(FieldFamily.Outlined, AuroraStrings.FloatingTextFieldKeywords),
    Prefix(FieldFamily.Outlined, AuroraStrings.PrefixTextFieldKeywords),
    Password(FieldFamily.Outlined, AuroraStrings.PasswordTextFieldKeywords),
    Tags(FieldFamily.Outlined, AuroraStrings.TagsTextFieldKeywords),
    Underlined(FieldFamily.Underlined, AuroraStrings.UnderlinedInputKeywords),
    Material(FieldFamily.Material, AuroraStrings.MaterialInputKeywords),
    Plain(FieldFamily.Plain, AuroraStrings.PlainInputKeywords),
    Filled(FieldFamily.Filled, AuroraStrings.FilledTextFieldKeywords),
    Search(FieldFamily.Filled, AuroraStrings.SearchTextFieldKeywords);

    val group = family.group
    val borderDefault = family.borderDefault

    val label: AuroraStrings get() = when (this) {
        Outlined -> AuroraStrings.FieldProject
        Underlined -> AuroraStrings.FieldJob
        Filled -> AuroraStrings.FieldCity
        Floating -> AuroraStrings.FieldMail
        Search -> AuroraStrings.FieldFind
        Prefix -> AuroraStrings.FieldSite
        Password -> AuroraStrings.FieldPassword
        Tags -> AuroraStrings.FieldSkills
        else -> AuroraStrings.Name
    }

    val hint: String @Composable get() = when (this) {
        Filled -> AuroraStrings.FieldCityHint.text
        Search -> AuroraStrings.FieldFind.text
        Tags -> AuroraStrings.FieldNewTag.text
        Prefix -> "example.com"
        Password -> ""
        Floating -> "name@example.com"
        else -> AuroraStrings.NameHint.text
    }
}

private fun FieldStyle.sizing(multiline: Boolean): ComponentSizing {
    val height = when {
        this == FieldStyle.Material -> if (multiline) AuroraStrings.MaterialAreaLayoutHeight
            else AuroraStrings.MaterialLayoutHeight
        multiline -> AuroraStrings.AreaLayoutHeight
        this == FieldStyle.Plain -> AuroraStrings.FieldLayoutHeight
        this == FieldStyle.Floating -> AuroraStrings.FloatingLineSize
        this == FieldStyle.Search -> AuroraStrings.SearchLineSize
        this == FieldStyle.Tags -> AuroraStrings.TagsLineSize
        else -> AuroraStrings.FieldLineSize
    }
    val padding = when (this) {
        FieldStyle.Outlined -> if (multiline) AuroraStrings.OutlinedLayoutPadding else AuroraStrings.FieldLineSpace
        FieldStyle.Underlined -> if (multiline) AuroraStrings.FieldLayoutPadding else AuroraStrings.UnderlineLineSpace
        FieldStyle.Plain -> AuroraStrings.FieldLayoutPadding
        FieldStyle.Material -> AuroraStrings.MaterialLayoutPadding
        FieldStyle.Floating -> AuroraStrings.FieldLineSpace
        FieldStyle.Filled -> AuroraStrings.FilledLineSpace
        FieldStyle.Search -> AuroraStrings.SearchLineSpace
        FieldStyle.Password -> AuroraStrings.PasswordLineSpace
        FieldStyle.Prefix -> AuroraStrings.PrefixLineSpace
        FieldStyle.Tags -> AuroraStrings.TagsLineSpace
    }
    return ComponentSizing(AuroraStrings.FieldLayoutWidth, height, padding, AuroraStrings.FieldOuterMargin)
}

internal fun fieldPage(
    addedAt: kotlin.time.Instant,
    title: Label,
    style: FieldStyle,
    name: String,
    description: Label,
    multiline: Boolean,
    motion: MotionProfile? = null,
    requiredApi: List<ApiParameter> = emptyList(),
    optionalApi: List<ApiParameter> = emptyList(),
    usage: List<UsageTopic>,
    field: FieldExample,
) = Page(
    section = style.group.section,
    group = style.group,
    addedAt = addedAt,
    title = title,
    description = description,
    stage = Stage.Input,
    related = listOf("focus"),
    codeName = name,
    searchAliases = Label { language ->
        val type = if (multiline) AuroraStrings.AreaKeywords else AuroraStrings.FieldKeywords
        "${type.resolve(language)} ${style.aliases.resolve(language)}"
    },
    preview = {
        val label = if (multiline) AuroraStrings.Description else style.label
        val sample = if (multiline) AuroraStrings.FieldSample else AuroraStrings.Aurora
        var input by remember { mutableStateOf<String?>(null) }
        val value = input ?: if (style == FieldStyle.Material) "" else sample.text
        FieldOptions().field(value, { input = it }, label.text, Modifier.widthIn(max = 288.dp).fillMaxWidth(),
            style.hint, null, true)
    },
    content = {
        BoxWithConstraints(Modifier.fillMaxWidth()) {
            FieldDemo(field, name, style, multiline, single = maxWidth < 300.dp)
        }
    },
    spec = Specification(
        usage = usage,
        anatomy = when (style) {
            FieldStyle.Search -> AuroraStrings.SearchAnatomy
            FieldStyle.Tags -> AuroraStrings.TagsAnatomy
            FieldStyle.Password -> AuroraStrings.PasswordAnatomy
            FieldStyle.Prefix -> AuroraStrings.PrefixAnatomy
            FieldStyle.Filled -> AuroraStrings.FilledAnatomy
            else -> AuroraStrings.FieldAnatomy
        },
        variants = AuroraStrings.FieldVariants,
        motion = motion,
        sizing = style.sizing(multiline),
        states = AuroraStrings.FieldStates,
        behavior = AuroraStrings.FieldBehavior,
        accessibility = AuroraStrings.FieldAccessibility,
        api = listOf(
            ApiParameter("value: String", AuroraStrings.ApiValue),
            ApiParameter("onValueChange: (String) → Unit", AuroraStrings.ApiOnValueChange),
            ApiParameter("label: String", AuroraStrings.ApiFieldLabel),
        ) + requiredApi + listOf(
            ApiParameter("modifier: Modifier = Modifier", AuroraStrings.ApiModifier, inOverview = false),
            ApiParameter("placeholder: String = \"\"", AuroraStrings.ApiPlaceholder),
            ApiParameter("errorText: String? = null", AuroraStrings.ApiErrorText),
            ApiParameter("enabled: Boolean = true", AuroraStrings.ApiEnabled),
            ApiParameter("border: FieldBorder = ${style.borderDefault}", AuroraStrings.ApiBorder, inOverview = false),
            ApiParameter("focusIndicator: FieldFocus = Aurora.focus.fieldFocus", AuroraStrings.ApiFocusIndicator, inOverview = false),
        ) + optionalApi,
        input = if (multiline) AuroraStrings.MultilineInput
            else AuroraStrings.SingleLineInput,
        keyboard = when (style) {
            FieldStyle.Search -> AuroraStrings.SearchKeys
            FieldStyle.Tags -> AuroraStrings.TagsKeys
            else -> AuroraStrings.FieldKeyboard
        },
        tokens = listOf(Token.Body, Token.Text, Token.Secondary, Token.Border, Token.Error, Token.Padding),
    ),
    order = 20 + style.ordinal * 2 + if (multiline) 1 else 0,
)

@Composable
private fun FieldDemo(field: FieldExample, name: String, style: FieldStyle, multiline: Boolean, single: Boolean) {
    var options by rememberExampleValue("options", FieldOptions())
    var value by rememberExampleValue("value", "")
    var customLabel by rememberExampleValue<String?>("label", null)
    var customHint by rememberExampleValue<String?>("placeholder", null)
    var customError by rememberExampleValue<String?>("errorText", null)
    var invalid by rememberExampleValue("invalid", "")
    var state by rememberExampleValue("state", if (single) FieldState.Empty else FieldState.All)
    var sample by rememberExampleValue("sample", "")
    val sampleName = AuroraStrings.Aurora.text
    val all = state == FieldState.All
    val disabled = state == FieldState.Disabled
    val isError = state == FieldState.Error
    val required = AuroraStrings.RequiredField.text
    val error = customError ?: AuroraStrings.EnterValue.text
    val disabledLabel = AuroraStrings.Disabled.text
    val unavailable = AuroraStrings.Unavailable.text
    val label = customLabel ?: when {
        isError -> required
        disabled -> disabledLabel
        multiline -> AuroraStrings.Description.text
        else -> style.label.text
    }
    val hint = customHint ?: if (multiline) AuroraStrings.DescriptionHint.text else style.hint
    val current = if (all) value else sample
    fun update(next: String) {
        if (all) value = next else {
            sample = next
            state = when {
                disabled -> FieldState.Disabled
                isError && next.isBlank() -> FieldState.Error
                next.isEmpty() -> FieldState.Empty
                else -> FieldState.Filled
            }
        }
    }
    @Composable
    fun settings(key: String) = if (style != FieldStyle.Tags) options
        else options.copy(tagState = rememberExampleValue(key, listOf("UI", "UX")))

    val primary = FieldSample(current, label, hint, error.takeIf { isError }, !disabled, settings("tags"))
    val secondary = FieldSample(invalid, required, hint, error.takeIf { invalid.isBlank() }, true, settings("requiredTags"))
    val inactive = FieldSample(unavailable, disabledLabel, "", null, false, settings("disabledTags"))
    StatePreview(state, listOf(
        FieldState.All to AuroraStrings.All,
        FieldState.Empty to AuroraStrings.Empty,
        FieldState.Filled to AuroraStrings.Filled,
        FieldState.Error to AuroraStrings.Error,
        FieldState.Disabled to AuroraStrings.Disabled,
    ), {
        state = it
        sample = when (it) {
            FieldState.Filled -> sampleName
            FieldState.Disabled -> unavailable
            else -> ""
        }
    }, code = {
        val samples = if (all) listOf(primary, secondary, inactive) else listOf(primary)
        val suggestions = if (style == FieldStyle.Search) fieldProjects() else emptyList()
        exampleColumn(samples.mapIndexed { index, sample ->
            sample.code(name, style, suggestions, listOf("", "Required", "Disabled")[index],
                requiredError = if (all && index == 1) error else null)
        }, "Aurora.spacing.medium")
    }, properties = {
        PropertyText("value", current, secret = style == FieldStyle.Password, onChange = ::update)
        PropertyText("label", label) { customLabel = it }
        PropertyText("placeholder", hint) { customHint = it }
        PropertyText("errorText", if (isError) error else "") {
            customError = it.ifEmpty { null }
            sample = current
            state = when {
                it.isNotEmpty() -> FieldState.Error
                current.isEmpty() -> FieldState.Empty
                else -> FieldState.Filled
            }
        }
        when (style) {
            FieldStyle.Prefix -> PropertyText("prefix", options.prefix) { options = options.copy(prefix = it) }
            FieldStyle.Filled -> {
                PropertyToggle("leadingIcon", options.leadingIcon) { options = options.copy(leadingIcon = it) }
                PropertyToggle("clearable", options.clearable) { options = options.copy(clearable = it) }
            }
            else -> Unit
        }
        PropertyToggle("enabled", !disabled) {
            sample = current
            state = when {
                !it -> FieldState.Disabled
                current.isEmpty() -> FieldState.Empty
                else -> FieldState.Filled
            }
        }
    }) {
        Column(Modifier.widthIn(max = 420.dp).fillMaxWidth()) {
            primary.render(field, ::update)
            RevealDetails(all) {
                val gap = Aurora.spacing.medium
                Column(Modifier.padding(top = gap), verticalArrangement = Arrangement.spacedBy(gap)) {
                    secondary.render(field) { invalid = it }
                    inactive.render(field) {}
                }
            }
        }
    }
}

private data class FieldSample(
    val value: String,
    val label: String,
    val hint: String,
    val error: String?,
    val enabled: Boolean,
    val options: FieldOptions,
) {
    @Composable
    fun render(field: FieldExample, change: (String) -> Unit) {
        options.field(value, change, label, Modifier, hint, error, enabled)
    }

    fun code(name: String, style: FieldStyle, suggestions: List<String>, suffix: String, requiredError: String?): String =
        buildString {
            val input = "value$suffix"
            val tags = "tags$suffix"
            // Never reveal a password in a selectable snippet or on the clipboard.
            val initial = if (style == FieldStyle.Password) "" else value
            appendLine("var $input by remember { mutableStateOf(${initial.kotlinLiteral()}) }")
            val errorCode = if (requiredError != null) "if ($input.isBlank()) ${requiredError.kotlinLiteral()} else null"
                else error?.kotlinLiteral() ?: "null"
            if (style == FieldStyle.Tags) {
                val items = requireNotNull(options.tagState).value.kotlinList()
                appendLine("var $tags by remember { mutableStateOf($items) }")
            }
            appendLine("$name(")
            appendLine("    value = $input,")
            appendLine("    onValueChange = { $input = it },")
            appendLine("    label = ${label.kotlinLiteral()},")
            appendLine("    placeholder = ${hint.kotlinLiteral()},")
            appendLine("    errorText = $errorCode,")
            appendLine("    enabled = $enabled,")
            when (style) {
                FieldStyle.Filled -> {
                    appendLine("    leadingIcon = ${if (options.leadingIcon) "AuroraIcons.Location" else "null"},")
                    appendLine("    clearable = ${options.clearable},")
                }
                FieldStyle.Prefix -> appendLine("    prefix = ${options.prefix.kotlinLiteral()},")
                FieldStyle.Search -> appendLine("    suggestions = ${suggestions.kotlinList()},")
                FieldStyle.Tags -> {
                    appendLine("    tags = $tags,")
                    appendLine("    onTagsChange = { $tags = it },")
                }
                else -> Unit
            }
            append(")")
        }
}
