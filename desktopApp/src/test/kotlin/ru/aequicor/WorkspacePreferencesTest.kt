@file:OptIn(androidx.compose.ui.test.ExperimentalTestApi::class)

package ru.aequicor

import androidx.compose.runtime.*
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.test.v2.runDesktopComposeUiTest
import androidx.compose.ui.text.font.FontFamily
import ru.aequicor.uikit.theme.*
import ru.aequicor.uikit.workspace.AuroraWorkspaceTheme
import ru.aequicor.uikit.workspace.AuthoringLayout
import kotlin.test.*
import kotlin.time.Duration

class WorkspacePreferencesTest {
    @Test
    fun workspaceRolesTrackAppearanceAndUseTheHostsTextScaleOnlyOnce() = runDesktopComposeUiTest {
        var mode by mutableStateOf(ThemeMode.AuroraLight)
        var contrast by mutableStateOf(false)
        var ink = Color.Unspecified
        var action = Color.Unspecified
        var canvas = Color.Unspecified
        setContent {
            AuroraTheme(mode) {
                val normal = Aurora.typography.body.fontSize
                val preferences = AuroraPreferences(
                    textScale = 1.4f,
                    highContrast = contrast,
                    reduceMotion = true,
                    codeFont = FontFamily.Monospace,
                )
                AuroraWorkspaceTheme(mode, preferences) {
                    val colors = AuthoringLayout.current
                    val scaled = Aurora.typography.body.fontSize
                    assertEquals(normal * 1.4f, scaled)
                    assertEquals(Aurora.colors.surface, colors.Canvas)
                    assertEquals(Aurora.colors.textPrimary, colors.Ink)
                    assertEquals(Aurora.colors.textTertiary, colors.OnDisabledAction)
                    assertTrue(contrastRatio(colors.OnAction, colors.Action) >= 4.5f)
                    assertTrue(contrastRatio(colors.OnDisabledAction, colors.DisabledAction) >= 3f)
                    SideEffect {
                        ink = colors.Ink
                        canvas = colors.Canvas
                        action = colors.Action
                    }
                    AuroraTheme(mode) {
                        assertEquals(preferences, LocalAuroraPreferences.current)
                        assertEquals(scaled, Aurora.typography.body.fontSize)
                        assertEquals(FontFamily.Monospace, Aurora.typography.code.fontFamily)
                        assertEquals(Duration.ZERO, Aurora.motion.fast)
                        assertEquals(Duration.ZERO, Aurora.motion.slow)
                    }
                }
                assertEquals(normal, Aurora.typography.body.fontSize)
                assertTrue(Aurora.motion.slow.isPositive())
            }
        }
        runOnIdle {
            assertTrue(ink.luminance() < canvas.luminance())
            assertNotEquals(ink, action)
            mode = ThemeMode.AuroraDark
        }
        runOnIdle {
            assertTrue(ink.luminance() > canvas.luminance())
            assertNotEquals(ink, action)
            contrast = true
        }
        runOnIdle {
            assertEquals(Color.White, ink)
            assertEquals(ink, action)
            assertEquals(Color.Black, canvas)
            mode = ThemeMode.AuroraLight
        }
        runOnIdle {
            assertEquals(Color.Black, ink)
            assertEquals(ink, action)
            assertEquals(Color.White, canvas)
        }
    }

    @Test
    fun invalidScaleCannotCorruptTextMeasurement() {
        for (scale in listOf(0f, -1f, Float.NaN, Float.POSITIVE_INFINITY)) {
            assertFailsWith<IllegalArgumentException> { AuroraPreferences(textScale = scale) }
        }
    }

    private fun contrastRatio(first: Color, second: Color): Float {
        val a = first.luminance()
        val b = second.luminance()
        return (maxOf(a, b) + .05f) / (minOf(a, b) + .05f)
    }
}
