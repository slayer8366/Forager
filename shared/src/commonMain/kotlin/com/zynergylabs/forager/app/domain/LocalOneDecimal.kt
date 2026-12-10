package com.zynergylabs.forager.app.domain

/**
 * [value] to one decimal place for display, with the decimal separator and the digits of the phone's own language and
 * region settings, read at each call (the owner, 2026-12-10, RECORD -2322: "Follow the phone, as Android does today").
 *
 * - **Android** (the `jvm` actual): exactly `"%.1f".format(value)` in the default locale, which is what
 *   `DistanceUnit.kt`'s display lines printed before this seam. Android's bytes are unchanged by construction.
 * - **iPhone** (the `ios` actual): [oneDecimal]'s digits, then [localiseDecimalText] with the separator and the ten digits
 *   of the current locale from `NSNumberFormatter`. The rounding is therefore Android's (half up on the shortest digits:
 *   0.15 is "0.2"), never the formatter's.
 *
 * Both: no grouping separator; the minus sign is ASCII `-`; NaN, "Infinity" and "-Infinity" are not localised. The two
 * phones' digits can differ only for values of about 10^16 and up, where Android's own formatter prints other digits than
 * [oneDecimal] (docs/audits/2026-12-10-shared-local-one-decimal.md, sections 2 and 3).
 */
expect fun localOneDecimal(value: Double): String

/**
 * [text] (ASCII digits, `.`, and perhaps a `-` or letters, as [oneDecimal] writes it) with each digit `d` replaced by
 * `digits[d]` and each `.` by [separator]; every other character is kept. This is what Android's formatter does to its own
 * text in a locale with other digits or another separator (measured: twelve locales, the report's section 2). A glyph is a
 * string, so a digit outside the Basic Multilingual Plane fits. [digits] `null` (see [digitGlyphsOrNull]) keeps every
 * digit ASCII and still swaps the separator.
 */
fun localiseDecimalText(text: String, digits: List<String>?, separator: String): String {
    require(digits == null || digits.size == 10) { "ten digit glyphs, 0 to 9; got ${digits?.size}" }
    val out = StringBuilder(text.length)
    for (c in text) {
        when (c) {
            in '0'..'9' -> if (digits == null) out.append(c) else out.append(digits[c - '0'])
            '.' -> out.append(separator)
            else -> out.append(c)
        }
    }
    return out.toString()
}
