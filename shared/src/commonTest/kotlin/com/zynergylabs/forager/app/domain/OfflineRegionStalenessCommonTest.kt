package com.zynergylabs.forager.app.domain

import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/** The stale badge's rule on both phones (dispatch 2026-12-18-01): the common copy of `:app`'s `OfflineRegionStalenessTest`. */
class OfflineRegionStalenessCommonTest {

    private val createdAt = 1_755_000_000_000L
    private val day = 86_400_000L

    @Test
    fun justDownloadedIsNotStale() {
        assertFalse(isOfflineRegionStale(createdAt, nowEpochMillis = createdAt, thresholdDays = 60))
    }

    @Test
    fun oneDayShortOfTheThresholdIsNotStale() {
        assertFalse(isOfflineRegionStale(createdAt, createdAt + 59 * day, thresholdDays = 60))
    }

    @Test
    fun exactlyAtTheThresholdIsStale() {
        assertTrue(isOfflineRegionStale(createdAt, createdAt + 60 * day, thresholdDays = 60))
        assertFalse(isOfflineRegionStale(createdAt, createdAt + 60 * day - 1, thresholdDays = 60))
    }

    @Test
    fun wellPastTheThresholdIsStale() {
        assertTrue(isOfflineRegionStale(createdAt, createdAt + 120 * day, thresholdDays = 60))
    }

    @Test
    fun aConfiguredThresholdOfZeroTreatsAnyAgeAsStale() {
        assertTrue(isOfflineRegionStale(createdAt, nowEpochMillis = createdAt, thresholdDays = 0))
    }

    @Test
    fun theLargestThresholdDoesNotOverflow() {
        val threshold = Int.MAX_VALUE.toLong() * day
        assertTrue(isOfflineRegionStale(0L, threshold, Int.MAX_VALUE))
        assertFalse(isOfflineRegionStale(0L, threshold - 1, Int.MAX_VALUE))
    }
}
