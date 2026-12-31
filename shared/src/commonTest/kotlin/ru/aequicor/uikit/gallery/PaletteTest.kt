package ru.aequicor.uikit.gallery

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.luminance
import ru.aequicor.uikit.tokens.*
import kotlin.test.*

class PaletteTest {
    @Test fun monochromeReservesColorForErrorsAndCodeChanges() {
        for (palette in listOf(auroraMonochromeLightColors(), auroraMonochromeDarkColors())) {
            for ((role, value) in palette.roles()) {
                when (role) {
                    "danger", "diffRemoved", "diffRemovedSurface" -> assertTrue(value.red > value.green && value.red > value.blue, role)
                    "diffAdded", "diffAddedSurface" -> assertTrue(value.green > value.red && value.green > value.blue, role)
                    else -> {
                        assertEquals(value.red, value.green, role)
                        assertEquals(value.blue, value.green, role)
                    }
                }
            }
        }
    }

    @Test fun classicUsesGreenForPrimaryActionsLinksAreLapisAndSecondaryAccentsViolet() {
        for (colors in listOf(auroraLightColors(), auroraDarkColors())) with(colors) {
            for (c in listOf(primary, primaryContainer, success, navigationSelected, chatComposer)) {
                assertTrue(c.green > c.red && c.green > c.blue, c.toString())
            }
            assertTrue(info.blue > info.green && info.green > info.red)
            assertTrue(brandViolet.blue > brandViolet.red && brandViolet.red > brandViolet.green)
            for (c in listOf(chatSend, chatAttach, chatAttachInk)) {
                assertTrue(c.blue > c.red && c.red > c.green, c.toString())
            }
        }
    }

    @Test fun fourPalettesExposeTheSameRolesWithReadableForegrounds() {
        val schemes = listOf(auroraLightColors(), auroraDarkColors(), auroraMonochromeLightColors(), auroraMonochromeDarkColors())
        fun contrast(a: Color, b: Color): Float =
            (maxOf(a.luminance(), b.luminance()) + .05f) / (minOf(a.luminance(), b.luminance()) + .05f)
        for (p in schemes) with(p) {
            assertEquals(schemes.first().roles().keys, roles().keys)
            assertTrue(contrast(primary, onPrimary) >= 4.5f)
            assertTrue(contrast(onPrimaryContainer, primaryContainer) >= 4.5f)
            assertTrue(contrast(onSuccess, success) >= 4.5f)
            assertTrue(contrast(diffAdded, diffAddedSurface) >= 4.5f)
            assertTrue(contrast(diffRemoved, diffRemovedSurface) >= 4.5f)
            for (surface in listOf(background, surfaceContainer, menuSurface)) {
                for (ink in listOf(textPrimary, textSecondary, textTertiary, primary, info, danger, success, warning)) {
                    assertTrue(contrast(ink, surface) >= 4.5f, "$ink on $surface")
                }
            }
            for (surface in listOf(chatOutgoing, surfaceContainer)) {
                assertTrue(contrast(chatInk, surface) >= 4.5f)
                assertTrue(contrast(chatMetadata, surface) >= 4.5f, "timestamp $chatMetadata on $surface")
            }
            for (base in listOf(chatBadge, surfaceContainer, menuSurface)) {
                val hover = chatActionTint.copy(alpha = 26f / 255).compositeOver(base)
                val compactHover = primary.copy(alpha = .065f).compositeOver(base)
                for (surface in listOf(base, hover, compactHover)) {
                    val ink = dangerOn(surface)
                    assertTrue(contrast(ink, surface) >= 4.5f, "destructive action $ink on $surface")
                    assertTrue(ink.red > ink.green && ink.red > ink.blue)
                    if (contrast(danger, surface) >= 4.5f) assertEquals(danger, ink)
                }
            }
        }
    }
}
