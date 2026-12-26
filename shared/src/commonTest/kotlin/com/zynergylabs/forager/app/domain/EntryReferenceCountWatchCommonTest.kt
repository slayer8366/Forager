package com.zynergylabs.forager.app.domain

import com.zynergylabs.forager.app.map.IOException
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.FlowCollector
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest

/**
 * The "Used in" counts' watch for both phones (dispatch 2026-12-26-02, piece C): a failed read is logged and retried after
 * 1, 2, 4, 8, 16 then 30 s; a good read resets the wait; cancelling ends it. The four cases of `:app`'s
 * `EntryReferenceCountWatchTest` (Amendment 2 of dispatch 2026-10-28-08, RECORD -1784), with the shared [IOException].
 * Every case goes through [watching], which cancels the watch in a `finally` and moves time only by a bounded amount, so
 * a retry loop can never spin `runTest`'s closing idle-advance (CLAUDE.md, the poll-loop stall).
 */
@OptIn(ExperimentalCoroutinesApi::class)
class EntryReferenceCountWatchCommonTest {

    private val written = mutableListOf<Map<String, Int>>()
    private val logged = mutableListOf<String>()
    private val startedAt = mutableListOf<Long>()
    private val log = ErrorLog { tag, message, error -> logged += "$tag: $message (${error.message})" }

    private suspend fun TestScope.watching(counts: Flow<Map<String, Int>>, body: suspend (Job) -> Unit) {
        val job = watchEntryReferenceCounts(this, counts, log, "waypoint") { written += it }
        try {
            body(job)
        } finally {
            job.cancel()
        }
    }

    private fun TestScope.source(attempt: suspend FlowCollector<Map<String, Int>>.(n: Int) -> Unit): Flow<Map<String, Int>> {
        var n = 0
        return flow {
            n++
            startedAt += testScheduler.currentTime
            attempt(n)
        }
    }

    @Test
    fun aFailedReadIsLoggedAndTriedAgainAndTheCountsItThenReadsReachTheScreen() = runTest {
        val counts = source { n ->
            when (n) {
                1 -> {
                    emit(mapOf("wp-1" to 1))
                    throw IOException("disk read failed")
                }
                2 -> throw IOException("database locked")
                else -> {
                    emit(mapOf("wp-1" to 2))
                    awaitCancellation()
                }
            }
        }

        watching(counts) {
            advanceTimeBy(60_000)
            runCurrent()

            assertEquals(listOf(mapOf("wp-1" to 1), mapOf("wp-1" to 2)), written)
            assertEquals(listOf(0L, 1_000L, 3_000L), startedAt, "tried at once, then 1 s after the first failure, then 2 s after the second")
            assertEquals(
                listOf(
                    "EntryReferenceCounts: Couldn't count journal entries keeping each waypoint; trying again in 1s. (disk read failed)",
                    "EntryReferenceCounts: Couldn't count journal entries keeping each waypoint; trying again in 2s. (database locked)",
                ),
                logged,
            )
        }
    }

    @Test
    fun aReadThatKeepsFailingWaitsTwiceAsLongEachTimeNeverMoreThan30sAndLogsEveryFailure() = runTest {
        val counts = source { throw IOException("disk read failed") }

        watching(counts) {
            advanceTimeBy(100_000)
            runCurrent()

            assertEquals(listOf(0L, 1_000L, 3_000L, 7_000L, 15_000L, 31_000L, 61_000L, 91_000L), startedAt)
            assertEquals(8, logged.size, "every failure is logged")
            assertEquals(
                "EntryReferenceCounts: Couldn't count journal entries keeping each waypoint; trying again in 30s. (disk read failed)",
                logged.last(),
            )
            assertTrue(written.isEmpty(), "a source that never reads leaves nothing written")
        }
    }

    @Test
    fun aReadThatSucceedsBetweenFailuresStartsItsWaitsAgainFrom1s() = runTest {
        val counts = source { n ->
            emit(mapOf("wp-1" to n))
            if (n < 3) throw IOException("disk read failed") else awaitCancellation()
        }

        watching(counts) {
            advanceTimeBy(60_000)
            runCurrent()

            assertEquals(listOf(mapOf("wp-1" to 1), mapOf("wp-1" to 2), mapOf("wp-1" to 3)), written)
            assertEquals(listOf(0L, 1_000L, 2_000L), startedAt, "a good read in between means the next failure waits 1 s again")
        }
    }

    @Test
    fun cancellingTheWatchEndsItsRetries() = runTest {
        val counts = source { throw IOException("disk read failed") }

        watching(counts) { job ->
            advanceTimeBy(5_000)
            runCurrent()
            assertEquals(3, startedAt.size, "positive control: before the cancel it was retrying (tries at 0, 1 and 3 s)")

            job.cancel()
            advanceTimeBy(600_000)
            runCurrent()

            assertTrue(job.isCompleted, "the watch is over")
            assertEquals(3, startedAt.size, "no try after the cancel")
            assertEquals(3, logged.size, "and nothing more logged")
        }
    }
}
