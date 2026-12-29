package ru.aequicor.uikit.gallery

internal actual fun titleComparator(languageCode: String): Comparator<String> =
    Comparator { a, b -> compareTitles(a, b, languageCode) }

private fun compareTitles(a: String, b: String, languageCode: String): Int =
    js("a.localeCompare(b, languageCode, { sensitivity: 'accent' })")
