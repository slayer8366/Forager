package com.zynergylabs.forager.app.domain

import com.zynergylabs.forager.app.domain.model.MushroomLogEntry
import com.zynergylabs.forager.app.domain.time.LocalDate
import com.zynergylabs.forager.app.domain.time.localDateOf
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * The Finds list's order on both phones (piece B), the common copy of `:app`'s `GetMushroomLogEntriesTieOrderTest`:
 * committed finds only, days newest first, same-day finds in the order the repository gave them.
 */
class FindsListOrderCommonTest {

    private fun find(id: String, day: LocalDate, isDraft: Boolean = false) =
        MushroomLogEntry.draft(id = id, location = null, date = day).copy(isDraft = isDraft)

    private val day1 = localDateOf(2026, 9, 28)
    private val day2 = localDateOf(2026, 9, 29)
    private val day3 = localDateOf(2026, 9, 30)

    @Test
    fun daysAreNewestFirstAndSameDayFindsKeepTheRepositorysOrder() = runTest {
        val stored = listOf(
            find("b2", day2), find("a1", day1), find("c3-first", day3), find("b2-second", day2),
            find("draft", day3, isDraft = true), find("c3-second", day3), find("a1-second", day1), find("c3-third", day3),
        )
        val ids = GetMushroomLogEntriesUseCase(FindsFakeMushroomLogRepository(stored))().getOrThrow().map { it.id }
        assertEquals(listOf("c3-first", "c3-second", "c3-third", "b2", "b2-second", "a1", "a1-second"), ids)
    }

    @Test
    fun theSameFindsInTheOppositeStoredOrderKeepThatOrderWithinEachDay() = runTest {
        val stored = listOf(find("x", day3), find("y", day3), find("z", day3)).reversed()
        val ids = GetMushroomLogEntriesUseCase(FindsFakeMushroomLogRepository(stored))().getOrThrow().map { it.id }
        assertEquals(listOf("z", "y", "x"), ids)
    }

    @Test
    fun draftsAreTheComplementAndKeepTheirOrder() = runTest {
        val stored = listOf(find("d2", day1, isDraft = true), find("c", day3), find("d1", day3, isDraft = true))
        val ids = GetDraftEntriesUseCase(FindsFakeMushroomLogRepository(stored))().getOrThrow().map { it.id }
        assertEquals(listOf("d2", "d1"), ids)
    }
}
