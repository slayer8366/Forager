package com.zynergylabs.forager.app.map

import com.zynergylabs.forager.app.data.dropoffmap.RegionDropOffMaps
import com.zynergylabs.forager.app.data.local.OfflineRegionDao
import com.zynergylabs.forager.app.data.local.OfflineRegionEntity
import com.zynergylabs.forager.app.data.routedata.RegionRouteFolders
import com.zynergylabs.forager.app.domain.mapdata.DropOffMapPass
import com.zynergylabs.forager.app.domain.mapdata.RegionDropOffMap
import com.zynergylabs.forager.app.domain.model.Region
import com.zynergylabs.forager.app.domain.routedata.RegionRouteData
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertSame
import kotlinx.coroutines.test.runTest

/**
 * What the reconciliation does when a route store or a drop-off store fails to delete a region's files (dispatch
 * 2026-12-18-01, review finding F2). On Android (`OfflineRegionReconciliation.kt`, the two delete helpers) the `catch` is
 * `java.io.IOException` and its subclasses: such a failure is logged with its message and the listing carries on; anything
 * else (a `RuntimeException`, an `Error`) leaves the reconciliation, and `MapLibreOfflineMapRepository.listRegions`'s
 * `runCatchingCancellable` turns it into a failed listing. The iPhone gets the same rule by its stores throwing the shared
 * [IOException] for every storage failure, with the platform's error as its cause; these fakes are such stores.
 */
class ReconciliationStoreFailureCommonTest {

    private class Dao : OfflineRegionDao {
        override suspend fun getAll() = emptyList<OfflineRegionEntity>()
        override suspend fun getById(id: Long): OfflineRegionEntity? = null
        override suspend fun getForDay(dayStartInclusive: Long, dayEndExclusive: Long) = emptyList<OfflineRegionEntity>()
        override suspend fun upsert(region: OfflineRegionEntity) = Unit
        override suspend fun deleteById(id: Long) = Unit
    }

    private class Routes(private val failure: Throwable?) : RegionRouteFolders {
        override suspend fun fetchFor(regionId: Long, region: Region): RegionRouteData = RegionRouteData.NotFetched
        override suspend fun status(regionId: Long): RegionRouteData = RegionRouteData.NotFetched
        override suspend fun delete(regionId: Long) { failure?.let { throw it } }
        override suspend fun cleanOrphans(keepIds: Set<Long>) = Unit
    }

    private class Copies(private val failure: Throwable?) : RegionDropOffMaps {
        override suspend fun fetchFor(regionId: Long, region: Region): DropOffMapPass = DropOffMapPass.NotRun("fake")
        override suspend fun status(regionId: Long): RegionDropOffMap = RegionDropOffMap.NONE
        override suspend fun delete(regionId: Long) { failure?.let { throw it } }
        override suspend fun cleanOrphans(keepIds: Set<Long>) = Unit
    }

    /** One region that provably never finished, so the reconciliation deletes it and then its routes and its copy. */
    private val neverFinished = LiveRegion(
        5,
        false,
        RegionMetadata("Ridge", Region(0.001, 0.002, 5), 10.0, 15.0, downloadedAtEpochMillis = 0L).encodeRegionMetadata(),
        1,
        10,
    )

    private suspend fun reconcile(routes: Throwable?, copies: Throwable?, warnings: MutableList<String>) =
        reconcileOfflineRegions(listOf(neverFinished), Dao(), emptySet(), {}, { warnings += it }, Routes(routes), Copies(copies))

    @Test
    fun theSharedIOExceptionCarriesItsMessageAndItsCause() {
        val cause = IllegalStateException("the platform's own error")
        assertEquals("rename refused", IOException("rename refused").message)
        val both = IOException("rename refused", cause)
        assertEquals("rename refused", both.message)
        assertSame(cause, both.cause)
    }

    @Test
    fun aRouteStoresStorageFailureIsLoggedWithItsMessageAndTheListingCarriesOn() = runTest {
        val warnings = mutableListOf<String>()
        val shown = reconcile(routes = IOException("rename refused", IllegalStateException("platform")), copies = null, warnings)
        assertEquals(emptyList(), shown)
        assertEquals(
            listOf("Couldn't delete region 5's routes (rename refused); the next listing clears them."),
            warnings.filter { it.startsWith("Couldn't delete") },
        )
    }

    @Test
    fun aDropOffStoresStorageFailureIsLoggedWithItsMessageAndTheListingCarriesOn() = runTest {
        val warnings = mutableListOf<String>()
        reconcile(routes = null, copies = IOException("copy folder busy"), warnings)
        assertEquals(
            listOf("Couldn't delete region 5's drop-off map copy (copy folder busy); the next listing clears it."),
            warnings.filter { it.startsWith("Couldn't delete") },
        )
    }

    @Test
    fun anythingElseAStoreThrowsLeavesTheReconciliationAsOnAndroid() = runTest {
        val bug = IllegalStateException("not a storage failure")
        assertSame(bug, assertFailsWith<IllegalStateException> { reconcile(routes = bug, copies = null, mutableListOf()) })
        assertSame(bug, assertFailsWith<IllegalStateException> { reconcile(routes = null, copies = bug, mutableListOf()) })
    }
}
