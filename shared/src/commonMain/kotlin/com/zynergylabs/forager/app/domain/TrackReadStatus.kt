package com.zynergylabs.forager.app.domain

/**
 * How many reads of the recording's track must fail in a row, with none ever succeeding, before the way back is said to be
 * unavailable: three, about 45 s at the 15 s poll (the owner, 2026-12-10: "\"Unable to calculate route\", on both phones").
 */
const val TRACK_READ_FAILURES_BEFORE_UNAVAILABLE = 4 // PLANT

/**
 * Whether the recording's track can be read for the way back, from the outcome of each read (the owner, 2026-12-10:
 * "\"Unable to calculate route\", on both phones"). In common code so both phones apply one rule.
 *
 * - [routeUnavailable] once [TRACK_READ_FAILURES_BEFORE_UNAVAILABLE] reads in a row have failed and no read has ever
 *   succeeded: the way back cannot be worked out, and saying so is true, where "waiting for a fix" would not be.
 * - A successful read ends it, and from then on failed reads change nothing: the last track read carries on, as before.
 *
 * Counted from the recording's start, while recording, not only during a Return, so the Return button's spoken
 * description is honest before a Return too. A new recording starts again at [START].
 */
data class TrackReadStatus(val everRead: Boolean, val failuresInARow: Int) {
    val routeUnavailable: Boolean get() = !everRead && failuresInARow >= TRACK_READ_FAILURES_BEFORE_UNAVAILABLE

    fun afterRead(): TrackReadStatus = TrackReadStatus(everRead = true, failuresInARow = 0)

    fun afterFailedRead(): TrackReadStatus = copy(failuresInARow = failuresInARow + 1)

    companion object {
        val START = TrackReadStatus(everRead = false, failuresInARow = 0)
    }
}
