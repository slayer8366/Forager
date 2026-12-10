package com.zynergylabs.forager.app.domain

import java.util.Locale
import java.util.SplittableRandom
import java.util.concurrent.atomic.AtomicLong
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/**
 * The contract of [oneDecimal], against its oracle: for every finite double, `oneDecimal(v, '.')` equals
 * `String.format(Locale.US, "%.1f", v)` **on JDK 21**, the JDK these tests run on (`ci.yml`'s `java-version: "21"`; locally
 * Temurin 21). JDK 21's `Formatter` rounds half up on `Double.toString`'s shortest digits (`FormattedFPDecimal` over
 * `DoubleToDecimal.split`); JDK 17's used older digits, so on an older JDK this oracle would print something else for some
 * large values. Each case therefore first requires JDK 21 or later, and the large-value rows below carry their JDK 21
 * strings written out, so a change of oracle fails by name rather than passing quietly
 * (docs/audits/2026-12-09-shared-one-decimal.md).
 */
class OneDecimalTextJdk21Test {

    private fun requireJdk21() {
        val feature = Runtime.version().feature()
        assertTrue(feature >= 21, "these cases compare with JDK 21's Formatter; this JVM is $feature")
    }

    private fun jdk(v: Double): String = String.format(Locale.US, "%.1f", v)

    @Test
    fun `the JDK running these tests is 21 or later, and its Formatter still prints the large-value rows as JDK 21 did`() {
        requireJdk21()
        val written = mapOf(
            9.007199254740992E15 to "9007199254740992.0",
            9.007199254740994E15 to "9007199254740994.0",
            8.539247675228422E16 to "85392476752284220.0",
            1.0E23 to "100000000000000000000000.0",
        )
        for ((v, expected) in written) {
            assertEquals(expected, jdk(v), "the oracle's own text for $v")
            assertEquals(expected, oneDecimal(v), "oneDecimal($v)")
        }
    }

    @Test
    fun `JDK 21 boundary table, every value and its neighbours, both signs`() {
        requireJdk21()
        val values = mutableListOf(0.0, Double.MIN_VALUE, java.lang.Double.MIN_NORMAL, Double.MAX_VALUE, 1e-300, 4e-2, 9.95, 9.96, 99.95, 999.95, 1e15 + 0.5)
        for (whole in 0..20) for (tenth in 0..9) values += "$whole.${tenth}5".toDouble()
        for (p in -5..25) values += "1e$p".toDouble()
        for (e in listOf(52, 53, 54, 60, 70, 100, 200, 1023)) values += Math.scalb(1.0, e)
        for (e in listOf(-1074, -1073, -1060, -1023, -1022)) values += Math.scalb(1.0, e)
        val all = values.flatMap { listOf(it, Math.nextUp(it), Math.nextDown(it)) }.flatMap { listOf(it, -it) }
        val wrong = all.filter { oneDecimal(it) != jdk(it) }.map { "$it: JDK '${jdk(it)}', ours '${oneDecimal(it)}'" }
        println("OneDecimalTextJdk21Test boundary rows compared: ${all.size}")
        assertEquals(emptyList(), wrong.take(20), "of ${all.size} rows")
        assertEquals(6 * values.size, all.size)
    }

    @Test
    fun `JDK 21 over 20 million fixed-seed bit patterns, and the separator changes that character only`() {
        requireJdk21()
        val perThread = 2_500_000
        val threads = 8
        val compared = AtomicLong()
        val separatorChecked = AtomicLong()
        val wrong = java.util.Collections.synchronizedList(mutableListOf<String>())
        val workers = List(threads) { id ->
            Thread {
                val r = SplittableRandom(0x2026_1209_00L + id)
                repeat(perThread) { i ->
                    val v = java.lang.Double.longBitsToDouble(r.nextLong())
                    if (v.isNaN() || v.isInfinite()) return@repeat
                    val expected = jdk(v)
                    val ours = oneDecimal(v)
                    if (ours != expected && wrong.size < 20) wrong += "${java.lang.Long.toHexString(v.toRawBits())}: JDK '$expected', ours '$ours'"
                    compared.incrementAndGet()
                    if (i % 16 == 0) {
                        if (oneDecimal(v, ',') != expected.replace('.', ',') && wrong.size < 20) wrong += "separator ${v}"
                        separatorChecked.incrementAndGet()
                    }
                }
            }.apply { start() }
        }
        workers.forEach { it.join() }
        println("OneDecimalTextJdk21Test random finite doubles compared: ${compared.get()}, with ',' as well: ${separatorChecked.get()}")
        assertEquals(emptyList(), wrong.toList(), "of ${compared.get()} compared")
        assertTrue(compared.get() > 19_900_000, "compared ${compared.get()}")
    }
}
