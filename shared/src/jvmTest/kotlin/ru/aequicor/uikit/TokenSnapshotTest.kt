package ru.aequicor.uikit

import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.Density
import androidx.compose.ui.geometry.Size
import androidx.compose.foundation.shape.RoundedCornerShape
import ru.aequicor.uikit.tokens.*
import java.io.File
import kotlin.test.Test

/** Materialize actual Kotlin defaults, including the two typography scales. */
class TokenSnapshotTest {
    @Test
    fun export() {
        val lines = mutableListOf<String>()
        fun add(path: String, kind: String, value: Any) {
            lines += "$path\t$kind\t$value"
        }
        for ((theme, colors) in mapOf("light" to auroraLightColors(), "dark" to auroraDarkColors())) {
            add("colors.$theme.background", "argb", colors.background.toArgb().toUInt().toString(16).padStart(8, '0'))
            add("colors.$theme.surface", "argb", colors.surface.toArgb().toUInt().toString(16).padStart(8, '0'))
            add("colors.$theme.surfaceContainer", "argb", colors.surfaceContainer.toArgb().toUInt().toString(16).padStart(8, '0'))
            add("colors.$theme.surfaceInset", "argb", colors.surfaceInset.toArgb().toUInt().toString(16).padStart(8, '0'))
            add("colors.$theme.border", "argb", colors.border.toArgb().toUInt().toString(16).padStart(8, '0'))
            add("colors.$theme.borderStrong", "argb", colors.borderStrong.toArgb().toUInt().toString(16).padStart(8, '0'))
            add("colors.$theme.textPrimary", "argb", colors.textPrimary.toArgb().toUInt().toString(16).padStart(8, '0'))
            add("colors.$theme.textSecondary", "argb", colors.textSecondary.toArgb().toUInt().toString(16).padStart(8, '0'))
            add("colors.$theme.textTertiary", "argb", colors.textTertiary.toArgb().toUInt().toString(16).padStart(8, '0'))
            add("colors.$theme.primary", "argb", colors.primary.toArgb().toUInt().toString(16).padStart(8, '0'))
            add("colors.$theme.onPrimary", "argb", colors.onPrimary.toArgb().toUInt().toString(16).padStart(8, '0'))
            add("colors.$theme.primaryContainer", "argb", colors.primaryContainer.toArgb().toUInt().toString(16).padStart(8, '0'))
            add("colors.$theme.onPrimaryContainer", "argb", colors.onPrimaryContainer.toArgb().toUInt().toString(16).padStart(8, '0'))
            add("colors.$theme.success", "argb", colors.success.toArgb().toUInt().toString(16).padStart(8, '0'))
            add("colors.$theme.warning", "argb", colors.warning.toArgb().toUInt().toString(16).padStart(8, '0'))
            add("colors.$theme.danger", "argb", colors.danger.toArgb().toUInt().toString(16).padStart(8, '0'))
            add("colors.$theme.info", "argb", colors.info.toArgb().toUInt().toString(16).padStart(8, '0'))
            add("colors.$theme.onSuccess", "argb", colors.onSuccess.toArgb().toUInt().toString(16).padStart(8, '0'))
            add("colors.$theme.navigationSelected", "argb", colors.navigationSelected.toArgb().toUInt().toString(16).padStart(8, '0'))
            add("colors.$theme.navigationHover", "argb", colors.navigationHover.toArgb().toUInt().toString(16).padStart(8, '0'))
            add("colors.$theme.navigationSelectedHover", "argb", colors.navigationSelectedHover.toArgb().toUInt().toString(16).padStart(8, '0'))
            add("colors.$theme.chatBackdrop", "argb", colors.chatBackdrop.toArgb().toUInt().toString(16).padStart(8, '0'))
            add("colors.$theme.menuSurface", "argb", colors.menuSurface.toArgb().toUInt().toString(16).padStart(8, '0'))
        }
        val spacing = AuroraSpacing()
        add("spacing.tiny", "dp", spacing.tiny.value)
        add("spacing.extraSmall", "dp", spacing.extraSmall.value)
        add("spacing.small", "dp", spacing.small.value)
        add("spacing.medium", "dp", spacing.medium.value)
        add("spacing.large", "dp", spacing.large.value)
        add("spacing.extraLarge", "dp", spacing.extraLarge.value)
        add("spacing.extraExtraLarge", "dp", spacing.extraExtraLarge.value)
        add("spacing.screenPadding", "dp", spacing.screenPadding.value)
        add("spacing.sidebarWidth", "dp", spacing.sidebarWidth.value)
        add("spacing.headerHeight", "dp", spacing.headerHeight.value)
        val shapes = AuroraShapes()
        fun radius(name: String, shape: androidx.compose.ui.graphics.Shape) {
            val corner = (shape as RoundedCornerShape).topStart
            add("shapes.$name", "dp", corner.toPx(Size(256f, 256f), Density(1f)))
        }
        radius("extraSmall", shapes.extraSmall)
        radius("small", shapes.small)
        radius("medium", shapes.medium)
        radius("large", shapes.large)
        radius("extraLarge", shapes.extraLarge)
        add("shapes.pill", "percent", 50)
        add("depth.hairline", "dp", AuroraDepth.hairline.value)
        add("depth.focusRing", "dp", AuroraDepth.focusRing.value)
        add("depth.raised", "dp", AuroraDepth.raised.value)
        add("depth.overlay", "dp", AuroraDepth.overlay.value)
        val motion = AuroraMotion()
        add("motion.fast", "ms", motion.fast.inWholeMilliseconds)
        add("motion.normal", "ms", motion.normal.inWholeMilliseconds)
        add("motion.slow", "ms", motion.slow.inWholeMilliseconds)
        add("motion.emphasized", "ms", motion.emphasized.inWholeMilliseconds)
        with(AuroraCurves.standardEasing) { add("motion.standardEasing", "bezier", "$x1,$y1,$x2,$y2") }
        with(AuroraCurves.enterEasing) { add("motion.enterEasing", "bezier", "$x1,$y1,$x2,$y2") }
        with(AuroraCurves.exitEasing) { add("motion.exitEasing", "bezier", "$x1,$y1,$x2,$y2") }
        for ((key, spec) in mapOf("gentleSpring" to motion.gentleSpring, "bouncySpring" to motion.bouncySpring)) {
            add("motion.$key.stiffness", "number", spec.stiffness)
            add("motion.$key.dampingRatio", "number", spec.dampingRatio)
        }
        for (mode in listOf("desktop", "touch")) {
            val type = AuroraTypography.heartbeat(FontFamily.SansSerif, mode == "touch")
            val styles = mapOf(
                "display" to type.display,
                "titleLarge" to type.titleLarge,
                "titleMedium" to type.titleMedium,
                "titleSmall" to type.titleSmall,
                "bodyLarge" to type.bodyLarge,
                "body" to type.body,
                "bodySmall" to type.bodySmall,
                "label" to type.label,
                "caption" to type.caption,
                "code" to type.code,
                "detail" to type.detail,
            )
            for ((name, style) in styles) {
                add("type.$mode.$name.size", "sp", style.fontSize.value)
                add("type.$mode.$name.lineHeight", "sp", style.lineHeight.value)
                add("type.$mode.$name.weight", "fontWeight", style.fontWeight!!.weight)
                add("type.$mode.$name.family", "fontFamily", if (name == "code") "monospace" else "Golos Text")
            }
        }
        check(lines.distinctBy { it.substringBefore('\t') }.size == lines.size)
        File("build/aurora/tokens.tsv").apply {
            parentFile.mkdirs()
            writeText(lines.joinToString("\n", postfix = "\n"))
        }
    }
}
