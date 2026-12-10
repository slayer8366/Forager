package com.zynergylabs.forager.app.domain

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

/**
 * The common rules behind the iPhone's digit glyphs (independent review S1 and S2,
 * docs/audits/2026-12-10-shared-local-one-decimal.md, section 9): the ten glyphs are taken all or nothing, so a
 * displayed number never mixes scripts; and a glyph is read from a formatter's text without splitting a surrogate pair.
 */
class DigitGlyphsTest {

    private val arabicIndic = (0..9).map { (0x0660 + it).toChar().toString() }

    @Test
    fun allTenGlyphsOrNone() {
        assertEquals(arabicIndic, digitGlyphsOrNull(arabicIndic))
        assertNull(digitGlyphsOrNull(arabicIndic.take(9)), "nine glyphs")
        assertNull(digitGlyphsOrNull(arabicIndic.mapIndexed { i, g -> if (i == 7) null else g }), "one missing")
    }

    @Test
    fun withNoGlyphsEveryDigitStaysAsciiAndTheSeparatorIsStillTheLocales() {
        assertEquals("1234٫6", localiseDecimalText(oneDecimal(1234.56, '.'), null, "٫"))
        assertEquals("0,2", localiseDecimalText(oneDecimal(0.15, '.'), null, ","))
    }

    @Test
    fun aGlyphIsTheFirstDigitInTheFormattersText() {
        assertEquals("٣", firstDigitGlyph("‏٣"))
        assertEquals("๓", firstDigitGlyph("๓"))
        assertEquals("3", firstDigitGlyph("‎3‎"))
        assertNull(firstDigitGlyph("‎"))
        assertNull(firstDigitGlyph(""))
    }

    @Test
    fun aSurrogatePairIsTakenWholeAndOnlyWhenItIsWhole() {
        assertEquals("𞥓", firstDigitGlyph("𞥓"))
        assertEquals("𞥑", firstDigitGlyph("‎𞥑‎"))
        // A high surrogate with no low one after it is not a glyph: it is skipped, and a later digit is taken.
        assertEquals("5", firstDigitGlyph("\uD83A5"))
        assertNull(firstDigitGlyph("\uD83A"))
        // A lone low surrogate is not a glyph either.
        assertNull(firstDigitGlyph("\uDD53"))
    }
}
