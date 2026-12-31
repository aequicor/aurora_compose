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
        val palettes = mapOf(
            "light" to auroraLightColors(),
            "dark" to auroraDarkColors(),
            "monochromeLight" to auroraMonochromeLightColors(),
            "monochromeDark" to auroraMonochromeDarkColors(),
        )
        for ((theme, colors) in palettes) {
            for ((role, value) in colors.roles()) {
                add("colors.$theme.$role", "argb", value.toArgb().toUInt().toString(16).padStart(8, '0'))
            }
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
