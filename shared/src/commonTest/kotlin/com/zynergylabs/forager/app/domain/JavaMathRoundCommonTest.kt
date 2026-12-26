package com.zynergylabs.forager.app.domain

import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * The rounding seam (dispatch 2026-12-26-01, routing move 2): each pair below is the JDK's own `Math.round` of that double,
 * printed by `JavaMathRoundGoldenGenerator.java.txt` beside this file. Run on the JVM it checks the actual (`Math.round`) and the
 * written-out rule; run on iOS it checks the rule the iPhone uses. Ties, the double just below 0.5, both sides of 2^52 and 2^63,
 * the infinities and NaN are all here.
 */
class JavaMathRoundCommonTest {

    private class Golden(val x: Double, val rounded: Long)

    private val goldens = listOf(
        Golden(Double.fromBits(0x0000000000000000UL.toLong()) /* 0.0 */, 0L),
        Golden(Double.fromBits(0x8000000000000000UL.toLong()) /* -0.0 */, 0L),
        Golden(Double.fromBits(0x3FE0000000000000UL.toLong()) /* 0.5 */, 1L),
        Golden(Double.fromBits(0xBFE0000000000000UL.toLong()) /* -0.5 */, 0L),
        Golden(Double.fromBits(0x3FF8000000000000UL.toLong()) /* 1.5 */, 2L),
        Golden(Double.fromBits(0xBFF8000000000000UL.toLong()) /* -1.5 */, -1L),
        Golden(Double.fromBits(0x4004000000000000UL.toLong()) /* 2.5 */, 3L),
        Golden(Double.fromBits(0xC004000000000000UL.toLong()) /* -2.5 */, -2L),
        Golden(Double.fromBits(0x3FDFFFFFFFFFFFFFUL.toLong()) /* 0.49999999999999994 */, 0L),
        Golden(Double.fromBits(0xBFDFFFFFFFFFFFFFUL.toLong()) /* -0.49999999999999994 */, 0L),
        Golden(Double.fromBits(0x3FDFFFFFFFFFFFFEUL.toLong()) /* 0.4999999999999999 */, 0L),
        Golden(Double.fromBits(0x3FF7FFFFFFFFFFFFUL.toLong()) /* 1.4999999999999998 */, 1L),
        Golden(Double.fromBits(0xBFF8000000000001UL.toLong()) /* -1.5000000000000002 */, -2L),
        Golden(Double.fromBits(0x4003333333333333UL.toLong()) /* 2.4 */, 2L),
        Golden(Double.fromBits(0xC003333333333333UL.toLong()) /* -2.4 */, -2L),
        Golden(Double.fromBits(0x4004CCCCCCCCCCCDUL.toLong()) /* 2.6 */, 3L),
        Golden(Double.fromBits(0xC004CCCCCCCCCCCDUL.toLong()) /* -2.6 */, -3L),
        Golden(Double.fromBits(0x405EDD2F1A9FBE77UL.toLong()) /* 123.456 */, 123L),
        Golden(Double.fromBits(0xC05EDD2F1A9FBE77UL.toLong()) /* -123.456 */, -123L),
        Golden(Double.fromBits(0x432FFFFFFFFFFFFFUL.toLong()) /* 4.5035996273704955E15 */, 4503599627370496L),
        Golden(Double.fromBits(0xC32FFFFFFFFFFFFFUL.toLong()) /* -4.5035996273704955E15 */, -4503599627370495L),
        Golden(Double.fromBits(0x4330000000000000UL.toLong()) /* 4.503599627370496E15 */, 4503599627370496L),
        Golden(Double.fromBits(0x4330000000000001UL.toLong()) /* 4.503599627370497E15 */, 4503599627370497L),
        Golden(Double.fromBits(0xC330000000000001UL.toLong()) /* -4.503599627370497E15 */, -4503599627370497L),
        Golden(Double.fromBits(0x4340000000000000UL.toLong()) /* 9.007199254740992E15 */, 9007199254740992L),
        Golden(Double.fromBits(0x43DFFFFFFFFFFFFFUL.toLong()) /* 9.223372036854775E18 */, 9223372036854774784L),
        Golden(Double.fromBits(0xC3DFFFFFFFFFFFFFUL.toLong()) /* -9.223372036854775E18 */, -9223372036854774784L),
        Golden(Double.fromBits(0x43E0000000000000UL.toLong()) /* 9.223372036854776E18 */, Long.MAX_VALUE),
        Golden(Double.fromBits(0xC3E0000000000000UL.toLong()) /* -9.223372036854776E18 */, Long.MIN_VALUE),
        Golden(Double.fromBits(0x43E158E460913D00UL.toLong()) /* 1.0E19 */, Long.MAX_VALUE),
        Golden(Double.fromBits(0xC3E158E460913D00UL.toLong()) /* -1.0E19 */, Long.MIN_VALUE),
        Golden(Double.MAX_VALUE, Long.MAX_VALUE),
        Golden(-Double.MAX_VALUE, Long.MIN_VALUE),
        Golden(Double.MIN_VALUE, 0L),
        Golden(-Double.MIN_VALUE, 0L),
        Golden(Double.POSITIVE_INFINITY, Long.MAX_VALUE),
        Golden(Double.NEGATIVE_INFINITY, Long.MIN_VALUE),
        Golden(Double.NaN, 0L),
        Golden(Double.fromBits(0x3FD3333333333334UL.toLong()) /* 0.30000000000000004 */, 0L),
        Golden(Double.fromBits(0x01A56E1FC2F8F359UL.toLong()) /* 1.0E-300 */, 0L),
        Golden(Double.fromBits(0x4132D68780000000UL.toLong()) /* 1234567.5 */, 1234568L),
        Golden(Double.fromBits(0xC132D68780000000UL.toLong()) /* -1234567.5 */, -1234567L),
        Golden(Double.fromBits(0x4058FFFFFFFFFFFFUL.toLong()) /* 99.99999999999999 */, 100L),
    )

    @Test
    fun theActualGivesTheJdksAnswerForEveryGoldenPair() {
        for (g in goldens) assertEquals(g.rounded, javaMathRound(g.x), "javaMathRound(${g.x})")
    }

    @Test
    fun theWrittenOutRuleGivesTheJdksAnswerForEveryGoldenPair() {
        for (g in goldens) assertEquals(g.rounded, javaMathRoundRule(g.x), "javaMathRoundRule(${g.x})")
    }
}
