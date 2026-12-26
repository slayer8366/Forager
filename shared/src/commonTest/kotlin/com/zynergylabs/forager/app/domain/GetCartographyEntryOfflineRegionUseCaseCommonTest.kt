package com.zynergylabs.forager.app.domain

import com.zynergylabs.forager.app.domain.model.CartographyEntry
import com.zynergylabs.forager.app.domain.model.LatLng
import com.zynergylabs.forager.app.domain.model.OfflineRegionDecision
import com.zynergylabs.forager.app.domain.model.Region
import com.zynergylabs.forager.app.domain.time.localDateOf
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlinx.coroutines.test.runTest

/**
 * [GetCartographyEntryOfflineRegionUseCase] for both phones (dispatch 2026-12-26-02, piece C): only the entry's own kept
 * regions, only one still downloaded, only one whose tiles hold a point; never an error. The seven cases of `:app`'s
 * `GetCartographyEntryOfflineRegionUseCaseTest`, with the area and points moved to within 0.01 of 0,0 (the owner's
 * convention for test points); "far away" is on the equator at the antimeridian.
 */
class GetCartographyEntryOfflineRegionUseCaseCommonTest {

    private val baseEntry = CartographyEntry.draft(id = "entry-1", date = localDateOf(2026, 8, 1), updatedAtEpochMillis = 1_000L)
    private val area = Region(lat = 0.001, lng = 0.002, radiusKm = 1)
    private val inside = listOf(LatLng(0.004, 0.006))
    private val farAway = listOf(LatLng(0.0, 179.99))

    private suspend fun find(regions: List<OfflineRegionSummary>, entry: CartographyEntry, points: List<LatLng>) =
        GetCartographyEntryOfflineRegionUseCase(EntriesFakeOfflineMapRepository(regions))(entry, points)

    @Test
    fun anEntryWhoseKeptDataFallsInsideAKeptDownloadedRegionReportsThatRegion() = runTest {
        val region = regionSummary(1L)

        assertEquals(region, find(listOf(region), baseEntry.copy(offlineRegionDecisions = listOf(decision(1L, kept = true))), inside))
    }

    @Test
    fun anEntryWhoseKeptDataFallsOutsideAKeptDownloadedRegionsTilesReportsNone() = runTest {
        assertNull(find(listOf(regionSummary(1L)), baseEntry.copy(offlineRegionDecisions = listOf(decision(1L, kept = true))), farAway))
    }

    @Test
    fun aKeptRegionDeletedFromTheDeviceIsTreatedAsUnavailableWithoutError() = runTest {
        assertNull(find(emptyList(), baseEntry.copy(offlineRegionDecisions = listOf(decision(1L, kept = true))), inside))
    }

    @Test
    fun anEntryWithNoResolvableCoordinatesReportsNoneAndDoesNotThrow() = runTest {
        assertNull(find(listOf(regionSummary(1L)), baseEntry.copy(offlineRegionDecisions = listOf(decision(1L, kept = true))), emptyList()))
    }

    @Test
    fun anEntryWithNoKeptOfflineRegionDecisionsReportsNoneEvenIfACoveringRegionIsDownloaded() = runTest {
        assertNull(find(listOf(regionSummary(1L)), baseEntry, inside))
    }

    @Test
    fun aWithheldOfflineRegionDecisionIsNeverCheckedEvenIfItsRegionIsDownloadedAndCoversTheData() = runTest {
        assertNull(find(listOf(regionSummary(1L)), baseEntry.copy(offlineRegionDecisions = listOf(decision(1L, kept = false))), inside))
    }

    @Test
    fun aCoveringDownloadedRegionTheEntryNeverKeptIsNotReported() = runTest {
        assertNull(find(listOf(regionSummary(99L)), baseEntry, inside))
    }

    private fun decision(offlineRegionId: Long, kept: Boolean) = OfflineRegionDecision(
        offlineRegionId = offlineRegionId,
        name = "Ridge Region",
        lat = area.lat,
        lng = area.lng,
        radiusKm = area.radiusKm,
        kept = kept,
    )

    private fun regionSummary(id: Long) = OfflineRegionSummary(
        id = id,
        name = "Region $id",
        region = area,
        minZoom = OfflineMapRepository.MIN_ZOOM,
        maxZoom = OfflineMapRepository.MAX_ZOOM,
        tileCount = 0,
        sizeBytes = 0L,
        createdAtEpochMillis = 0L,
    )
}

/** An [OfflineMapRepository] that lists [regions] and does nothing else; "Entries" prefix per the planner's ruling. */
internal class EntriesFakeOfflineMapRepository(private val regions: List<OfflineRegionSummary>) : OfflineMapRepository {
    override suspend fun readForBudget() = listRegions().map { OfflineBudgetRead(it, 0L) }
    override suspend fun download(name: String, region: Region, onProgress: (downloaded: Int, total: Int) -> Unit): Result<OfflineRegionSummary> =
        error("not used by these tests")
    override suspend fun deleteRegion(id: Long): Result<Unit> = error("not used by these tests")
    override suspend fun listRegions(): Result<List<OfflineRegionSummary>> = Result.success(regions)
}
