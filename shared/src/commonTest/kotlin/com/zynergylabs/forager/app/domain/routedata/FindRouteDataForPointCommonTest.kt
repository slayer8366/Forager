package com.zynergylabs.forager.app.domain.routedata

import com.zynergylabs.forager.app.domain.OfflineBudgetRead
import com.zynergylabs.forager.app.domain.OfflineMapRepository
import com.zynergylabs.forager.app.domain.OfflineRegionSummary
import com.zynergylabs.forager.app.domain.model.LatLng
import com.zynergylabs.forager.app.domain.model.Region
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlinx.coroutines.test.runTest

/**
 * The common copy of `:app`'s `FindRouteDataForPointUseCaseTest` (dispatch 2026-12-26-01, move 1): which downloaded area's
 * stored routes a point (or two points) can use. Positions within 0.01 of 0,0 (the owner's convention for test points),
 * where four of BRouter's five-degree squares meet, so a square the build lacked can sit beside one it holds.
 */
class FindRouteDataForPointCommonTest {

    private class Regions(private val result: Result<List<OfflineRegionSummary>>) : OfflineMapRepository {
        override suspend fun readForBudget() = listRegions().map { OfflineBudgetRead(it, 0L) }
        override suspend fun download(name: String, region: Region, onProgress: (downloaded: Int, total: Int) -> Unit): Result<OfflineRegionSummary> = error("not used")
        override suspend fun deleteRegion(id: Long): Result<Unit> = error("not used")
        override suspend fun listRegions(): Result<List<OfflineRegionSummary>> = result
    }

    private val centre = LatLng(0.001, 0.001) // in E0_N0
    private val west = LatLng(0.001, -0.001) // in W5_N0, inside the same area

    private fun region(id: Long, routeData: RegionRouteData, createdAt: Long = 1_000L, radiusKm: Int = 1) =
        OfflineRegionSummary(id, "R$id", Region(centre.lat, centre.lng, radiusKm), 10.0, 15.0, 100, 1_000L, createdAt, routeData = routeData)

    private fun stored(id: Long, missing: List<String> = emptyList()) = RegionRouteData.Stored("run-$id", "t", 10L, "/routes/$id", missingSquares = missing)

    private fun find(point: LatLng, vararg regions: OfflineRegionSummary) = routeDataForPoint(point, regions.toList())

    @Test
    fun aPointInsideAnAreaWithStoredRoutesFindsThatAreasFolder() {
        assertEquals(RouteDataForPoint.Found(1, "/routes/1", "run-1"), find(centre, region(1, stored(1))))
    }

    @Test
    fun aPointInTheRectanglesCornerIsCoveredSinceTheRoutesWereCutToTheRectangle() {
        val box = routeAreaFor(Region(centre.lat, centre.lng, 1))
        assertTrue(find(LatLng(box.north - 0.0001, box.east - 0.0001), region(1, stored(1))) is RouteDataForPoint.Found)
    }

    @Test
    fun aPointWhoseSquareTheBuildLackedIsNotFoundThereAndSaysWhichSquare() {
        val partial = stored(1, missing = listOf("W5_N0"))
        assertEquals(RouteDataForPoint.SquareMissing(1, "W5_N0"), find(west, region(1, partial)))
        assertEquals(RouteDataForPoint.Found(1, "/routes/1", "run-1"), find(centre, region(1, partial)))
    }

    @Test
    fun squareNamesFollowBRoutersFiveDegreeSquaresOnBothSidesOfZero() {
        assertEquals("E0_N0", routeSquareName(LatLng(0.001, 0.001)))
        assertEquals("W5_N0", routeSquareName(LatLng(0.001, -0.001)))
        assertEquals("E0_S5", routeSquareName(LatLng(-0.001, 0.001)))
        assertEquals("W5_S5", routeSquareName(LatLng(-0.001, -0.001)))
        assertEquals("E0_N0", routeSquareName(LatLng(0.0, 0.0)))
    }

    @Test
    fun aPointOutsideEveryAreaIsCoveredByNone() {
        assertEquals(RouteDataForPoint.NoRegionCovers, find(LatLng(-0.0095, -0.0095), region(1, stored(1))))
    }

    @Test
    fun whenAreasOverlapTheNewestDownloadWithStoredRoutesWins() {
        val found = find(centre, region(1, stored(1), createdAt = 1_000), region(2, stored(2), createdAt = 3_000), region(3, RegionRouteData.NoneHere, createdAt = 5_000))
        assertEquals(RouteDataForPoint.Found(2, "/routes/2", "run-2"), found)
    }

    @Test
    fun coveredOnlyByAreasWithoutStoredRoutesSaysSoWithTheNewestOnesState() {
        val missing = RegionRouteData.Missing(RouteDataMissingReason.NETWORK)
        assertEquals(RouteDataForPoint.NotStored(2, missing), find(centre, region(1, RegionRouteData.NotFetched, createdAt = 1_000), region(2, missing, createdAt = 2_000)))
    }

    @Test
    fun twoPointsInOneAreaFindItsFolderAndAreaAndAMissingSquareAtEitherEndIsNotUsable() {
        val area = routeAreaFor(Region(centre.lat, centre.lng, 1))
        assertEquals(RouteDataForPoints.Found(1, "/routes/1", area), routeDataForPoints(centre, centre, listOf(region(1, stored(1)))))
        assertEquals(
            RouteDataForPoints.NotUsable(RouteDataForPoint.SquareMissing(1, "W5_N0")),
            routeDataForPoints(centre, west, listOf(region(1, stored(1, missing = listOf("W5_N0"))))),
        )
    }

    @Test
    fun aFailedListingIsAFailureNeverNoArea() = runTest {
        assertTrue(FindRouteDataForPointUseCase(Regions(Result.failure(IllegalStateException("read failed"))))(centre).isFailure)
    }
}
