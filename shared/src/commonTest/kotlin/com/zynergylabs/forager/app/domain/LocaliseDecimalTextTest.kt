package com.zynergylabs.forager.app.domain

import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * The common half of [localOneDecimal] on the iPhone: [oneDecimal]'s digits, with the phone's digit glyphs and decimal
 * separator swapped in by [localiseDecimalText] (the owner, RECORD -2322: "Follow the phone, as Android does today").
 * The expected strings are what Android's `"%.1f"` printed in those locales (docs/audits/2026-12-10-shared-local-one-decimal.md,
 * section 2), so the ties here are Android's: 0.15 is "0.2" and 1.45 is "1.5", whatever the binary value.
 */
class LocaliseDecimalTextTest {

    private val ascii = (0..9).map { it.toString() }
    private val arabicIndic = (0..9).map { (0x0660 + it).toChar().toString() }
    private val persian = (0..9).map { (0x06F0 + it).toChar().toString() }
    private val bengali = (0..9).map { (0x09E6 + it).toChar().toString() }
    private val arabicSeparator = "٫"

    private fun local(value: Double, digits: List<String>, separator: String) = localiseDecimalText(oneDecimal(value, '.'), digits, separator)

    @Test
    fun tiesFollowAndroidsDigitsInEveryScript() {
        assertEquals("٠٫٢", local(0.15, arabicIndic, arabicSeparator))
        assertEquals("۱٫۵", local(1.45, persian, arabicSeparator))
        assertEquals("১০.০", local(9.95, bengali, "."))
        assertEquals("0,2", local(0.15, ascii, ","))
        assertEquals("1.5", local(1.45, ascii, "."))
    }

    @Test
    fun separatorAndDigitsAreSwappedAndNothingElse() {
        assertEquals("1234,6", local(1234.56, ascii, ","))
        assertEquals("١٢٣٤٫٦", local(1234.56, arabicIndic, arabicSeparator))
        assertEquals("۱۲۳۴٫۶", local(1234.56, persian, arabicSeparator))
        assertEquals("1234.6", local(1234.56, ascii, "."))
    }

    @Test
    fun theMinusStaysAsciiAsAndroidWritesIt() {
        assertEquals("-٠٫٠", local(-0.04, arabicIndic, arabicSeparator))
        assertEquals("-۱۲۳۴٫۶", local(-1234.56, persian, arabicSeparator))
    }

    @Test
    fun nanAndTheInfinitiesAreLeftAlone() {
        assertEquals("NaN", local(Double.NaN, arabicIndic, arabicSeparator))
        assertEquals("Infinity", local(Double.POSITIVE_INFINITY, persian, ","))
        assertEquals("-Infinity", local(Double.NEGATIVE_INFINITY, bengali, ","))
    }

    @Test
    fun aDigitGlyphMayBeMoreThanOneUtf16Unit() {
        // Adlam digits are outside the Basic Multilingual Plane: each is two UTF-16 units.
        val adlam = (0..9).map { "\uD83A" + (0xDD50 + it).toChar() }
        assertEquals("𞥑𞥒,𞥓", local(12.3, adlam, ","))
    }
}
