package com.zynergylabs.forager.app.domain

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/**
 * The way-back rule both phones apply when the recording's track cannot be read (the owner, 2026-12-10: "\"Unable to
 * calculate route\", on both phones"): after [TRACK_READ_FAILURES_BEFORE_UNAVAILABLE] failed reads in a row with no track ever
 * read, the route is unavailable; a successful read ends that; once a track has been read, failures change nothing (the last
 * track carries on).
 */
class TrackReadStatusTest {

    private fun after(vararg reads: Boolean): TrackReadStatus =
        reads.fold(TrackReadStatus.START) { status, ok -> if (ok) status.afterRead() else status.afterFailedRead() }

    @Test
    fun threeFailedReads() {
        assertEquals(3, TRACK_READ_FAILURES_BEFORE_UNAVAILABLE)
    }

    @Test
    fun noReadYetIsNotUnavailable() {
        assertFalse(TrackReadStatus.START.routeUnavailable)
    }

    @Test
    fun oneAndTwoFailedReadsAreNotYetUnavailable() {
        assertFalse(after(false).routeUnavailable)
        assertFalse(after(false, false).routeUnavailable)
    }

    @Test
    fun theThirdFailedReadWithNoTrackMakesItUnavailable() {
        assertTrue(after(false, false, false).routeUnavailable)
        assertTrue(after(false, false, false, false).routeUnavailable)
    }

    @Test
    fun aSuccessfulReadClearsIt() {
        assertFalse(after(false, false, false, true).routeUnavailable)
    }

    @Test
    fun onceATrackHasBeenReadFailuresChangeNothing() {
        assertFalse(after(true, false, false, false, false).routeUnavailable)
    }

    @Test
    fun theCountIsOfFailuresInARow() {
        assertFalse(after(false, false, true, false, false).routeUnavailable)
    }
}
