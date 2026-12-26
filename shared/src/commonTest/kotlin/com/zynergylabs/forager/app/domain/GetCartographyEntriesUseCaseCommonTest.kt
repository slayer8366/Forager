package com.zynergylabs.forager.app.domain

import com.zynergylabs.forager.app.domain.model.CartographyEntry
import com.zynergylabs.forager.app.domain.time.LocalDate
import com.zynergylabs.forager.app.domain.time.localDateOf
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlinx.coroutines.test.runTest

/**
 * The Entries feed's order, for both phones (dispatch 2026-12-26-02, piece C): newest day first, the modification time only
 * as the tie-break, and two entries tied on both kept in the repository's order. The same cases run in `:app` as
 * `GetCartographyEntriesUseCaseTest`, which CI runs; this class runs with `:shared:jvmTest` and the iOS targets' tests.
 */
class GetCartographyEntriesUseCaseCommonTest {

    private fun entry(id: String, date: LocalDate, updatedAt: Long) =
        CartographyEntry.draft(id = id, date = date, updatedAtEpochMillis = updatedAt).copy(isDraft = false)

    private suspend fun order(vararg entries: CartographyEntry): List<String> =
        GetCartographyEntriesUseCase(EntriesRecordingRepository(entries.toList()))().getOrThrow().map { it.id }

    @Test
    fun entriesAreOrderedByDayNewestDayFirstRegardlessOfWhenEachWasLastTouched() = runTest {
        val olderDayEditedLater = entry("older", localDateOf(2026, 8, 1), updatedAt = 9_000L)
        val newerDayEditedEarlier = entry("newer", localDateOf(2026, 8, 20), updatedAt = 1_000L)

        assertEquals(listOf("newer", "older"), order(olderDayEditedLater, newerDayEditedEarlier))
    }

    @Test
    fun twoEntriesOnTheSameDayFallBackToTheMostRecentlyModifiedFirst() = runTest {
        val day = localDateOf(2026, 8, 10)

        assertEquals(listOf("last", "first"), order(entry("first", day, updatedAt = 1_000L), entry("last", day, updatedAt = 2_000L)))
    }

    @Test
    fun aSameDayTieBreakNeverLiftsAnEntryAboveANewerDay() = runTest {
        val sameDayA = entry("a", localDateOf(2026, 8, 10), updatedAt = 5_000L)
        val sameDayB = entry("b", localDateOf(2026, 8, 10), updatedAt = 8_000L)
        val newerDay = entry("c", localDateOf(2026, 8, 11), updatedAt = 100L)

        assertEquals(listOf("c", "b", "a"), order(sameDayA, sameDayB, newerDay))
    }

    @Test
    fun twoEntriesTiedOnDayAndModificationTimeKeepTheRepositorysOrderEitherWayRound() = runTest {
        val day = localDateOf(2026, 8, 10)
        val x = entry("x", day, updatedAt = 3_000L)
        val y = entry("y", day, updatedAt = 3_000L)

        assertEquals(listOf("x", "y"), order(x, y), "x then y from the repository stays x then y")
        assertEquals(listOf("y", "x"), order(y, x), "y then x from the repository stays y then x")
    }

    @Test
    fun daysAcrossAMonthAndAYearBoundaryAreInCalendarOrder() = runTest {
        // The order is by toEpochDay() in common code (the common LocalDate is not Comparable): a check that a day's
        // number, not its text or its day of the month, decides it.
        val ordered = order(
            entry("jan-2", localDateOf(2027, 1, 2), 1L),
            entry("dec-31", localDateOf(2026, 12, 31), 1L),
            entry("feb-1", localDateOf(2027, 2, 1), 1L),
            entry("jan-30", localDateOf(2027, 1, 30), 1L),
        )

        assertEquals(listOf("feb-1", "jan-30", "jan-2", "dec-31"), ordered)
    }
}
