package com.zynergylabs.forager.app.domain.model

import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * [formatTimeSpan] in common code, so the iPhone writes a span as Android does ("1 h 12 min", never "1h 12m"). The same seven
 * cases run in :app's suite as `TimeSpanFormatTest`, which CI runs; this class runs with `:shared:jvmTest` and the iOS
 * targets' tests, which CI does not run (RECORD -2319). Written by the owner's local model, Falcon (RECORD -2320).
 */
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
