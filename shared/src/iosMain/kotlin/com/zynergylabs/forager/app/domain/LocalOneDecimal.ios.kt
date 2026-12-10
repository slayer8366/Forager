package com.zynergylabs.forager.app.domain

import kotlinx.atomicfu.atomic
import platform.Foundation.NSLocale
import platform.Foundation.NSLog
import platform.Foundation.NSNumber
import platform.Foundation.NSNumberFormatter
import platform.Foundation.NSNumberFormatterDecimalStyle
import platform.Foundation.autoupdatingCurrentLocale

/**
 * The iPhone's half of [localOneDecimal]: [oneDecimal]'s text, with the current locale's decimal separator and digit
 * glyphs swapped in. The formatter never rounds anything here; it is asked only for its separator and for each digit 0
 * to 9 written alone, so the result has Android's rounding and no grouping. A new formatter each call, on the
 * autoupdating locale, so a change of the iPhone's Region is followed at the next call.
 *
 * If the locale gives no glyph for any one of 0 to 9 ([localeDigitGlyphs] is `null`), all ten digits are written in
 * ASCII, never a mix of scripts, and that is logged once per process (independent review S1).
 */
actual fun localOneDecimal(value: Double): String {
    val text = oneDecimal(value, '.')
    if (value.isNaN() || value.isInfinite()) return text
    val formatter = digitFormatter()
    val glyphs = localeDigitGlyphs(formatter)
    if (glyphs == null && asciiFallbackLogged.compareAndSet(false, true)) {
        NSLog("localOneDecimal: the current locale gives no glyph for every digit 0 to 9; writing ASCII digits")
    }
    return localiseDecimalText(text, glyphs, formatter.decimalSeparator)
}

/**
 * The current locale's ten digit glyphs, or `null` if its formatter writes no decimal digit for any one of 0 to 9. What
 * the iPhone-side tests assert on: non-null in every region they set (docs/audits/2026-12-10-shared-local-one-decimal.md,
 * section 5).
 */
internal fun localeDigitGlyphs(formatter: NSNumberFormatter = digitFormatter()): List<String>? =
    digitGlyphsOrNull((0..9).map { d -> formatter.stringFromNumber(NSNumber(int = d))?.let(::firstDigitGlyph) })

private fun digitFormatter(): NSNumberFormatter {
    val formatter = NSNumberFormatter()
    formatter.locale = NSLocale.autoupdatingCurrentLocale
    formatter.numberStyle = NSNumberFormatterDecimalStyle
    formatter.usesGroupingSeparator = false
    formatter.minimumFractionDigits = 0u
    formatter.maximumFractionDigits = 0u
    return formatter
}

private val asciiFallbackLogged = atomic(false)
