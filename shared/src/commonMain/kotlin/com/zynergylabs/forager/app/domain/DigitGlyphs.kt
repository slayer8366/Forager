package com.zynergylabs.forager.app.domain

/**
 * The ten digit glyphs of a locale, all or nothing (independent review S1): [perDigit] holds what a platform formatter
 * gave for each of 0 to 9, `null` where it gave no digit. Unless all ten are there this is `null`, and the caller writes
 * every digit in ASCII, so a displayed number never mixes two scripts.
 */
internal fun digitGlyphsOrNull(perDigit: List<String?>): List<String>? =
    if (perDigit.size == 10 && perDigit.all { it != null }) perDigit.map { it!! } else null

/**
 * The first decimal digit in [text] (a formatter's rendering of one digit, perhaps with direction marks around it), as a
 * string; `null` if there is none (independent review S2). A surrogate pair is taken whole, and only when a low surrogate
 * really follows the high one: common Kotlin's `isDigit` reads one UTF-16 unit, so it cannot classify the pair, and the
 * marks a formatter puts around a number (U+200E, U+200F, U+061C) are single units. A lone surrogate is skipped.
 */
internal fun firstDigitGlyph(text: String): String? {
    var i = 0
    while (i < text.length) {
        val c = text[i]
        if (c.isHighSurrogate() && i + 1 < text.length && text[i + 1].isLowSurrogate()) return text.substring(i, i + 2)
        if (!c.isSurrogate() && c.isDigit()) return c.toString()
        i++
    }
    return null
}
