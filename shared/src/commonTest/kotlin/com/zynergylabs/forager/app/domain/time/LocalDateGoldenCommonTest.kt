package com.zynergylabs.forager.app.domain.time

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFails
import kotlin.test.assertTrue
import kotlin.test.fail

/**
 * The platform's [LocalDate] and zone functions against java.time's answers. On Android they are java.time, so this is
 * the goldens checked against their own source; on the iPhone it is the iPhone's class and `NSTimeZone`.
 *
 * **Zone data.** The zone rows hold tzdata [GOLDEN_TZDATA]'s offsets (the JDK that made them). The iPhone reads iOS's own
 * copy of the tz database, which can be newer or older: a country that changes its rules changes the offsets of some
 * rows. So the zone cases first compare the platform's offset with the row's at every instant a row records (each hour
 * of a start-of-day row's window and either side of each change in it)
 * ([theZoneDataIsTheGoldensTzdata], whose failure says "zone data", not a logic fault), and the results are compared only
 * for rows whose offsets agree, where a mismatch can only be the rule's.
 */
class LocalDateGoldenCommonTest {

    @Test
    fun everyGoldenDateIsBuiltPrintedAndCountedAsTheJdkDoes() {
        for (row in goldenDates()) {
            val date = localDateOf(row.year, row.month, row.day)
            assertEquals(row.text, date.toString())
            assertEquals(row.epochDay, date.toEpochDay(), row.text)
            assertEquals(date, localDateOfEpochDay(row.epochDay), row.text)
            assertEquals(date, parseLocalDate(row.text), row.text)
            assertEquals(listOf(row.year, row.month, row.day), listOf(date.getYear(), date.getMonthValue(), date.getDayOfMonth()))
        }
    }

    @Test
    fun everyGoldenInputParsesOrThrowsAsTheJdkDoes() {
        for (row in goldenParses()) {
            if (row.result == null) {
                assertFails("\"${row.input}\" should be refused") { parseLocalDate(row.input) }
            } else {
                assertEquals(row.result, parseLocalDate(row.input).toString(), "parse of \"${row.input}\"")
            }
        }
    }

    @Test
    fun plusDaysCountsAcrossMonthsYearsAndTheRangeEnds() {
        val dates = goldenDates()
        for (row in dates) {
            val date = localDateOfEpochDay(row.epochDay)
            if (row.epochDay < IsoDate.MAX_EPOCH_DAY) assertEquals(row.epochDay + 1, date.plusDays(1).toEpochDay(), row.text)
            if (row.epochDay > IsoDate.MIN_EPOCH_DAY) assertEquals(row.epochDay - 1, date.plusDays(-1).toEpochDay(), row.text)
        }
        assertFails { localDateOfEpochDay(IsoDate.MAX_EPOCH_DAY).plusDays(1) }
        assertFails { localDateOfEpochDay(IsoDate.MIN_EPOCH_DAY).plusDays(-1) }
        assertFails { localDateOfEpochDay(0).plusDays(Long.MAX_VALUE) }
        assertFails { localDateOf(2026, 2, 29) }
    }

    @Test
    fun equalDatesAreEqualAndHashAlike() {
        for (row in goldenDates()) {
            val a = localDateOf(row.year, row.month, row.day)
            val b = parseLocalDate(row.text)
            assertEquals(a, b)
            assertEquals(a.hashCode(), b.hashCode(), row.text)
        }
    }

    @Test
    fun theZoneDataIsTheGoldensTzdata() {
        val records = zoneRecords()
        val unknown = records.map { it.first }.distinct().filter { platformZone(it) == null }
        val differences = records.filter { (zone, off) -> platformZone(zone) != null && !agrees(zone, off) }
        if (unknown.isNotEmpty() || differences.isNotEmpty()) {
            fail(
                "ZONE DATA, not a logic fault: this platform's zone data differs from tzdata $GOLDEN_TZDATA. Zones unknown here: " +
                    "$unknown. Offsets differing at ${differences.size} of ${records.size} recorded instants, first: " +
                    differences.take(5).joinToString { (zone, off) ->
                        "$zone at ${off.epochMillis}: ${zoneOffsetMillisAt(platformZone(zone)!!, off.epochMillis)} here, ${off.offsetMillis} in tzdata"
                    },
            )
        }
    }

    @Test
    fun everyStartOfDayIsTheJdksWhereTheZoneDataAgrees() {
        val agreeing = goldenStartsOfDay().filter { row -> row.checkedInstants().all { agrees(row.zone, Off(it, row.offsetAt(it))) } }
        assertTrue(agreeing.isNotEmpty(), "no start-of-day row has this platform's zone data; nothing compared")
        for (row in agreeing) {
            assertEquals(row.startMillis, localDateOfEpochDay(row.epochDay).startOfDayEpochMillis(platformZone(row.zone)!!), "start of day ${row.epochDay} in ${row.zone}")
        }
    }

    @Test
    fun everyInstantFallsOnTheJdksDayWhereTheZoneDataAgrees() {
        val agreeing = goldenDaysAt().filter { agrees(it.zone, it.at) }
        assertTrue(agreeing.isNotEmpty(), "no instant row has this platform's zone data; nothing compared")
        for (row in agreeing) {
            assertEquals(row.epochDay, localDateAt(row.at.epochMillis, platformZone(row.zone)!!).toEpochDay(), "day of ${row.at.epochMillis} in ${row.zone}")
        }
    }

    @Test
    fun anUnknownZoneIsRefused() {
        assertFails { zoneOf("Not/A_Zone") }
    }

    /** The platform's zone of this id, or `null` if it has none (counted as a zone-data difference, never as a logic fault). */
    private fun platformZone(id: String): ZoneId? = try { zoneOf(id) } catch (e: Exception) { null }

    private fun agrees(zone: String, off: Off): Boolean {
        val platform = platformZone(zone) ?: return false
        return zoneOffsetMillisAt(platform, off.epochMillis) == off.offsetMillis
    }

    private fun zoneRecords(): List<Pair<String, Off>> =
        goldenStartsOfDay().flatMap { row -> row.checkedInstants().map { row.zone to Off(it, row.offsetAt(it)) } } + goldenDaysAt().map { it.zone to it.at }
}
