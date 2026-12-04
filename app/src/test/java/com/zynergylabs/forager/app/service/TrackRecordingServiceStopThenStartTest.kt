package com.zynergylabs.forager.app.service

import android.Manifest
import android.app.Application
import android.content.Intent
import android.os.Looper
import androidx.test.core.app.ApplicationProvider
import com.zynergylabs.forager.app.AppContainer
import com.zynergylabs.forager.app.ForagerApplication
import com.zynergylabs.forager.app.domain.FixProvider
import com.zynergylabs.forager.app.domain.LocationFix
import com.zynergylabs.forager.app.domain.model.TrackRecordingMode
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.android.controller.ServiceController
import org.robolectric.annotation.Config

/**
 * **A stop, then a start for another track before the stop's last write has run** (the design report, section 4; the
 * owner, on the per-session buffer: "Accept it (Recommended)", RECORD -2287, "shown by a test the old code fails and the
 * new passes").
 *
 * Before the session was shared, the service held one buffer for every recording, and its stop launched the last write
 * after clearing itself for the next start. This test makes that write wait, with [GatedTestDispatcher] holding what
 * the stop dispatches, starts track B, keeps two of B's points, and only then lets the stop's write run. On the old
 * code that write takes the shared buffer, A's three points and B's two, and stores all five under A. With a session
 * per recording, A's write holds A's three and B's two stay with B.
 *
 * Run against `pre-main` at 2664a2dcb it fails, as the report on this branch shows; it passes on the session.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class TrackRecordingServiceStopThenStartTest {

    private lateinit var context: Application
    private lateinit var container: AppContainer

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        container = (context as ForagerApplication).container
        shadowOf(context).grantPermissions(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION)
    }

    @Test
    fun `a start that comes before the stop's last write keeps its points on its own track`() {
        val trackA = runBlocking { container.startTrackUseCase(null) }.getOrThrow().id
        val trackB = runBlocking { container.startTrackUseCase(null) }.getOrThrow().id
        val controller = Robolectric.buildService(TrackRecordingService::class.java, startIntent(trackA))
        val seams = RecordingServiceSeams(container)
        var stopped = false
        try {
            controller.create()
            seams.install(controller.get())
            controller.startCommand(0, 1)
            seams.pumpUntil("A collecting") { seams.channelCount() == 1 }
            (1..3).forEach { seams.send(fix(it)) }
            seams.pump()
            assertEquals("precondition: nothing of A written yet", 0, seams.writes.size)

            seams.dispatcher.hold()
            command(controller, stopIntent(), 2)
            seams.dispatcher.stopHolding()
            command(controller, startIntent(trackB), 3)
            seams.pumpUntil("B collecting") { seams.channelCount() == 2 }
            (11..12).forEach { seams.send(fix(it)) }
            seams.pump()
            assertEquals("precondition: the stop's write has not run", 0, seams.writes.size)

            seams.dispatcher.release()
            seams.pumpUntil("A ended") { ended(trackA) }
            assertEquals(
                "track A holds its own three points, and none of B's",
                listOf(1, 2, 3).map { time(it) },
                stored(trackA),
            )

            command(controller, stopIntent(), 4)
            stopped = true
            seams.pumpUntil("B ended") { ended(trackB) }
            assertEquals("track B holds its own two points", listOf(11, 12).map { time(it) }, stored(trackB))
            assertTrue(shadowOf(controller.get()).isStoppedBySelf)
        } finally {
            if (!stopped) runCatching { command(controller, stopIntent(), 99); seams.pump(200L) }
            controller.destroy()
            shadowOf(Looper.getMainLooper()).idle()
        }
    }

    /** The intent to the service's real entry point, as `ServiceController.startCommand` delivers it, without its deprecated `withIntent`. */
    private fun command(controller: ServiceController<TrackRecordingService>, intent: Intent, startId: Int) {
        controller.get().onStartCommand(intent, 0, startId)
        shadowOf(Looper.getMainLooper()).idle()
    }

    private fun startIntent(trackId: String) =
        Intent(context, TrackRecordingService::class.java).apply {
            action = TrackRecordingService.ACTION_START
            putExtra(TrackRecordingService.EXTRA_TRACK_ID, trackId)
            putExtra(TrackRecordingService.EXTRA_MODE, TrackRecordingMode.HIGH_ACCURACY.name)
        }

    private fun stopIntent() = Intent(context, TrackRecordingService::class.java).setAction(TrackRecordingService.ACTION_STOP)

    private fun time(i: Int) = 1_790_000_000_000L + i * 10_000L

    /** 10 s and about 111 m apart, accuracy 4 m, GPS: HIGH_ACCURACY keeps every one. */
    private fun fix(i: Int) = LocationFix.Update(
        lat = 45.0 + i * 0.001, lng = -122.0, altitude = null, accuracyMeters = 4f,
        timestampEpochMillis = time(i), provider = FixProvider.GPS,
    )

    private fun stored(trackId: String) =
        runBlocking { container.trackRepository.getFullRecord(trackId) }.getOrThrow().map { it.point.timestampEpochMillis }

    private fun ended(trackId: String) =
        runBlocking { container.trackRepository.getById(trackId) }.getOrThrow()?.endedAtEpochMillis != null
}
