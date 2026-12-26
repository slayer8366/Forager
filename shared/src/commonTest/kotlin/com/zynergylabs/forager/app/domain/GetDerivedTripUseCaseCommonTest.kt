package com.zynergylabs.forager.app.domain

import com.zynergylabs.forager.app.domain.model.DerivedTrip
import com.zynergylabs.forager.app.domain.model.GalleryPhoto
import com.zynergylabs.forager.app.domain.model.LogPhoto
import com.zynergylabs.forager.app.domain.model.MushroomLogEntry
import com.zynergylabs.forager.app.domain.model.Region
import com.zynergylabs.forager.app.domain.model.Track
import com.zynergylabs.forager.app.domain.model.TrackPoint
import com.zynergylabs.forager.app.domain.model.TrackPointRecord
import com.zynergylabs.forager.app.domain.model.Waypoint
import com.zynergylabs.forager.app.domain.time.localDateOf
import com.zynergylabs.forager.app.domain.time.systemDefaultZone
import com.zynergylabs.forager.app.domain.time.zoneOf
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertSame
import kotlin.test.assertTrue
import kotlinx.coroutines.test.runTest

/**
 * [GetDerivedTripUseCase] for both phones (dispatch 2026-12-26-02, piece D), over recording fakes: the four reads are all
 * asked for the same local day (the finds by its day key, the tracks, waypoints and offline maps by its millisecond
 * range), what they return is passed on whole and in order, and the first read that fails fails the whole day. `:app`'s
 * `GetDerivedTripUseCaseTest` holds the same use case against a real database (CI runs it); the real-database cases for
 * the iPhone are `DayRecordsRoomContract`. The expected milliseconds are `java.time`'s (see `LocalDayRangeCommonTest`).
 */
class GetDerivedTripUseCaseCommonTest {

    private val losAngeles = zoneOf("America/Los_Angeles")

    /** 8 March 2026, the 23-hour spring-forward day there: a range worked out as "start plus 24 hours" would not match. */
    private val day = localDateOf(2026, 3, 8)
    private val dayStart = 1_772_956_800_000L
    private val dayEnd = 1_773_039_600_000L

    private val reads = mutableListOf<String>()

    private val find = MushroomLogEntry.draft(id = "draft-find", location = null, date = day)
    private val committedFind = MushroomLogEntry.draft(id = "find", location = null, date = day).copy(isDraft = false)
    private val track = Track(id = "t1", name = null, startedAtEpochMillis = dayStart, endedAtEpochMillis = dayStart + 1L, points = emptyList())
    private val waypoint = Waypoint(id = "w1", lat = 0.0, lng = 0.0, altitude = null, name = "Trailhead", note = "", createdAtEpochMillis = dayStart)
    private val region = OfflineRegionMetadata(
        id = 42L,
        name = "Ridge",
        region = Region(lat = 0.0, lng = 0.0, radiusKm = 10),
        minZoom = 10.0,
        maxZoom = 15.0,
        createdAtEpochMillis = dayStart,
        isEntryCapture = false,
    )

    private fun useCase(
        finds: Result<List<MushroomLogEntry>> = Result.success(listOf(find, committedFind)),
        tracks: Result<List<Track>> = Result.success(listOf(track)),
        waypoints: Result<List<Waypoint>> = Result.success(listOf(waypoint)),
        regions: Result<List<OfflineRegionMetadata>> = Result.success(listOf(region)),
    ) = GetDerivedTripUseCase(
        mushroomLogRepository = DayFakeFinds(reads, finds),
        trackRepository = DayFakeTracks(reads, tracks),
        waypointRepository = DayFakeWaypoints(reads, waypoints),
        offlineRegionDayIndex = DayFakeRegionIndex(reads, regions),
    )

    @Test
    fun allFourReadsAreAskedForTheSameLocalDay() = runTest {
        useCase()(day, losAngeles).getOrThrow()

        assertEquals(
            listOf(
                "finds 2026-03-08",
                "tracks $dayStart..$dayEnd",
                "waypoints $dayStart..$dayEnd",
                "regions $dayStart..$dayEnd",
            ),
            reads,
        )
    }

    @Test
    fun whatTheReadsReturnIsPassedOnWholeDraftsIncluded() = runTest {
        val trip = useCase()(day, losAngeles).getOrThrow()

        assertEquals(
            DerivedTrip(date = day, finds = listOf(find, committedFind), tracks = listOf(track), waypoints = listOf(waypoint), offlineRegions = listOf(region)),
            trip,
        )
    }

    @Test
    fun aDayWithNothingSucceedsWithEveryListEmpty() = runTest {
        val trip = useCase(Result.success(emptyList()), Result.success(emptyList()), Result.success(emptyList()), Result.success(emptyList()))(day, losAngeles).getOrThrow()

        assertTrue(trip.finds.isEmpty() && trip.tracks.isEmpty() && trip.waypoints.isEmpty() && trip.offlineRegions.isEmpty())
    }

    @Test
    fun aFailedFindsReadFailsTheDayAndNothingElseIsRead() = runTest {
        val failure = IllegalStateException("finds")

        assertSame(failure, useCase(finds = Result.failure(failure))(day, losAngeles).exceptionOrNull())
        assertEquals(listOf("finds 2026-03-08"), reads)
    }

