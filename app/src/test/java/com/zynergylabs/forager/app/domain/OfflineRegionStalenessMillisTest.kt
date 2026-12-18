package com.zynergylabs.forager.app.domain

import java.util.concurrent.TimeUnit
import kotlin.random.Random
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * `isOfflineRegionStale` computed its threshold with `TimeUnit.DAYS.toMillis` in `:app` and multiplies by 86,400,000 since
 * it moved to `:shared` (dispatch 2026-12-18-01). The threshold must fall on exactly the same millisecond for every `Int`
 * of days: stale at `TimeUnit`'s figure, not stale one millisecond before it.
 */
class OfflineRegionStalenessMillisTest {

    private fun assertThresholdAt(days: Int) {
        val threshold = TimeUnit.DAYS.toMillis(days.toLong())
        assertTrue("$days days", isOfflineRegionStale(0L, threshold, days))
        assertFalse("$days days", isOfflineRegionStale(0L, threshold - 1, days))
    }

    @Test
    fun `the threshold falls where TimeUnit put it, at the edges of Int`() {
        listOf(Int.MIN_VALUE, Int.MIN_VALUE + 1, -60, -1, 0, 1, 59, 60, 61, 365, 106_751_991, Int.MAX_VALUE - 1, Int.MAX_VALUE)
            .forEach(::assertThresholdAt)
    }

    @Test
    fun `the threshold falls where TimeUnit put it, for a million random days`() {
        val random = Random(60)
        repeat(1_000_000) { assertThresholdAt(random.nextInt()) }
    }
}
