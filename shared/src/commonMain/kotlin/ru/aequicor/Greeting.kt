package ru.aequicor

import ru.aequicor.uikit.tokens.GalleryLanguage

class Greeting {
    private val platform = getPlatform()

    fun greet(language: GalleryLanguage = GalleryLanguage.English): String {
        return sayHello(platform.name, language)
    }
}
