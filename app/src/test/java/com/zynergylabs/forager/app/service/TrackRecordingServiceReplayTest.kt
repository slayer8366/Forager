package com.zynergylabs.forager.app.service

import android.Manifest
import android.app.Application
import android.content.Intent
import android.os.Looper
import android.os.SystemClock
import androidx.test.core.app.ApplicationProvider
import com.zynergylabs.forager.app.AppContainer
import com.zynergylabs.forager.app.ForagerApplication
import com.zynergylabs.forager.app.domain.FixProvider
import com.zynergylabs.forager.app.domain.PressureReading
import com.zynergylabs.forager.app.domain.model.TrackPoint
import com.zynergylabs.forager.app.domain.model.TrackRecordingMode
import kotlinx.coroutines.ExperimentalCoroutinesApi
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
import java.io.File
import java.time.Duration

/**
 * [RecordingReplayWalk] through the real [TrackRecordingService], in virtual time, with its results compared with the
 * committed ones (the design report, section 3, item 3; RECORD -2287). The committed file was made by the service at
 * `pre-main` 2664a2dcb, before its loop moved into `RecordingSession`; this test, unchanged, runs against both. Each
 * run writes what it computed to `app/build/recording-replay/recording-replay.tsv`.
 *
 * The rows, with no position in them: for each fix, its index, when it came (virtual milliseconds since the start),
 * its provider and accuracy, the barometer reading's age, and every watch call it made, in order; for each write, when,
 * which track, and each point by fix index with its pressure; at the end, each stored point by fix index with its
 * pressure. The service's own seams ([RecordingServiceSeams]) hand it the walk's fixes and barometer and time; its
 * watches are [ReplayWatches], which record their calls and give the walk's answers, and nothing else.
 */
