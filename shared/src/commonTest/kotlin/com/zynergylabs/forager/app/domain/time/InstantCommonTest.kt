package com.zynergylabs.forager.app.domain.time

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/**
 * The platform's [Instant] against `java.time.Instant`'s answers (piece B): its text, hash and milliseconds. The rows were
 * printed by `java.time.Instant.ofEpochMilli(ms)` (JDK 21.0.13.1); on Android this is the JDK checked against itself, on the
 * iPhone it checks the iPhone's class.
 */
class InstantCommonTest {

    private data class InstantRow(val epochMilli: Long, val text: String, val hash: Int)

    private val rows = listOf(
        InstantRow(0L, "1970-01-01T00:00:00Z", 0),
        InstantRow(1L, "1970-01-01T00:00:00.001Z", 51000000),
        InstantRow(-1L, "1969-12-31T23:59:59.999Z", -590607552),
        InstantRow(999L, "1970-01-01T00:00:00.999Z", -590607552),
        InstantRow(1000L, "1970-01-01T00:00:01Z", 1),
        InstantRow(-1000L, "1969-12-31T23:59:59Z", 0),
        InstantRow(-1001L, "1969-12-31T23:59:58.999Z", -590607551),
        InstantRow(1755000000000L, "2025-08-12T12:00:00Z", 1755000000),
        InstantRow(1755000000123L, "2025-08-12T12:00:00.123Z", -561934592),
        InstantRow(-62135596800000L, "0001-01-01T00:00:00Z", 2006054641),
        InstantRow(253402300799999L, "9999-12-31T23:59:59.999Z", -591377275),
        InstantRow(253402300800000L, "+10000-01-01T00:00:00Z", -769606),
        InstantRow(-62167219200001L, "-0001-12-31T23:59:59.999Z", 1447069518),
        InstantRow(Long.MAX_VALUE, "+292278994-08-17T07:12:55.807Z", 988385964),
        InstantRow(Long.MIN_VALUE, "-292275055-05-16T16:47:04.192Z", -311842964),
    )

    @Test
    fun everyRowPrintsHashesAndCountsAsTheJdk() {
        for (row in rows) {
            val instant = instantOfEpochMilli(row.epochMilli)
            assertEquals(row.epochMilli, instant.toEpochMilli())
            assertEquals(row.text, instant.toString(), "text of ${row.epochMilli}")
            assertEquals(row.hash, instant.hashCode(), "hash of ${row.epochMilli}")
        }
    }

    @Test
    fun instantsOrderAndCompareByTheirMoment() {
        val sorted = rows.map { instantOfEpochMilli(it.epochMilli) }.sorted().map { it.toEpochMilli() }
        assertEquals(rows.map { it.epochMilli }.sorted(), sorted)
        assertEquals(instantOfEpochMilli(5), instantOfEpochMilli(5))
        assertTrue(instantOfEpochMilli(4) < instantOfEpochMilli(5))
    }
}
