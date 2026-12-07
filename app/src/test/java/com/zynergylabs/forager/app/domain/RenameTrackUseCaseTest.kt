package com.zynergylabs.forager.app.domain

import com.zynergylabs.forager.app.domain.model.Track
import com.zynergylabs.forager.app.domain.model.TrackPoint
import com.zynergylabs.forager.app.domain.model.TrackPointRecord
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Dispatch 2026-12-06-02 (the owner: **"Rename on both"**, Forager-iOS RECORD -338; **"All tracks"**, RECORD -2309): the name
 * is trimmed, and a blank one is saved as no name, so the track reads its start time again. A failure is returned, never
 * swallowed.
 */
class RenameTrackUseCaseTest {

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
    fun `a name is saved trimmed`() = runTest {
        val repository = RecordingRenames()
        RenameTrackUseCase(repository)("t1", "  Creek walk  ").getOrThrow()
        assertEquals(listOf("t1" to "Creek walk"), repository.renames)
    }

    @Test
    fun `an empty or blank name is saved as no name`() = runTest {
        val repository = RecordingRenames()
        RenameTrackUseCase(repository)("t1", "").getOrThrow()
        RenameTrackUseCase(repository)("t2", "   ").getOrThrow()
        RenameTrackUseCase(repository)("t3", null).getOrThrow()
        assertEquals(listOf("t1" to null, "t2" to null, "t3" to null), repository.renames)
    }

    @Test
    fun `a long name is saved whole`() = runTest {
        val repository = RecordingRenames()
        val long = "A".repeat(500)
        RenameTrackUseCase(repository)("t1", long).getOrThrow()
        assertEquals(listOf("t1" to long), repository.renames)
    }

    @Test
    fun `a failed write is returned as a failure`() = runTest {
        val boom = IllegalStateException("disk full")
        val result = RenameTrackUseCase(RecordingRenames(failWith = boom))("t1", "Creek walk")
        assertTrue(result.isFailure)
        assertEquals(boom, result.exceptionOrNull())
    }

    @Test
    fun `a repository that has not been given rename says unsupported, not success`() = runTest {
        val bare = object : TrackRepository by RecordingRenames() {
            override suspend fun rename(trackId: String, name: String?): Result<Unit> = super<TrackRepository>.rename(trackId, name)
        }
        val result = bare.rename("t1", "x")
        assertTrue(result.exceptionOrNull() is UnsupportedOperationException)
    }
}
