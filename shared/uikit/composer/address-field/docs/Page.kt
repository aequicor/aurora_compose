package ru.aequicor.uikit.pages.address_field

import androidx.compose.foundation.layout.widthIn
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import ru.aequicor.uikit.composer.AddressField
import ru.aequicor.uikit.gallery.*
import ru.aequicor.uikit.tokens.AuroraStrings

internal val page = Page(
    section = GallerySection.Composer,
    codeName = "AddressField",
    spec = Specification(
        anatomy = AuroraStrings.AddressAnatomy,
        variants = AuroraStrings.AddressVariants,
        states = AuroraStrings.AddressStates,
        behavior = AuroraStrings.AddressBehavior,
        input = AuroraStrings.AddressInput,
        keyboard = AuroraStrings.AddressKeyboard,
        accessibility = AuroraStrings.AddressAccessibility,
        sizing = ComponentSizing(AuroraStrings.AddressLayoutWidth, AuroraStrings.AddressLayoutHeight,
            AuroraStrings.AddressLayoutPadding),
        requirements = listOf(WidgetRequirement("ADDR-01", AuroraStrings.AddressCheck, AuroraStrings.AddressExpectation)),
        api = listOf(
            ApiParameter("value: String", AuroraStrings.ApiValue),
            ApiParameter("onValueChange: (String) → Unit", AuroraStrings.ApiOnValueChange),
            ApiParameter("label: String", AuroraStrings.ApiFieldLabel),
            ApiParameter("clearLabel: String", AuroraStrings.AddressApiClear),
            ApiParameter("invalidLabel: String", AuroraStrings.AddressApiInvalid),
            ApiParameter("modifier: Modifier = Modifier", AuroraStrings.ApiModifier),
        ),
        tokens = listOf(Token.Body, Token.LabelText, Token.Gap, Token.Border, Token.Error, Token.Fast),
    ),
    title = AuroraStrings.AddressField,
    keywords = "AddressField",
    searchAliases = AuroraStrings.AddressKeywords,
    description = AuroraStrings.AddressDescription,
    content = {
        val sample = AuroraStrings.SampleAddress.text
        var address by remember { mutableStateOf(sample) }
        AddressField(address, { address = it }, AuroraStrings.Address.text,
            AuroraStrings.ClearAddress.text,
            AuroraStrings.InvalidAddress.text,
            Modifier.widthIn(max = 420.dp))
    },
    snippet = { """
        var address by remember { mutableStateOf("") }
        AddressField(address, { address = it }, "${AuroraStrings.Address.text}", "${AuroraStrings.ClearAddress.text}", "${AuroraStrings.InvalidAddress.text}")
    """.trimIndent() },
    related = listOf("outlined-text-field", "icon-button"),
)