    @Test
    fun aFailedTracksReadFailsTheDayNotAnEmptyList() = runTest {
        val failure = IllegalStateException("tracks")

        assertSame(failure, useCase(tracks = Result.failure(failure))(day, losAngeles).exceptionOrNull())
        assertEquals(listOf("finds 2026-03-08", "tracks $dayStart..$dayEnd"), reads)
    }

    @Test
    fun aFailedWaypointsReadFailsTheDay() = runTest {
        val failure = IllegalStateException("waypoints")

        assertSame(failure, useCase(waypoints = Result.failure(failure))(day, losAngeles).exceptionOrNull())
    }

    @Test
    fun aFailedOfflineMapsReadFailsTheDay() = runTest {
        val failure = IllegalStateException("regions")

        assertSame(failure, useCase(regions = Result.failure(failure))(day, losAngeles).exceptionOrNull())
    }

    @Test
    fun withNoZoneGivenTheDayIsThePhonesOwn() = runTest {
        useCase()(day).getOrThrow()
        val expected = LocalDayRange.of(day, systemDefaultZone())

        assertEquals("tracks ${expected.epochMillisStartInclusive}..${expected.epochMillisEndExclusive}", reads[1])
    }
}

/** The fakes below record each day read as a line in [reads]; "Day" prefix so they cannot collide with another piece's. */
internal class DayFakeFinds(private val reads: MutableList<String>, private val result: Result<List<MushroomLogEntry>>) : MushroomLogRepository {
    override suspend fun getForDay(foundOnKey: String): Result<List<MushroomLogEntry>> {
        reads += "finds $foundOnKey"
        return result
    }
    override suspend fun getAll(): Result<List<MushroomLogEntry>> = error("not used by these tests")
    override suspend fun getAllPhotos(): Result<List<GalleryPhoto>> = error("not used by these tests")
    override suspend fun save(entry: MushroomLogEntry): Result<Unit> = error("not used by these tests")
    override suspend fun commitDraft(draftId: String, committed: MushroomLogEntry): Result<Unit> = error("not used by these tests")
    override suspend fun delete(id: String): Result<Unit> = error("not used by these tests")
    override suspend fun addPhotoToGallery(photo: LogPhoto): Result<Unit> = error("not used by these tests")
    override suspend fun updatePhotoLocation(photoId: String, latitude: Double, longitude: Double): Result<Unit> = error("not used by these tests")
    override suspend fun attachPhotoToEntry(entryId: String, photoId: String): Result<Unit> = error("not used by these tests")
    override suspend fun detachPhotoFromEntry(entryId: String, photoId: String): Result<Unit> = error("not used by these tests")
    override suspend fun deletePhotoFromGallery(photoId: String): Result<Unit> = error("not used by these tests")
}

internal class DayFakeTracks(private val reads: MutableList<String>, private val result: Result<List<Track>>) : TrackRepository {
    override suspend fun getForDay(dayStartInclusiveEpochMillis: Long, dayEndExclusiveEpochMillis: Long): Result<List<Track>> {
        reads += "tracks $dayStartInclusiveEpochMillis..$dayEndExclusiveEpochMillis"
        return result
    }
    override suspend fun getAll(): Result<List<Track>> = error("not used by these tests")
    override suspend fun getById(id: String): Result<Track?> = error("not used by these tests")
    override suspend fun getFullRecord(id: String): Result<List<TrackPointRecord>> = error("not used by these tests")
    override suspend fun create(track: Track): Result<Unit> = error("not used by these tests")
    override suspend fun appendPoints(trackId: String, points: List<TrackPoint>): Result<Unit> = error("not used by these tests")
    override suspend fun end(trackId: String, endedAtEpochMillis: Long): Result<Unit> = error("not used by these tests")
    override suspend fun setOriginWaypoint(trackId: String, waypointId: String): Result<Unit> = error("not used by these tests")
    override suspend fun delete(id: String): Result<Unit> = error("not used by these tests")
}

internal class DayFakeWaypoints(private val reads: MutableList<String>, private val result: Result<List<Waypoint>>) : WaypointRepository {
    override suspend fun getForDay(dayStartInclusiveEpochMillis: Long, dayEndExclusiveEpochMillis: Long): Result<List<Waypoint>> {
        reads += "waypoints $dayStartInclusiveEpochMillis..$dayEndExclusiveEpochMillis"
        return result
    }
    override suspend fun getAll(): Result<List<Waypoint>> = error("not used by these tests")
    override suspend fun getById(id: String): Result<Waypoint?> = error("not used by these tests")
    override suspend fun getForTrack(trackId: String): Result<List<Waypoint>> = error("not used by these tests")
    override suspend fun detachFromTrack(trackId: String): Result<Unit> = error("not used by these tests")
    override suspend fun save(waypoint: Waypoint): Result<Unit> = error("not used by these tests")
    override suspend fun delete(id: String): Result<Unit> = error("not used by these tests")
}

internal class DayFakeRegionIndex(private val reads: MutableList<String>, private val result: Result<List<OfflineRegionMetadata>>) : OfflineRegionDayIndex {
    override suspend fun getRegionsCreatedOn(dayStartInclusiveEpochMillis: Long, dayEndExclusiveEpochMillis: Long): Result<List<OfflineRegionMetadata>> {
        reads += "regions $dayStartInclusiveEpochMillis..$dayEndExclusiveEpochMillis"
        return result
    }
}
