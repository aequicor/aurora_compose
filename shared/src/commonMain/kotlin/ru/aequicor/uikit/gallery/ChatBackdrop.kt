package ru.aequicor.uikit.gallery

import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import ru.aequicor.uikit.theme.Aurora
import ru.aequicor.uikit.theme.AuroraPalette

@Composable
internal fun galleryArtworkFilter(): ColorFilter? =
    if (Aurora.palette == AuroraPalette.Monochrome) {
        ColorFilter.colorMatrix(ColorMatrix().apply { setToSaturation(0f) })
    } else null
