package com.zynergylabs.forager.app.domain.model

import kotlin.test.Test
import kotlin.test.assertEquals

class TimeSpanFormatCommonTest {

    @Test
    fun hoursAndMinutesAreWrittenOutRoundedDownToTheMinute() {
        assertEquals("Under 1 min", formatTimeSpan(0L))
        assertEquals("Under 1 min", formatTimeSpan(59_999L))
        assertEquals("1 min", formatTimeSpan(60_000L))
        assertEquals("48 min", formatTimeSpan(48 * 60_000L + 59_000L))
        assertEquals("2 h", formatTimeSpan(120 * 60_000L))
        assertEquals("1 h 12 min", formatTimeSpan(72 * 60_000L))
        assertEquals("Under 1 min", formatTimeSpan(-5_000L), "a negative span is never written as one")
    }
}
