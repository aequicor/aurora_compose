package ru.aequicor.uikit.gallery

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ru.aequicor.uikit.components.text_fields.filled.AuroraFilledTextField
import ru.aequicor.uikit.components.text_fields.filled.AuroraSearchTextField
import ru.aequicor.uikit.components.text_fields.outlined.AuroraFloatingTextField
import ru.aequicor.uikit.components.text_fields.outlined.AuroraOutlinedTextField
import ru.aequicor.uikit.components.text_fields.outlined.AuroraPasswordTextField
import ru.aequicor.uikit.components.text_fields.outlined.AuroraPrefixTextField
import ru.aequicor.uikit.components.text_fields.outlined.AuroraTagsTextField
import ru.aequicor.uikit.components.text_fields.underlined.AuroraUnderlinedTextField
import ru.aequicor.uikit.icons.AuroraIcons
import ru.aequicor.uikit.motion.smoothContentSize
import ru.aequicor.uikit.theme.Aurora
import ru.aequicor.uikit.tokens.AuroraStrings

private val examples = listOf(
    "outlined-text-field" to AuroraStrings.FieldFrame,
    "filled-text-field" to AuroraStrings.FilledTextFieldTitle,
    "floating-text-field" to AuroraStrings.FloatingTextFieldTitle,
    "underlined-text-field" to AuroraStrings.FieldLine,
    "search-text-field" to AuroraStrings.SearchTextFieldTitle,
    "prefix-text-field" to AuroraStrings.PrefixTextFieldTitle,
    "password-text-field" to AuroraStrings.PasswordTextFieldTitle,
    "tags-text-field" to AuroraStrings.TagsTextFieldTitle,
)

/** Interactive group overview. Editor state survives changes in the column count. */
@Composable
fun TextFieldsShowcase(modifier: Modifier = Modifier, onOpenComponent: ((ComponentId) -> Unit)? = null) {
    val colors = Aurora.colors
    val city = AuroraStrings.FieldCityValue.text
    val job = AuroraStrings.FieldJobValue.text
    val values = remember { mutableStateListOf<String?>("ыфыфвы", null, "ывы", null, "фывыф", "", "Aurora2026", "") }
    var tags by remember { mutableStateOf(listOf("UI", "UX")) }
    val space = Aurora.spacing
    BoxWithConstraints(modifier.widthIn(max = 1142.dp).fillMaxWidth().testTag("field-showcase")) {
        val columns = if (maxWidth >= 710.dp) 2 else 1
        val gap = (maxWidth - 690.dp).coerceIn(space.extraExtraLarge + space.tiny, 66.dp)
        Column(Modifier.fillMaxWidth().smoothContentSize()
            .padding(horizontal = if (columns == 1) space.large else 27.dp)
            .padding(top = 22.dp, bottom = 24.dp)) {
            for (row in examples.indices.step(columns)) {
                if (row > 0) {
                    Row(Modifier.padding(top = space.extraLarge, bottom = 21.dp),
                        horizontalArrangement = Arrangement.spacedBy(gap)) {
                        repeat(columns) {
                            Spacer(Modifier.weight(1f).height(1.dp).background(colors.fieldDivider))
                        }
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(gap)) {
                    repeat(columns) { col ->
                        val i = row + col
                        val value = values[i] ?: if (i == 1) city else job
                        val change: (String) -> Unit = { values[i] = it }
                        Column(Modifier.weight(1f).testTag("field-example-$i")) {
                            Row(Modifier.semantics { heading() }) {
                                Text("0${i + 1}", Modifier.width(space.extraLarge).alignByBaseline(),
                                    color = colors.fieldAccent, style = Aurora.typography.fieldNumber)
                                val (id, label) = examples[i]
                                val link = if (onOpenComponent == null) Modifier else Modifier.componentLink { onOpenComponent(id) }
                                Text(label.text, Modifier.alignByBaseline().then(link),
                                    style = Aurora.typography.fieldHeading, color = colors.fieldText)
                            }
                            Spacer(Modifier.height(15.dp))
                            when (i) {
                                0 -> AuroraOutlinedTextField(value, change, AuroraStrings.FieldProject.text,
                                    placeholder = AuroraStrings.FieldSummer.text)
                                1 -> AuroraFilledTextField(value, change, AuroraStrings.FieldCity.text,
                                    placeholder = AuroraStrings.FieldCityHint.text, leadingIcon = AuroraIcons.Location)
                                2 -> AuroraFloatingTextField(value, change, AuroraStrings.FieldMail.text)
                                3 -> AuroraUnderlinedTextField(value, change, AuroraStrings.FieldJob.text)
                                4 -> {
                                    Spacer(Modifier.height(26.dp))
                                    AuroraSearchTextField(value, change, AuroraStrings.FieldFind.text,
                                        placeholder = AuroraStrings.FieldFind.text,
                                        suggestions = fieldProjects(),
                                        initiallyExpanded = columns == 2)
                                }
                                5 -> AuroraPrefixTextField(value, change, AuroraStrings.FieldSite.text, placeholder = "example.com")
                                6 -> AuroraPasswordTextField(value, change, AuroraStrings.FieldPassword.text)
                                7 -> {
                                    AuroraTagsTextField(value, change, AuroraStrings.FieldSkills.text, tags, { tags = it },
                                        placeholder = AuroraStrings.FieldNewTag.text)
                                    Text(AuroraStrings.FieldTagHint.text, Modifier.padding(top = 6.dp),
                                        style = Aurora.typography.fieldText.copy(fontSize = 13.sp,
                                            lineHeight = 19.sp, letterSpacing = 0.sp), color = colors.fieldLabel)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
internal fun fieldProjects() = listOf(
    AuroraStrings.FieldMobile.text, AuroraStrings.FieldStudio.text,
    AuroraStrings.DesignSystem.text, AuroraStrings.FieldSummer.text,
)
