package ru.aequicor.uikit.gallery.demos

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import ru.aequicor.uikit.components.AuroraBadge
import ru.aequicor.uikit.gallery.*
import ru.aequicor.uikit.gallery.motion.rememberExampleValue
import ru.aequicor.uikit.motion.smoothContentSize
import ru.aequicor.uikit.theme.Aurora
import ru.aequicor.uikit.tokens.AuroraStrings

@Composable
internal fun badgeWidth(label: AuroraStrings) =
    Modifier.width(label.widestLabel(Aurora.typography.caption) + Aurora.spacing.small * 2)

@Composable
fun BadgeDemo(modifier: Modifier = Modifier) {
    val colors = Aurora.colors
    var status by rememberExampleValue<AuroraStrings?>("status", null)
    var customText by rememberExampleValue<String?>("text", null)
    var background by rememberExampleValue("containerColor", "auto")
    var ink by rememberExampleValue("contentColor", "auto")
    val palette = mapOf("primary" to colors.primary, "primaryContainer" to colors.primaryContainer,
        "surface" to colors.surface, "textPrimary" to colors.textPrimary, "success" to colors.success,
        "warning" to colors.warning, "danger" to colors.danger)
    val choices = listOf("auto" to "auto") + palette.keys.map { it to it }
    fun selectExample() { if (status == null) status = AuroraStrings.Done }
    val statuses = listOf(
        AuroraStrings.Done to "success",
        AuroraStrings.Review to "warning",
        AuroraStrings.Blocked to "danger",
    )
    StatePreview(
        status,
        listOf(null to AuroraStrings.All) + statuses.map { (name, _) -> name to name },
        { status = it; customText = null; background = "auto"; ink = "auto" },
        title = AuroraStrings.Status,
        code = {
            val calls = mutableListOf<String>()
            if (status == null) {
                calls += badgeCode(AuroraStrings.New.text, "primaryContainer", "onPrimaryContainer")
                calls += badgeCode(AuroraStrings.Beta.text, "surfaceInset", "textTertiary")
                calls += badgeCode("12", "surfaceInset", "textTertiary")
            }
            for ((name, color) in statuses) {
                if (status == null || status == name) {
                    calls += badgeCode(customText ?: name.text,
                        paletteKey(background, "$color.copy(alpha = 0.15f)"), paletteKey(ink, color))
                }
            }
            exampleColumn(calls)
        },
        properties = {
            PropertyText("text", customText ?: (status ?: AuroraStrings.Done).text) {
                selectExample()
                customText = it
            }
            PropertyChoice("containerColor", background, choices) { selectExample(); background = it }
            PropertyChoice("contentColor", ink, choices) { selectExample(); ink = it }
        },
    ) {
        Column(
            modifier = modifier.smoothContentSize(Alignment.Center),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(Aurora.spacing.small),
        ) {
            if (status == null) {
                AuroraBadge(AuroraStrings.New.text, badgeWidth(AuroraStrings.New), containerColor = colors.primaryContainer, contentColor = colors.onPrimaryContainer)
                AuroraBadge(AuroraStrings.Beta.text, badgeWidth(AuroraStrings.Beta))
                AuroraBadge("12")
            }
            statuses.forEach { (name, color) ->
                if (status == null || status == name) {
                    AuroraBadge(customText ?: name.text, if (customText == null) badgeWidth(name) else Modifier,
                        containerColor = palette[background] ?: palette.getValue(color).copy(alpha = .15f),
                        contentColor = palette.getValue(paletteKey(ink, color)))
                }
            }
        }
    }
}

private fun paletteKey(key: String, fallback: String) = if (key == "auto") fallback else key

private fun badgeCode(text: String, background: String, ink: String) = """
    AuroraBadge(
        text = ${text.kotlinLiteral()},
        containerColor = Aurora.colors.$background,
        contentColor = Aurora.colors.$ink,
    )
""".trimIndent()
