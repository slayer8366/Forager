package com.zynergylabs.forager.app.domain

import com.zynergylabs.forager.app.domain.RecordingSessionRig.Companion.keptFix
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.cancelChildren
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * [RecordingSession]'s flush rule in virtual time (the owner, "Virtual-time tests (Recommended)", RECORD -2287): the
 * kept points are written when the buffer holds [RecordingSession.FLUSH_BATCH_SIZE], or every
 * [RecordingSession.FLUSH_INTERVAL_MILLIS] from the start, whichever comes first. Until the session was shared nothing
 * tested the 30 s timer at all (the design report, section 3): the service's tests run in real time, with every point
 * written by the batch of twenty or the Stop.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class RecordingSessionFlushTest {

    @Test
    fun `nineteen kept points wait for the 30 s timer, and are written then, once`() = runTest {
        val rig = RecordingSessionRig().also { it.launch(backgroundScope) }
        settle()
        (1..19).forEach { rig.send(keptFix(it)) }
        settle()
        assertEquals("nothing is written before the timer", 0, rig.writes.size)
        advanceTimeBy(29_999L); settle()
        assertEquals("nor 1 ms before it", 0, rig.writes.size)
        advanceTimeBy(1L); settle()
        assertEquals("the timer writes the nineteen, in order", listOf((1..19).map { keptFix(it).timestampEpochMillis }), rig.writes.map { b -> b.map { it.timestampEpochMillis } })
        advanceTimeBy(30_000L); settle()
        assertEquals("an empty buffer writes nothing", 1, rig.writes.size)
    }

    @Test
    fun `the twentieth kept point writes at once, and the timer is not reset by it`() = runTest {
        val rig = RecordingSessionRig().also { it.launch(backgroundScope) }
        settle()
        advanceTimeBy(10_000L); settle()
        (1..20).forEach { rig.send(keptFix(it)) }
        settle()
        assertEquals("the batch of twenty is written at the twentieth point, at 10 s", listOf(20), rig.writes.map { it.size })
        (21..25).forEach { rig.send(keptFix(it)) }
        settle()
        advanceTimeBy(19_999L); settle()
        assertEquals("the five wait", listOf(20), rig.writes.map { it.size })
        advanceTimeBy(1L); settle()
        assertEquals("the timer writes them at 30 s from the start, not 30 s from the batch", listOf(20, 5), rig.writes.map { it.size })
    }

    @Test
    fun `a stop's flush after the jobs are cancelled writes what is left, and nothing twice`() = runTest {
        val rig = RecordingSessionRig().also { it.launch(backgroundScope) }
        settle()
        (1..7).forEach { rig.send(keptFix(it)) }
        settle()
        backgroundScope.coroutineContext[kotlinx.coroutines.Job]!!.cancelChildren()
        settle()
        rig.session.flush()
        assertEquals("the seven, once", listOf(7), rig.writes.map { it.size })
        rig.session.flush()
        advanceTimeBy(60_000L); settle()
        assertEquals("a second flush and the cancelled timer write nothing", listOf(7), rig.writes.map { it.size })
    }

    @Test
    fun `a failed write is logged with its count, and its points are not written again`() = runTest {
        val rig = RecordingSessionRig(failWrites = true).also { it.launch(backgroundScope) }
        settle()
        (1..3).forEach { rig.send(keptFix(it)) }
        settle()
        advanceTimeBy(30_000L); settle()
        assertEquals(listOf("Couldn't persist 3 point(s) for track '${RecordingSessionRig.TRACK_ID}'."), rig.warnings)
        rig.failWrites = false
        rig.send(keptFix(4))
        settle()
        advanceTimeBy(30_000L); settle()
        assertEquals("only the point kept after the failure", listOf(listOf(keptFix(4).timestampEpochMillis)), rig.writes.map { b -> b.map { it.timestampEpochMillis } })
        assertTrue(rig.infos.isEmpty())
    }

    @Test
    fun `a stop during a batch write in flight cancels that write, and the stop's flush does not write the batch again`() = runTest {
        // Today's behaviour, pinned and not changed (the design report, section 4, "A cancelled write"): the batch is
        // swapped out of the buffer before its write, so a stop that cancels the write loses it, and the stop's own
        // flush finds the buffer empty. With a write that cannot be cancelled once begun, the batch would be stored
        // once instead; this fake's write is cancellable.
        val gate = CompletableDeferred<Unit>()
        val rig = RecordingSessionRig(writeGate = gate)
        val recording = Job(backgroundScope.coroutineContext[Job])
        rig.launch(CoroutineScope(backgroundScope.coroutineContext + recording))
        settle()
        (1..20).forEach { rig.send(keptFix(it)) }
        settle()
        assertEquals("the batch of twenty has begun its write, and waits", listOf(20), rig.writesBegun.map { it.size })
        assertEquals(0, rig.writes.size)
        // The holder's stop: cancel the recording's job, then flush from outside it. The gate opens between the two,
        // so a write the stop's flush began would not wait.
        recording.cancel()
        settle()
        gate.complete(Unit)
        rig.session.flush()
        advanceTimeBy(60_000L); settle()
        assertEquals("no second write begun: the stop's flush found the buffer empty", listOf(20), rig.writesBegun.map { it.size })
        assertEquals("the cancelled batch is not stored", 0, rig.writes.size)
        assertEquals("nor logged as a failed write", emptyList<String>(), rig.warnings)
    }
}
