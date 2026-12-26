package com.zynergylabs.forager.app.domain

import com.zynergylabs.forager.app.domain.time.localDateOf
import com.zynergylabs.forager.app.domain.time.systemDefaultZone
import com.zynergylabs.forager.app.domain.time.zoneOf
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/**
 * [LocalDayRange] for both phones (dispatch 2026-12-26-02, piece D): the one place a local day becomes the find's day key
 * and the half-open millisecond range the tracks, waypoints and offline maps are read by. `:app`'s `LocalDayRangeTest`
 * compares the range with `java.time` itself; common code has no `java.time`, so each expected millisecond here was
 * printed by it (JDK 21.0.13.1, tzdata 2026f: `date.atStartOfDay(zone).toInstant().toEpochMilli()`, and the same for the
 * next day). On Android the range is that same JDK call; on the iPhone it is the common day rule over iOS's own zone
 * data, so a red here on iOS with `LocalDateGoldenCommonTest.theZoneDataIsTheGoldensTzdata` also red is zone data, not
 * this rule.
 */
class LocalDayRangeCommonTest {

    private val losAngeles = zoneOf("America/Los_Angeles")

    @Test
    fun theDayKeyIsTheIsoDateTheFindsAreStoredUnder() {
        assertEquals("2026-08-05", LocalDayRange.of(localDateOf(2026, 8, 5), losAngeles).foundOnKey)
        assertEquals("2026-01-01", LocalDayRange.of(localDateOf(2026, 1, 1), losAngeles).foundOnKey)
    }

    @Test
    fun anOrdinaryDayRunsFromItsLocalMidnightToTheNext() {
        val range = LocalDayRange.of(localDateOf(2026, 8, 5), losAngeles)

        assertEquals(
            LocalDayRange(
                date = localDateOf(2026, 8, 5),
                foundOnKey = "2026-08-05",
                epochMillisStartInclusive = 1_785_913_200_000L,
                epochMillisEndExclusive = 1_785_999_600_000L,
            ),
            range,
        )
        // 11:59 pm that evening is inside; the next midnight is the first moment outside.
        val elevenFiftyNinePm = 1_785_999_540_000L
        assertTrue(elevenFiftyNinePm >= range.epochMillisStartInclusive && elevenFiftyNinePm < range.epochMillisEndExclusive)
    }

    @Test
    fun theEndOfADayIsTheStartOfTheNext() {
        val day = LocalDayRange.of(localDateOf(2026, 8, 5), losAngeles)
        val next = LocalDayRange.of(localDateOf(2026, 8, 6), losAngeles)

        assertEquals(day.epochMillisEndExclusive, next.epochMillisStartInclusive)
        assertEquals(1_786_086_000_000L, next.epochMillisEndExclusive)
    }

    @Test
    fun aSpringForwardDayIs23HoursLong() {
        val range = LocalDayRange.of(localDateOf(2026, 3, 8), losAngeles)

        assertEquals(1_772_956_800_000L, range.epochMillisStartInclusive)
        assertEquals(1_773_039_600_000L, range.epochMillisEndExclusive, "the end is 9 March's own midnight, not 8 March's plus 24 hours")
        assertEquals(23L * 3_600_000L, range.epochMillisEndExclusive - range.epochMillisStartInclusive)
    }

    @Test
    fun aFallBackDayIs25HoursLong() {
        val range = LocalDayRange.of(localDateOf(2026, 11, 1), losAngeles)

        assertEquals(1_793_516_400_000L, range.epochMillisStartInclusive)
        assertEquals(1_793_606_400_000L, range.epochMillisEndExclusive)
        assertEquals(25L * 3_600_000L, range.epochMillisEndExclusive - range.epochMillisStartInclusive)
    }

    @Test
    fun theRangeIsTheZonesOwnDayNotUtcs() {
        val date = localDateOf(2026, 8, 5)

        assertEquals(1_785_888_000_000L, LocalDayRange.of(date, zoneOf("UTC")).epochMillisStartInclusive)
        assertEquals(1_785_974_400_000L, LocalDayRange.of(date, zoneOf("UTC")).epochMillisEndExclusive)
        // A zone half an hour off the hour.
        assertEquals(1_785_868_200_000L, LocalDayRange.of(date, zoneOf("Asia/Kolkata")).epochMillisStartInclusive)
        assertEquals(1_785_954_600_000L, LocalDayRange.of(date, zoneOf("Asia/Kolkata")).epochMillisEndExclusive)
    }

    @Test
    fun withNoZoneGivenItIsThePhonesOwnZone() {
        val date = localDateOf(2026, 8, 5)

        assertEquals(LocalDayRange.of(date, systemDefaultZone()), LocalDayRange.of(date))
    }
}
