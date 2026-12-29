package ru.aequicor

import ru.aequicor.uikit.tokens.AuroraStrings
import ru.aequicor.uikit.tokens.GalleryLanguage

fun sayHello(to: String, language: GalleryLanguage = GalleryLanguage.English): String =
    AuroraStrings.Greeting.resolve(language).replace("{name}", to)
