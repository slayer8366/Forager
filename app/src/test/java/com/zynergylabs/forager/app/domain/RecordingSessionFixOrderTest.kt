package com.zynergylabs.forager.app.domain

import com.zynergylabs.forager.app.domain.RecordingSessionRig.Companion.keptFix
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * The order of [RecordingSession]'s calls for each fix, which is behaviour (the design report, section 4): every raw
 * fix to the return, sundown, back-by and way-home watches before the sampler decides anything; a kept point to the
 * return watch, the way home and the recording line before it is buffered. And the guard, the evaluations asked for,
 * and the permission's end.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class RecordingSessionFixOrderTest {

    private val raw = listOf("returnOnFix", "sundownOnFix", "backByOnFix", "wayHomeOnFix")
    private val kept = listOf("returnOnKeptPoint", "wayHomeOnKeptPoint", "recordingLineOnKeptPoint")

    @Test
    fun `a kept fix goes to the four watches, then its point to the three, and a dropped fix to the four only`() = runTest {
        val rig = RecordingSessionRig().also { it.launch(backgroundScope) }
        settle()
        rig.send(keptFix(1))
        rig.send(keptFix(2, accuracy = 45f)) // over HIGH_ACCURACY's 30 m: the sampler drops it
        rig.send(keptFix(3))
        settle()
        assertEquals(raw + kept + raw + raw + kept, rig.calls)
    }

    @Test
    fun `an evaluation is launched only when a watch asks for one`() = runTest {
        val asked = keptFix(2).timestampEpochMillis
        val rig = RecordingSessionRig(
            sundownAsks = { it.timestampEpochMillis == asked },
            backByAsks = { it.timestampEpochMillis >= asked },
        ).also { it.launch(backgroundScope) }
        settle()
        (1..3).forEach { rig.send(keptFix(it)) }
        settle()
        assertEquals("sundown, asked on the second fix only", 1, rig.sundownEvaluations)
        assertEquals("back by, asked on the second and third", 2, rig.backByEvaluations)
    }

    @Test
    fun `a watch that throws loses its own call only, and every point is still written`() = runTest {
        val rig = RecordingSessionRig(throwing = setOf("returnOnFix", "wayHomeOnKeptPoint")).also { it.launch(backgroundScope) }
        settle()
        (1..3).forEach { rig.send(keptFix(it)) }
        settle()
        advanceTimeBy(30_000L); settle()
        assertEquals("every call still made, in order", List(3) { raw + kept }.flatten(), rig.calls)
        assertEquals(3, rig.writes.single().size)
        assertEquals(6, rig.warnings.size)
        assertEquals(
            "The return watch failed on the fix at ${keptFix(1).timestampEpochMillis}; the point is still recorded and the next fix tries again.",
            rig.warnings.first(),
        )
    }

    @Test
    fun `the permission's end goes to the holder, and keeps no point`() = runTest {
        val rig = RecordingSessionRig().also { it.launch(backgroundScope) }
        settle()
        rig.send(keptFix(1))
        rig.send(LocationFix.PermissionDenied)
        settle()
        advanceTimeBy(30_000L); settle()
        assertEquals(1, rig.permissionDenied)
        assertEquals("the fix before it is kept and written; the end adds nothing", listOf(1), rig.writes.map { it.size })
        assertEquals(raw + kept, rig.calls)
    }

    @Test
    fun `a cancellation thrown by a watch is not swallowed by the guard, the collector ends, and nothing is logged`() = runTest {
        val rig = RecordingSessionRig(cancelling = setOf("returnOnFix"))
        val fixes = rig.session.launchFixes(backgroundScope)
        rig.session.launchFlushTimer(backgroundScope)
        settle()
        rig.send(keptFix(1))
        rig.send(keptFix(2))
        settle()
        advanceTimeBy(30_000L); settle()
        assertTrue("the fix collector ends cancelled", fixes.isCancelled)
        assertEquals("no call after the cancelled one, on this fix or the next", listOf("returnOnFix"), rig.calls)
        assertEquals("a cancellation is not a watch failure", emptyList<String>(), rig.warnings)
        assertEquals("no point is kept", emptyList<List<Any>>(), rig.writes)
    }

    @Test
    fun `a kept point reaches the three watches before it is in the buffer`() = runTest {
        // Inside each of the three kept-point calls, flush the session (the stop's own flush, so it touches only the
        // buffer): if the point were already buffered, this would write it.
        lateinit var rig: RecordingSessionRig
        val writtenDuring = mutableMapOf<String, Int>()
        rig = RecordingSessionRig(duringCall = { name ->
            if (name in kept) {
                runBlocking { rig.session.flush() }
                writtenDuring[name] = rig.writes.flatten().size
            }
        }).also { it.launch(backgroundScope) }
        settle()
        rig.send(keptFix(1))
        settle()
        assertEquals("nothing buffered yet during any of the three", kept.associateWith { 0 }, writtenDuring)
        advanceTimeBy(30_000L); settle()
        assertEquals("then buffered, and written by the timer", listOf(listOf(keptFix(1).timestampEpochMillis)), rig.writes.map { b -> b.map { it.timestampEpochMillis } })
    }
}
