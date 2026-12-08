package com.zynergylabs.forager.app.domain

import com.zynergylabs.forager.app.domain.model.Track
import com.zynergylabs.forager.app.domain.model.TrackPoint
import com.zynergylabs.forager.app.domain.model.TrackPointRecord
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertSame
import kotlin.test.assertTrue
import kotlinx.coroutines.test.runTest

/**
 * The rename rule both phones apply (dispatch 2026-12-06-02; the owner: "Rename on both", Forager-iOS RECORD -338; "All
 * tracks", RECORD -2309): the name is trimmed, an empty or blank one is saved as no name, a long one is kept whole, and a
 * failed write is returned. In common code so the iPhone's copy is this one (independent review S1). The same cases run in
 * :app's suite as `RenameTrackUseCaseTest`, which CI runs; this class runs with `:shared:jvmTest` and the iOS targets' tests.
 */
class RenameTrackUseCaseCommonTest {

    private class RecordingRenames(private val failWith: Throwable? = null) : TrackRepository {
        val renames = mutableListOf<Pair<String, String?>>()
        override suspend fun rename(trackId: String, name: String?): Result<Unit> {
            renames += trackId to name
            return failWith?.let { Result.failure(it) } ?: Result.success(Unit)
        }
        override suspend fun getAll(): Result<List<Track>> = Result.success(emptyList())
        override suspend fun getById(id: String): Result<Track?> = Result.success(null)
        override suspend fun getFullRecord(id: String): Result<List<TrackPointRecord>> = Result.success(emptyList())
        override suspend fun getForDay(dayStartInclusiveEpochMillis: Long, dayEndExclusiveEpochMillis: Long): Result<List<Track>> = Result.success(emptyList())
        override suspend fun create(track: Track): Result<Unit> = Result.success(Unit)
        override suspend fun appendPoints(trackId: String, points: List<TrackPoint>): Result<Unit> = Result.success(Unit)
        override suspend fun end(trackId: String, endedAtEpochMillis: Long): Result<Unit> = Result.success(Unit)
        override suspend fun setOriginWaypoint(trackId: String, waypointId: String): Result<Unit> = Result.success(Unit)
        override suspend fun delete(id: String): Result<Unit> = Result.success(Unit)
    }

    @Test
    fun aNameIsSavedTrimmed() = runTest {
        val repository = RecordingRenames()
        RenameTrackUseCase(repository)("t1", "  Creek walk  ").getOrThrow()
        assertEquals(listOf<Pair<String, String?>>("t1" to "Creek walk"), repository.renames)
    }

    @Test
    fun anEmptyOrBlankNameIsSavedAsNoName() = runTest {
        val repository = RecordingRenames()
        RenameTrackUseCase(repository)("t1", "").getOrThrow()
        RenameTrackUseCase(repository)("t2", " \t ").getOrThrow()
        RenameTrackUseCase(repository)("t3", null).getOrThrow()
        assertEquals(listOf<Pair<String, String?>>("t1" to null, "t2" to null, "t3" to null), repository.renames)
    }

    @Test
    fun aLongNameIsSavedWhole() = runTest {
        val repository = RecordingRenames()
        val long = "A".repeat(500)
        RenameTrackUseCase(repository)("t1", long).getOrThrow()
        assertEquals(listOf<Pair<String, String?>>("t1" to long), repository.renames)
    }

    @Test
    fun aFailedWriteIsReturnedAsAFailure() = runTest {
        val boom = IllegalStateException("disk full")
        val result = RenameTrackUseCase(RecordingRenames(failWith = boom))("t1", "Creek walk")
        assertTrue(result.isFailure)
        assertSame(boom, result.exceptionOrNull())
    }

    @Test
    fun aRepositoryNotGivenRenameSaysUnsupported() = runTest {
        val bare = object : TrackRepository by RecordingRenames() {
            override suspend fun rename(trackId: String, name: String?): Result<Unit> = super<TrackRepository>.rename(trackId, name)
        }
        assertIs<UnsupportedOperationException>(bare.rename("t1", "x").exceptionOrNull())
    }
}
