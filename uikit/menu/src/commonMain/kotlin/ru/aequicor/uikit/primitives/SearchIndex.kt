package ru.aequicor.uikit.primitives

import ru.aequicor.uikit.tokens.AuroraInternalApi
import ru.aequicor.uikit.tokens.GalleryLanguage
import ru.aequicor.uikit.tokens.LocalizedString

/** Index once per locale. Fall back for the whole list so a precise hit never brings in near misses. */
@AuroraInternalApi
class SearchIndex<T>(
    items: List<T>,
    private val language: GalleryLanguage,
    terms: (T, GalleryLanguage) -> SearchTerms,
) {
    private val entries = items.map { it to terms(it, language) }

    fun search(input: String): List<T> {
        val query = SearchQuery(input, language)
        for (mode in MatchMode.entries) {
            val results = buildList {
                for ((item, terms) in entries) if (query.matches(terms, mode)) add(item)
            }
            if (results.isNotEmpty()) return results
        }
        return emptyList()
    }
}

@AuroraInternalApi
class SearchTerms(
    private val language: GalleryLanguage,
    identifiers: String,
    vararg labels: LocalizedString,
    instructions: String = "",
) {
    val text = buildString {
        append(' ').append(identifiers)
        for (label in labels) {
            append(' ').append(label.en)
            if (language != GalleryLanguage.English) append(' ').append(label.resolve(language))
        }
        append(' ')
    }.searchKey()
    val body = instructions.searchKey()
    val words by lazy { wordBoundary.split(text).distinct() }
    val bodyWords by lazy { wordBoundary.split(body) }

    fun matches(input: String) = SearchQuery(input, language).matches(this, MatchMode.Typo)
}

private val wordBoundary = Regex("[^a-zа-я0-9]+")
private enum class MatchMode { Exact, Layout, Typo }

private class SearchQuery(input: String, language: GalleryLanguage) {
    private val phrase = input.trim().searchKey()
    private val words = input.lowercase().split(' ', '-', '_', '\t', '\n', '\r')
        .filter { it.isNotBlank() }.let { parts ->
            parts.mapIndexed { index, word -> SearchWord(word, language, index < parts.lastIndex) }
        }

    fun matches(terms: SearchTerms, mode: MatchMode): Boolean {
        if (words.all { it.matches(terms, mode) }) return true
        if (terms.body.isEmpty()) return false
        if (phrase in terms.body) return true
        if (mode == MatchMode.Exact) return false
        // A phrase in a skill must still occur together and in the original order.
        val body = terms.bodyWords
        return (0..(body.size - words.size)).any { start ->
            words.indices.all { i -> words[i].matchesToken(body[start + i], mode) }
        }
    }
}

private class SearchWord(raw: String, language: GalleryLanguage, completed: Boolean) {
    private val key = raw.searchKey()
    private val whole = completed && key.length == 1
    private val variants = buildSet {
        add(key)
        // Translate physical keys before folding accents (including ё) and punctuation.
        add(raw.remapKeys(russian, qwerty))
        if (language == GalleryLanguage.Russian) {
            // Shift produces punctuation on the keys for Ё, Х, Ъ, Ж, Э, Б and Ю.
            add(raw.remapKeys(qwerty + "~{}:\"<>", russian + "ёхъжэбю"))
        }
        if (language == GalleryLanguage.French) {
            add(raw.remapKeys(qwerty, azerty))
            add(raw.remapKeys(azerty, qwerty))
        }
        if (language == GalleryLanguage.German) add(raw.remapKeys("yz", "zy"))
    }

    fun matches(terms: SearchTerms, mode: MatchMode): Boolean {
        fun contains(word: String) = (if (whole) " $word " else word) in terms.text
        if (mode == MatchMode.Exact) return contains(key)
        if (variants.any(::contains)) return true
        return mode == MatchMode.Typo && terms.words.any { token -> variants.any { it.near(token) } }
    }

    fun matchesToken(token: String, mode: MatchMode) = variants.any {
        it == token || (mode == MatchMode.Typo && it.near(token))
    }
}

private const val qwerty = "`qwertyuiop[]asdfghjkl;'zxcvbnm,."
private const val russian = "ёйцукенгшщзхъфывапролджэячсмитьбю"
private const val azerty = "`azertyuiop^\$qsdfghjklmùwxcvbn,;:"

private fun String.remapKeys(from: String, to: String) = buildString {
    for (char in this@remapKeys) {
        val index = from.indexOf(char)
        append(if (index < 0) char else to[index])
    }
}.searchKey()

// One insertion, deletion, substitution or adjacent transposition. No edit matrix per keystroke.
private fun String.near(token: String): Boolean {
    if (length < 4 || kotlin.math.abs(length - token.length) > 1) return false
    val common = minOf(length, token.length)
    var i = 0
    while (i < common && this[i] == token[i]) i++
    if (i == common) return true
    return when {
        length > token.length -> regionMatches(i + 1, token, i, common - i)
        length < token.length -> regionMatches(i, token, i + 1, common - i)
        regionMatches(i + 1, token, i + 1, common - i - 1) -> true
        else -> i + 1 < common && this[i] == token[i + 1] && this[i + 1] == token[i] &&
            regionMatches(i + 2, token, i + 2, common - i - 2)
    }
}

// Accept unaccented keyboard input in the supported locales.
private fun String.searchKey() = buildString {
    for (char in this@searchKey.lowercase()) {
        when (char) {
            '-', '_', '\t', '\n', '\r' -> append(' ')
            'à', 'á', 'â', 'ã', 'ä' -> append('a')
            'ç' -> append('c')
            'è', 'é', 'ê', 'ë' -> append('e')
            'í', 'î', 'ï' -> append('i')
            'ñ' -> append('n')
            'ó', 'ô', 'õ', 'ö' -> append('o')
            'ù', 'ú', 'û', 'ü' -> append('u')
            'ß' -> append("ss")
            'œ' -> append("oe")
            'ё' -> append('е')
            in '\u0300'..'\u036f' -> Unit
            else -> append(char)
        }
    }
}
