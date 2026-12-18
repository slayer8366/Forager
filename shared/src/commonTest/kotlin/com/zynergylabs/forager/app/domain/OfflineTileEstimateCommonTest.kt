package com.zynergylabs.forager.app.domain

import com.zynergylabs.forager.app.domain.model.Region
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/**
 * The tile estimate, the tile budget and the constants that tie them, on both phones (dispatch 2026-12-18-01): the common
 * copy of `:app`'s `EstimateOfflineTileCountTest`, `OfflineTileBudgetTest` and the constants of
 * `OfflineMapRadiusBudgetGuardTest`. The places those tests use are moved to within 0.01 of 0,0 (the owner's convention
 * for test points), so the counts here are new literals: the JVM's output for these points (`:shared:jvmTest`, the code
 * Android runs), pinned so the iPhone's must equal them. The guard's worst-case sweep along the archive's northern edge is
 * not copied: it is a latitude far from 0,0, and its figures stay pinned in `:app`. The antimeridian case is exactly on
 * the equator and the antimeridian, the pole case exactly at the north pole.
 */
class OfflineTileEstimateCommonTest {

    private val nearZero = { radiusKm: Int -> Region(lat = 0.001, lng = 0.002, radiusKm = radiusKm) }

    @Test
    fun theServedCeilingEstimateAtThreeRadiiSpanningTheSlider() {
        assertEquals(144, estimateServedOfflineTileCount(nearZero(5)))
        assertEquals(960, estimateServedOfflineTileCount(nearZero(15)))
        assertEquals(2156, estimateServedOfflineTileCount(nearZero(OfflineMapRepository.MAX_RADIUS_KM)))
    }

    @Test
    fun theConstantsThatTieTheBudgetTheRadiusAndTheZoomsTogether() {
        assertEquals(6000L, OfflineMapRepository.TILE_COUNT_LIMIT)
        assertEquals(24, OfflineMapRepository.MAX_RADIUS_KM)
        assertEquals(10.0, OfflineMapRepository.MIN_ZOOM)
        assertEquals(15.0, OfflineMapRepository.MAX_ZOOM)
        assertEquals(15.0, OfflineMapRepository.SERVED_MAX_ZOOM)
        assertEquals(1, OfflineMapRepository.clampRadiusKm(0))
        assertEquals(24, OfflineMapRepository.clampRadiusKm(25))
    }

    @Test
    fun aLargerRadiusNeverEstimatesFewerTiles() {
        assertTrue(estimateOfflineTileCount(nearZero(15), 10.0, 14.0) >= estimateOfflineTileCount(nearZero(5), 10.0, 14.0))
    }

    @Test
    fun aWiderZoomRangeNeverEstimatesFewerTiles() {
        assertTrue(estimateOfflineTileCount(nearZero(5), 10.0, 14.0) >= estimateOfflineTileCount(nearZero(5), 12.0, 14.0))
    }

    @Test
    fun aSingleZoomLevelCoveringTheWholeWorldIsExactlyOneTile() {
        assertEquals(1, estimateOfflineTileCount(Region(lat = 0.0, lng = 0.0, radiusKm = 1), minZoom = 0.0, maxZoom = 0.0))
    }

    @Test
    fun aRegionCrossingTheAntimeridianWrapsTheGrid() {
        assertEquals(480, estimateOfflineTileCount(Region(lat = 0.0, lng = 180.0, radiusKm = 20), minZoom = 10.0, maxZoom = 14.0))
    }

    @Test
    fun aRegionAtThePoleGivesAFiniteCount() {
        assertEquals(4550, estimateOfflineTileCount(Region(lat = 90.0, lng = 0.0, radiusKm = 5), minZoom = 10.0, maxZoom = 14.0))
    }

    private fun area(id: Long, region: Region, mapLibreCount: Int, downloaded: Boolean = true) = OfflineRegionSummary(
        id = id,
        name = "Area $id",
        region = region,
        minZoom = OfflineMapRepository.MIN_ZOOM,
        maxZoom = OfflineMapRepository.MAX_ZOOM,
        tileCount = mapLibreCount,
        sizeBytes = if (downloaded) 1L else 0L,
        createdAtEpochMillis = 0L,
        isDownloaded = downloaded,
    )

    private val a = Region(lat = 0.003, lng = -0.002, radiusKm = 15)
    private val b = Region(lat = -0.006, lng = 0.007, radiusKm = 24)

    @Test
    fun aDownloadedAreaCountsByItsEstimateNotByTheStoresCount() {
        assertEquals(960, area(1, a, mapLibreCount = 1920).budgetTileCount())
        assertEquals(960, area(2, a, mapLibreCount = 960).budgetTileCount())
    }

    @Test
    fun anAreaNotDownloadedHereCostsNothing() {
        assertEquals(0, area(3, b, mapLibreCount = 0, downloaded = false).budgetTileCount())
    }

    @Test
    fun theUsedSideIsTheSumOfEachAreasEstimate() {
        val areas = listOf(area(1, a, 1920), area(2, b, 4598), area(3, b, 0, downloaded = false))
        assertEquals(960L + 2299L, areas.budgetTilesUsed())
    }
}
