package com.zynergylabs.forager.app.domain

import platform.Foundation.NSLocale
import platform.Foundation.NSNumber
import platform.Foundation.NSNumberFormatter
import platform.Foundation.NSNumberFormatterDecimalStyle
import platform.Foundation.autoupdatingCurrentLocale

/**
 * The iPhone's half of [localOneDecimal]: [oneDecimal]'s text, with the current locale's decimal separator and digit
 * glyphs swapped in. The formatter never rounds anything here; it is asked only for its separator and for each digit 0
 * to 9 written alone, so the result has Android's rounding and no grouping. A new formatter each call, on the
 * autoupdating locale, so a region change is followed at the next call.
 *
 * If the formatter writes no decimal digit for one of 0 to 9, that digit stays ASCII. No such locale is known; the
 * iPhone-side tests assert that all ten come from the formatter (docs/audits/2026-12-10-shared-local-one-decimal.md,
 * section 5).
 */
actual fun localOneDecimal(value: Double): String {
    val text = oneDecimal(value, '.')
    if (value.isNaN() || value.isInfinite()) return text
    val formatter = NSNumberFormatter()
    formatter.locale = NSLocale.autoupdatingCurrentLocale
    formatter.numberStyle = NSNumberFormatterDecimalStyle
    formatter.usesGroupingSeparator = false
    formatter.minimumFractionDigits = 0u
    formatter.maximumFractionDigits = 0u
    val digits = (0..9).map { d -> formatter.stringFromNumber(NSNumber(int = d))?.firstDigitGlyph() ?: d.toString() }
    return localiseDecimalText(text, digits, formatter.decimalSeparator)
}

/** The first decimal digit in this text, as a string (two UTF-16 units for a digit outside the BMP); null if none. */
private fun String.firstDigitGlyph(): String? {
    var i = 0
    while (i < length) {
        val c = this[i]
        if (c.isHighSurrogate() && i + 1 < length) {
            // Common Kotlin's isDigit() reads one UTF-16 unit and cannot classify a pair. The marks a formatter puts
            // around a number (U+200E, U+200F, U+061C) are single units, so the first pair in a lone digit's text is the
            // digit itself.
            return substring(i, i + 2)
        }
        if (c.isDigit()) return c.toString()
        i++
    }
    return null
}
