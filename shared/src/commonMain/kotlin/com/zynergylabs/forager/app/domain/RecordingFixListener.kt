package com.zynergylabs.forager.app.domain

import com.zynergylabs.forager.app.domain.model.TrackPoint

/**
 * Where a [RecordingSession] hands each fix besides the sampler: the seven calls the recording service made to the
 * app's watches, one for each, in the order the session makes them (dispatch 2026-12-04-06 and its build; the owner, "A: the loop only
 * (Recommended)", RECORD -2287). On Android the implementation is the service's `RecordingWatches`, one line each onto the
 * container's watches; an iOS holder implements the ones it has and leaves the rest doing nothing (answering `false`
 * where a `Boolean` is asked for).
 *
 * The session guards every call: anything one throws, other than a cancellation, is logged and dropped, the fix is
 * still sampled and its point still saved (dispatch 2026-09-28-658, R1).
 */
interface RecordingFixListener {

    /** Every raw fix, to the return watch, before the sampler decides anything (its window is counted in raw fixes). */
    fun returnOnFix(point: TrackPoint, provider: FixProvider)

    /** Every raw fix, to the sundown watch; `true` asks for an evaluation now (dispatch 2026-09-28-516). */
    fun sundownOnFix(point: TrackPoint, provider: FixProvider): Boolean

    /** Every raw fix, to the back-by watch; `true` asks for an evaluation now (dispatch 2026-09-28-796, RECORD -797). */
    fun backByOnFix(point: TrackPoint, provider: FixProvider): Boolean

    /** Every raw fix, to the way home (dispatch 2026-10-24-10). */
    fun wayHomeOnFix(point: TrackPoint, provider: FixProvider)

    /** Each point the sampler keeps, to the return watch (dispatch 2026-09-28-425). */
    fun returnOnKeptPoint(point: TrackPoint)

    /** Each point the sampler keeps on [trackId], to the way home, written or not (dispatch 2026-10-25-10, RECORD -1636). */
    fun wayHomeOnKeptPoint(trackId: String, point: TrackPoint)

    /** Each point the sampler keeps on [trackId], to the recording line, written or not (dispatch 2026-10-26-05, RECORD -1651). */
    fun recordingLineOnKeptPoint(trackId: String, point: TrackPoint)
}
