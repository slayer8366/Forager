package com.zynergylabs.forager.app.service

import android.Manifest
import android.app.Application
import android.content.Intent
import android.os.Looper
import androidx.test.core.app.ApplicationProvider
import com.zynergylabs.forager.app.AppContainer
import com.zynergylabs.forager.app.ForagerApplication
import com.zynergylabs.forager.app.domain.EndTrackUseCase
import com.zynergylabs.forager.app.domain.SystemCurrentTimeProvider
import com.zynergylabs.forager.app.domain.TrackRepository
import com.zynergylabs.forager.app.domain.model.TrackRecordingMode
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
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
 * A Stop whose end cannot be saved (the owner, 2026-12-10: "Tell me, on both phones"; the planner's technical calls: one
 * immediate retry in the service, then the screen is told through `TrackEnds`, the channel that reports a stored end). The
 * container's `endTrackUseCase` is replaced, by reflection as [RecordingServiceSeams] replaces its tracker, with one whose
 * repository fails `end` a set number of times and otherwise writes to the real one.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class TrackRecordingServiceEndFailedTest {

    private lateinit var context: Application
    private lateinit var container: AppContainer
    private var endCalls = 0

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        container = (context as ForagerApplication).container
        shadowOf(context).grantPermissions(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION)
    }

    /** The real repository, except that `end` fails its first [failures] calls. */
    private fun failEnd(failures: Int) {
        val real = container.trackRepository
        val failing = object : TrackRepository by real {
            override suspend fun end(trackId: String, endedAtEpochMillis: Long): Result<Unit> {
                endCalls++
                return if (endCalls <= failures) Result.failure(IllegalStateException("disk full")) else real.end(trackId, endedAtEpochMillis)
            }
        }
        val field = container.javaClass.getDeclaredField("endTrackUseCase")
        field.isAccessible = true
        field.set(container, EndTrackUseCase(failing, SystemCurrentTimeProvider))
    }

    /** A recording whose location permission is lost mid-way: the service stops it itself (not the person's Stop). */
    private fun recordAndLosePermission(): String {
        val trackId = runBlocking { container.startTrackUseCase(null) }.getOrThrow().id
        val controller = Robolectric.buildService(TrackRecordingService::class.java, startIntent(trackId))
        val seams = RecordingServiceSeams(container)
        try {
            controller.create()
            seams.install(controller.get())
            controller.startCommand(0, 1)
            seams.pumpUntil("collecting") { seams.channelCount() == 1 }
            seams.send(com.zynergylabs.forager.app.domain.LocationFix.PermissionDenied)
            seams.pumpUntil("stopped") { shadowOf(controller.get()).isStoppedBySelf }
            return trackId
        } finally {
            controller.destroy()
            shadowOf(Looper.getMainLooper()).idle()
        }
    }

    private fun recordAndStop(): Pair<String, Long> {
        val trackId = runBlocking { container.startTrackUseCase(null) }.getOrThrow().id
        val controller = Robolectric.buildService(TrackRecordingService::class.java, startIntent(trackId))
        val seams = RecordingServiceSeams(container)
        try {
            controller.create()
            seams.install(controller.get())
            controller.startCommand(0, 1)
            seams.pumpUntil("collecting") { seams.channelCount() == 1 }
            val before = System.currentTimeMillis()
            command(controller, Intent(context, TrackRecordingService::class.java).setAction(TrackRecordingService.ACTION_STOP), 2)
            seams.pumpUntil("stopped") { shadowOf(controller.get()).isStoppedBySelf }
            return trackId to before
        } finally {
            controller.destroy()
            shadowOf(Looper.getMainLooper()).idle()
        }
    }

    @Test
    fun `an end that fails once is tried again at once and stored, and nothing is reported as failed`() {
        failEnd(failures = 1)

        val (trackId, _) = recordAndStop()

        assertEquals(2, endCalls)
        assertTrue(runBlocking { container.trackRepository.getById(trackId) }.getOrThrow()!!.endedAtEpochMillis != null)
        assertEquals(trackId, container.trackEnds.latest.value)
        assertEquals(emptyList<Any>(), container.trackEnds.failed.value)
        assertNull(container.trackEnds.notice.value)
    }

    @Test
    fun `an end that fails twice is reported to the screen as failed, with the time of the Stop, to be told`() {
        failEnd(failures = 2)

        val (trackId, before) = recordAndStop()

        assertEquals("one try and one retry, no more", 2, endCalls)
        assertNull(runBlocking { container.trackRepository.getById(trackId) }.getOrThrow()!!.endedAtEpochMillis)
        assertNull("no stored end is reported", container.trackEnds.latest.value)
        val failure = container.trackEnds.failed.value.single()
        assertEquals(trackId, failure.trackId)
        assertTrue(failure.stoppedAtEpochMillis >= before && failure.stoppedAtEpochMillis <= System.currentTimeMillis())
        assertEquals(trackId, container.trackEnds.notice.value!!.trackId)
    }

    @Test
    fun `a stop the person did not choose (location permission lost) is kept for the retry, and not told`() {
        failEnd(failures = 2)

        val trackId = recordAndLosePermission()

        assertEquals(2, endCalls)
        assertEquals(trackId, container.trackEnds.failed.value.single().trackId)
        assertNull("the halt says why; this says nothing more", container.trackEnds.notice.value)
    }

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
}