@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class TrackRecordingServiceReplayTest {

    private lateinit var context: Application
    private lateinit var container: AppContainer

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        container = (context as ForagerApplication).container
        shadowOf(context).grantPermissions(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION)
    }

    @Test
    fun `the committed replay results are exactly what the service computes`() {
        val computed = replay()
        val out = File("build/recording-replay/recording-replay.tsv").apply { parentFile?.mkdirs() }
        out.writeText(computed)
        val committed = javaClass.getResourceAsStream("/fixtures/recording-replay/recording-replay.tsv")!!.bufferedReader().readText()
        if (computed != committed) {
            val a = committed.lines()
            val b = computed.lines()
            val first = (0 until maxOf(a.size, b.size)).first { a.getOrNull(it) != b.getOrNull(it) }
            throw AssertionError("line ${first + 1} differs: committed '${a.getOrNull(first)}', computed '${b.getOrNull(first)}' (computed file: ${out.absolutePath})")
        }
    }

    @Test
    fun `the committed results hold no position of the walk`() {
        val committed = javaClass.getResourceAsStream("/fixtures/recording-replay/recording-replay.tsv")!!.bufferedReader().readText()
        val cells = committed.lines().filter { !it.startsWith("#") }.flatMap { it.split('\t', ' ', ':', ',') }.toSet()
        val positions = RecordingReplayWalk.steps.flatMap { listOf(it.fix.lat.toString(), it.fix.lng.toString()) }.toSet()
        assertEquals("coordinates found in the committed results", emptySet<String>(), cells intersect positions)
    }

    @Test
    fun `the walk reaches a batch of twenty, a timer write, every kind of dropped fix, both pressures, the asks and a throw`() {
        val committed = javaClass.getResourceAsStream("/fixtures/recording-replay/recording-replay.tsv")!!.bufferedReader().readText().lines()
        val writes = committed.filter { it.startsWith("write\t") }.map { it.split('\t') }
        val fixes = committed.filter { it.startsWith("fix\t") }.map { it.split('\t') }
        assertTrue("a write of twenty", writes.any { it[3].split(' ').size == 20 })
        assertTrue("a write of fewer, by the timer", writes.any { it[3].split(' ').size in 1..19 && it[1].toLong() % 30_000L == 0L })
        assertTrue("a fix dropped for its accuracy", fixes.any { it[4] == "45.0" && !it[6].contains("returnOnKeptPoint") })
        assertTrue("a fix dropped while standing still", fixes.any { it[1].toInt() in RecordingReplayWalk.STILL && !it[6].contains("returnOnKeptPoint") })
        assertTrue("a network fix", fixes.any { it[3] == "NETWORK" })
        val stored = committed.filter { it.startsWith("stored\t") }.map { it.split('\t') }
        assertTrue("a stored point with a pressure and one without", stored.any { it[2] != "-" } && stored.any { it[2] == "-" })
        assertTrue("a return watch that threw", fixes.any { it[6].contains("returnOnFix!") })
        assertTrue("an evaluation asked for", fixes.any { it[6].contains("sundownOnFix=true") } && fixes.any { it[6].contains("backByOnFix=true") })
    }

    private fun replay(): String {
        val steps = RecordingReplayWalk.steps
        val byTime = steps.associateBy { it.fix.timestampEpochMillis }
        val trackId = runBlocking { container.startTrackUseCase(null) }.getOrThrow().id
        val seams = RecordingServiceSeams(container)
        val watches = ReplayWatches(container, byTime)
        val controller = Robolectric.buildService(TrackRecordingService::class.java, startIntent(trackId))
        val rows = StringBuilder()
        rows.append("# The recording loop's replayed walk: RecordingReplayWalk through TrackRecordingService. No positions.\n")
        rows.append("# seed ${RecordingReplayWalk.SEED}\n# fixes ${steps.size}\n# mode HIGH_ACCURACY\n")
        rows.append("# fix: index, ms since start, provider, accuracy, pressure age ms, calls (! threw, =answer)\n")
        rows.append("# write: ms since start, track, fix index:pressure for each point\n# stored: fix index, pressure\n")
        try {
            controller.create()
            controller.get().watchesFor = { watches }
            seams.install(controller.get())
            controller.startCommand(0, 1)
            seams.pumpUntil("collecting") { seams.channelCount() == 1 }
            var lastReading: PressureReading? = null
            var writesSeen = 0
            for (step in steps) {
                seams.scheduler.advanceTimeBy(step.deliverAfterMillis)
                shadowOf(Looper.getMainLooper()).idleFor(Duration.ofMillis(step.deliverAfterMillis))
                writesSeen = appendWrites(rows, seams, trackId, byTime, writesSeen)
                step.pressureAgeMillis?.let { age ->
                    lastReading = PressureReading(step.pressureHpa, SystemClock.elapsedRealtimeNanos() - age * 1_000_000L)
                    check(seams.pressure.tryEmit(lastReading))
                    seams.scheduler.runCurrent()
                }
                watches.calls.clear()
                seams.send(step.fix)
                seams.scheduler.runCurrent()
                val age = lastReading?.let { (SystemClock.elapsedRealtimeNanos() - it.elapsedRealtimeNanos) / 1_000_000L }?.toString() ?: "-"
                rows.append("fix\t${step.index}\t${seams.scheduler.currentTime}\t${step.fix.provider}\t${step.fix.accuracyMeters ?: "-"}\t$age\t${watches.calls.joinToString(" ")}\n")
                writesSeen = appendWrites(rows, seams, trackId, byTime, writesSeen)
            }
            command(controller, Intent(context, TrackRecordingService::class.java).setAction(TrackRecordingService.ACTION_STOP), 2)
            seams.pumpUntil("ended") { runBlocking { container.trackRepository.getById(trackId) }.getOrThrow()?.endedAtEpochMillis != null }
            appendWrites(rows, seams, trackId, byTime, writesSeen)
            val written = synchronized(seams.writes) { seams.writes.sumOf { it.second.size } }
            seams.pumpUntil("all written") { stored(trackId).size == written }
            stored(trackId).forEach { point ->
                rows.append("stored\t${byTime.getValue(point.timestampEpochMillis).index}\t${point.pressureHpa ?: "-"}\n")
            }
        } finally {
            controller.destroy()
            shadowOf(Looper.getMainLooper()).idle()
        }
        return rows.toString()
    }

    private fun appendWrites(rows: StringBuilder, seams: RecordingServiceSeams, trackId: String, byTime: Map<Long, RecordingReplayWalk.Step>, seen: Int): Int {
        val (writes, times) = synchronized(seams.writes) { seams.writes.toList() to seams.writeTimes.toList() }
        for (i in seen until writes.size) {
            val (track, points) = writes[i]
            val which = if (track == trackId) "this" else "OTHER"
            rows.append("write\t${times[i]}\t$which\t${points.joinToString(" ") { "${byTime.getValue(it.timestampEpochMillis).index}:${it.pressureHpa ?: "-"}" }}\n")
        }
        return writes.size
    }

    private fun stored(trackId: String): List<TrackPoint> =
        runBlocking { container.trackRepository.getFullRecord(trackId) }.getOrThrow().map { it.point }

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

    /** The walk's watches: each call recorded, the walk's answers given, the return watch's throw planted; no real watch fed. */
    private class ReplayWatches(container: AppContainer, private val byTime: Map<Long, RecordingReplayWalk.Step>) : RecordingWatches(container) {
        val calls = mutableListOf<String>()
        private fun step(point: TrackPoint) = byTime.getValue(point.timestampEpochMillis)

        override fun returnOnFix(point: TrackPoint, provider: FixProvider) {
            if (step(point).returnThrows) {
                calls += "returnOnFix!"
                throw IllegalStateException("planted by the replay walk")
            }
            calls += "returnOnFix"
        }
        override fun sundownOnFix(point: TrackPoint, provider: FixProvider): Boolean =
            step(point).sundownAsks.also { calls += "sundownOnFix=$it" }
        override fun backByOnFix(point: TrackPoint, provider: FixProvider): Boolean =
            step(point).backByAsks.also { calls += "backByOnFix=$it" }
        override fun wayHomeOnFix(point: TrackPoint, provider: FixProvider) { calls += "wayHomeOnFix" }
        override fun returnOnKeptPoint(point: TrackPoint) { calls += "returnOnKeptPoint" }
        override fun wayHomeOnKeptPoint(trackId: String, point: TrackPoint) { calls += "wayHomeOnKeptPoint" }
        override fun recordingLineOnKeptPoint(trackId: String, point: TrackPoint) { calls += "recordingLineOnKeptPoint" }
    }
}
