package app.vjezbenica.workbook

import app.vjezbenica.font.codePointArray
import app.vjezbenica.text.toNfc
import kotlin.math.min

// Name rules: which characters a name may contain, and how a typed name is cleaned up.

const val MAX_NAME_LENGTH = 25

/**
 * Latin letters covered by both Titan One and Arimo (English, Croatian, Polish, German, French,
 * Spanish, Nordic, Czech, Slovak, Hungarian, Baltic and more), in either case.
 */
internal val ALLOWED_LETTERS: Set<Char> = buildSet {
    addAll('A'..'Z')
    addAll('a'..'z')
    addAll(
        (
            "ÀÁÂÃÄÅÆÇÈÉÊËÌÍÎÏÐÑÒÓÔÕÖØÙÚÛÜÝÞ" +
                "ĀĂĄĆĈĊČĎĐĒĔĖĘĚĜĞĠĤĨĪĬĮĲĴĹĽĿŁŃŇŊŌŎŐŒŔŘŚŜŞŠŤŨŪŬŮŰŲŴŶŸŹŻŽ" +
                "ßàáâãäåæçèéêëìíîïðñòóôõöøùúûüýþÿ" +
                "āăąćĉċčďđēĕėęěĝğġĥĩīĭįıĳĵĺľŀłńňŋōŏőœŕřśŝşšťũūŭůűųŵŷźżž"
            ).toList(),
    )
}

private val ALLOWED: Set<Char> = ALLOWED_LETTERS + setOf(' ', '-')

/** Single-character digraphs, unusual spaces and dashes, turned into what the parent meant. */
private val LOOKALIKES: Map<Char, String> = mapOf(
    'Ǆ' to "DŽ", 'ǅ' to "Dž", 'ǆ' to "dž",
    'Ǉ' to "LJ", 'ǈ' to "Lj", 'ǉ' to "lj",
    'Ǌ' to "NJ", 'ǋ' to "Nj", 'ǌ' to "nj",
    ' ' to " ", ' ' to " ", ' ' to " ", '\t' to " ", '\r' to " ", '\n' to " ",
    '‐' to "-", '‑' to "-", '‒' to "-", '–' to "-", '—' to "-",
)

private val ASCII_FOLD: Map<Char, String> = buildMap {
    fun mapAll(chars: String, to: String) {
        for (c in chars) put(c, to)
    }
    mapAll("ÀÁÂÃÄÅĀĂĄ", "a")
    put('Æ', "ae")
    mapAll("ÇĆĈĊČ", "c")
    mapAll("ÐĎ", "d")
    put('Đ', "dj")
    mapAll("ÈÉÊËĒĔĖĘĚ", "e")
    mapAll("ĜĞĠ", "g")
    put('Ĥ', "h")
    mapAll("ÌÍÎÏĨĪĬĮ", "i")
    put('Ĳ', "ij")
    put('Ĵ', "j")
    mapAll("ĹĽĿŁ", "l")
    mapAll("ÑŃŇ", "n")
    put('Ŋ', "ng")
    mapAll("ÒÓÔÕÖØŌŎŐ", "o")
    put('Œ', "oe")
    mapAll("ŔŘ", "r")
    mapAll("ŚŜŞŠ", "s")
    put('Þ', "th")
    put('Ť', "t")
    mapAll("ÙÚÛÜŨŪŬŮŰŲ", "u")
    put('Ŵ', "w")
    mapAll("ÝŶŸ", "y")
    mapAll("ŹŻŽ", "z")
}

private fun Char.isSeparator() = this == ' ' || this == '-'

/**
 * Applied to the input as the parent types: NFC, lookalikes converted, runs of spaces and
 * hyphens collapsed to their first character, nothing leading. A trailing space is kept so a
 * second word can be typed.
 */
fun tidyTyping(raw: String): String {
    val replaced = buildString { for (c in raw.toNfc()) append(LOOKALIKES[c] ?: c) }
    return buildString {
        for (c in replaced) {
            if (c.isSeparator() && (isEmpty() || last().isSeparator())) continue
            append(c)
        }
    }
}

