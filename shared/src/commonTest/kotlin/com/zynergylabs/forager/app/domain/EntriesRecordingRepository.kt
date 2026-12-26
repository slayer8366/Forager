package com.zynergylabs.forager.app.domain

import com.zynergylabs.forager.app.domain.model.CartographyEntry

/**
 * In-memory [CartographyEntryRepository] for the Entries use cases' common tests: what was handed to `save`, and what
 * `getAll` and `getAllDrafts` return, in the order the entries were given (a `LinkedHashMap`), so a tie-order test can
 * say which order the repository returned. The common copy of `:app`'s `RecordingCartographyEntryRepository`; named with
 * the "Entries" prefix so it cannot collide with a fake of piece B's (dispatch 2026-12-26-02, the planner's ruling).
 */
internal class EntriesRecordingRepository(
    initial: List<CartographyEntry> = emptyList(),
) : CartographyEntryRepository {
    val saved = mutableListOf<CartographyEntry>()
    private val stored = initial.associateBy { it.id }.toMutableMap()

    override suspend fun getAll(): Result<List<CartographyEntry>> = Result.success(stored.values.filterNot { it.isDraft })

    override suspend fun getAllDrafts(): Result<List<CartographyEntry>> = Result.success(stored.values.filter { it.isDraft })

    override suspend fun getById(id: String): Result<CartographyEntry?> = Result.success(stored[id])

    override suspend fun save(entry: CartographyEntry): Result<Unit> {
        saved += entry
        stored[entry.id] = entry
        return Result.success(Unit)
    }

    override suspend fun delete(id: String): Result<Unit> {
        stored.remove(id)
        return Result.success(Unit)
    }

    override suspend fun countEntriesReferencingTrack(trackId: String): Result<Int> = error("not used by these tests")

    override suspend fun countEntriesReferencingWaypoint(waypointId: String): Result<Int> = error("not used by these tests")

    override suspend fun countEntriesReferencingOfflineRegion(offlineRegionId: Long): Result<Int> = error("not used by these tests")

    override suspend fun countEntriesReferencingPhoto(photoId: String): Result<Int> = error("not used by these tests")

    override suspend fun setShownOnMap(id: String, shown: Boolean): Result<Unit> = error("not used by these tests")
}
