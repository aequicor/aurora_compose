package ru.aequicor.uikit.gallery.templates

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ru.aequicor.uikit.motion.smoothContentSize
import ru.aequicor.uikit.primitives.GalleryText as Text
import ru.aequicor.uikit.theme.Aurora

@Composable
fun CatalogTemplate(
    title: String,
    description: String,
    modifier: Modifier = Modifier,
    eyebrow: String? = null,
    compact: Boolean = false,
    content: LazyListScope.() -> Unit,
) {
    val colors = Aurora.colors
    val spacing = Aurora.spacing
    val typography = Aurora.typography
    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(
            start = if (compact) spacing.large else spacing.screenPadding,
            end = if (compact) spacing.large else spacing.screenPadding,
            top = spacing.large,
            bottom = spacing.extraExtraLarge,
        ),
        verticalArrangement = Arrangement.spacedBy(spacing.large),
    ) {
        item {
            Column(Modifier.padding(bottom = spacing.medium).smoothContentSize()) {
                Text(
                    text = title,
                    style = typography.display,
                    color = colors.textPrimary,
                )
                Spacer(Modifier.height(spacing.small))
                Text(
                    text = description,
                    style = typography.bodyLarge,
                    color = colors.textSecondary,
                    modifier = Modifier.widthIn(max = 576.dp),
                )
                if (eyebrow != null) {
                    Spacer(Modifier.height(spacing.extraLarge))
                    Text(
                        text = eyebrow.uppercase(),
                        style = typography.caption.copy(
                            fontWeight = FontWeight.Medium,
                            letterSpacing = 0.55.sp,
                        ),
                        color = colors.textSecondary,
                    )
                }
            }
        }
        content()
    }
}
