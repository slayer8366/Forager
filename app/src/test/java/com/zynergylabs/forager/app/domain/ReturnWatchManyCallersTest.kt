package com.zynergylabs.forager.app.domain

import com.zynergylabs.forager.app.domain.model.TrackPoint
import com.zynergylabs.forager.app.domain.model.TrackRecordingMode
import java.util.Collections
import java.util.concurrent.CyclicBarrier
import kotlin.concurrent.thread
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * [ReturnWatch]'s lock, tested so that a watch without it fails every run, not some runs (dispatch 2026-12-04-01; the owner,
 * RECORD -2267: "Yes, stronger test (Recommended)", "a test designed to fail reliably without the lock (many threads, a
 * barrier, many rounds)").
 *
 * Why another test beside `ReturnWatchTest`'s two-caller ones: with the lock removed, its "two threads … one alert" test
 * failed in 2 runs of 9 and its toggling test in none (docs/audits/2026-12-04-shared-return-watch.md, section 5). Two
 * threads racing for one decision lose the race only now and then. These use [THREADS] threads released together by a
 * barrier, many rounds each, and the first counts something every unlocked race can lose: the kept points, which go into
 * one list, so two threads adding at once overwrite a slot or throw. The second is the decision itself, the off-track
 * alert, with every thread feeding readings that can each be the one that goes off.
 *
 * Measured with the lock removed (docs/audits/2026-12-04-shared-return-watch.md, sections 11 and 13): the first failed
 * every run, 20 of 20 locally and both CI jobs, on its first round; the second 12 of 20 locally and one CI job of two, so
 * it is the decision's extra check, not the guarantee. With the lock, both passed every run.
 *
 * The lock is the watch's own business, so this drives only its public calls. In production only two callers share it
 * (the service's collector and the ViewModel); more threads here make the same race show every run, nothing else.
 */
class ReturnWatchManyCallersTest {

    /** Every [Alert] the watch handed over. Synchronized: the feeders deliver from several threads. */
    private val delivered = Collections.synchronizedList(mutableListOf<Alert>())

    private fun begunWatch() = ReturnWatch(
        computeReturnToStart = ComputeReturnToStartUseCase(),
        alertDelivery = { delivered += it },
    ).apply {
        begin(TRACK, TrackRecordingMode.HIGH_ACCURACY)
        setStartPoint(TRACK, point(northDegrees = 0.0, t = 1_000L))
    }

    /** A point [northDegrees] north of the start (0.001 is about 111 m). */
    private fun point(northDegrees: Double, t: Long) =
        TrackPoint(lat = northDegrees, lng = 0.0, altitude = null, accuracyMeters = null, timestampEpochMillis = t)

    /** Runs [body] on [THREADS] threads released together, and fails with the first thing any of them threw. */
    private fun runTogether(body: (feeder: Int) -> Unit) {
        val together = CyclicBarrier(THREADS)
        val failures = Collections.synchronizedList(mutableListOf<Throwable>())
        val threads = (0 until THREADS).map { feeder ->
            thread {
                try {
                    together.await()
                    body(feeder)
                } catch (t: Throwable) {
                    failures += t
                }
            }
        }
        threads.forEach { it.join() }
        assertTrue("a feeder threw: ${failures.firstOrNull()}", failures.isEmpty())
    }

    @Test
    fun `eight threads keeping points at once lose none of them`() {
        repeat(KEPT_ROUNDS) { round ->
            val watch = begunWatch()
            runTogether { feeder ->
                repeat(POINTS_EACH) { i -> watch.onKeptPoint(point(northDegrees = 0.0, t = 2_000L + (i * THREADS + feeder) * 1_000L)) }
            }
            assertTrue(watch.startReturn(TRACK))
            assertEquals("round $round: the path at Return holds every kept point", THREADS * POINTS_EACH, watch.pathPointCount)
        }
    }

    @Test
    fun `eight threads feeding the same stray at once deliver exactly one alert`() {
        repeat(ALERT_ROUNDS) { round ->
            delivered.clear()
            val watch = begunWatch()
            assertTrue(watch.startReturn(TRACK))
            // Off the path from these two, so after 15 s every reading the feeders give can be the one that goes off.
            watch.onFix(point(northDegrees = 0.001, t = 2_000L), FixProvider.GPS)
            watch.onFix(point(northDegrees = 0.002, t = 3_000L), FixProvider.GPS)
            runTogether { feeder ->
                repeat(FIXES_EACH) { i ->
                    val n = i * THREADS + feeder
                    watch.onFix(point(northDegrees = 0.003 + n * 0.001, t = 17_000L + n * 1_000L), FixProvider.GPS)
                }
            }
            assertEquals("round $round: deliveries", 1, delivered.size)
        }
    }

    private companion object {
        const val TRACK = "track-1"
        const val THREADS = 8
        const val KEPT_ROUNDS = 20
        const val POINTS_EACH = 2_000
        const val ALERT_ROUNDS = 200
        const val FIXES_EACH = 20
    }
}
