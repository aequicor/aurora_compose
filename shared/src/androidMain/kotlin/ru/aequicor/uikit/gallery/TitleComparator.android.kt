package ru.aequicor.uikit.gallery

import java.text.Collator
import java.util.Locale

internal actual fun titleComparator(languageCode: String): Comparator<String> {
    val collator = Collator.getInstance(Locale.forLanguageTag(languageCode))
    collator.strength = Collator.SECONDARY
    return Comparator(collator::compare)
}
