package ru.aequicor.uikit.pages.spacing

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import ru.aequicor.uikit.gallery.*
import ru.aequicor.uikit.gallery.demos.SpacingDemo
import ru.aequicor.uikit.theme.Aurora
import ru.aequicor.uikit.tokens.AuroraStrings

internal val page = Page(
    section = GallerySection.Design,
    title = AuroraStrings.Spacing,
    description = AuroraStrings.SpacingDescription,
    searchAliases = AuroraStrings.SpacingKeywords,
    preview = { SpacingDemo(compact = true) },
    content = {
        Column(Modifier.widthIn(max = 480.dp)) {
            SpacingDemo()
            Text(
                AuroraStrings.StableSizing.text,
                modifier = Modifier.padding(top = Aurora.spacing.extraLarge, bottom = Aurora.spacing.small),
                style = Aurora.typography.titleMedium,
            )
            Text(
                AuroraStrings.StableSizingDescription.text,
                style = Aurora.typography.detail,
                color = Aurora.colors.textSecondary,
            )
            Text(
                AuroraStrings.LanguageCheckTitle.text,
                modifier = Modifier.padding(top = Aurora.spacing.large, bottom = Aurora.spacing.small),
                style = Aurora.typography.titleMedium,
            )
            Text(
                AuroraStrings.LanguageCheckDescription.text,
                style = Aurora.typography.detail,
                color = Aurora.colors.textSecondary,
            )
        }
    },
    snippet = { snippet },
)

private val snippet: String @Composable get() = """
        Column(
            verticalArrangement = Arrangement.spacedBy(Aurora.spacing.medium),
        ) {
            Text("${AuroraStrings.First.text}")
            Spacer(Modifier.height(Aurora.spacing.large))
            Text("${AuroraStrings.Second.text}")
        }
    """.trimIndent()
