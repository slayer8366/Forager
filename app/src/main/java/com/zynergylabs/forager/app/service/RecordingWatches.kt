package com.zynergylabs.forager.app.service

import com.zynergylabs.forager.app.AppContainer
import com.zynergylabs.forager.app.domain.FixProvider
import com.zynergylabs.forager.app.domain.RecordingFixListener
import com.zynergylabs.forager.app.domain.model.TrackPoint

/**
 * The calls [TrackRecordingService] makes to the container's watches for each fix, in one place so
 * a test can hand the real service a watch that throws (dispatch 2026-09-28-658, R1). The service
 * guards every one of these calls; this class adds nothing to what each watch does.
 *
 * Open only for that test. Production always uses this class as it is, built from the app's
 * container. It is the service's [RecordingFixListener]: the shared recording session makes these calls, in its
 * order (RECORD -2287).
 */
internal open class RecordingWatches(private val container: AppContainer) : RecordingFixListener {

    /** Every raw fix, to the return watch. See [com.zynergylabs.forager.app.domain.ReturnWatch.onFix]. */
    override fun returnOnFix(point: TrackPoint, provider: FixProvider) = container.returnWatch.onFix(point, provider)

    /** Every raw fix, to the sundown watch; `true` asks for an evaluation now. See [com.zynergylabs.forager.app.domain.SundownWatch.onFix]. */
    override fun sundownOnFix(point: TrackPoint, provider: FixProvider): Boolean = container.sundownWatch.onFix(point, provider)

    /** Each point the sampler keeps, to the return watch. See [com.zynergylabs.forager.app.domain.ReturnWatch.onKeptPoint]. */
    override fun returnOnKeptPoint(point: TrackPoint) = container.returnWatch.onKeptPoint(point)

    /**
     * Every raw fix, to the back-by watch (dispatch 2026-09-28-645; guarded as the others are,
     * RECORD -674 and -687); `true` asks for an evaluation now (dispatch 2026-09-28-796). See
     * [com.zynergylabs.forager.app.domain.BackByWatch.onFix].
     */
    override fun backByOnFix(point: TrackPoint, provider: FixProvider): Boolean = container.backByWatch.onFix(point, provider)

    /** Every raw fix, to the way home (dispatch 2026-10-24-10): where the walker is on it, and the stray judge. See [com.zynergylabs.forager.app.domain.wayhome.WayHomeWatch.onFix]. */
    override fun wayHomeOnFix(point: TrackPoint, provider: FixProvider) = container.wayHomeWatch.onFix(point, provider)

    /**
     * Each point the sampler keeps on [trackId], to the way home (dispatch 2026-10-25-10, RECORD -1636), so it starts
     * from the walker's newest point and not the last one written. See [com.zynergylabs.forager.app.domain.wayhome.WayHomeWatch.onKeptPoint].
     */
    override fun wayHomeOnKeptPoint(trackId: String, point: TrackPoint) = container.wayHomeWatch.onKeptPoint(trackId, point)

    /**
     * Each point the sampler keeps on [trackId], to the recording line (dispatch 2026-10-26-05, RECORD -1651), so it
     * reaches the walker's newest point and not the last one written. See [com.zynergylabs.forager.app.domain.RecordingKeptTail.add].
     */
    override fun recordingLineOnKeptPoint(trackId: String, point: TrackPoint) = container.recordingKeptTail.add(trackId, point)
}
