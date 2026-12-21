package com.zynergylabs.forager.app.map

import com.zynergylabs.forager.app.data.local.OfflineRegionDao
import com.zynergylabs.forager.app.data.local.OfflineRegionEntity
import com.zynergylabs.forager.app.data.routedata.RegionRouteFolders
import com.zynergylabs.forager.app.domain.model.Region
import com.zynergylabs.forager.app.domain.routedata.RegionRouteData
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlinx.coroutines.test.runTest

/**
 * The reconciliation rule both phones apply to their offline store's read (dispatch 2026-12-18-01): the common copy of
 * `:app`'s `OfflineRegionReconciliationTest`, case for case except `regionListOrFailure`, which stays in `:app` with
 * MapLibre's Android list call. Positions are within 0.01 of 0,0 (the owner's convention for test points) where `:app`'s
 * test used other places; the reconciliation never reads them. Metadata is written with the iPhone's writer.
 */
class OfflineRegionReconciliationCommonTest {

    private class FakeDao(rows: List<OfflineRegionEntity>) : OfflineRegionDao {
        val rows = rows.associateBy { it.id }.toMutableMap()
        override suspend fun getAll() = rows.values.toList()
        override suspend fun getById(id: Long) = rows[id]
        override suspend fun getForDay(dayStartInclusive: Long, dayEndExclusive: Long) = emptyList<OfflineRegionEntity>()
        override suspend fun upsert(region: OfflineRegionEntity) { rows[region.id] = region }
        override suspend fun deleteById(id: Long) { rows.remove(id) }
    }

    private class NoRoutes : RegionRouteFolders {
        override suspend fun fetchFor(regionId: Long, region: Region): RegionRouteData = RegionRouteData.NotFetched
        override suspend fun status(regionId: Long): RegionRouteData = RegionRouteData.NotFetched
        override suspend fun delete(regionId: Long) = Unit
        override suspend fun cleanOrphans(keepIds: Set<Long>) = Unit
    }

    private class Run(val shown: List<Long>, val dao: FakeDao, val tilesDeleted: List<Long>, val warnings: List<String>)

    private suspend fun run(rows: List<OfflineRegionEntity>, live: List<LiveRegion>, inFlight: Set<Long> = emptySet()): Run {
        val dao = FakeDao(rows)
        val tilesDeleted = mutableListOf<Long>()
        val warnings = mutableListOf<String>()
        val shown = reconcileOfflineRegions(live, dao, inFlight, { tilesDeleted += it }, { warnings += it }, NoRoutes())
        return Run(shown.map { it.id }, dao, tilesDeleted, warnings)
    }

    @Test
    fun anEmptyReadDeletesNoRoomRow() = runTest {
        val result = run(rows = listOf(row(1), row(2)), live = emptyList())
        assertEquals(setOf(1L, 2L), result.dao.rows.keys)
        assertEquals(emptyList(), result.shown)
    }

    @Test
    fun aPartialReadKeepsTheRoomRowItLacksAndShowsOnlyWhatItHas() = runTest {
        val result = run(rows = listOf(row(1), row(2)), live = listOf(complete(1)))
        assertEquals(setOf(1L, 2L), result.dao.rows.keys)
        assertEquals(listOf(1L), result.shown)
    }

    @Test
    fun everyRoomRowMissingFromTheReadIsLoggedWithItsIdEachTimeItIsSeen() = runTest {
        val first = run(rows = listOf(row(7), row(9)), live = emptyList())
        val second = run(rows = listOf(row(7), row(9)), live = emptyList())
        for (result in listOf(first, second)) {
            assertEquals(1, result.warnings.count { "7" in it && "no MapLibre region" in it })
            assertEquals(1, result.warnings.count { "9" in it && "no MapLibre region" in it })
        }
    }

    @Test
    fun aCompleteRegionIsNeverDeletedWhateverElseTheReadHolds() = runTest {
        val result = run(rows = listOf(row(1), row(2)), live = listOf(complete(1), incomplete(2, neverFinishedMetadata())))
        assertEquals(listOf(1L), result.shown)
        assertTrue(1L !in result.tilesDeleted)
        assertTrue(1L in result.dao.rows.keys)
    }

