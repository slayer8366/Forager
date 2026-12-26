package com.zynergylabs.forager.app.domain

import com.zynergylabs.forager.app.domain.model.GalleryPhoto
import com.zynergylabs.forager.app.domain.model.LogPhoto
import com.zynergylabs.forager.app.domain.model.MushroomLogEntry
import java.time.LocalDate
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test

/**
 * The Finds list's order (`GetMushroomLogEntriesUseCase`), pinned before its sort moves to `toEpochDay()` (dispatch
 * 2026-12-26-02, piece B): committed finds only, days newest first, and finds of the same day in the order the repository
 * gave them (the sort is stable). Written against today's code, where it passes.
 */
class GetMushroomLogEntriesTieOrderTest {

    private fun find(id: String, day: LocalDate, isDraft: Boolean = false) =
        MushroomLogEntry.draft(id = id, location = null, date = day).copy(isDraft = isDraft)

    private val day1 = LocalDate.of(2026, 9, 28)
    private val day2 = LocalDate.of(2026, 9, 29)
    private val day3 = LocalDate.of(2026, 9, 30)

    @Test
    fun daysAreNewestFirstAndSameDayFindsKeepTheRepositorysOrder() = runTest {
        val stored = listOf(
            find("b2", day2), find("a1", day1), find("c3-first", day3), find("b2-second", day2),
            find("draft", day3, isDraft = true), find("c3-second", day3), find("a1-second", day1), find("c3-third", day3),
        )
        val ids = GetMushroomLogEntriesUseCase(FindsListRepository(stored))().getOrThrow().map { it.id }
        assertEquals(listOf("c3-first", "c3-second", "c3-third", "b2", "b2-second", "a1", "a1-second"), ids)
    }

    @Test
    fun theSameFindsInTheOppositeStoredOrderKeepThatOrderWithinEachDay() = runTest {
        val stored = listOf(find("x", day3), find("y", day3), find("z", day3)).reversed()
        val ids = GetMushroomLogEntriesUseCase(FindsListRepository(stored))().getOrThrow().map { it.id }
        assertEquals(listOf("z", "y", "x"), ids)
    }

    /** Answers `getAll` with [stored], in that order; nothing else is called by the use case. */
    private class FindsListRepository(private val stored: List<MushroomLogEntry>) : MushroomLogRepository {
        override suspend fun getAll(): Result<List<MushroomLogEntry>> = Result.success(stored)
        override suspend fun getForDay(foundOnKey: String): Result<List<MushroomLogEntry>> = error("not used")
        override suspend fun getAllPhotos(): Result<List<GalleryPhoto>> = error("not used")
        override suspend fun save(entry: MushroomLogEntry): Result<Unit> = error("not used")
        override suspend fun commitDraft(draftId: String, committed: MushroomLogEntry): Result<Unit> = error("not used")
        override suspend fun delete(id: String): Result<Unit> = error("not used")
        override suspend fun addPhotoToGallery(photo: LogPhoto): Result<Unit> = error("not used")
        override suspend fun updatePhotoLocation(photoId: String, latitude: Double, longitude: Double): Result<Unit> = error("not used")
        override suspend fun attachPhotoToEntry(entryId: String, photoId: String): Result<Unit> = error("not used")
        override suspend fun detachPhotoFromEntry(entryId: String, photoId: String): Result<Unit> = error("not used")
        override suspend fun deletePhotoFromGallery(photoId: String): Result<Unit> = error("not used")
    }
}
