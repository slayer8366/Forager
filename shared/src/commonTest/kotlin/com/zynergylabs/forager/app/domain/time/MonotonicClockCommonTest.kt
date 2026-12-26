package com.zynergylabs.forager.app.domain.time

import kotlin.test.Test
import kotlin.test.assertTrue

/**
 * The monotonic clock seam (dispatch 2026-12-26-01, routing move 2), behind the next-turn read's timing: it never goes back.
 */
class MonotonicClockCommonTest {

    @Test
    fun itNeverGoesBack() {
        var last = monotonicNanos()
        repeat(10_000) {
            val now = monotonicNanos()
            assertTrue(now >= last, "went back from $last to $now")
            last = now
        }
    }
}