    @Test
    fun anIncompleteRegionThatProvablyNeverFinishedIsDeletedTilesAndRowAndLogged() = runTest {
        val result = run(rows = emptyList(), live = listOf(incomplete(5, neverFinishedMetadata())))
        assertEquals(listOf(5L), result.tilesDeleted)
        assertEquals(emptyList(), result.shown)
        assertEquals(1, result.warnings.count { "5" in it && "never finished" in it })
    }

    @Test
    fun anIncompleteRegionThatHasARoomRowIsNotDeleted() = runTest {
        val result = run(rows = listOf(row(3)), live = listOf(incomplete(3, neverFinishedMetadata())))
        assertEquals(emptyList(), result.tilesDeleted)
        assertEquals(setOf(3L), result.dao.rows.keys)
        assertEquals(emptyList(), result.shown)
        assertEquals(1, result.warnings.count { "3" in it && "kept" in it })
    }

    @Test
    fun anIncompleteRegionWhoseMetadataRecordsACompletionTimeIsNotDeleted() = runTest {
        val result = run(rows = emptyList(), live = listOf(incomplete(4, finishedMetadata())))
        assertEquals(emptyList(), result.tilesDeleted)
        assertEquals(1, result.warnings.count { "4" in it && "kept" in it })
    }

    @Test
    fun anIncompleteRegionWithUnreadableOrMissingMetadataIsNotDeleted() = runTest {
        val result = run(rows = emptyList(), live = listOf(incomplete(6, "junk".encodeToByteArray()), incomplete(8, null)))
        assertEquals(emptyList(), result.tilesDeleted)
        assertEquals(1, result.warnings.count { "6" in it && "kept" in it })
        assertEquals(1, result.warnings.count { "8" in it && "kept" in it })
    }

    @Test
    fun aDownloadStillRunningInThisProcessIsNotDeleted() = runTest {
        val result = run(rows = emptyList(), live = listOf(incomplete(10, neverFinishedMetadata())), inFlight = setOf(10L))
        assertEquals(emptyList(), result.tilesDeleted)
        assertEquals(emptyList(), result.shown)
    }

    @Test
    fun aCompleteRegionWithNoRoomRowIsRebuiltFromItsMetadata() = runTest {
        val result = run(rows = emptyList(), live = listOf(complete(11, finishedMetadata())))
        assertEquals(listOf(11L), result.shown)
        assertEquals("Ridge", result.dao.rows.getValue(11L).name)
    }

    @Test
    fun aCompleteRegionWithNoRoomRowAndUnreadableMetadataIsKeptNotShownAndLoggedWithWhy() = runTest {
        val result = run(rows = emptyList(), live = listOf(complete(12, "junk".encodeToByteArray())))
        assertEquals(emptyList(), result.shown)
        assertEquals(emptyList(), result.tilesDeleted)
        assertEquals(1, result.warnings.count { "12" in it && "kept, not shown" in it && "no region.name" in it }, "${result.warnings}")
    }

    @Test
    fun aCompleteRegionWithNoRoomRowAndNoMetadataIsKeptNotShownAndLogged() = runTest {
        val result = run(rows = emptyList(), live = listOf(complete(13, null)))
        assertEquals(emptyList(), result.shown)
        assertEquals(emptyList(), result.tilesDeleted)
        assertEquals(1, result.warnings.count { "13" in it && "no metadata" in it && "kept, not shown" in it })
    }

    @Test
    fun eachListedRegionCarriesTheStyleUrlItWasDownloadedAgainst() = runTest {
        val shown = reconcileOfflineRegions(
            live = listOf(
                LiveRegion(1, true, finishedMetadata(), 10, 100, styleUrl = "style-a"),
                LiveRegion(2, true, finishedMetadata(), 10, 100, styleUrl = "style-b"),
                LiveRegion(3, true, finishedMetadata(), 10, 100, styleUrl = null),
            ),
            dao = FakeDao(listOf(row(1))),
            inFlightIds = emptySet(),
            deleteRegion = {},
            warn = {},
            routes = NoRoutes(),
        )
        assertEquals(mapOf(1L to "style-a", 2L to "style-b", 3L to null), shown.associate { it.id to it.styleUrl })
    }

