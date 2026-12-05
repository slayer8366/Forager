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
 * **A late `stopSelf()` from an ended recording must not end the next one** (the owner: "Guard the late stopSelf()",
 * RECORD -2292; `docs/audits/2026-12-05-late-stopself-guard.md`).
 *
 * The stop's coroutine asks the service to stop only after the session's last write and the track's end. A start for
 * another track can arrive in between, and an unconditional `stopSelf()` then stops the service under it. Robolectric's
 * `ShadowService` marks the service stopped for `stopSelf()` and `stopSelfResult(id)` alike, and runs no `onDestroy`;
 * what it does record is the start id handed to `stopSelfResult` (0 when none). So these tests assert what the platform
 * is asked: a start id older than the next start's, which Android refuses, or the latest, which it honours.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class TrackRecordingServiceLateStopTest {

    private lateinit var context: Application
    private lateinit var container: AppContainer

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        container = (context as ForagerApplication).container
        shadowOf(context).grantPermissions(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION)
    }

    @Test
    fun `a stop whose last write ends after the next start does not stop the service under it`() {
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

            // A's stop (start id 2), its coroutine held; then B's start (3), and B keeps two points.
            seams.dispatcher.hold()
            command(controller, stopIntent(), 2)
            seams.dispatcher.stopHolding()
            command(controller, startIntent(trackB), 3)
            seams.pumpUntil("B collecting") { seams.channelCount() == 2 }
            (11..12).forEach { seams.send(fix(it)) }
            seams.pump()
            val shadow = shadowOf(controller.get())
            assertTrue("precondition: nothing has asked the service to stop yet", !shadow.isStoppedBySelf)

            // A's stop now runs to its end, while B records.
            seams.dispatcher.release()
            seams.pumpUntil("A ended") { ended(trackA) }
            seams.pumpUntil("A's stop asked the service to stop") { shadow.isStoppedBySelf }
            assertEquals(
                "A's late stop asks by its own start id, 2, older than B's 3, so Android refuses it; not stopSelf(), which would stop B",
                2,
                shadow.stopSelfResultId,
            )

            // B still records, and its own stop asks by the latest start id.
            seams.send(fix(13))
            seams.pump()
            command(controller, stopIntent(), 4)
            stopped = true
            seams.pumpUntil("B ended") { ended(trackB) }
            seams.pumpUntil("B's stop asked by start id 4") { shadow.stopSelfResultId == 4 }
            assertEquals("track B holds its own three points", listOf(11, 12, 13).map { time(it) }, stored(trackB))
        } finally {
            if (!stopped) runCatching { command(controller, stopIntent(), 99); seams.pump(200L) }
            controller.destroy()
            shadowOf(Looper.getMainLooper()).idle()
        }
    }

    @Test
    fun `an ordinary stop still stops the service`() {
        val track = runBlocking { container.startTrackUseCase(null) }.getOrThrow().id
        val controller = Robolectric.buildService(TrackRecordingService::class.java, startIntent(track))
        val seams = RecordingServiceSeams(container)
        var stopped = false
        try {
            controller.create()
            seams.install(controller.get())
            controller.startCommand(0, 1)
            seams.pumpUntil("collecting") { seams.channelCount() == 1 }
            seams.send(fix(1))
            seams.pump()
            command(controller, stopIntent(), 2)
            stopped = true
            seams.pumpUntil("ended") { ended(track) }
            val shadow = shadowOf(controller.get())
            seams.pumpUntil("the stop asked the service to stop") { shadow.isStoppedBySelf }
            assertEquals("asked to stop by the latest start id, 2, which Android honours", 2, shadow.stopSelfResultId)
            assertEquals("its point is stored", listOf(time(1)), stored(track))
        } finally {
            if (!stopped) runCatching { command(controller, stopIntent(), 99); seams.pump(200L) }
            controller.destroy()
            shadowOf(Looper.getMainLooper()).idle()
        }
    }

    @Test
    fun `a refused start's late stop does not stop the service under the start that came next`() {
        // RECORD -2294, "Guard halt too": a start refused (here, no location permission) halts, and the halt ends the
        // track and asks the service to stop only after that write. A start accepted in between must keep the service.
        val trackC = runBlocking { container.startTrackUseCase(null) }.getOrThrow().id
        val trackD = runBlocking { container.startTrackUseCase(null) }.getOrThrow().id
        shadowOf(context).denyPermissions(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION)
        val controller = Robolectric.buildService(TrackRecordingService::class.java, startIntent(trackC))
        val seams = RecordingServiceSeams(container)
        var stopped = false
        try {
            controller.create()
            seams.install(controller.get())
            // C's start (start id 1) is refused and halts; the halt's coroutine is held.
            seams.dispatcher.hold()
            controller.startCommand(0, 1)
            seams.dispatcher.stopHolding()
            shadowOf(context).grantPermissions(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION)
            // D's start (2) is accepted and records.
            command(controller, startIntent(trackD), 2)
            seams.pumpUntil("D collecting") { seams.channelCount() == 1 }
            seams.send(fix(1))
            seams.pump()
            val shadow = shadowOf(controller.get())
            assertTrue("precondition: nothing has asked the service to stop yet", !shadow.isStoppedBySelf)

            // The halt now runs to its end, while D records.
            seams.dispatcher.release()
            seams.pumpUntil("C ended") { ended(trackC) }
            seams.pumpUntil("the halt asked the service to stop") { shadow.isStoppedBySelf }
            assertEquals(
                "the halt asks by its own start id, 1, older than D's 2, so Android refuses it; not stopSelf(), which would stop D",
                1,
                shadow.stopSelfResultId,
            )

            command(controller, stopIntent(), 3)
            stopped = true
            seams.pumpUntil("D ended") { ended(trackD) }
            seams.pumpUntil("D's stop asked by start id 3") { shadow.stopSelfResultId == 3 }
            assertEquals("track D holds its point", listOf(time(1)), stored(trackD))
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
