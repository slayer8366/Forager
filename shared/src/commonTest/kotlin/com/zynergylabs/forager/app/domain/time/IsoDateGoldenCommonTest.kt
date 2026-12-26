package com.zynergylabs.forager.app.domain.time

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

/**
 * The iPhone's date rules ([IsoDate]) against java.time's own answers (the goldens), on every platform the common tests
 * run on. The zone cases feed the rule the goldens' own offsets, so they test the rule alone, never the platform's zone
 * data (that is [LocalDateGoldenCommonTest]'s).
 */
class IsoDateGoldenCommonTest {

    @Test
    fun everyGoldenDateHasTheJdksEpochDayAndText() {
        for (row in goldenDates()) {
            assertEquals(row.epochDay, IsoDate.epochDayOf(row.year, row.month, row.day), "epoch day of ${row.text}")
            assertEquals(IsoDate.Ymd(row.year, row.month, row.day), IsoDate.ymdOf(row.epochDay), "date of day ${row.epochDay}")
            assertEquals(row.text, IsoDate.text(row.year, row.month, row.day), "text of day ${row.epochDay}")
        }
    }

    @Test
    fun everyGoldenInputParsesOrIsRefusedAsTheJdkDoes() {
        for (row in goldenParses()) {
            val parsed = IsoDate.parse(row.input)?.let { IsoDate.text(it.year, it.month, it.day) }
            assertEquals(row.result, parsed, "parse of \"${row.input}\"")
        }
    }

    @Test
    fun theRangeEndsAreTheJdks() {
        assertEquals(IsoDate.MIN_EPOCH_DAY, goldenDates().first().epochDay)
        assertEquals(IsoDate.MAX_EPOCH_DAY, goldenDates().last().epochDay)
        assertFailsWith<IllegalArgumentException> { IsoDate.ymdOf(IsoDate.MIN_EPOCH_DAY - 1) }
        assertFailsWith<IllegalArgumentException> { IsoDate.ymdOf(IsoDate.MAX_EPOCH_DAY + 1) }
        assertFailsWith<IllegalArgumentException> { IsoDate.epochDayOf(2026, 2, 29) }
    }

    @Test
    fun everyGoldenStartOfDayIsTheJdksGivenItsOffsets() {
        for (row in goldenStartsOfDay()) {
            val start = IsoDate.startOfDayEpochMillis(row.epochDay, row::offsetAt)
            assertEquals(row.startMillis, start, "start of day ${row.epochDay} in ${row.zone}")
        }
    }

    @Test
    fun everyGoldenInstantFallsOnTheJdksDayGivenItsOffset() {
        for (row in goldenDaysAt()) {
            assertEquals(row.epochDay, IsoDate.epochDayAt(row.at.epochMillis, listOf(row.at).asOffsetLookup()), "day of ${row.at.epochMillis} in ${row.zone}")
        }
    }
}