/** The name as it is counted and printed, before capitals: ends trimmed. */
fun cleanName(raw: String): String = tidyTyping(raw).trimEnd { it.isSeparator() }

/** Cuts typed text so the printed (uppercased) name stays within [MAX_NAME_LENGTH] characters. */
fun limitTyping(typed: String): String {
    val tidy = tidyTyping(typed)
    if (cleanName(tidy).uppercase().codePointArray().size <= MAX_NAME_LENGTH) return tidy
    var printedCount = 0
    return buildString {
        for (codePoint in tidy.codePointArray()) {
            val piece = buildString { appendCodePoint(codePoint) }
            val added = piece.uppercase().codePointArray().size
            if (printedCount + added > MAX_NAME_LENGTH) break
            append(piece)
            printedCount += added
        }
    }
}

sealed interface NameCheck {
    data class Ok(val printed: String) : NameCheck
    data object Empty : NameCheck
    data object TooLong : NameCheck
    data class BadCharacter(val character: String) : NameCheck
}

fun checkName(raw: String): NameCheck {
    val clean = cleanName(raw)
    if (clean.isEmpty()) return NameCheck.Empty
    for (codePoint in clean.codePointArray()) {
        val character = buildString { appendCodePoint(codePoint) }
        if (character.length != 1 || character[0] !in ALLOWED) return NameCheck.BadCharacter(character)
    }
    val printed = clean.uppercase()
    if (printed.codePointArray().size > MAX_NAME_LENGTH) return NameCheck.TooLong
    return NameCheck.Ok(printed)
}

/** Croatian letters written with two characters. Each one is a single letter of the Croatian alphabet. */
private val CROATIAN_DIGRAPHS = setOf("LJ", "NJ", "DŽ")

/**
 * The letters of a printed name, left to right, without spaces and hyphens.
 * When [language] uses Croatian digraphs, `LJ`, `NJ` and `DŽ` each count as one letter
 * (`LJUBICA` has 6 letters); in English every character is its own letter (`BENJAMIN` has 8).
 */
fun letters(printed: String, language: WorkbookLanguage = WorkbookLanguage.ENGLISH): List<String> = buildList {
    var i = 0
    while (i < printed.length) {
        val two = printed.substring(i, min(i + 2, printed.length))
        when {
            language.usesCroatianDigraphs && two in CROATIAN_DIGRAPHS -> add(two).also { i += 2 }
            printed[i].isLetter() -> add(printed[i].toString()).also { i++ }
            else -> i++
        }
    }
}

/** The child's letter on the letter pages, following [language]'s alphabet rules. */
fun firstLetter(printed: String, language: WorkbookLanguage = WorkbookLanguage.ENGLISH): String =
    letters(printed, language).firstOrNull() ?: printed.take(1)

/**
 * File name for the PDF, e.g. `workbook-ljubica-3-4.pdf` or `workbook-ljubica-3-4-hr.pdf`:
 * plain ASCII so every phone and mail client keeps it, with the ages (and language if non-English)
 * so different workbooks do not overwrite each other.
 */
fun pdfFileName(printed: String, ageGroup: AgeGroup, language: WorkbookLanguage = WorkbookLanguage.ENGLISH): String {
    val lower = buildString { for (c in printed) append(ASCII_FOLD[c] ?: c.lowercaseChar()) }
    val slug = lower.split(Regex("[^a-z]+")).filter { it.isNotEmpty() }.joinToString("-")
    val ages = ageGroup.label.replace('–', '-')
    val langSuffix = if (language == WorkbookLanguage.ENGLISH) "" else "-${language.code}"
    return "workbook-${slug.ifEmpty { "child" }}-$ages$langSuffix.pdf"
}

private fun StringBuilder.appendCodePoint(codePoint: Int) {
    if (codePoint < 0x10000) {
        append(codePoint.toChar())
    } else {
        val v = codePoint - 0x10000
        append((0xD800 + (v shr 10)).toChar())
        append((0xDC00 + (v and 0x3FF)).toChar())
    }
}
