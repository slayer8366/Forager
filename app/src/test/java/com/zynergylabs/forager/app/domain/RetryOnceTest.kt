package com.zynergylabs.forager.app.domain

import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** [withOneRetry]: the service's end, tried once more at once on a failure (the planner's call, 2026-12-10), never a third time. */
class RetryOnceTest {

    private fun attempts(vararg outcomes: Boolean): Pair<suspend () -> Result<Unit>, () -> Int> {
        var calls = 0
        return Pair(
            { val ok = outcomes.getOrElse(calls) { true }; calls++; if (ok) Result.success(Unit) else Result.failure(IllegalStateException("no $calls")) },
            { calls },
        )
    }

    @Test
    fun `a first success is not retried`() = runTest {
        val (attempt, calls) = attempts(true)
        val firstFailures = mutableListOf<Throwable>()
        assertTrue(withOneRetry(attempt) { firstFailures += it }.isSuccess)
        assertEquals(1, calls())
        assertEquals(0, firstFailures.size)
    }

    @Test
    fun `a first failure is told and tried once more`() = runTest {
        val (attempt, calls) = attempts(false, true)
        val firstFailures = mutableListOf<Throwable>()
        assertTrue(withOneRetry(attempt) { firstFailures += it }.isSuccess)
        assertEquals(2, calls())
        assertEquals(1, firstFailures.size)
    }

    @Test
    fun `two failures return the second, with no third try`() = runTest {
        val (attempt, calls) = attempts(false, false, true)
        val result = withOneRetry(attempt) {}
        assertTrue(result.isFailure)
        assertEquals("no 2", result.exceptionOrNull()!!.message)
        assertEquals(2, calls())
    }
}