    @Test
    fun aRoomRowWithNoStoreRegionIsOfferedAsNotDownloadedWithItsStoredCentreRadiusAndZoom() {
        val rows = listOf(row(1), row(2).copy(name = "Cedar Creek", lat = 0.005, lng = -0.004, radiusKm = 8, minZoom = 10.0, maxZoom = 15.0))
        val listed = notDownloadedRegions(rows, liveIds = setOf(1L))
        assertEquals(listOf(2L), listed.map { it.id })
        val region = listed.single()
        assertEquals(false, region.isDownloaded)
        assertEquals("Cedar Creek", region.name)
        assertEquals(Region(lat = 0.005, lng = -0.004, radiusKm = 8), region.region)
        assertEquals(10.0, region.minZoom)
        assertEquals(15.0, region.maxZoom)
        assertEquals(0, region.tileCount)
        assertEquals(0L, region.sizeBytes)
    }

    @Test
    fun aRoomRowTheStoreDoesHaveIsNotOfferedAsNotDownloaded() {
        assertEquals(emptyList(), notDownloadedRegions(listOf(row(1), row(2)), liveIds = setOf(1L, 2L)).map { it.id })
    }

    @Test
    fun anEmptyReadOffersEveryRowAndListingThemDeletesNothing() = runTest {
        val dao = FakeDao(listOf(row(1), row(2)))
        val listed = notDownloadedRegions(dao.getAll(), liveIds = emptySet())
        assertEquals(setOf(1L, 2L), listed.map { it.id }.toSet())
        assertEquals(setOf(1L, 2L), dao.rows.keys)
    }

    @Test
    fun theRegionsKeptOnDiskButNotListedAreCountedByTheirStoredTilesAndNothingElseIs() = runTest {
        val read = reconcileOfflineRegionsForBudget(
            live = listOf(
                LiveRegion(1, true, finishedMetadata(), 50, 100),
                LiveRegion(3, false, neverFinishedMetadata(), 100, 10),
                LiveRegion(4, false, finishedMetadata(), 200, 10),
                LiveRegion(6, false, "junk".encodeToByteArray(), 300, 10),
                LiveRegion(8, false, null, 400, 10),
                LiveRegion(12, true, "junk".encodeToByteArray(), 500, 10),
                LiveRegion(13, true, null, 600, 10),
                LiveRegion(10, false, neverFinishedMetadata(), 700, 10),
                LiveRegion(5, false, neverFinishedMetadata(), 800, 10),
            ),
            dao = FakeDao(listOf(row(1), row(3), row(7))),
            inFlightIds = setOf(10L),
            deleteRegion = {},
            warn = {},
            routes = NoRoutes(),
        )
        assertEquals(listOf(1L), read.regions.map { it.id })
        assertEquals(2_100L, read.keptUnlistedTiles, "100 + 200 + 300 + 400 + 500 + 600")
    }

    private fun row(id: Long) = OfflineRegionEntity(id, "Row $id", 0.001, 0.002, 5, 6.0, 12.0, 1_000L)

    private fun complete(id: Long, metadata: ByteArray? = finishedMetadata()) = LiveRegion(id, true, metadata, 10, 100)

    private fun incomplete(id: Long, metadata: ByteArray?) = LiveRegion(id, false, metadata, 1, 10)

    private fun neverFinishedMetadata() =
        RegionMetadata("Ridge", Region(0.001, 0.002, 5), 6.0, 12.0, downloadedAtEpochMillis = 0L).encodeRegionMetadata()

    private fun finishedMetadata() =
        RegionMetadata("Ridge", Region(0.001, 0.002, 5), 6.0, 12.0, downloadedAtEpochMillis = 1_000L).encodeRegionMetadata()
}
