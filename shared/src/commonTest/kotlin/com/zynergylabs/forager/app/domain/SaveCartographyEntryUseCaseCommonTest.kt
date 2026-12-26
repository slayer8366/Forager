package com.zynergylabs.forager.app.domain

import com.zynergylabs.forager.app.domain.model.CartographyEntry
import com.zynergylabs.forager.app.domain.time.localDateOf
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotEquals
import kotlin.test.assertTrue
import kotlinx.coroutines.test.runTest

/**
 * The Entries' writes for both phones (dispatch 2026-12-26-02, piece C): a save stamps the save time and changes nothing
 * else, a commit finishes the same row, and a new entry is a persisted draft with a fresh record id. The first three are
 * `:app`'s `SaveCartographyEntryUseCaseTest`; the rest are new here, for the iPhone.
 */
class SaveCartographyEntryUseCaseCommonTest {

    private val entry = CartographyEntry.draft(id = "entry-1", date = localDateOf(2026, 8, 1), updatedAtEpochMillis = 1_000L)
        .copy(isDraft = false, text = "Edited after commit.")

    @Test
    fun theEntryHandedToTheRepositoryCarriesTheSaveTimeNotTheTimeItCameInWith() = runTest {
        val repository = EntriesRecordingRepository()

        SaveCartographyEntryUseCase(repository, now = { 5_000L })(entry).getOrThrow()

        assertEquals(5_000L, repository.saved.single().updatedAtEpochMillis)
        assertEquals(entry.copy(updatedAtEpochMillis = 5_000L), repository.saved.single(), "nothing but the stamp may change on the way to disk")
    }

    @Test
    fun theReturnedEntryIsTheStampedCopy() = runTest {
        val returned = SaveCartographyEntryUseCase(EntriesRecordingRepository(), now = { 5_000L })(entry).getOrThrow()

        assertEquals(5_000L, returned.updatedAtEpochMillis)
    }

    @Test
    fun aDraftsAutosaveIsStampedTheSameWayAsACommittedEntrysExplicitSave() = runTest {
        val repository = EntriesRecordingRepository()

        SaveCartographyEntryUseCase(repository, now = { 7_000L })(entry.copy(isDraft = true)).getOrThrow()

        assertEquals(7_000L, repository.saved.single().updatedAtEpochMillis)
    }

    @Test
    fun aCommitFinishesTheSameRowStampedWithTheCommitTime() = runTest {
        val repository = EntriesRecordingRepository()
        val draft = entry.copy(isDraft = true)

        val committed = CommitCartographyEntryUseCase(repository, now = { 9_000L })(draft).getOrThrow()

        assertEquals(draft.copy(isDraft = false, updatedAtEpochMillis = 9_000L), committed)
        assertEquals(listOf(committed), repository.saved)
    }

    @Test
    fun aNewEntryIsAnEmptyDraftForItsDaySavedAtOnce() = runTest {
        val repository = EntriesRecordingRepository()
        val day = localDateOf(2026, 8, 3)

        val created = CreateCartographyEntryUseCase(repository, now = { 2_000L }, idGenerator = { "id-1" })(day).getOrThrow()

        assertEquals(CartographyEntry.draft(id = "id-1", date = day, updatedAtEpochMillis = 2_000L), created)
        assertEquals(listOf(created), repository.saved)
    }

    @Test
    fun aNewEntryByDefaultTakesAFreshRecordIdAndThePhonesClock() = runTest {
        val repository = EntriesRecordingRepository()
        val day = localDateOf(2026, 8, 3)

        val first = CreateCartographyEntryUseCase(repository)(day).getOrThrow()
        val second = CreateCartographyEntryUseCase(repository)(day).getOrThrow()

        assertEquals(36, first.id.length, "a record id is UUID text, 36 characters: ${first.id}")
        assertNotEquals(first.id, second.id)
        assertTrue(first.updatedAtEpochMillis > 1_700_000_000_000L, "the default clock is the phone's: ${first.updatedAtEpochMillis}")
    }
}
