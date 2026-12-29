package ru.aequicor.uikit.gallery.demos

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import ru.aequicor.uikit.components.AuroraButton
import ru.aequicor.uikit.components.AuroraButtonStyle
import ru.aequicor.uikit.gallery.*
import ru.aequicor.uikit.gallery.motion.LocalPlayback
import ru.aequicor.uikit.gallery.motion.rememberExampleValue
import ru.aequicor.uikit.icons.AuroraIcons
import ru.aequicor.uikit.pages.motion.previewInteractions
import ru.aequicor.uikit.theme.Aurora
import ru.aequicor.uikit.theme.AuroraTheme
import ru.aequicor.uikit.theme.ThemeMode
import ru.aequicor.uikit.tokens.AuroraStrings

private enum class ButtonState { Default, Hover, Pressed }

@Composable
fun ButtonDemo(modifier: Modifier = Modifier) {
    var state by rememberExampleValue("state", ButtonState.Default)
    var customText by rememberExampleValue<String?>("text", null)
    var variant by rememberExampleValue<AuroraButtonStyle?>("style", null)
    var icon by rememberExampleValue("leadingIcon", false)
    val frame = LocalPlayback.current?.frame
    val shown = when {
        frame == null -> state
        frame.scenario == "hover" && frame.progress > 0f -> ButtonState.Hover
        (frame.properties["scale"] ?: 1f) < .999f -> ButtonState.Pressed
        else -> ButtonState.Default
    }
    val examples = variant?.let {
        listOf(ButtonExample(customText ?: AuroraStrings.Primary.text, it, icon))
    } ?: listOf(
        ButtonExample(AuroraStrings.Primary.text, AuroraButtonStyle.Primary, false, AuroraStrings.Primary),
        ButtonExample(AuroraStrings.Secondary.text, AuroraButtonStyle.Secondary, false, AuroraStrings.Secondary),
        ButtonExample(AuroraStrings.Ghost.text, AuroraButtonStyle.Ghost, false, AuroraStrings.Ghost),
        ButtonExample(AuroraStrings.PlayDemo.text, AuroraButtonStyle.Primary, true, AuroraStrings.PlayDemo),
    )
    StatePreview(shown, listOf(
        ButtonState.Default to AuroraStrings.ButtonDefault,
        ButtonState.Hover to AuroraStrings.ButtonHovered,
        ButtonState.Pressed to AuroraStrings.ButtonPressed,
    ), { state = it }, code = { buttonCode(examples, shown) }, properties = {
        PropertyText("text", customText ?: AuroraStrings.Primary.text) {
            if (variant == null) variant = AuroraButtonStyle.Primary
            customText = it
        }
        PropertyChoice("style", variant, listOf(null to AuroraStrings.All.text) +
            AuroraButtonStyle.entries.map { it to it.name }) {
            variant = it
            if (it == null) {
                customText = null
                icon = false
            }
        }
        PropertyToggle("leadingIcon", icon) {
            if (variant == null) variant = AuroraButtonStyle.Primary
            icon = it
        }
    }) {
        @Composable
        fun interactions() = previewInteractions(
            active = frame == null && state != ButtonState.Default,
            press = state == ButtonState.Pressed,
        )
        Column(
            modifier = modifier,
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(Aurora.spacing.small),
        ) {
            examples.forEach { example ->
                val width = example.reserve?.let {
                    Modifier.width(it.widestLabel(Aurora.typography.buttonLabel) + if (example.play) 52.dp else 32.dp)
                }
                AuroraButton(example.text, {}, width ?: Modifier, style = example.style,
                    leadingIcon = if (example.play) AuroraIcons.Play else null, interactionSource = interactions())
            }
        }
    }
}

private data class ButtonExample(
    val text: String,
    val style: AuroraButtonStyle,
    val play: Boolean,
    val reserve: AuroraStrings? = null,
)

private fun buttonCode(examples: List<ButtonExample>, state: ButtonState): String {
    val interaction = when (state) {
        ButtonState.Default -> ""
        ButtonState.Hover -> "HoverInteraction.Enter()"
        ButtonState.Pressed -> "PressInteraction.Press(Offset.Zero)"
    }
    val setup = if (interaction.isEmpty()) "" else """
        val interactions = remember { MutableInteractionSource() }
        LaunchedEffect(interactions) {
            interactions.emit($interaction)
        }
    """.trimIndent() + "\n"
    return setup + exampleColumn(examples.map { example ->
        buildString {
            appendLine("AuroraButton(")
            appendLine("    text = ${example.text.kotlinLiteral()},")
            appendLine("    onClick = { },")
            appendLine("    style = AuroraButtonStyle.${example.style.name},")
            appendLine("    leadingIcon = ${if (example.play) "AuroraIcons.Play" else "null"},")
            if (interaction.isNotEmpty()) appendLine("    interactionSource = interactions,")
            append(")")
        }
    })
}

@Preview
@Composable
private fun AuroraButtonPreview() {
    AuroraTheme(ThemeMode.AuroraLight) { ButtonDemo() }
}
