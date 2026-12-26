package com.zynergylabs.forager.app.domain

import com.zynergylabs.forager.app.domain.model.DerivedTrip
import com.zynergylabs.forager.app.domain.model.LatLng
import com.zynergylabs.forager.app.domain.model.MushroomLogEntry
import com.zynergylabs.forager.app.domain.model.Region
import com.zynergylabs.forager.app.domain.model.Track
import com.zynergylabs.forager.app.domain.model.TrackPoint
import com.zynergylabs.forager.app.domain.model.Waypoint
import com.zynergylabs.forager.app.domain.time.localDateOf
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlinx.coroutines.test.runTest

/**
 * [GetTripReportOfflineRegionsUseCase] for both phones (dispatch 2026-12-26-02, piece D): the offline maps a day's report
 * shows are those whose tiles hold something the day produced, each asked at its own top zoom, with the day's points taken
 * from its finds, its tracks and its waypoints. The five cases of `:app`'s `GetTripReportOfflineRegionsUseCaseTest`, with
 * the places moved to within 0.01 of 0,0 (the owner's convention for test points); "far away" is on the equator at the
 * antimeridian, as earlier common tests have it. A 1 km area's box (about 0.009° each way) is narrower than one zoom-15
 * tile (about 0.011°), so the "just outside" cases ask at zoom 18 (tiles about 0.0014°), where they can fail.
 */
class GetTripReportOfflineRegionsUseCaseCommonTest {

    private val day = localDateOf(2026, 8, 1)
    private val area = Region(lat = 0.001, lng = 0.002, radiusKm = 1)
    private val inside = LatLng(0.004, 0.006)
    private val tinyArea = Region(lat = 0.0, lng = 0.0, radiusKm = 1)

    /** East of [tinyArea]'s last zoom-18 column (which ends at about 0.00961°), so outside it at zoom 18 and inside it at zoom 2. */
    private val justOutsideAtZoom18 = LatLng(0.0, 0.0099)

    private suspend fun regionsFor(trip: DerivedTrip, vararg regions: OfflineRegionSummary) =
        GetTripReportOfflineRegionsUseCase(DayFakeOfflineMapRepository(regions.toList()))(trip).getOrThrow()

    @Test
    fun aRegionWhoseTilesCoverOneOfTheDaysPointsIsIncluded() = runTest {
        val region = regionSummary(1L, area, maxZoom = 15.0)

        assertEquals(listOf(region), regionsFor(tripWithFinds(inside), region))
    }

    @Test
    fun aRegionWhoseTilesCoverNoneOfTheDaysPointsIsLeftOut() = runTest {
        assertTrue(regionsFor(tripWithFinds(LatLng(0.0, 179.99)), regionSummary(1L, area, maxZoom = 15.0)).isEmpty())
    }

    @Test
    fun aPointJustOutsideASmallRegionsTilesIsLeftOutNotTriviallyKept() = runTest {
        val region = regionSummary(1L, tinyArea, maxZoom = 18.0)

        assertEquals(listOf(region), regionsFor(tripWithFinds(LatLng(0.0, 0.009)), region), "positive control: just inside")
        assertTrue(regionsFor(tripWithFinds(justOutsideAtZoom18), region).isEmpty())
    }

    /** Two regions the same but for their top zoom: asked at one shared zoom, both would answer alike. */
    @Test
    fun eachRegionIsAskedAtItsOwnTopZoom() = runTest {
        val fine = regionSummary(1L, tinyArea, maxZoom = 18.0)
        val coarse = regionSummary(2L, tinyArea, maxZoom = 2.0)

        assertEquals(listOf(coarse), regionsFor(tripWithFinds(justOutsideAtZoom18), fine, coarse))
    }

    @Test
    fun theDaysPointsAreItsFindsItsTrackPointsAndItsWaypoints() = runTest {
        val region = regionSummary(1L, area, maxZoom = 15.0)

        assertEquals(listOf(region), regionsFor(tripWithFinds(inside), region), "a find's own place must be asked")
        assertEquals(listOf(region), regionsFor(tripWithTrackPoint(inside), region), "every recorded track point must be asked")
        assertEquals(listOf(region), regionsFor(tripWithWaypoint(inside), region), "a waypoint's own place must be asked")
    }

    @Test
    fun aFindWithNoPlaceAndADayWithNothingAskNoRegion() = runTest {
        val region = regionSummary(1L, area, maxZoom = 15.0)
        val noPlace = emptyTrip().copy(finds = listOf(MushroomLogEntry.draft(id = "find-0", location = null, date = day)))

        assertTrue(regionsFor(noPlace, region).isEmpty())
        assertTrue(regionsFor(emptyTrip(), region).isEmpty())
    }

    @Test
    fun aFailedListOfRegionsIsReturnedAsTheFailure() = runTest {
        val failure = IllegalStateException("the offline store is closed")
        val result = GetTripReportOfflineRegionsUseCase(DayFakeOfflineMapRepository(emptyList(), failWith = failure))(tripWithFinds(inside))

        assertEquals(failure, result.exceptionOrNull())
    }

    private fun emptyTrip() = DerivedTrip(date = day, finds = emptyList(), tracks = emptyList(), waypoints = emptyList(), offlineRegions = emptyList())

    private fun tripWithFinds(vararg places: LatLng) = emptyTrip().copy(
        finds = places.mapIndexed { index, place -> MushroomLogEntry.draft(id = "find-$index", location = place, date = day) },
    )

    private fun tripWithTrackPoint(place: LatLng) = emptyTrip().copy(
        tracks = listOf(
            Track(
                id = "track-1",
                name = "Trip track",
                startedAtEpochMillis = 0L,
                endedAtEpochMillis = 1L,
                points = listOf(TrackPoint(lat = place.lat, lng = place.lng, altitude = null, accuracyMeters = null, timestampEpochMillis = 0L)),
            ),
        ),
    )

    private fun tripWithWaypoint(place: LatLng) = emptyTrip().copy(
        waypoints = listOf(Waypoint(id = "waypoint-1", lat = place.lat, lng = place.lng, altitude = null, name = "Marker", note = "", createdAtEpochMillis = 0L)),
    )

    private fun regionSummary(id: Long, region: Region, maxZoom: Double) = OfflineRegionSummary(
        id = id,
        name = "Region $id",
        region = region,
        minZoom = OfflineMapRepository.MIN_ZOOM,
        maxZoom = maxZoom,
        tileCount = 0,
        sizeBytes = 0L,
        createdAtEpochMillis = 0L,
    )
}

/** An [OfflineMapRepository] that lists [regions], or fails to; "Day" prefix so it cannot collide with another piece's fake. */
internal class DayFakeOfflineMapRepository(
    private val regions: List<OfflineRegionSummary>,
    private val failWith: Throwable? = null,
) : OfflineMapRepository {
    override suspend fun readForBudget() = listRegions().map { OfflineBudgetRead(it, 0L) }
    override suspend fun download(name: String, region: Region, onProgress: (downloaded: Int, total: Int) -> Unit): Result<OfflineRegionSummary> =
        error("not used by these tests")
    override suspend fun deleteRegion(id: Long): Result<Unit> = error("not used by these tests")
    override suspend fun listRegions(): Result<List<OfflineRegionSummary>> = failWith?.let { Result.failure(it) } ?: Result.success(regions)
}
