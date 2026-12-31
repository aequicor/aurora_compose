package ru.aequicor.uikit.pages.text

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import ru.aequicor.uikit.components.AuroraText
import ru.aequicor.uikit.gallery.*
import ru.aequicor.uikit.gallery.motion.rememberExampleValue
import ru.aequicor.uikit.motion.smoothContentSize
import ru.aequicor.uikit.theme.Aurora
import ru.aequicor.uikit.tokens.AuroraStrings

@Composable
internal fun TextDemo() {
    var label by rememberExampleValue<String?>("text", null)
    var selected by rememberExampleValue("style", "body")
    val examples = listOf("body" to AuroraStrings.TextBody, "titleMedium" to AuroraStrings.TextHeading,
        "caption" to AuroraStrings.TextCaption)
    val content = label ?: AuroraStrings.TextSample.text
    val style = when (selected) {
        "titleMedium" -> Aurora.typography.titleMedium
        "caption" -> Aurora.typography.caption
        else -> Aurora.typography.body
    }
    StatePreview(
        selected, examples, { selected = it },
        title = AuroraStrings.TextRole,
        code = { "AuroraText(text = ${content.kotlinLiteral()}, style = Aurora.typography.$selected)" },
        properties = {
            PropertyText("text", content) { label = it }
            PropertyChoice("style", selected, examples.map { it.first to it.second.text }) { selected = it }
        },
    ) {
        Box(Modifier.fillMaxWidth().smoothContentSize(Alignment.Center), contentAlignment = Alignment.Center) {
            AuroraText(content, style = style)
        }
    }
}
