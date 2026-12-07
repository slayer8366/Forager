package com.zynergylabs.forager.app.domain

import org.junit.Assert.assertEquals
import org.junit.Test
import java.util.SplittableRandom

/**
 * [JavaNumberText] against the JDK the tests run on (Temurin 21; Java 19 and later specify the text exactly), the oracle
 * for the one number printer both phones use (dispatch 2026-12-07-01; Forager RECORD -2315: "One printer everywhere
 * (Recommended)"). The pre-build report, section 4.3, ran it further by hand: every float bit pattern and 502,350,000
 * doubles. Here a fixed-seed sample large enough to cover every binary exponent, and the edges by name.
 */
class JavaNumberTextTest {

    private class Tally(val what: String) {
        var checked = 0
        val wrong = mutableListOf<String>()
        fun require(expected: String, actual: String, bits: String) {
            checked++
            if (expected != actual && wrong.size < 10) wrong += "$bits: JDK '$expected', ours '$actual'"
        }
        fun assertNone() = assertEquals("$what: first differences of $checked checked: $wrong", emptyList<String>(), wrong)
    }

    private fun Tally.double(d: Double) = require(d.toString(), JavaNumberText.ofDouble(d), java.lang.Long.toHexString(d.toRawBits()))
    private fun Tally.float(f: Float) = require(f.toString(), JavaNumberText.ofFloat(f), Integer.toHexString(f.toRawBits()))

    @Test
    fun `doubles print as Double toString, at every binary exponent and at the edges`() {
        val t = Tally("doubles")
        listOf(0.0, -0.0, Double.MIN_VALUE, Double.MAX_VALUE, java.lang.Double.MIN_NORMAL, 1e23, 2e23, 1e-3, 1e7, 9999999.999999998, 4.9e-324,
            Double.NaN, Double.POSITIVE_INFINITY, Double.NEGATIVE_INFINITY).forEach { t.double(it); t.double(-it) }
        for (e in -1074..1023) {
            val p = Math.scalb(1.0, e)
            listOf(p, Math.nextUp(p), Math.nextDown(p)).forEach { t.double(it); t.double(-it) }
        }
        for (p in -324..308) {
            val d = "1e$p".toDouble()
            listOf(d, Math.nextUp(d), Math.nextDown(d)).forEach { t.double(it) }
        }
        val r = SplittableRandom(0x2026_1207L)
        for (exponent in 0L until 2047L) repeat(200) { t.double(Double.fromBits((exponent shl 52) or (r.nextLong() and 0xFFFFFFFFFFFFFL))) }
        repeat(200_000) {
            t.double(r.nextDouble(-90.0, 90.0)); t.double(r.nextDouble(-180.0, 180.0)); t.double(r.nextDouble(-500.0, 9000.0))
            t.double(Math.round(r.nextDouble(-180.0, 180.0) * 1e7) / 1e7)
        }
        t.assertNone()
        assertEquals("doubles checked", 28 + 2098 * 6 + 633 * 3 + 2047 * 200 + 800_000, t.checked)
    }

    @Test
    fun `floats print as Float toString, at every binary exponent and at the edges`() {
        val t = Tally("floats")
        listOf(0f, -0f, Float.MIN_VALUE, Float.MAX_VALUE, java.lang.Float.MIN_NORMAL, 0.1f, 3.9f, 1e-3f, 1e7f, 56.976562f, 47.132812f, 40.070312f,
            Float.NaN, Float.POSITIVE_INFINITY, Float.NEGATIVE_INFINITY).forEach { t.float(it); t.float(-it) }
        val r = SplittableRandom(0x2026_1208L)
        for (exponent in 0 until 255) repeat(2_000) { t.float(Float.fromBits((exponent shl 23) or (r.nextInt() and 0x7FFFFF))) }
        for (i in 0..100_000) t.float(i / 100f)
        repeat(200_000) { t.float(r.nextDouble(0.0, 100.0).toFloat()) }
        t.assertNone()
        assertEquals("floats checked", 30 + 255 * 2_000 + 100_001 + 200_000, t.checked)
    }
}
