package com.zynergylabs.forager.app.domain

import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * [oneDecimal]'s rule as a fixed table, in common code so it runs on every target (the iPhone's build included). Each
 * expected string is what `String.format(Locale.US, "%.1f", v)` printed for that value on JDK 21 (Temurin 21.0.13.1),
 * copied here; `OneDecimalTextJdk21Test` checks the same rule against the live JDK over millions of values.
 */
class OneDecimalTextTest {

    private val table = listOf(
        0.0 to "0.0", -0.0 to "-0.0", 0.04 to "0.0", -0.04 to "-0.0", 0.05 to "0.1", -0.05 to "-0.1",
        // Ties on the shortest digits round up, whatever side of the tie the binary value lies (0.15 is just below).
        0.15 to "0.2", 0.25 to "0.3", 0.35 to "0.4", 0.85 to "0.9", 0.95 to "1.0", 1.15 to "1.2", 4.35 to "4.4", 8.25 to "8.3",
        2.675 to "2.7", 9.94 to "9.9", 9.95 to "10.0", 9.96 to "10.0", 99.95 to "100.0", 999.95 to "1000.0",
        123.456 to "123.5", 1234.56 to "1234.6", 1.0E7 to "10000000.0", 1.0E15 to "1000000000000000.0",
        1.0000000000000005E15 to "1000000000000000.5",
        // At and above 2^53: the shortest digits, padded with zeros, never the binary expansion.
        9.007199254740992E15 to "9007199254740992.0", 9.007199254740994E15 to "9007199254740994.0",
        8.539247675228422E16 to "85392476752284220.0", 1.0E23 to "100000000000000000000000.0",
        Double.MIN_VALUE to "0.0", -1.0E-300 to "-0.0",
    )

    @Test
    fun everyRowPrintsAsJdk21Printed() {
        val wrong = table.filter { (v, expected) -> oneDecimal(v) != expected }.map { (v, e) -> "$v: expected $e, got ${oneDecimal(v)}" }
        assertEquals(emptyList(), wrong)
    }

    @Test
    fun aSeparatorChangesThatCharacterOnly() {
        assertEquals("1234,6", oneDecimal(1234.56, ','))
        assertEquals("-0,0", oneDecimal(-0.04, ','))
        assertEquals("100000000000000000000000,0", oneDecimal(1.0E23, ','))
    }

    @Test
    fun nanAndTheInfinitiesPrintAsJdk21PrintsThem() {
        assertEquals("NaN", oneDecimal(Double.NaN))
        assertEquals("Infinity", oneDecimal(Double.POSITIVE_INFINITY, ','))
        assertEquals("-Infinity", oneDecimal(Double.NEGATIVE_INFINITY))
    }
}
