package com.zynergylabs.forager.app.service

import android.os.Looper
import com.zynergylabs.forager.app.AppContainer
import com.zynergylabs.forager.app.domain.LocationFix
import com.zynergylabs.forager.app.domain.LocationTracker
import com.zynergylabs.forager.app.domain.PressureProvider
import com.zynergylabs.forager.app.domain.PressureReading
import com.zynergylabs.forager.app.domain.RecordTrackPointsUseCase
import com.zynergylabs.forager.app.domain.TrackRepository
import com.zynergylabs.forager.app.domain.model.TrackPoint
import kotlinx.coroutines.CancellableContinuation
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Delay
import kotlinx.coroutines.DisposableHandle
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.InternalCoroutinesApi
import kotlinx.coroutines.Runnable
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestCoroutineScheduler
import org.robolectric.Shadows.shadowOf
import kotlin.coroutines.CoroutineContext

/**
 * Seams into the real [TrackRecordingService] that exist in the same form before and after the recording loop moved
 * into `RecordingSession` (RECORD -2287), so one test runs against both: the service's private `scope`, and the
 * container's `locationTracker`, `pressureProvider` and `recordTrackPointsUseCase`, each replaced by reflection before
 * the start command. The service then runs every coroutine of a recording on [dispatcher], in virtual time on
 * [scheduler], and the test decides when each runs. A write is done before the repository call returns (see
 * [install]). Nothing in production code was added for these tests.
 */
@OptIn(ExperimentalCoroutinesApi::class)
internal class RecordingServiceSeams(private val container: AppContainer) {
    val scheduler = TestCoroutineScheduler()
    val dispatcher = GatedTestDispatcher(scheduler)

    /** One channel per collection of the tracker, newest last: a test sends to the recording now collecting. */
    val fixChannels = mutableListOf<Channel<LocationFix>>()
    val pressure = MutableSharedFlow<PressureReading?>(extraBufferCapacity = 256)

    /** Every write the service asked for, in order: the track and the points, as handed to the repository. */
    val writes = mutableListOf<Pair<String, List<TrackPoint>>>()
    /** The scheduler's virtual time at each write, beside [writes]. */
    val writeTimes = mutableListOf<Long>()

    fun install(service: TrackRecordingService) {
        set(service, "scope", CoroutineScope(SupervisorJob() + dispatcher))
        set(container, "locationTracker", object : LocationTracker {
            override val fixes: Flow<LocationFix> = flow {
                val channel = Channel<LocationFix>(Channel.UNLIMITED)
                synchronized(fixChannels) { fixChannels += channel }
                emitAll(channel)
            }
        })
        set(container, "pressureProvider", object : PressureProvider {
            override val readings: Flow<PressureReading?> = pressure
        })
        val real = container.trackRepository
        set(container, "recordTrackPointsUseCase", RecordTrackPointsUseCase(object : TrackRepository by real {
            override suspend fun appendPoints(trackId: String, points: List<TrackPoint>): Result<Unit> {
                synchronized(writes) {
                    writes += trackId to points
                    writeTimes += scheduler.currentTime
                }
                // Written before returning, so a write takes no virtual time and the loop's next step does not wait
                // on Room's threads: the same on every run, and the same for the code before and after the move.
                return runBlocking { real.appendPoints(trackId, points) }
            }
        }))
    }

    fun channelCount() = synchronized(fixChannels) { fixChannels.size }

    fun send(fix: LocationFix) {
        val channel = synchronized(fixChannels) { fixChannels.last() }
        check(channel.trySend(fix).isSuccess)
    }

    /** Runs what is due, and the main looper, until [done] or 10 s of real time (writes finish on Room's own threads). */
    fun pumpUntil(what: String, timeoutMillis: Long = 10_000L, done: () -> Boolean) {
        val deadline = System.currentTimeMillis() + timeoutMillis
        while (true) {
            scheduler.runCurrent()
            shadowOf(Looper.getMainLooper()).idle()
            if (done()) return
            check(System.currentTimeMillis() < deadline) { "timed out waiting for: $what" }
            Thread.sleep(5L)
        }
    }

    /** Runs what is due for a short while of real time, for work with no observable end (a launch, a cancel). */
    fun pump(realMillis: Long = 60L) {
        val until = System.currentTimeMillis() + realMillis
        while (System.currentTimeMillis() < until) {
            scheduler.runCurrent()
            shadowOf(Looper.getMainLooper()).idle()
            Thread.sleep(5L)
        }
        scheduler.runCurrent()
    }

    private fun set(target: Any, name: String, value: Any) {
        val field = target.javaClass.getDeclaredField(name)
        field.isAccessible = true
        field.set(target, value)
    }
}

/**
 * A test dispatcher that can hold what is dispatched to it while [holding], and hand it on later with [release], in
 * order. Delays go to the test scheduler unchanged, so time stays virtual.
 */
@OptIn(ExperimentalCoroutinesApi::class, InternalCoroutinesApi::class)
internal class GatedTestDispatcher(scheduler: TestCoroutineScheduler) : CoroutineDispatcher(), Delay {
    private val inner = StandardTestDispatcher(scheduler)
    private val held = mutableListOf<Pair<CoroutineContext, Runnable>>()
    private var holding = false

    fun hold() = synchronized(held) { holding = true }

    /** Stops holding, and hands on what was held, in order; returns how many. */
    fun release(): Int {
        val toRun = synchronized(held) {
            holding = false
            held.toList().also { held.clear() }
        }
        toRun.forEach { (context, block) -> inner.dispatch(context, block) }
        return toRun.size
    }

    /** Stops holding new work, and keeps what was held until [release]. */
    fun stopHolding() = synchronized(held) { holding = false }

    override fun dispatch(context: CoroutineContext, block: Runnable) {
        synchronized(held) {
            if (holding) {
                held += context to block
                return
            }
        }
        inner.dispatch(context, block)
    }

    override fun scheduleResumeAfterDelay(timeMillis: Long, continuation: CancellableContinuation<Unit>) =
        (inner as Delay).scheduleResumeAfterDelay(timeMillis, continuation)

    override fun invokeOnTimeout(timeMillis: Long, block: Runnable, context: CoroutineContext): DisposableHandle =
        (inner as Delay).invokeOnTimeout(timeMillis, block, context)
}
