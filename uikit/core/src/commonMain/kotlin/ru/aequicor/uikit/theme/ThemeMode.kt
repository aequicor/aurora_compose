package ru.aequicor.uikit.theme

enum class ThemeMode(val isDark: Boolean) {
    AuroraLight(false),
    AuroraDark(true),
}

/** Palette and luminance are independent so nested surfaces can switch either one. */
enum class AuroraPalette { Classic, Monochrome }
